using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Roomify.API.Data;
using Roomify.API.DTOs.Landlord;
using Roomify.API.Helpers;

namespace Roomify.API.Controllers;

[ApiController]
[Route("api/landlord/contact-settings")]
[Authorize(Roles = "LANDLORD")]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed class LandlordPhoneContactSettingsController(
    RoomifyDbContext dbContext) : ControllerBase
{
    [HttpGet]
    public async Task<IActionResult> Get(CancellationToken cancellationToken)
    {
        var userId = User.GetRequiredUserId();
        var settings = await dbContext.LandlordProfiles.AsNoTracking()
            .Where(x => x.UserId == userId && x.User.Status == "ACTIVE" &&
                        x.User.Role.RoleCode == "LANDLORD")
            .Select(x => new PhoneContactSettingsResponse(x.AllowPhoneContact))
            .SingleOrDefaultAsync(cancellationToken);

        if (settings is null)
        {
            return Forbid();
        }

        return Ok(settings);
    }

    [HttpPut]
    public async Task<IActionResult> Update(
        [FromBody] PhoneContactSettingsRequest request,
        CancellationToken cancellationToken)
    {
        if (request.AllowPhoneContact is not bool allow)
        {
            return BadRequest(new { message = "Vui lòng chọn quyền chia sẻ số điện thoại." });
        }

        var userId = User.GetRequiredUserId();

        // Chỉ cập nhật hồ sơ thuộc tài khoản đang đăng nhập, không nhận ID từ client.
        var affected = await dbContext.LandlordProfiles
            .Where(x => x.UserId == userId && x.User.Status == "ACTIVE" &&
                        x.User.Role.RoleCode == "LANDLORD")
            .ExecuteUpdateAsync(setters => setters
                .SetProperty(x => x.AllowPhoneContact, allow)
                .SetProperty(x => x.UpdatedAt, DateTime.UtcNow), cancellationToken);

        if (affected == 0)
        {
            return Forbid();
        }

        return Ok(new PhoneContactSettingsResponse(allow));
    }
}
