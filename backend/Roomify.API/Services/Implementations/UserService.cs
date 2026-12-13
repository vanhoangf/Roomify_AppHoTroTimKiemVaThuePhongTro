using Microsoft.EntityFrameworkCore;
using Microsoft.AspNetCore.Http;
using Roomify.API.Data;
using Roomify.API.DTOs.Users;
using Roomify.API.Exceptions;
using Roomify.API.Services.Interfaces;

namespace Roomify.API.Services.Implementations;

public class UserService : IUserService
{
    private readonly RoomifyDbContext _dbContext;
    private readonly IImageStorageService _imageStorageService;

    public UserService(
        RoomifyDbContext dbContext,
        IImageStorageService imageStorageService)
    {
        _dbContext = dbContext;
        _imageStorageService = imageStorageService;
    }

    // ======================================================
    // UPDATE AVATAR
    // Cập nhật ảnh đại diện sinh viên.
    // ======================================================

public async Task<UserMeResponse> UpdateAvatarAsync(
    long userId,
    IFormFile file,
    CancellationToken cancellationToken = default)
    {
        // 01. Kiểm tra kích thước ảnh.
        const long maxFileSize = 5 * 1024 * 1024;

        if (file is null || file.Length == 0)
        {
            throw new BadRequestException(
                "IMAGE_REQUIRED",
                "Vui lòng chọn ảnh đại diện.");
        }

        if (file.Length > maxFileSize)
        {
            throw new BadRequestException(
                "IMAGE_TOO_LARGE",
                "Ảnh đại diện không được vượt quá 5 MB.");
        }

        // 02. Kiểm tra định dạng ảnh.
        var allowedTypes = new[]
        {
        "image/jpeg",
        "image/png"
    };

        if (!allowedTypes.Contains(
            file.ContentType,
            StringComparer.OrdinalIgnoreCase))
        {
            throw new BadRequestException(
                "INVALID_IMAGE_TYPE",
                "Chỉ hỗ trợ ảnh JPG và PNG.");
        }

        // Kiểm tra chữ ký đầu file, không chỉ dựa vào MIME.
        await using (var stream = file.OpenReadStream())
        {
            var header = new byte[8];

            var bytesRead = await stream.ReadAtLeastAsync(
            header.AsMemory(),
            8,
            false,
            cancellationToken);

            var isJpeg =
                bytesRead >= 3 &&
                header[0] == 0xFF &&
                header[1] == 0xD8 &&
                header[2] == 0xFF;

            var isPng =
                bytesRead == 8 &&
                header.SequenceEqual(new byte[]
                {
                0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
                });

            if (!isJpeg && !isPng)
            {
                throw new BadRequestException(
                    "INVALID_IMAGE",
                    "Nội dung ảnh không hợp lệ.");
            }
        }

        // 03. Lấy tài khoản hiện tại.
        var user = await _dbContext.Users
            .Include(x => x.Role)
            .SingleOrDefaultAsync(
                x => x.UserId == userId,
                cancellationToken);

        if (user is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy tài khoản.");
        }

        if (user.Status != "ACTIVE" ||
            user.Role.RoleCode != "STUDENT")
        {
            throw new ForbiddenException(
                "ACCESS_DENIED",
                "Không có quyền cập nhật ảnh đại diện.");
        }

        // 04. Upload ảnh lên Cloudinary.
        var uploadedImage = await _imageStorageService.UploadAsync(
            file,
            $"roomify/avatars/{userId}",
            cancellationToken);

        // 05. Cập nhật URL ảnh đại diện.
        user.AvatarUrl = uploadedImage.Url;
        user.UpdatedAt = DateTime.UtcNow;

        await _dbContext.SaveChangesAsync(
            cancellationToken);

        // 06. Trả về hồ sơ mới nhất.
        return await GetMeAsync(
            userId,
            cancellationToken);
    }

    // ======================================================
    // STUDENT VERIFICATION - MINH CHỨNG RIÊNG TƯ
    // ======================================================

    public async Task<StudentProfileResponse> UploadStudentCardAsync(
        long userId,
        IFormFile file,
        CancellationToken cancellationToken = default)
    {
        // Chỉ nhận JPG/PNG, tối đa 5 MB.
        if (file is null || file.Length == 0)
            throw new BadRequestException("IMAGE_REQUIRED", "Vui lòng chọn ảnh thẻ sinh viên.");

        if (file.Length > 5 * 1024 * 1024)
            throw new BadRequestException("IMAGE_TOO_LARGE", "Ảnh không được vượt quá 5 MB.");

        var profile = await _dbContext.StudentProfiles
            .AsNoTracking()
            .SingleOrDefaultAsync(x => x.UserId == userId && x.User.Status == "ACTIVE", cancellationToken);

        if (profile is null)
            throw new NotFoundException("STUDENT_PROFILE_NOT_FOUND", "Không tìm thấy hồ sơ sinh viên đang hoạt động.");

        if (profile.IsVerified)
            throw new ConflictException("STUDENT_ALREADY_VERIFIED", "Hồ sơ đã được xác minh.");

        if (!profile.UniversityId.HasValue || string.IsNullOrWhiteSpace(profile.StudentCode))
            throw new BadRequestException("STUDENT_PROFILE_INCOMPLETE", "Vui lòng lưu trường đại học và mã sinh viên trước.");

        // Kiểm tra MIME khớp với chữ ký ảnh.
        var header = new byte[8];
        await using var stream = file.OpenReadStream();
        var count = await stream.ReadAtLeastAsync(header.AsMemory(), 8, false, cancellationToken);
        var jpeg = count >= 3 && header[0] == 0xFF && header[1] == 0xD8 && header[2] == 0xFF;
        var png = count == 8 && header.SequenceEqual(new byte[] { 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A });
        var extension = jpeg && string.Equals(file.ContentType, "image/jpeg", StringComparison.OrdinalIgnoreCase) ? ".jpg"
            : png && string.Equals(file.ContentType, "image/png", StringComparison.OrdinalIgnoreCase) ? ".png"
            : null;

        if (extension is null)
            throw new BadRequestException("INVALID_IMAGE", "Chỉ hỗ trợ ảnh JPG hoặc PNG hợp lệ.");

        // Tên ngẫu nhiên, không dùng tên file do người dùng cung cấp.
        var fileName = Guid.NewGuid().ToString("N") + extension;
        var root = GetStudentCardStorageRoot();
        Directory.CreateDirectory(root);
        var path = Path.Combine(root, fileName);
        var reference = StudentCardReference(profile.StudentId, fileName);

        try
        {
            await using var output = new FileStream(path, FileMode.CreateNew, FileAccess.Write, FileShare.None);
            await output.WriteAsync(header.AsMemory(0, count), cancellationToken);
            await stream.CopyToAsync(output, cancellationToken);
        }
        catch
        {
            // Không giữ file ghi dở.
            TryDeleteStudentCard(path);
            throw;
        }

        // Chỉ cập nhật nếu thông tin xác minh chưa thay đổi trong lúc upload.
        var now = DateTime.UtcNow;
        var updated = await _dbContext.StudentProfiles
            .Where(x => x.StudentId == profile.StudentId && x.UserId == userId
                && x.User.Status == "ACTIVE" && !x.IsVerified
                && x.UniversityId == profile.UniversityId && x.StudentCode == profile.StudentCode
                && x.StudentCardUrl == profile.StudentCardUrl)
            .ExecuteUpdateAsync(setters => setters
                .SetProperty(x => x.StudentCardUrl, reference)
                .SetProperty(x => x.IsVerified, false)
                .SetProperty(x => x.VerifiedByUserId, (long?)null)
                .SetProperty(x => x.VerifiedAt, (DateTime?)null)
                .SetProperty(x => x.UpdatedAt, now), cancellationToken);

        if (updated == 0)
        {
            TryDeleteStudentCard(path);
            throw new ConflictException("STUDENT_PROFILE_CHANGED", "Hồ sơ đã thay đổi. Vui lòng tải lại và thử lại.");
        }

        return await GetStudentProfileAsync(userId, cancellationToken);
    }

    public async Task<(byte[] Bytes, string ContentType)> GetStudentCardAsync(
        long userId,
        bool isAdmin,
        long studentId,
        string fileName,
        CancellationToken cancellationToken = default)
    {
        // Không cho phép truy cập đường dẫn tùy ý hoặc ảnh của người khác.
        var extension = Path.GetExtension(fileName);
        if ((extension != ".jpg" && extension != ".png")
            || !Guid.TryParseExact(Path.GetFileNameWithoutExtension(fileName), "N", out var key)
            || fileName != key.ToString("N") + extension)
            throw new NotFoundException("STUDENT_CARD_NOT_FOUND", "Không tìm thấy ảnh thẻ sinh viên.");

        var reference = StudentCardReference(studentId, fileName);
        var allowed = await _dbContext.StudentProfiles.AsNoTracking()
            .AnyAsync(x => x.StudentId == studentId && (isAdmin || x.UserId == userId)
                && x.StudentCardUrl == reference, cancellationToken);

        if (!allowed)
            throw new NotFoundException("STUDENT_CARD_NOT_FOUND", "Không tìm thấy ảnh thẻ sinh viên.");

        var path = Path.Combine(GetStudentCardStorageRoot(), fileName);
        if (!File.Exists(path))
            throw new NotFoundException("STUDENT_CARD_NOT_FOUND", "Không tìm thấy ảnh thẻ sinh viên.");

        var bytes = await File.ReadAllBytesAsync(path, cancellationToken);
        return (bytes, extension == ".png" ? "image/png" : "image/jpeg");
    }

    private static string StudentCardReference(long studentId, string fileName)
        => $"/api/users/student-card/{studentId}/{fileName}";

    private static string GetStudentCardStorageRoot()
    {
        // Lưu ngoài repository và wwwroot, không phục vụ static files.
        var local = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
        if (string.IsNullOrWhiteSpace(local))
            throw new InvalidOperationException("Private student card storage is unavailable.");

        return Path.Combine(local, "Roomify", "PrivateStudentCards");
    }

    private static void TryDeleteStudentCard(string path)
    {
        try { File.Delete(path); }
        catch (IOException) { }
        catch (UnauthorizedAccessException) { }
    }

    // ======================================================
    // GET CURRENT USER
    // ======================================================

    public async Task<UserMeResponse> GetMeAsync(
        long userId,
        CancellationToken cancellationToken = default)
    {
        var user =
            await _dbContext.Users
                .AsNoTracking()
                .Include(x => x.Role)
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (user is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy tài khoản.");
        }

        var response =
            new UserMeResponse
            {
                UserId =
                    user.UserId,

                Email =
                    user.Email,

                FullName =
                    user.FullName,

                Phone =
                    user.Phone,

                AvatarUrl =
                    user.AvatarUrl,

                Role =
                    user.Role.RoleCode,

                Status =
                    user.Status,

                EmailVerified =
                    user.EmailVerified,

                LastLoginAt =
                    user.LastLoginAt,

                CreatedAt =
                    user.CreatedAt,

                UpdatedAt =
                    user.UpdatedAt
            };

        // ==============================================
        // STUDENT
        // ==============================================

        if (user.Role.RoleCode == "STUDENT")
        {
            response.StudentProfile =
                await GetStudentProfileAsync(
                    userId,
                    cancellationToken);
        }

        // ==============================================
        // LANDLORD
        // ==============================================

        if (user.Role.RoleCode == "LANDLORD")
        {
            response.LandlordProfile =
                await GetLandlordProfileAsync(
                    userId,
                    cancellationToken);
        }

        return response;
    }

    // ======================================================
    // UPDATE COMMON USER PROFILE
    // ======================================================

    public async Task<UserMeResponse> UpdateMeAsync(
        long userId,
        UpdateUserRequest request,
        CancellationToken cancellationToken = default)
    {
        var user =
            await _dbContext.Users
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (user is null)
        {
            throw new NotFoundException(
                "USER_NOT_FOUND",
                "Không tìm thấy tài khoản.");
        }

        var fullName =
            request.FullName.Trim();

        var phone =
            NormalizeNullable(
                request.Phone);

        // Phone phải unique nếu có giá trị
        if (phone is not null)
        {
            var phoneExists =
                await _dbContext.Users
                    .AnyAsync(
                        x =>
                            x.Phone == phone &&
                            x.UserId != userId,
                        cancellationToken);

            if (phoneExists)
            {
                throw new ConflictException(
                    "PHONE_ALREADY_EXISTS",
                    "Số điện thoại đã được sử dụng.");
            }
        }

        user.FullName =
            fullName;

        user.Phone =
            phone;

        user.UpdatedAt =
            DateTime.UtcNow;

        await _dbContext.SaveChangesAsync(
            cancellationToken);

        return await GetMeAsync(
            userId,
            cancellationToken);
    }

    // ======================================================
    // UPDATE STUDENT PROFILE
    // ======================================================

    public async Task<StudentProfileResponse>
        UpdateStudentProfileAsync(
            long userId,
            UpdateStudentProfileRequest request,
            CancellationToken cancellationToken = default)
    {
        var profile =
            await _dbContext.StudentProfiles
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (profile is null)
        {
            throw new NotFoundException(
                "STUDENT_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ sinh viên.");
        }

        var studentCode =
            NormalizeNullable(
                request.StudentCode);

        // ==============================================
        // UNIVERSITY VALIDATION
        // ==============================================

        if (request.UniversityId.HasValue)
        {
            var universityExists =
                await _dbContext.Universities
                    .AnyAsync(
                        x =>
                            x.UniversityId ==
                                request.UniversityId.Value
                            &&
                            x.IsActive,
                        cancellationToken);

            if (!universityExists)
            {
                throw new BadRequestException(
                    "UNIVERSITY_NOT_FOUND",
                    "Trường đại học không tồn tại hoặc đã ngừng hoạt động.");
            }
        }

        // ==============================================
        // STUDENT CODE UNIQUE PER UNIVERSITY
        // ==============================================

        if (request.UniversityId.HasValue &&
            studentCode is not null)
        {
            var studentCodeExists =
                await _dbContext.StudentProfiles
                    .AnyAsync(
                        x =>
                            x.StudentId !=
                                profile.StudentId
                            &&
                            x.UniversityId ==
                                request.UniversityId.Value
                            &&
                            x.StudentCode ==
                                studentCode,
                        cancellationToken);

            if (studentCodeExists)
            {
                throw new ConflictException(
                    "STUDENT_CODE_ALREADY_EXISTS",
                    "Mã sinh viên đã tồn tại tại trường đại học này.");
            }
        }

        // Nếu thông tin dùng để xác minh thay đổi
        // thì kết quả xác minh cũ không còn đáng tin cậy.
        var verificationDataChanged =
            profile.UniversityId !=
                request.UniversityId
            ||
            profile.StudentCode !=
                studentCode;

        profile.UniversityId =
            request.UniversityId;

        profile.StudentCode =
            studentCode;

        profile.UpdatedAt =
            DateTime.UtcNow;

        if (verificationDataChanged)
        {
            // Minh chứng cũ không còn phù hợp với trường hoặc mã sinh viên mới.
            profile.StudentCardUrl = null;

            profile.IsVerified =
                false;

            profile.VerifiedByUserId =
                null;

            profile.VerifiedAt =
                null;
        }

        await _dbContext.SaveChangesAsync(
            cancellationToken);

        return await GetStudentProfileAsync(
            userId,
            cancellationToken);
    }

    // ======================================================
    // UPDATE LANDLORD PROFILE
    // ======================================================

    public async Task<LandlordProfileResponse>
        UpdateLandlordProfileAsync(
            long userId,
            UpdateLandlordProfileRequest request,
            CancellationToken cancellationToken = default)
    {
        var profile =
            await _dbContext.LandlordProfiles
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (profile is null)
        {
            throw new NotFoundException(
                "LANDLORD_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ chủ trọ.");
        }

        var identityNumber =
            NormalizeNullable(
                request.IdentityNumber);

        if (identityNumber is not null)
        {
            var identityExists =
                await _dbContext.LandlordProfiles
                    .AnyAsync(
                        x =>
                            x.IdentityNumber ==
                                identityNumber
                            &&
                            x.LandlordId !=
                                profile.LandlordId,
                        cancellationToken);

            if (identityExists)
            {
                throw new ConflictException(
                    "IDENTITY_NUMBER_ALREADY_EXISTS",
                    "Số CCCD/giấy tờ đã được sử dụng.");
            }
        }

        var verificationDataChanged =
            profile.IdentityNumber !=
                identityNumber;

        profile.IdentityNumber =
            identityNumber;

        profile.UpdatedAt =
            DateTime.UtcNow;

        if (verificationDataChanged)
        {
            profile.IsVerified =
                false;

            profile.VerifiedByUserId =
                null;

            profile.VerifiedAt =
                null;
        }

        await _dbContext.SaveChangesAsync(
            cancellationToken);

        return await GetLandlordProfileAsync(
            userId,
            cancellationToken);
    }

    // ======================================================
    // GET STUDENT PROFILE
    // ======================================================

    private async Task<StudentProfileResponse>
        GetStudentProfileAsync(
            long userId,
            CancellationToken cancellationToken)
    {
        var profile =
            await _dbContext.StudentProfiles
                .AsNoTracking()
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (profile is null)
        {
            throw new NotFoundException(
                "STUDENT_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ sinh viên.");
        }

        string? universityName =
            null;

        if (profile.UniversityId.HasValue)
        {
            universityName =
                await _dbContext.Universities
                    .AsNoTracking()
                    .Where(
                        x =>
                            x.UniversityId ==
                            profile.UniversityId.Value)
                    .Select(
                        x =>
                            x.UniversityName)
                    .SingleOrDefaultAsync(
                        cancellationToken);
        }

        return new StudentProfileResponse
        {
            StudentId =
                profile.StudentId,

            UniversityId =
                profile.UniversityId,

            UniversityName =
                universityName,

            StudentCode =
                profile.StudentCode,

            StudentCardUrl =
                profile.StudentCardUrl,

            IsVerified =
                profile.IsVerified,

            VerifiedAt =
                profile.VerifiedAt
        };
    }

    // ======================================================
    // GET LANDLORD PROFILE
    // ======================================================

    private async Task<LandlordProfileResponse>
        GetLandlordProfileAsync(
            long userId,
            CancellationToken cancellationToken)
    {
        var profile =
            await _dbContext.LandlordProfiles
                .AsNoTracking()
                .SingleOrDefaultAsync(
                    x => x.UserId == userId,
                    cancellationToken);

        if (profile is null)
        {
            throw new NotFoundException(
                "LANDLORD_PROFILE_NOT_FOUND",
                "Không tìm thấy hồ sơ chủ trọ.");
        }

        return new LandlordProfileResponse
        {
            LandlordId =
                profile.LandlordId,

            IdentityNumber =
                profile.IdentityNumber,

            IdentityDocumentUrl =
                profile.IdentityDocumentUrl,

            IsVerified =
                profile.IsVerified,

            VerifiedAt =
                profile.VerifiedAt
        };
    }

    // ======================================================
    // NORMALIZE NULLABLE
    // ======================================================

    private static string? NormalizeNullable(
        string? value)
    {
        if (string.IsNullOrWhiteSpace(value))
        {
            return null;
        }

        return value.Trim();
    }
}
