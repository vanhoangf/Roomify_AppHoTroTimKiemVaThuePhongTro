using Microsoft.EntityFrameworkCore;
using Roomify.API.Data;
using Roomify.API.DTOs.Admin.Users;
using Roomify.API.Entities;
using Roomify.API.Exceptions;
using Roomify.API.Services.Interfaces;
using Microsoft.AspNetCore.Identity;
using Roomify.API.Helpers;

namespace Roomify.API.Services.Implementations;

public class AdminUserService : IAdminUserService
{
    private readonly RoomifyDbContext _db;

    private readonly IPasswordHasher<User> _passwordHasher;

    private readonly IPasswordResetEmailSender _emailSender;
    private readonly IConfiguration _config;
    private readonly ILogger<AdminUserService> _logger;
    private const int ResetLinkLifetimeMinutes = 20;
    private static readonly HashSet<string> ValidRoles =
        new(StringComparer.OrdinalIgnoreCase)
        {
            "STUDENT",
            "LANDLORD",
            "ADMIN"
        };

    private static readonly HashSet<string> ValidStatuses =
        new(StringComparer.OrdinalIgnoreCase)
        {
            "ACTIVE",
            "LOCKED"
        };

    public AdminUserService(
    RoomifyDbContext db,
    IPasswordHasher<User> passwordHasher,
    IPasswordResetEmailSender emailSender,
    IConfiguration config,
    ILogger<AdminUserService> logger)
    {
        _db = db;
        _passwordHasher = passwordHasher;
        _emailSender = emailSender;
        _config = config;
        _logger = logger;
    }

    // ============================================================
    // GET USERS
    // ============================================================

    public async Task<AdminUserListResponse> GetUsersAsync(
        string? role,
        string? status,
        bool? verified,
        string? search,
        int page,
        int pageSize)
    {
        ValidatePaging(page, pageSize);

        var normalizedRole = ValidateRoleFilter(role);
        var normalizedStatus = ValidateStatusFilter(status);
        var normalizedSearch = NormalizeOptional(search);

        var query = _db.Users
            .AsNoTracking()
            .AsQueryable();

        if (normalizedRole is not null)
        {
            query = query.Where(x =>
                x.Role.RoleCode == normalizedRole);
        }

        if (normalizedStatus is not null)
        {
            query = query.Where(x =>
                x.Status == normalizedStatus);
        }

        if (verified.HasValue)
        {
            query = query.Where(x =>
                (
                    x.StudentProfileUser != null &&
                    x.StudentProfileUser.IsVerified == verified.Value
                )
                ||
                (
                    x.LandlordProfileUser != null &&
                    x.LandlordProfileUser.IsVerified == verified.Value
                ));
        }

        if (normalizedSearch is not null)
        {
            query = query.Where(x =>
                x.FullName.Contains(normalizedSearch) ||
                x.Email.Contains(normalizedSearch) ||
                (x.Phone != null &&
                 x.Phone.Contains(normalizedSearch)));
        }

        var totalCount = await query.CountAsync();

        var items = await ProjectResponse(query)
            .OrderByDescending(x => x.CreatedAt)
            .ThenByDescending(x => x.UserId)
            .Skip((page - 1) * pageSize)
            .Take(pageSize)
            .ToListAsync();

        return BuildListResponse(
            items,
            totalCount,
            page,
            pageSize);
    }

    // ============================================================
    // GET USER DETAIL
    // ============================================================

    public async Task<AdminUserResponse> GetUserByIdAsync(
        long userId)
    {
        var result = await ProjectResponse(
                _db.Users
                    .AsNoTracking()
                    .Where(x => x.UserId == userId))
            .FirstOrDefaultAsync();

        if (result is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy người dùng.");
        }

        return result;
    }

    // ============================================================
    // LOCK USER
    // ============================================================

    public async Task<AdminUserResponse> LockUserAsync(
    long adminUserId,
    long userId,
    LockUserRequest request)
    {
        // Không cho phép quản trị viên tự khóa tài khoản.
        if (adminUserId == userId)
        {
            throw new ConflictException(
                "CANNOT_LOCK_SELF",
                "Quản trị viên không thể tự khóa tài khoản của mình.");
        }

        // Kiểm tra lý do khóa tài khoản.
        var reason = NormalizeOptional(request.Reason);

        if (reason is null)
        {
            throw new BadRequestException(
                "LOCK_REASON_REQUIRED",
                "Vui lòng nhập lý do khóa tài khoản.");
        }

        // Bảo đảm khóa tài khoản và thu hồi phiên
        // được thực hiện trong cùng transaction.
        await using var transaction =
            await _db.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable);

        var user = await _db.Users
            .FirstOrDefaultAsync(x =>
                x.UserId == userId);

        if (user is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy người dùng.");
        }

        if (string.Equals(
                user.Status,
                "LOCKED",
                StringComparison.OrdinalIgnoreCase))
        {
            throw new ConflictException(
                "USER_ALREADY_LOCKED",
                "Tài khoản đã bị khóa.");
        }

        var now = DateTime.UtcNow;

        // 01. Cập nhật trạng thái tài khoản.
        user.Status = "LOCKED";
        user.LockedReason = reason;
        user.LockedAt = now;
        user.LockedByUserId = adminUserId;
        user.UpdatedAt = now;

        // 02. Vô hiệu hóa toàn bộ Access Token cũ.
        user.SecurityVersion =
            checked(user.SecurityVersion + 1);

        // 03. Thu hồi toàn bộ Refresh Token.
        var refreshTokens = await _db.RefreshTokens
            .Where(x =>
                x.UserId == userId &&
                x.RevokedAt == null)
            .ToListAsync();

        foreach (var token in refreshTokens)
        {
            token.RevokedAt = now;
        }

        // 04. Lưu thay đổi và hoàn tất transaction.
        await _db.SaveChangesAsync();

        await transaction.CommitAsync();

        return await GetUserByIdAsync(userId);
    }

    // ============================================================
    // UNLOCK USER
    // ============================================================

    public async Task<AdminUserResponse> UnlockUserAsync(
    long adminUserId,
    long userId)
    {
        // Không cho phép quản trị viên tự mở khóa.
        if (adminUserId == userId)
        {
            throw new ConflictException(
                "CANNOT_UNLOCK_SELF",
                "Tài khoản quản trị viên hiện tại không cần thao tác mở khóa.");
        }

        await using var transaction =
            await _db.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable);

        var user = await _db.Users
            .FirstOrDefaultAsync(x =>
                x.UserId == userId);

        if (user is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy người dùng.");
        }

        if (!string.Equals(
                user.Status,
                "LOCKED",
                StringComparison.OrdinalIgnoreCase))
        {
            throw new ConflictException(
                "USER_NOT_LOCKED",
                "Tài khoản hiện không bị khóa.");
        }

        var now = DateTime.UtcNow;

        // 01. Khôi phục trạng thái hoạt động.
        user.Status = "ACTIVE";
        user.LockedReason = null;
        user.LockedAt = null;
        user.LockedByUserId = null;
        user.UpdatedAt = now;

        // 02. Không cho phép Access Token cũ hoạt động trở lại.
        user.SecurityVersion =
            checked(user.SecurityVersion + 1);

        // 03. Thu hồi các Refresh Token còn sót lại.
        // Bảo vệ cả tài khoản đã bị khóa trước bản cập nhật này.
        var refreshTokens = await _db.RefreshTokens
            .Where(x =>
                x.UserId == userId &&
                x.RevokedAt == null)
            .ToListAsync();

        foreach (var token in refreshTokens)
        {
            token.RevokedAt = now;
        }

        // 04. Lưu thay đổi.
        await _db.SaveChangesAsync();

        await transaction.CommitAsync();

        return await GetUserByIdAsync(userId);
    }

    // ============================================================
    // VERIFY STUDENT
    // ============================================================

    public async Task<AdminUserResponse> VerifyStudentAsync(
        long adminUserId,
        long studentId)
    {
        await using var notificationTx = await _db.Database.BeginTransactionAsync(System.Data.IsolationLevel.Serializable);

        var profile = await _db.StudentProfiles
            .Include(x => x.User)
            .FirstOrDefaultAsync(x =>
                x.StudentId == studentId);

        if (profile is null)
        {
            throw new NotFoundException(
                "STUDENT_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ sinh viên.");
        }

        if (profile.IsVerified)
        {
            throw new ConflictException(
                "STUDENT_ALREADY_VERIFIED",
                "Hồ sơ sinh viên đã được xác minh.");
        }

        if (profile.UniversityId is null ||
            string.IsNullOrWhiteSpace(profile.StudentCode) ||
            string.IsNullOrWhiteSpace(profile.StudentCardUrl))
        {
            throw new ConflictException(
                "STUDENT_PROFILE_INCOMPLETE",
                "Hồ sơ sinh viên chưa đầy đủ thông tin để xác minh.");
        }

        if (!string.Equals(
                profile.User.Status,
                "ACTIVE",
                StringComparison.OrdinalIgnoreCase))
        {
            throw new ConflictException(
                "USER_ACCOUNT_LOCKED",
                "Không thể xác minh hồ sơ của tài khoản đang bị khóa.");
        }

        var now = DateTime.UtcNow;

        profile.IsVerified = true;
        profile.VerifiedByUserId = adminUserId;
        profile.VerifiedAt = now;
        profile.UpdatedAt = now;

        StudentNotificationEvents.Add(_db, profile.UserId, "STUDENT_PROFILE", profile.StudentId,
            "Hồ sơ đã được xác minh", "Admin đã xác minh hồ sơ sinh viên của bạn.");
        await _db.SaveChangesAsync();
        await notificationTx.CommitAsync();

        return await GetUserByIdAsync(profile.UserId);
    }

    // ============================================================
    // VERIFY LANDLORD
    // ============================================================

    public async Task<AdminUserResponse> VerifyLandlordAsync(
        long adminUserId,
        long landlordId)
    {
        var profile = await _db.LandlordProfiles
            .Include(x => x.User)
            .FirstOrDefaultAsync(x =>
                x.LandlordId == landlordId);

        if (profile is null)
        {
            throw new NotFoundException(
                "LANDLORD_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ chủ trọ.");
        }

        if (profile.IsVerified)
        {
            throw new ConflictException(
                "LANDLORD_ALREADY_VERIFIED",
                "Hồ sơ chủ trọ đã được xác minh.");
        }

        if (string.IsNullOrWhiteSpace(profile.IdentityNumber) ||
            string.IsNullOrWhiteSpace(profile.IdentityDocumentUrl))
        {
            throw new ConflictException(
                "LANDLORD_PROFILE_INCOMPLETE",
                "Hồ sơ chủ trọ chưa đầy đủ thông tin để xác minh.");
        }

        if (!string.Equals(
                profile.User.Status,
                "ACTIVE",
                StringComparison.OrdinalIgnoreCase))
        {
            throw new ConflictException(
                "USER_ACCOUNT_LOCKED",
                "Không thể xác minh hồ sơ của tài khoản đang bị khóa.");
        }

        var now = DateTime.UtcNow;

        profile.IsVerified = true;
        profile.VerifiedByUserId = adminUserId;
        profile.VerifiedAt = now;
        profile.UpdatedAt = now;

        await _db.SaveChangesAsync();

        return await GetUserByIdAsync(profile.UserId);
    }

    // ============================================================
    // PROJECTION
    // ============================================================

    private static IQueryable<AdminUserResponse> ProjectResponse(
        IQueryable<User> query)
    {
        return query.Select(x => new AdminUserResponse
        {
            UserId = x.UserId,

            RoleId = x.RoleId,
            RoleCode = x.Role.RoleCode,
            RoleName = x.Role.RoleName,

            Email = x.Email,
            FullName = x.FullName,
            Phone = x.Phone,
            AvatarUrl = x.AvatarUrl,

            Status = x.Status,
            EmailVerified = x.EmailVerified,

            MustChangePassword = x.MustChangePassword,

            TemporaryPasswordExpiresAt =
                x.TemporaryPasswordExpiresAt,

            PasswordResetAt = x.PasswordResetAt,

            PasswordResetByUserId = x.PasswordResetByUserId,

            LockedReason = x.LockedReason,
            LockedAt = x.LockedAt,
            LockedByUserId = x.LockedByUserId,

            LockedByUserName =
                x.LockedByUser != null
                    ? x.LockedByUser.FullName
                    : null,

            LastLoginAt = x.LastLoginAt,

            StudentId =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.StudentId
                    : null,

            LandlordId =
                x.LandlordProfileUser != null
                    ? x.LandlordProfileUser.LandlordId
                    : null,

            IsProfileVerified =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.IsVerified
                    : x.LandlordProfileUser != null
                        ? x.LandlordProfileUser.IsVerified
                        : null,

            VerifiedByUserId =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.VerifiedByUserId
                    : x.LandlordProfileUser != null
                        ? x.LandlordProfileUser.VerifiedByUserId
                        : null,

            VerifiedByUserName =
                x.StudentProfileUser != null &&
                x.StudentProfileUser.VerifiedByUser != null
                    ? x.StudentProfileUser.VerifiedByUser.FullName
                    : x.LandlordProfileUser != null &&
                      x.LandlordProfileUser.VerifiedByUser != null
                        ? x.LandlordProfileUser.VerifiedByUser.FullName
                        : null,

            VerifiedAt =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.VerifiedAt
                    : x.LandlordProfileUser != null
                        ? x.LandlordProfileUser.VerifiedAt
                        : null,

            UniversityId =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.UniversityId
                    : null,

            UniversityName =
                x.StudentProfileUser != null &&
                x.StudentProfileUser.University != null
                    ? x.StudentProfileUser.University.UniversityName
                    : null,

            StudentCode =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.StudentCode
                    : null,

            StudentCardUrl =
                x.StudentProfileUser != null
                    ? x.StudentProfileUser.StudentCardUrl
                    : null,

            IdentityNumber =
                x.LandlordProfileUser != null
                    ? x.LandlordProfileUser.IdentityNumber
                    : null,

            IdentityDocumentUrl =
                x.LandlordProfileUser != null
                    ? x.LandlordProfileUser.IdentityDocumentUrl
                    : null,

            CreatedAt = x.CreatedAt,
            UpdatedAt = x.UpdatedAt
        });
    }

    // ============================================================
    // RESET PASSWORD
    // ============================================================

    public async Task<AdminResetPasswordResponse> ResetPasswordAsync(
        long adminUserId, long userId, AdminResetPasswordRequest request,
        CancellationToken cancellationToken = default)
    {
        if (request.IdentityConfirmed != true ||
            string.IsNullOrWhiteSpace(request.Reason) ||
            request.Reason.Trim().Length is < 10 or > 500)
            throw new BadRequestException("RESET_REASON_REQUIRED",
                "Cần xác minh danh tính và nhập lý do từ 10 đến 500 ký tự.");

        var webBase = _config["PasswordReset:WebBaseUrl"];
        if (!Uri.TryCreate(webBase, UriKind.Absolute, out var baseUri) ||
            baseUri.Scheme != Uri.UriSchemeHttps)
            throw new ConflictException("PASSWORD_RESET_NOT_CONFIGURED",
                "Chưa cấu hình URL HTTPS cho trang đặt lại mật khẩu.");

        if (adminUserId == userId)
            throw new ForbiddenException("RESET_ROLE_NOT_ALLOWED", "Không thể cấp lại mật khẩu Admin.");

        var admin = await _db.Users.AsNoTracking().Include(x => x.Role)
            .SingleOrDefaultAsync(x => x.UserId == adminUserId, cancellationToken);
        if (admin?.Status != "ACTIVE" || admin.Role?.RoleCode != "ADMIN")
            throw new ForbiddenException("ADMIN_PERMISSION_REQUIRED", "Không có quyền đặt lại mật khẩu.");

        var user = await _db.Users.AsNoTracking().Include(x => x.Role)
            .SingleOrDefaultAsync(x => x.UserId == userId, cancellationToken);
        if (user is null)
            throw new NotFoundException("USER_NOT_FOUND", "Không tìm thấy người dùng.");
        if (user.Role?.RoleCode is not ("STUDENT" or "LANDLORD"))
            throw new ForbiddenException("RESET_ROLE_NOT_ALLOWED", "Chỉ hỗ trợ Student/Landlord.");
        if (user.Status != "ACTIVE" || !user.EmailVerified)
            throw new ConflictException("RESET_TARGET_NOT_ELIGIBLE",
                "Tài khoản phải hoạt động và có email đã xác minh.");

        // Serializable bảo vệ kiểm tra chống gửi liên tục và ghi token cùng một transaction.
        await using var issueTx = await _db.Database.BeginTransactionAsync(
            System.Data.IsolationLevel.Serializable, cancellationToken);
        var now = DateTime.UtcNow;
        var latest = await _db.PasswordResetTokens.AsNoTracking()
            .Where(x => x.UserId == userId && x.RequestedByUserId != null && x.UsedAt == null)
            .OrderByDescending(x => x.CreatedAt).Select(x => (DateTime?)x.CreatedAt)
            .FirstOrDefaultAsync(cancellationToken);
        if (latest.HasValue && latest.Value > now.AddMinutes(-2))
            throw new ConflictException("RESET_RATE_LIMIT", "Vui lòng đợi 2 phút trước khi gửi lại.");

        var rawToken = Microsoft.AspNetCore.WebUtilities.WebEncoders.Base64UrlEncode(
            System.Security.Cryptography.RandomNumberGenerator.GetBytes(32));
        var tokenHash = Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(
            System.Text.Encoding.UTF8.GetBytes(rawToken)));
        var expiresAt = now.AddMinutes(ResetLinkLifetimeMinutes);
        var entry = new PasswordResetToken
        {
            UserId = userId, TokenHash = tokenHash, CreatedAt = now,
            ExpiresAt = expiresAt, RequestedByUserId = adminUserId,
            Reason = request.Reason.Trim()
        };
        _db.PasswordResetTokens.Add(entry);
        await _db.SaveChangesAsync(cancellationToken);
        await issueTx.CommitAsync(cancellationToken);

        // Token chỉ xuất hiện trong email; DB chỉ lưu SHA-256.
        var link = new Uri(baseUri, "/PasswordRecovery/Reset?token=" +
            Uri.EscapeDataString(rawToken)).ToString();
        try
        {
            await _emailSender.SendAsync(user.Email, link, cancellationToken);
        }
        catch (Exception ex)
        {
            entry.UsedAt = DateTime.UtcNow; // Vô hiệu hóa token chưa gửi thành công.
            await _db.SaveChangesAsync(CancellationToken.None);
            _logger.LogError(ex, "Gửi liên kết reset thất bại: admin={AdminId}, user={UserId}",
                adminUserId, userId);
            throw new ConflictException("RESET_EMAIL_FAILED", "Không thể gửi email đặt lại mật khẩu.");
        }

        _logger.LogInformation("Admin password reset requested: admin={AdminId}, user={UserId}, tokenRecord={TokenId}",
            adminUserId, userId, entry.PasswordResetTokenId);
        return new AdminResetPasswordResponse { UserId = userId, ExpiresAt = expiresAt };
    }

    // Token sử dụng một lần, cập nhật mật khẩu và thu hồi mọi phiên trong cùng transaction.
    public async Task CompleteResetAsync(
        Roomify.API.DTOs.Auth.CompletePasswordResetRequest request,
        CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(request.Token) ||
            !PasswordValidator.IsValid(request.NewPassword) ||
            request.NewPassword != request.ConfirmPassword)
            throw new BadRequestException("INVALID_RESET_REQUEST",
                "Liên kết hoặc mật khẩu không hợp lệ; mật khẩu phải đủ mạnh và xác nhận khớp.");
        if (request.Token.Length > 256)
            throw new BadRequestException("INVALID_RESET_TOKEN", "Liên kết không hợp lệ.");

        var hash = Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(
            System.Text.Encoding.UTF8.GetBytes(request.Token)));
        await using var tx = await _db.Database.BeginTransactionAsync(
            System.Data.IsolationLevel.Serializable, cancellationToken);
        var token = await _db.PasswordResetTokens.Include(x => x.User)
            .ThenInclude(x => x.Role)
            .SingleOrDefaultAsync(x => x.TokenHash == hash, cancellationToken);
        var now = DateTime.UtcNow;
        if (token is null || !token.RequestedByUserId.HasValue ||
            token.UsedAt.HasValue || token.ExpiresAt <= now ||
            token.User.Status != "ACTIVE" || !token.User.EmailVerified ||
            token.User.Role?.RoleCode is not ("STUDENT" or "LANDLORD"))
            throw new BadRequestException("RESET_TOKEN_INVALID_OR_EXPIRED",
                "Liên kết đã hết hạn, đã dùng hoặc không hợp lệ.");

        var user = token.User;
        if (_passwordHasher.VerifyHashedPassword(user, user.PasswordHash, request.NewPassword)
            != PasswordVerificationResult.Failed)
            throw new BadRequestException("PASSWORD_UNCHANGED", "Mật khẩu mới phải khác mật khẩu cũ.");

        user.PasswordHash = _passwordHasher.HashPassword(user, request.NewPassword);
        user.MustChangePassword = false;
        user.TemporaryPasswordExpiresAt = null;
        user.PasswordResetAt = now;
        user.PasswordResetByUserId = token.RequestedByUserId;
        user.UpdatedAt = now;
        user.SecurityVersion = checked(user.SecurityVersion + 1);
        var activeTokens = await _db.PasswordResetTokens
            .Where(x => x.UserId == user.UserId && x.UsedAt == null)
            .ToListAsync(cancellationToken);
        foreach (var t in activeTokens) t.UsedAt = now;
        var refresh = await _db.RefreshTokens
            .Where(x => x.UserId == user.UserId && x.RevokedAt == null)
            .ToListAsync(cancellationToken);
        foreach (var t in refresh) t.RevokedAt = now;
        await _db.SaveChangesAsync(cancellationToken);
        await tx.CommitAsync(cancellationToken);
        _logger.LogInformation("Password reset completed: user={UserId}, requestRecord={TokenId}",
            user.UserId, token.PasswordResetTokenId);
    }

    // ============================================================
    // FILTER VALIDATION
    // ============================================================

    private static string? ValidateRoleFilter(
        string? role)
    {
        var value = NormalizeOptional(role);

        if (value is null)
        {
            return null;
        }

        if (!ValidRoles.Contains(value))
        {
            throw new BadRequestException(
                "INVALID_ROLE",
                "Role không hợp lệ.");
        }

        return value.ToUpperInvariant();
    }

    private static string? ValidateStatusFilter(
        string? status)
    {
        var value = NormalizeOptional(status);

        if (value is null)
        {
            return null;
        }

        if (!ValidStatuses.Contains(value))
        {
            throw new BadRequestException(
                "INVALID_USER_STATUS",
                "Trạng thái tài khoản không hợp lệ.");
        }

        return value.ToUpperInvariant();
    }

    private static void ValidatePaging(
        int page,
        int pageSize)
    {
        if (page < 1 || page > 100000)
        {
            throw new BadRequestException(
                "INVALID_PAGE",
                "Page phải nằm trong khoảng từ 1 đến 100000.");
        }

        if (pageSize < 1 || pageSize > 50)
        {
            throw new BadRequestException(
                "INVALID_PAGE_SIZE",
                "PageSize phải nằm trong khoảng từ 1 đến 50.");
        }
    }

    // ============================================================
    // LIST RESPONSE
    // ============================================================

    private static AdminUserListResponse BuildListResponse(
        List<AdminUserResponse> items,
        int totalCount,
        int page,
        int pageSize)
    {
        var totalPages = totalCount == 0
            ? 0
            : (int)Math.Ceiling(
                totalCount / (double)pageSize);

        return new AdminUserListResponse
        {
            Items = items,
            TotalCount = totalCount,
            Page = page,
            PageSize = pageSize,
            TotalPages = totalPages,
            HasNextPage = page < totalPages,
            HasPreviousPage = page > 1
        };
    }

    // ============================================================
    // NORMALIZATION
    // ============================================================

    private static string? NormalizeOptional(
        string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return null;
        }

        return value.Trim();
    }
}
