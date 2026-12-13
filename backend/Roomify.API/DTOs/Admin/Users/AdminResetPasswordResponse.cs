namespace Roomify.API.DTOs.Admin.Users;

public class AdminResetPasswordResponse
{
    public long UserId { get; set; }

    public string Email { get; set; } = null!;

    // Chỉ trả về khi cấp lại mật khẩu thành công.
    public string TemporaryPassword { get; set; } = null!;

    public DateTime TemporaryPasswordExpiresAt { get; set; }

    public bool MustChangePassword { get; set; }

    public DateTime PasswordResetAt { get; set; }

    public long PasswordResetByUserId { get; set; }

    public string Message { get; set; } = null!;
}