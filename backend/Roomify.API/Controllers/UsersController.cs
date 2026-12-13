using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

using Roomify.API.DTOs.Users;
using Roomify.API.Helpers;
using Roomify.API.Services.Interfaces;

namespace Roomify.API.Controllers;

[ApiController]
[Route("api/users")]
[Authorize]
public class UsersController : ControllerBase
{
    private readonly IUserService _userService;

    public UsersController(
        IUserService userService)
    {
        _userService = userService;
    }

    // ======================================================
    // GET CURRENT USER
    // ======================================================

    [HttpGet("me")]
    public async Task<IActionResult> GetMe(
        CancellationToken cancellationToken)
    {
        var userId =
            User.GetRequiredUserId();

        var result =
            await _userService.GetMeAsync(
                userId,
                cancellationToken);

        return Ok(result);
    }

    // ======================================================
    // UPDATE COMMON PROFILE
    // ======================================================

    [HttpPut("me")]
    public async Task<IActionResult> UpdateMe(
        [FromBody] UpdateUserRequest request,
        CancellationToken cancellationToken)
    {
        var userId =
            User.GetRequiredUserId();

        var result =
            await _userService.UpdateMeAsync(
                userId,
                request,
                cancellationToken);

        return Ok(result);
    }

    // ======================================================
    // UPDATE STUDENT PROFILE
    // ======================================================

    [Authorize(Roles = "STUDENT")]
    [HttpPut("me/student-profile")]
    public async Task<IActionResult>
        UpdateStudentProfile(
            [FromBody]
            UpdateStudentProfileRequest request,
            CancellationToken cancellationToken)
    {
        var userId =
            User.GetRequiredUserId();

        var result =
            await _userService
                .UpdateStudentProfileAsync(
                    userId,
                    request,
                    cancellationToken);

        return Ok(result);
    }

    // ======================================================
    // UPDATE LANDLORD PROFILE
    // ======================================================

    [Authorize(Roles = "LANDLORD")]
    [HttpPut("me/landlord-profile")]
    public async Task<IActionResult>
        UpdateLandlordProfile(
            [FromBody]
            UpdateLandlordProfileRequest request,
            CancellationToken cancellationToken)
    {
        var userId =
            User.GetRequiredUserId();

        var result =
            await _userService
                .UpdateLandlordProfileAsync(
                    userId,
                    request,
                    cancellationToken);

        return Ok(result);
    }

    // ======================================================
    // UPDATE AVATAR
    // ======================================================

    [Authorize(Roles = "STUDENT")]
    [HttpPost("me/avatar")]
    [Consumes("multipart/form-data")]
    [RequestSizeLimit(6 * 1024 * 1024)]
    public async Task<IActionResult> UpdateAvatar(
        IFormFile file,
        CancellationToken cancellationToken)
    {
        var userId = User.GetRequiredUserId();

        var result = await _userService.UpdateAvatarAsync(
            userId,
            file,
            cancellationToken);

        return Ok(result);
    }

    // Gửi minh chứng của chính tài khoản đang đăng nhập.
    [Authorize(Roles = "STUDENT")]
    [HttpPost("me/student-card")]
    [Consumes("multipart/form-data")]
    [RequestSizeLimit(6 * 1024 * 1024)]
    public async Task<IActionResult> UploadStudentCard(
        IFormFile file,
        CancellationToken cancellationToken)
    {
        var result = await _userService.UploadStudentCardAsync(
            User.GetRequiredUserId(), file, cancellationToken);

        return Ok(result);
    }

    // Chỉ chủ sở hữu hoặc Admin được đọc ảnh; không cho cache.
    [Authorize(Roles = "STUDENT,ADMIN")]
    [HttpGet("student-card/{studentId:long}/{fileName}")]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public async Task<IActionResult> GetStudentCard(
        long studentId,
        string fileName,
        CancellationToken cancellationToken)
    {
        var result = await _userService.GetStudentCardAsync(
            User.GetRequiredUserId(), User.IsInRole("ADMIN"), studentId, fileName, cancellationToken);

        Response.Headers["X-Content-Type-Options"] = "nosniff";
        return File(result.Bytes, result.ContentType);
    }
}
