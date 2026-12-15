namespace Roomify.Admin.Models.Users;
public sealed class AdminPasswordResetRequestDto
{
    public bool IdentityConfirmed { get; set; }
    public string Reason { get; set; } = string.Empty;
}
public sealed class AdminPasswordResetResponseDto
{
    public long UserId { get; set; }
    public string Message { get; set; } = string.Empty;
    public DateTime ExpiresAt { get; set; }
}
