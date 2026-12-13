using Roomify.API.DTOs.Auth;

namespace Roomify.API.Services.Interfaces;

public interface IAuthService
{
    Task<AuthUserResponse> RegisterStudentAsync(
        RegisterStudentRequest request,
        CancellationToken cancellationToken = default);

    Task<AuthUserResponse> RegisterLandlordAsync(
        RegisterLandlordRequest request,
        CancellationToken cancellationToken = default);

    Task<LoginResponse> LoginAsync(
        LoginRequest request,
        CancellationToken cancellationToken = default);

    Task<LoginResponse> RefreshTokenAsync(
        RefreshTokenRequest request,
        CancellationToken cancellationToken = default);

    Task LogoutAsync(
        LogoutRequest request,
        CancellationToken cancellationToken = default);

    // Đổi mật khẩu của tài khoản đang đăng nhập.
    Task ChangePasswordAsync(
        long userId,
        ChangePasswordRequest request,
        CancellationToken cancellationToken = default);
}