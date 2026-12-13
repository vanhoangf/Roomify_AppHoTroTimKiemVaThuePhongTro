using System.ComponentModel.DataAnnotations.Schema;

namespace Roomify.API.Entities;

public partial class LandlordProfile
{
    // Mặc định không chia sẻ số liên hệ. Chủ trọ tự bật khi đồng ý.
    [Column("AllowPhoneContact", TypeName = "bit")]
    public bool AllowPhoneContact { get; set; }
}
