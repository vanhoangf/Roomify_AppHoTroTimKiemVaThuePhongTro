using System.ComponentModel.DataAnnotations;

namespace Roomify.API.DTOs.Admin.Users;

public class AdminResetPasswordRequest
{
    // Xác nhận Admin đã kiểm tra danh tính chủ tài khoản.
    [Required]
    public bool? IdentityConfirmed { get; set; }
}