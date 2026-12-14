using Microsoft.AspNetCore.Mvc;
using Roomify.API.DTOs.Auth;
using Roomify.API.Services.Interfaces;
using System.IdentityModel.Tokens.Jwt;
using Microsoft.AspNetCore.Authorization;
using Roomify.API.Helpers;
namespace Roomify.API.Controllers;

[ApiController]
[Route("api/auth")]
public class AuthController : ControllerBase
{
    private readonly IAuthService _authService;
    private readonly IAdminUserService _adminResetService;

    public AuthController(
        IAuthService authService, IAdminUserService adminResetService)
    {
        _authService = authService;
        _adminResetService = adminResetService;
    }

    [HttpPost("register/student")]
    public async Task<IActionResult> RegisterStudent(
        [FromBody] RegisterStudentRequest request,
        CancellationToken cancellationToken)
    {
        var result =
            await _authService.RegisterStudentAsync(
                request,
                cancellationToken);

        return StatusCode(
            StatusCodes.Status201Created,
            result);
    }

    [HttpPost("register/landlord")]
    public async Task<IActionResult> RegisterLandlord(
        [FromBody] RegisterLandlordRequest request,
        CancellationToken cancellationToken)
    {
        var result =
            await _authService.RegisterLandlordAsync(
                request,
                cancellationToken);

        return StatusCode(
            StatusCodes.Status201Created,
            result);
    }

    [HttpPost("login")]
    public async Task<IActionResult> Login(
    [FromBody] LoginRequest request,
    CancellationToken cancellationToken)
    {
        var result =
            await _authService.LoginAsync(
                request,
                cancellationToken);

        return Ok(result);
    }

    [HttpPost("refresh")]
    public async Task<IActionResult> RefreshToken(
    [FromBody] RefreshTokenRequest request,
    CancellationToken cancellationToken)
    {
        var result =
            await _authService.RefreshTokenAsync(
                request,
                cancellationToken);

        return Ok(result);
    }
    /// <summary>
    /// Đổi mật khẩu của tài khoản đang đăng nhập.
    /// </summary>
    [Authorize(Roles = "STUDENT,LANDLORD")]
    [HttpPost("change-password")]
    public async Task<IActionResult> ChangePassword(
        [FromBody] ChangePasswordRequest request,
        CancellationToken cancellationToken)
    {
        // Lấy UserID từ JWT của tài khoản đang đăng nhập.
        var userId = User.GetRequiredUserId();

        // Thực hiện nghiệp vụ đổi mật khẩu.
        await _authService.ChangePasswordAsync(
            userId,
            request,
            cancellationToken);

        return Ok(new
        {
            message = "Đổi mật khẩu thành công."
        });
    }

    // Công khai vì chủ tài khoản chưa đăng nhập; token được xác minh và tiêu thụ tại service.
    [AllowAnonymous]
    [HttpPost("complete-password-reset")]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public async Task<IActionResult> CompletePasswordReset(
        [FromBody] CompletePasswordResetRequest request, CancellationToken cancellationToken)
    {
        await _adminResetService.CompleteResetAsync(request, cancellationToken);
        return Ok(new { message = "Đã đặt lại mật khẩu. Vui lòng đăng nhập lại." });
    }

    [HttpPost("logout")]
    public async Task<IActionResult> Logout(
    [FromBody] LogoutRequest request,
    CancellationToken cancellationToken)
    {
        await _authService.LogoutAsync(
            request,
            cancellationToken);

        return Ok(new
        {
            message = "Đăng xuất thành công."
        });
    }

    // ==================================================
    // LẤY THÔNG TIN PHIÊN ĐĂNG NHẬP HIỆN TẠI
    // ==================================================

    [Authorize]
    [HttpGet("me")]
    [ResponseCache(
    NoStore = true,
    Location = ResponseCacheLocation.None)]
    public IActionResult Me()
    {
        // Lấy trạng thái bảo mật đã xác minh từ Database
        // trong quá trình JWT Validation.
        if (HttpContext.Items["MustChangePassword"]
            is not bool mustChangePassword)
        {
            return Unauthorized();
        }

        var temporaryPasswordExpiresAt =
            HttpContext.Items["TemporaryPasswordExpiresAt"]
                as DateTime?;

        // Đảm bảo thời gian trả về được biểu diễn dưới dạng UTC.
        if (temporaryPasswordExpiresAt.HasValue)
        {
            temporaryPasswordExpiresAt = DateTime.SpecifyKind(
                temporaryPasswordExpiresAt.Value,
                DateTimeKind.Utc
            );
        }

        return Ok(new
        {
            userId =
                User.FindFirst(
                    JwtRegisteredClaimNames.Sub)?.Value,

            email =
                User.FindFirst(
                    JwtRegisteredClaimNames.Email)?.Value,

            fullName =
                User.FindFirst("name")?.Value,

            role =
                User.FindFirst("role")?.Value,

            // Trạng thái bắt buộc đổi mật khẩu.
            mustChangePassword,

            // Thời điểm hết hạn mật khẩu tạm thời.
            temporaryPasswordExpiresAt
        });
    }
}