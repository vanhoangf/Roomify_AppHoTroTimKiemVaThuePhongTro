using System.ComponentModel.DataAnnotations;

namespace Roomify.API.DTOs.Auth;

/// <summary>
/// Dữ liệu yêu cầu đổi mật khẩu của tài khoản đang đăng nhập.
/// </summary>
public class ChangePasswordRequest
{
    [Required(ErrorMessage = "Mật khẩu hiện tại là bắt buộc.")]
    [MaxLength(100)]
    public string CurrentPassword { get; set; } = string.Empty;

    [Required(ErrorMessage = "Mật khẩu mới là bắt buộc.")]
    [MinLength(
        8,
        ErrorMessage = "Mật khẩu mới phải có ít nhất 8 ký tự.")]
    [MaxLength(
        100,
        ErrorMessage = "Mật khẩu mới không được vượt quá 100 ký tự.")]
    public string NewPassword { get; set; } = string.Empty;

    [Required(ErrorMessage = "Vui lòng xác nhận mật khẩu mới.")]
    [MaxLength(100)]
    [Compare(
        nameof(NewPassword),
        ErrorMessage = "Mật khẩu xác nhận không khớp.")]
    public string ConfirmPassword { get; set; } = string.Empty;
}