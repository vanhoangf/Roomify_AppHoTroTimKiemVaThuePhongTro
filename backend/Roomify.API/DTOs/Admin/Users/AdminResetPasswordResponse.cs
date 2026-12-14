namespace Roomify.API.DTOs.Admin.Users;
// Tuyệt đối không trả token hoặc mật khẩu thuần cho Admin.
public sealed class AdminResetPasswordResponse
{
    public long UserId { get; set; }
    public string Message { get; set; } = "Đã gửi hướng dẫn đặt lại mật khẩu đến email đã xác minh.";
    public DateTime ExpiresAt { get; set; }
}
