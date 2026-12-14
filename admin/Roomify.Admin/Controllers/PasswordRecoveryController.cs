using System.Net.Http.Json;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Roomify.Admin.Models.Users;
namespace Roomify.Admin.Controllers;

[AllowAnonymous]
[ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
public sealed class PasswordRecoveryController : Controller
{
    private readonly IHttpClientFactory _clients;
    public PasswordRecoveryController(IHttpClientFactory clients) => _clients = clients;

    [HttpGet]
    public IActionResult Reset(string? token)
    {
        Response.Headers["Referrer-Policy"] = "no-referrer";
        if (string.IsNullOrWhiteSpace(token) || token.Length > 256) return BadRequest("Liên kết không hợp lệ.");
        return View(new CompletePasswordResetDto { Token = token });
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public async Task<IActionResult> Reset(CompletePasswordResetDto model, CancellationToken ct)
    {
        Response.Headers["Referrer-Policy"] = "no-referrer";
        if (!ModelState.IsValid) return View(model);
        try
        {
            var client = _clients.CreateClient("RoomifyApi");
            var response = await client.PostAsJsonAsync("api/auth/complete-password-reset", model, ct);
            if (response.IsSuccessStatusCode)
                return View("Success");
            ModelState.AddModelError(string.Empty, "Liên kết không còn hợp lệ hoặc mật khẩu không đáp ứng yêu cầu.");
        }
        catch (HttpRequestException)
        {
            ModelState.AddModelError(string.Empty, "Không thể kết nối hệ thống. Vui lòng thử lại.");
        }
        return View(model);
    }
}
