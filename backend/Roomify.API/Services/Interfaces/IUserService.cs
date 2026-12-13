using Roomify.API.DTOs.Users;
using Microsoft.AspNetCore.Http;

namespace Roomify.API.Services.Interfaces;

public interface IUserService
{
    Task<UserMeResponse> GetMeAsync(
        long userId,
        CancellationToken cancellationToken = default);

    Task<UserMeResponse> UpdateMeAsync(
        long userId,
        UpdateUserRequest request,
        CancellationToken cancellationToken = default);

    Task<StudentProfileResponse> UpdateStudentProfileAsync(
        long userId,
        UpdateStudentProfileRequest request,
        CancellationToken cancellationToken = default);

    Task<LandlordProfileResponse> UpdateLandlordProfileAsync(
        long userId,
        UpdateLandlordProfileRequest request,
        CancellationToken cancellationToken = default);

    Task<UserMeResponse> UpdateAvatarAsync(
        long userId,
        IFormFile file,
        CancellationToken cancellationToken = default);

    // Gửi minh chứng sinh viên và đọc ảnh qua API có phân quyền.
    Task<StudentProfileResponse> UploadStudentCardAsync(
        long userId,
        IFormFile file,
        CancellationToken cancellationToken = default);

    Task<(byte[] Bytes, string ContentType)> GetStudentCardAsync(
        long userId,
        bool isAdmin,
        long studentId,
        string fileName,
        CancellationToken cancellationToken = default);
}
