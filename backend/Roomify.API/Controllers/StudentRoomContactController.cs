using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Roomify.API.Data;
using Roomify.API.DTOs.Student;
using Roomify.API.Helpers;

namespace Roomify.API.Controllers;

[ApiController]
[Route("api/student/rooms/{roomId:long}/contact")]
[Authorize(Roles = "STUDENT")]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed class StudentRoomContactController(
    RoomifyDbContext dbContext) : ControllerBase
{
    [HttpGet]
    public async Task<IActionResult> Get(long roomId, CancellationToken cancellationToken)
    {
        var studentId = User.GetRequiredUserId();
        var activeStudent = await dbContext.Users.AsNoTracking().AnyAsync(
            x => x.UserId == studentId && x.Status == "ACTIVE" &&
                 x.Role.RoleCode == "STUDENT", cancellationToken);
        if (!activeStudent)
        {
            return Forbid();
        }

        // Chỉ cho phép liên hệ với tin đăng công khai, chủ trọ đang hoạt động.
        var contact = await dbContext.Rooms.AsNoTracking()
            .Where(x => x.RoomId == roomId && x.ListingStatus == "PUBLISHED" &&
                        x.Property.Status == "ACTIVE" && x.Property.PropertyType.IsActive &&
                        x.Property.Landlord.User.Status == "ACTIVE" &&
                        x.Property.Landlord.User.Role.RoleCode == "LANDLORD")
            .Select(x => new
            {
                x.Property.Landlord.AllowPhoneContact,
                x.Property.Landlord.User.Phone
            })
            .SingleOrDefaultAsync(cancellationToken);

        if (contact is null)
        {
            return NotFound(new { message = "Không tìm thấy phòng có thể liên hệ." });
        }

        // Chỉ trả số hiện tại khi chủ trọ đã bật quyền chia sẻ.
        // Không sử dụng cấu hình User Secrets hoặc số điện thoại cũ.
        var phone = contact.AllowPhoneContact
            ? NormalizePhone(contact.Phone)
            : null;

        return Ok(new LandlordContactResponse(phone));
    }

    private static string? NormalizePhone(string? value)
    {
        if (string.IsNullOrWhiteSpace(value)) return null;

        var phone = string.Concat(value.Where(c => !char.IsWhiteSpace(c) && c != '-' && c != '(' && c != ')' && c != '.'));
        var digits = phone.StartsWith('+') ? phone[1..] : phone;
        return digits.Length is >= 8 and <= 15 && digits.All(c => c is >= '0' and <= '9')
            ? phone : null;
    }
}
