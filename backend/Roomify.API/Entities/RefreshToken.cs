using System;

namespace Roomify.API.Entities;

public partial class RefreshToken
{
    public long RefreshTokenId { get; set; }

    public long UserId { get; set; }

    // Mã định danh của phiên đăng nhập.
    // Giữ nguyên trong suốt quá trình Refresh Token Rotation.
    public Guid SessionId { get; set; }

    public string TokenHash { get; set; } = null!;

    public DateTime ExpiresAt { get; set; }

    public DateTime? RevokedAt { get; set; }

    public DateTime CreatedAt { get; set; }

    public virtual User User { get; set; } = null!;
}