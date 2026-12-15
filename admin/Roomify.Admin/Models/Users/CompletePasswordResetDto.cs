using System.ComponentModel.DataAnnotations;
namespace Roomify.Admin.Models.Users;
public sealed class CompletePasswordResetDto
{
    [Required] public string Token { get; set; } = string.Empty;
    [Required, MinLength(8), MaxLength(100)]
    public string NewPassword { get; set; } = string.Empty;
    [Required, Compare(nameof(NewPassword))]
    public string ConfirmPassword { get; set; } = string.Empty;
}
