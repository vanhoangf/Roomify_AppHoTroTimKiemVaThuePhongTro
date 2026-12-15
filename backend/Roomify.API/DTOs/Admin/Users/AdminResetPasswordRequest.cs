using System.ComponentModel.DataAnnotations;
namespace Roomify.API.DTOs.Admin.Users;
public sealed class AdminResetPasswordRequest
{
    [Required] public bool? IdentityConfirmed { get; set; }
    [Required, MinLength(10), MaxLength(500)]
    public string Reason { get; set; } = string.Empty;
}
