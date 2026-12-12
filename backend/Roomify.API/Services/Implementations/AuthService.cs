using Microsoft.AspNetCore.Identity;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Options;

using Roomify.API.Data;
using Roomify.API.DTOs.Auth;
using Roomify.API.Entities;
using Roomify.API.Exceptions;
using Roomify.API.Helpers;
using Roomify.API.Options;
using Roomify.API.Services.Interfaces;

namespace Roomify.API.Services.Implementations;

public class AuthService : IAuthService
{
    private readonly RoomifyDbContext _dbContext;
    private readonly IPasswordHasher<User> _passwordHasher;
    private readonly IJwtTokenService _jwtTokenService;
    private readonly JwtOptions _jwtOptions;

    public AuthService(
        RoomifyDbContext dbContext,
        IPasswordHasher<User> passwordHasher,
        IJwtTokenService jwtTokenService,
        IOptions<JwtOptions> jwtOptions)
    {
        _dbContext = dbContext;
        _passwordHasher = passwordHasher;
        _jwtTokenService = jwtTokenService;
        _jwtOptions = jwtOptions.Value;
    }

    // ============================================================
    // 01. REGISTER STUDENT
    // Đăng ký tài khoản sinh viên.
    // ============================================================

    public async Task<AuthUserResponse> RegisterStudentAsync(
        RegisterStudentRequest request,
        CancellationToken cancellationToken = default)
    {
        // Kiểm tra mật khẩu theo chính sách bảo mật Roomify.
        if (!PasswordValidator.IsValid(request.Password))
        {
            throw new BadRequestException(
                "WEAK_PASSWORD",
                string.Join(
                    " ",
                    PasswordValidator.GetValidationErrors(
                        request.Password)));
        }

        var email = request.Email
            .Trim()
            .ToLowerInvariant();

        var fullName = request.FullName.Trim();

        var phone = NormalizeNullable(request.Phone);

        var studentCode = NormalizeNullable(
            request.StudentCode);

        // Kiểm tra Email và số điện thoại.
        await ValidateCommonUserDataAsync(
            email,
            phone,
            cancellationToken);

        // Kiểm tra trường đại học có tồn tại hay không.
        if (request.UniversityId.HasValue)
        {
            var universityExists =
                await _dbContext.Universities.AnyAsync(
                    x => x.UniversityId ==
                         request.UniversityId.Value,
                    cancellationToken);

            if (!universityExists)
            {
                throw new BadRequestException(
                    "UNIVERSITY_NOT_FOUND",
                    "Trường đại học không tồn tại.");
            }
        }

        // Kiểm tra mã sinh viên trong cùng trường.
        if (request.UniversityId.HasValue &&
            studentCode is not null)
        {
            var studentCodeExists =
                await _dbContext.StudentProfiles.AnyAsync(
                    x =>
                        x.UniversityId ==
                            request.UniversityId.Value &&
                        x.StudentCode == studentCode,
                    cancellationToken);

            if (studentCodeExists)
            {
                throw new ConflictException(
                    "STUDENT_CODE_ALREADY_EXISTS",
                    "Mã sinh viên đã tồn tại tại trường đại học này.");
            }
        }

        // Lấy vai trò STUDENT.
        var role = await GetRoleAsync(
            "STUDENT",
            cancellationToken);

        // Users và StudentProfiles phải được tạo
        // thành công trong cùng một Transaction.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                cancellationToken);

        try
        {
            var now = DateTime.UtcNow;

            var user = new User
            {
                RoleId = role.RoleId,
                Email = email,
                PasswordHash = string.Empty,
                FullName = fullName,
                Phone = phone,
                Status = "ACTIVE",
                EmailVerified = false,
                CreatedAt = now,
                UpdatedAt = now
            };

            // Hash mật khẩu trước khi lưu Database.
            user.PasswordHash =
                _passwordHasher.HashPassword(
                    user,
                    request.Password);

            _dbContext.Users.Add(user);

            // Lưu để nhận UserId.
            await _dbContext.SaveChangesAsync(
                cancellationToken);

            // Khởi tạo hồ sơ sinh viên.
            var studentProfile = new StudentProfile
            {
                UserId = user.UserId,
                UniversityId = request.UniversityId,
                StudentCode = studentCode,
                IsVerified = false,
                CreatedAt = now,
                UpdatedAt = now
            };

            _dbContext.StudentProfiles.Add(
                studentProfile);

            await _dbContext.SaveChangesAsync(
                cancellationToken);

            await transaction.CommitAsync(
                cancellationToken);

            return MapUserResponse(
                user,
                role.RoleCode);
        }
        catch (DbUpdateException ex)
            when (IsUniqueConstraintViolation(ex))
        {
            await transaction.RollbackAsync(
                cancellationToken);

            throw new ConflictException(
                "DUPLICATE_DATA",
                "Thông tin đăng ký đã tồn tại trong hệ thống.");
        }
        catch
        {
            await transaction.RollbackAsync(
                cancellationToken);

            throw;
        }
    }

    // ============================================================
    // 02. REGISTER LANDLORD
    // Đăng ký tài khoản chủ trọ.
    // ============================================================

    public async Task<AuthUserResponse> RegisterLandlordAsync(
        RegisterLandlordRequest request,
        CancellationToken cancellationToken = default)
    {
        // Đồng bộ chính sách mật khẩu giữa Student và Landlord.
        if (!PasswordValidator.IsValid(request.Password))
        {
            throw new BadRequestException(
                "WEAK_PASSWORD",
                string.Join(
                    " ",
                    PasswordValidator.GetValidationErrors(
                        request.Password)));
        }

        var email = request.Email
            .Trim()
            .ToLowerInvariant();

        var fullName = request.FullName.Trim();

        var phone = NormalizeNullable(request.Phone);

        var identityNumber = NormalizeNullable(
            request.IdentityNumber);

        // Kiểm tra Email và số điện thoại.
        await ValidateCommonUserDataAsync(
            email,
            phone,
            cancellationToken);

        // Kiểm tra CCCD hoặc giấy tờ đã được sử dụng chưa.
        if (identityNumber is not null)
        {
            var identityExists =
                await _dbContext.LandlordProfiles.AnyAsync(
                    x => x.IdentityNumber == identityNumber,
                    cancellationToken);

            if (identityExists)
            {
                throw new ConflictException(
                    "IDENTITY_NUMBER_ALREADY_EXISTS",
                    "Số CCCD/giấy tờ đã được sử dụng.");
            }
        }

        // Lấy vai trò LANDLORD.
        var role = await GetRoleAsync(
            "LANDLORD",
            cancellationToken);

        // Users và LandlordProfiles phải được tạo
        // thành công trong cùng một Transaction.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                cancellationToken);

        try
        {
            var now = DateTime.UtcNow;

            var user = new User
            {
                RoleId = role.RoleId,
                Email = email,
                PasswordHash = string.Empty,
                FullName = fullName,
                Phone = phone,
                Status = "ACTIVE",
                EmailVerified = false,
                CreatedAt = now,
                UpdatedAt = now
            };

            // Hash mật khẩu trước khi lưu Database.
            user.PasswordHash =
                _passwordHasher.HashPassword(
                    user,
                    request.Password);

            _dbContext.Users.Add(user);

            // Lưu để nhận UserId.
            await _dbContext.SaveChangesAsync(
                cancellationToken);

            // Khởi tạo hồ sơ chủ trọ.
            var landlordProfile = new LandlordProfile
            {
                UserId = user.UserId,
                IdentityNumber = identityNumber,
                IsVerified = false,
                CreatedAt = now,
                UpdatedAt = now
            };

            _dbContext.LandlordProfiles.Add(
                landlordProfile);

            await _dbContext.SaveChangesAsync(
                cancellationToken);

            await transaction.CommitAsync(
                cancellationToken);

            return MapUserResponse(
                user,
                role.RoleCode);
        }
        catch (DbUpdateException ex)
            when (IsUniqueConstraintViolation(ex))
        {
            await transaction.RollbackAsync(
                cancellationToken);

            throw new ConflictException(
                "DUPLICATE_DATA",
                "Thông tin đăng ký đã tồn tại trong hệ thống.");
        }
        catch
        {
            await transaction.RollbackAsync(
                cancellationToken);

            throw;
        }
    }

    // ============================================================
    // 03. LOGIN
    // Xác thực tài khoản và khởi tạo phiên đăng nhập.
    // ============================================================

    public async Task<LoginResponse> LoginAsync(
        LoginRequest request,
        CancellationToken cancellationToken = default)
    {
        // Đồng bộ đăng nhập với các nghiệp vụ bảo mật
        // như đổi mật khẩu, reset mật khẩu và khóa tài khoản.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable,
                cancellationToken);

        var email = request.Email
            .Trim()
            .ToLowerInvariant();

        // Lấy thông tin người dùng và vai trò.
        var user = await _dbContext.Users
            .Include(x => x.Role)
            .SingleOrDefaultAsync(
                x => x.Email == email,
                cancellationToken);

        // Không tiết lộ Email có tồn tại trong hệ thống hay không.
        if (user is null)
        {
            throw new UnauthorizedException(
                "INVALID_CREDENTIALS",
                "Email hoặc mật khẩu không chính xác.");
        }

        // Xác minh mật khẩu.
        var passwordResult =
            _passwordHasher.VerifyHashedPassword(
                user,
                user.PasswordHash,
                request.Password);

        if (passwordResult ==
            PasswordVerificationResult.Failed)
        {
            throw new UnauthorizedException(
                "INVALID_CREDENTIALS",
                "Email hoặc mật khẩu không chính xác.");
        }

        // Chỉ thông báo tài khoản bị khóa
        // sau khi xác minh mật khẩu thành công.
        if (user.Status == "LOCKED")
        {
            throw new ForbiddenException(
                "ACCOUNT_LOCKED",
                "Tài khoản đã bị khóa.");
        }

        if (user.Status != "ACTIVE")
        {
            throw new ForbiddenException(
                "ACCOUNT_NOT_ACTIVE",
                "Tài khoản hiện không hoạt động.");
        }

        // Kiểm tra vai trò tài khoản.
        if (user.Role is null)
        {
            throw new InvalidOperationException(
                "Tài khoản chưa được gán vai trò.");
        }

        var now = DateTime.UtcNow;

        // Không cho phép đăng nhập bằng mật khẩu tạm hết hạn.
        if (user.MustChangePassword &&
            (
                !user.TemporaryPasswordExpiresAt.HasValue ||
                user.TemporaryPasswordExpiresAt.Value <= now
            ))
        {
            throw new ForbiddenException(
                "TEMPORARY_PASSWORD_EXPIRED",
                "Mật khẩu tạm thời đã hết hạn. " +
                "Vui lòng liên hệ quản trị viên để được cấp lại.");
        }

        // Cập nhật PasswordHash nếu thuật toán cũ
        // cần được nâng cấp.
        if (passwordResult ==
            PasswordVerificationResult.SuccessRehashNeeded)
        {
            user.PasswordHash =
                _passwordHasher.HashPassword(
                    user,
                    request.Password);
        }

        // Cập nhật thời điểm đăng nhập.
        user.LastLoginAt = now;
        user.UpdatedAt = now;

        // Mỗi lần đăng nhập tạo một phiên độc lập.
        // Access Token và Refresh Token phải dùng chung SessionId.
        var sessionId = Guid.NewGuid();

        // Sinh Access Token.
        var (
            accessToken,
            accessTokenExpiresAt
        ) = _jwtTokenService.GenerateAccessToken(
            user,
            user.Role.RoleCode,
            sessionId);

        // Sinh và lưu Refresh Token thuộc cùng phiên.
        var (
            refreshToken,
            refreshTokenExpiresAt
        ) = await CreateRefreshTokenAsync(
            user,
            sessionId,
            cancellationToken);

        // CreateRefreshTokenAsync đã lưu:
        // - Refresh Token.
        // - LastLoginAt.
        // - UpdatedAt.
        // - PasswordHash nếu cần nâng cấp.

        // Hoàn tất Transaction trước khi trả Token.
        await transaction.CommitAsync(
            cancellationToken);

        return new LoginResponse
        {
            AccessToken = accessToken,
            RefreshToken = refreshToken,
            TokenType = "Bearer",

            AccessTokenExpiresAt =
                accessTokenExpiresAt,

            RefreshTokenExpiresAt =
                refreshTokenExpiresAt,

            User = new AuthUserResponse
            {
                UserId = user.UserId,
                Email = user.Email,
                FullName = user.FullName,
                Role = user.Role.RoleCode,
                Status = user.Status,
                CreatedAt = user.CreatedAt,

                MustChangePassword =
                    user.MustChangePassword,

                TemporaryPasswordExpiresAt =
                    user.TemporaryPasswordExpiresAt
            }
        };
    }

    // ============================================================
    // 04. CHANGE PASSWORD
    // Đổi mật khẩu và thu hồi toàn bộ phiên đăng nhập cũ.
    // ============================================================

    public async Task ChangePasswordAsync(
        long userId,
        ChangePasswordRequest request,
        CancellationToken cancellationToken = default)
    {
        // Kiểm tra chính sách mật khẩu mới.
        if (!PasswordValidator.IsValid(request.NewPassword))
        {
            throw new BadRequestException(
                "WEAK_PASSWORD",
                string.Join(
                    " ",
                    PasswordValidator.GetValidationErrors(
                        request.NewPassword)));
        }

        // Kiểm tra mật khẩu xác nhận.
        if (request.NewPassword != request.ConfirmPassword)
        {
            throw new BadRequestException(
                "PASSWORD_CONFIRMATION_MISMATCH",
                "Mật khẩu xác nhận không khớp.");
        }

        // Đổi mật khẩu và thu hồi phiên phải được
        // thực hiện trong cùng một Transaction.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable,
                cancellationToken);

        // Tìm tài khoản đang đăng nhập.
        var user = await _dbContext.Users
            .SingleOrDefaultAsync(
                x => x.UserId == userId,
                cancellationToken);

        if (user is null)
        {
            throw new UnauthorizedException(
                "INVALID_USER",
                "Tài khoản không tồn tại.");
        }

        // Kiểm tra trạng thái tài khoản.
        if (user.Status != "ACTIVE")
        {
            throw new ForbiddenException(
                "ACCOUNT_NOT_ACTIVE",
                "Tài khoản hiện không hoạt động.");
        }

        // Không cho phép sử dụng mật khẩu tạm đã hết hạn.
        if (user.MustChangePassword &&
            (
                !user.TemporaryPasswordExpiresAt.HasValue ||
                user.TemporaryPasswordExpiresAt.Value <=
                    DateTime.UtcNow
            ))
        {
            throw new ForbiddenException(
                "TEMPORARY_PASSWORD_EXPIRED",
                "Mật khẩu tạm thời đã hết hạn. " +
                "Vui lòng liên hệ quản trị viên.");
        }

        // Xác minh mật khẩu hiện tại.
        var passwordResult =
            _passwordHasher.VerifyHashedPassword(
                user,
                user.PasswordHash,
                request.CurrentPassword);

        if (passwordResult ==
            PasswordVerificationResult.Failed)
        {
            throw new BadRequestException(
                "INVALID_CURRENT_PASSWORD",
                "Mật khẩu hiện tại không chính xác.");
        }

        // Không cho phép sử dụng lại mật khẩu hiện tại.
        var newPasswordResult =
            _passwordHasher.VerifyHashedPassword(
                user,
                user.PasswordHash,
                request.NewPassword);

        if (newPasswordResult !=
            PasswordVerificationResult.Failed)
        {
            throw new BadRequestException(
                "PASSWORD_UNCHANGED",
                "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }

        var now = DateTime.UtcNow;

        // Hash và lưu mật khẩu mới.
        user.PasswordHash =
            _passwordHasher.HashPassword(
                user,
                request.NewPassword);

        // Hoàn tất quá trình khôi phục mật khẩu.
        user.MustChangePassword = false;

        // Xóa thời hạn mật khẩu tạm.
        user.TemporaryPasswordExpiresAt = null;

        // Vô hiệu hóa toàn bộ Access Token cũ.
        user.SecurityVersion =
            checked(user.SecurityVersion + 1);

        user.UpdatedAt = now;

        // Thu hồi tất cả Refresh Token trên mọi thiết bị.
        var refreshTokens =
            await _dbContext.RefreshTokens
                .Where(x =>
                    x.UserId == userId &&
                    x.RevokedAt == null)
                .ToListAsync(cancellationToken);

        foreach (var token in refreshTokens)
        {
            token.RevokedAt = now;
        }

        // Lưu toàn bộ thay đổi.
        await _dbContext.SaveChangesAsync(
            cancellationToken);

        await transaction.CommitAsync(
            cancellationToken);
    }

    // ============================================================
    // 05. REFRESH TOKEN
    // Gia hạn phiên đăng nhập bằng Refresh Token Rotation.
    // ============================================================

    public async Task<LoginResponse> RefreshTokenAsync(
        RefreshTokenRequest request,
        CancellationToken cancellationToken = default)
    {
        // Đồng bộ Refresh Token với các nghiệp vụ
        // đăng xuất, đổi mật khẩu và khóa tài khoản.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable,
                cancellationToken);

        // Client gửi raw token, Database chỉ lưu hash.
        var tokenHash =
            RefreshTokenHelper.HashToken(
                request.RefreshToken);

        // Tìm Refresh Token cùng thông tin người dùng và vai trò.
        var storedToken =
            await _dbContext.RefreshTokens
                .Include(x => x.User)
                    .ThenInclude(x => x.Role)
                .SingleOrDefaultAsync(
                    x => x.TokenHash == tokenHash,
                    cancellationToken);

        // Kiểm tra Refresh Token tồn tại.
        if (storedToken is null)
        {
            throw new UnauthorizedException(
                "INVALID_REFRESH_TOKEN",
                "Refresh token không hợp lệ.");
        }

        // Không cho phép tái sử dụng token đã thu hồi.
        if (storedToken.RevokedAt.HasValue)
        {
            throw new UnauthorizedException(
                "REFRESH_TOKEN_REVOKED",
                "Refresh token đã bị thu hồi.");
        }

        var now = DateTime.UtcNow;

        // Kiểm tra thời hạn Refresh Token.
        if (storedToken.ExpiresAt <= now)
        {
            throw new UnauthorizedException(
                "REFRESH_TOKEN_EXPIRED",
                "Refresh token đã hết hạn.");
        }

        // Kiểm tra SessionId hợp lệ.
        if (storedToken.SessionId == Guid.Empty)
        {
            throw new UnauthorizedException(
                "INVALID_SESSION",
                "Phiên đăng nhập không hợp lệ.");
        }

        var user = storedToken.User;

        if (user is null)
        {
            throw new UnauthorizedException(
                "INVALID_REFRESH_TOKEN",
                "Refresh token không hợp lệ.");
        }

        // Kiểm tra tài khoản bị khóa.
        if (user.Status == "LOCKED")
        {
            throw new ForbiddenException(
                "ACCOUNT_LOCKED",
                "Tài khoản đã bị khóa.");
        }

        // Kiểm tra trạng thái hoạt động.
        if (user.Status != "ACTIVE")
        {
            throw new ForbiddenException(
                "ACCOUNT_NOT_ACTIVE",
                "Tài khoản hiện không hoạt động.");
        }

        // Kiểm tra vai trò tài khoản.
        if (user.Role is null)
        {
            throw new InvalidOperationException(
                "Tài khoản chưa được gán vai trò.");
        }

        // Không gia hạn phiên nếu mật khẩu tạm đã hết hạn.
        if (user.MustChangePassword &&
            (
                !user.TemporaryPasswordExpiresAt.HasValue ||
                user.TemporaryPasswordExpiresAt.Value <= now
            ))
        {
            throw new ForbiddenException(
                "TEMPORARY_PASSWORD_EXPIRED",
                "Mật khẩu tạm thời đã hết hạn. " +
                "Vui lòng liên hệ quản trị viên.");
        }

        // ========================================================
        // REFRESH TOKEN ROTATION
        //
        // - Thu hồi Refresh Token cũ.
        // - Sinh Refresh Token mới.
        // - Giữ nguyên SessionId.
        // - Lưu thay đổi trong cùng Transaction.
        // ========================================================

        try
        {
            // Thu hồi Refresh Token cũ.
            storedToken.RevokedAt = now;

            // Sinh Refresh Token mới.
            var newRawRefreshToken =
                RefreshTokenHelper.GenerateToken();

            // Hash token trước khi lưu Database.
            var newRefreshTokenHash =
                RefreshTokenHelper.HashToken(
                    newRawRefreshToken);

            var newRefreshTokenExpiresAt =
                now.AddDays(
                    _jwtOptions.RefreshTokenDays);

            // Tạo Refresh Token mới thuộc cùng phiên đăng nhập.
            var newRefreshToken = new RefreshToken
            {
                UserId = user.UserId,

                // Không sinh SessionId mới khi Refresh.
                SessionId = storedToken.SessionId,

                TokenHash = newRefreshTokenHash,

                ExpiresAt =
                    newRefreshTokenExpiresAt,

                RevokedAt = null,
                CreatedAt = now
            };

            _dbContext.RefreshTokens.Add(
                newRefreshToken);

            // Sinh Access Token mới thuộc phiên hiện tại.
            var (
                accessToken,
                accessTokenExpiresAt
            ) = _jwtTokenService.GenerateAccessToken(
                user,
                user.Role.RoleCode,
                storedToken.SessionId);

            // Lưu đồng thời việc thu hồi token cũ
            // và tạo token mới.
            await _dbContext.SaveChangesAsync(
                cancellationToken);

            // Hoàn tất Transaction trước khi trả Token.
            await transaction.CommitAsync(
                cancellationToken);

            return new LoginResponse
            {
                AccessToken = accessToken,

                RefreshToken =
                    newRawRefreshToken,

                TokenType = "Bearer",

                AccessTokenExpiresAt =
                    accessTokenExpiresAt,

                RefreshTokenExpiresAt =
                    newRefreshTokenExpiresAt,

                User = new AuthUserResponse
                {
                    UserId = user.UserId,
                    Email = user.Email,
                    FullName = user.FullName,
                    Role = user.Role.RoleCode,
                    Status = user.Status,
                    CreatedAt = user.CreatedAt,

                    MustChangePassword =
                        user.MustChangePassword,

                    TemporaryPasswordExpiresAt =
                        user.TemporaryPasswordExpiresAt
                }
            };
        }
        catch
        {
            await transaction.RollbackAsync(
                cancellationToken);

            throw;
        }
    }

    // ============================================================
    // 06. LOGOUT SESSION FAMILY
    // Thu hồi toàn bộ Refresh Token thuộc phiên hiện tại.
    // Không ảnh hưởng phiên đăng nhập trên thiết bị khác.
    // ============================================================

    public async Task LogoutAsync(
        LogoutRequest request,
        CancellationToken cancellationToken = default)
    {
        // Hash Refresh Token do Client gửi lên.
        var tokenHash =
            RefreshTokenHelper.HashToken(
                request.RefreshToken);

        // Đồng bộ Logout với Refresh Token Rotation.
        await using var transaction =
            await _dbContext.Database.BeginTransactionAsync(
                System.Data.IsolationLevel.Serializable,
                cancellationToken);

        // Tìm token để xác định phiên đăng nhập.
        //
        // Không loại bỏ token đã bị thu hồi vì token đó
        // có thể đã được xoay vòng trước khi Logout.
        var storedToken =
            await _dbContext.RefreshTokens
                .AsNoTracking()
                .SingleOrDefaultAsync(
                    x => x.TokenHash == tokenHash,
                    cancellationToken);

        // Logout có tính idempotent.
        // Token không tồn tại vẫn xem là đã đăng xuất.
        if (storedToken is null)
        {
            await transaction.CommitAsync(
                cancellationToken);

            return;
        }

        var now = DateTime.UtcNow;

        // Thu hồi toàn bộ Refresh Token thuộc cùng phiên.
        // Chỉ ảnh hưởng đến phiên đăng nhập hiện tại.
        await _dbContext.RefreshTokens
            .Where(x =>
                x.UserId == storedToken.UserId &&
                x.SessionId == storedToken.SessionId &&
                x.RevokedAt == null)
            .ExecuteUpdateAsync(
                setters => setters.SetProperty(
                    x => x.RevokedAt,
                    (DateTime?)now),
                cancellationToken);

        // ExecuteUpdateAsync cập nhật trực tiếp Database,
        // không cần gọi thêm SaveChangesAsync.
        await transaction.CommitAsync(
            cancellationToken);
    }

    // ============================================================
    // 07. VALIDATE COMMON USER DATA
    // Kiểm tra thông tin dùng chung khi đăng ký tài khoản.
    // ============================================================

    private async Task ValidateCommonUserDataAsync(
        string email,
        string? phone,
        CancellationToken cancellationToken)
    {
        // Kiểm tra Email đã tồn tại.
        var emailExists =
            await _dbContext.Users.AnyAsync(
                x => x.Email == email,
                cancellationToken);

        if (emailExists)
        {
            throw new ConflictException(
                "EMAIL_ALREADY_EXISTS",
                "Email đã được sử dụng.");
        }

        // Kiểm tra số điện thoại đã tồn tại.
        if (phone is not null)
        {
            var phoneExists =
                await _dbContext.Users.AnyAsync(
                    x => x.Phone == phone,
                    cancellationToken);

            if (phoneExists)
            {
                throw new ConflictException(
                    "PHONE_ALREADY_EXISTS",
                    "Số điện thoại đã được sử dụng.");
            }
        }
    }

    // ============================================================
    // 08. GET ROLE
    // Lấy vai trò theo mã vai trò.
    // ============================================================

    private async Task<Role> GetRoleAsync(
        string roleCode,
        CancellationToken cancellationToken)
    {
        var role = await _dbContext.Roles
            .SingleOrDefaultAsync(
                x => x.RoleCode == roleCode,
                cancellationToken);

        if (role is null)
        {
            throw new InvalidOperationException(
                $"Role '{roleCode}' chưa được cấu hình trong database.");
        }

        return role;
    }

    // ============================================================
    // 09. CREATE REFRESH TOKEN
    // Khởi tạo Refresh Token cho phiên đăng nhập mới.
    // ============================================================

    private async Task<(string Token, DateTime ExpiresAt)>
        CreateRefreshTokenAsync(
            User user,
            Guid sessionId,
            CancellationToken cancellationToken)
    {
        // Kiểm tra mã phiên đăng nhập.
        if (sessionId == Guid.Empty)
        {
            throw new ArgumentException(
                "Mã phiên đăng nhập không hợp lệ.",
                nameof(sessionId));
        }

        var now = DateTime.UtcNow;

        // Sinh raw Refresh Token ngẫu nhiên.
        var rawToken =
            RefreshTokenHelper.GenerateToken();

        // Hash token trước khi lưu Database.
        var tokenHash =
            RefreshTokenHelper.HashToken(rawToken);

        // Thời hạn token được lấy từ cấu hình JWT.
        var expiresAt =
            now.AddDays(
                _jwtOptions.RefreshTokenDays);

        var refreshToken = new RefreshToken
        {
            UserId = user.UserId,

            // Sử dụng SessionId được truyền từ Login.
            // Access Token và Refresh Token dùng chung mã phiên.
            SessionId = sessionId,

            TokenHash = tokenHash,
            ExpiresAt = expiresAt,
            RevokedAt = null,
            CreatedAt = now
        };

        _dbContext.RefreshTokens.Add(
            refreshToken);

        // Lưu Refresh Token và các thay đổi của User:
        // - LastLoginAt.
        // - UpdatedAt.
        // - PasswordHash nếu cần nâng cấp.
        await _dbContext.SaveChangesAsync(
            cancellationToken);

        // Chỉ trả raw token cho Client.
        // Không trả TokenHash lưu trong Database.
        return (rawToken, expiresAt);
    }

    // ============================================================
    // 10. NORMALIZE NULLABLE STRING
    // Chuẩn hóa chuỗi có thể nhận giá trị NULL.
    // ============================================================

    private static string? NormalizeNullable(
        string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return null;
        }

        return value.Trim();
    }

    // ============================================================
    // 11. SQL UNIQUE CONSTRAINT
    // Nhận diện lỗi trùng dữ liệu từ SQL Server.
    // ============================================================

    private static bool IsUniqueConstraintViolation(
        DbUpdateException exception)
    {
        return exception.InnerException is SqlException
        {
            Number: 2601 or 2627
        };
    }

    // ============================================================
    // 12. MAP USER RESPONSE
    // Chuyển đổi Entity User thành DTO trả về Client.
    // ============================================================

    private static AuthUserResponse MapUserResponse(
        User user,
        string roleCode)
    {
        return new AuthUserResponse
        {
            UserId = user.UserId,
            Email = user.Email,
            FullName = user.FullName,
            Role = roleCode,
            Status = user.Status,
            CreatedAt = user.CreatedAt
        };
    }
}