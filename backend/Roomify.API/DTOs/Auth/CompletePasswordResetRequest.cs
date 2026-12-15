using System.ComponentModel.DataAnnotations;
namespace Roomify.API.DTOs.Auth;
public sealed class CompletePasswordResetRequest
{
    [Required] public string Token { get; set; } = string.Empty;
    [Required, MaxLength(100)] public string NewPassword { get; set; } = string.Empty;
    [Required, Compare(nameof(NewPassword))] public string ConfirmPassword { get; set; } = string.Empty;
}
