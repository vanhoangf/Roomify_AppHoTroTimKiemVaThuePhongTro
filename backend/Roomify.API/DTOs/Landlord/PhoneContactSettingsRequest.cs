using System.ComponentModel.DataAnnotations;

namespace Roomify.API.DTOs.Landlord;

public sealed class PhoneContactSettingsRequest
{
    [Required]
    public bool? AllowPhoneContact { get; set; }
}
