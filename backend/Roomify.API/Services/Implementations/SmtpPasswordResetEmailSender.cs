using System.Net;
using System.Net.Mail;
using Roomify.API.Services.Interfaces;
namespace Roomify.API.Services.Implementations;

// Không ghi token, link hoặc thông tin SMTP vào log.
public sealed class SmtpPasswordResetEmailSender : IPasswordResetEmailSender
{
    private readonly IConfiguration _config;
    public SmtpPasswordResetEmailSender(IConfiguration config) => _config = config;

    public async Task SendAsync(string email, string resetLink, CancellationToken ct)
    {
        var host = _config["PasswordReset:Smtp:Host"];
        var from = _config["PasswordReset:Smtp:From"];
        var user = _config["PasswordReset:Smtp:Username"];
        var password = _config["PasswordReset:Smtp:Password"];
        var portText = _config["PasswordReset:Smtp:Port"];
        if (string.IsNullOrWhiteSpace(host) || string.IsNullOrWhiteSpace(from) ||
            string.IsNullOrWhiteSpace(user) || string.IsNullOrWhiteSpace(password) ||
            !int.TryParse(portText, out var port) || port is < 1 or > 65535)
            throw new InvalidOperationException("Chưa cấu hình SMTP cho Password Reset.");

        using var message = new MailMessage(from, email)
        {
            Subject = "Roomify - Đặt lại mật khẩu",
            Body = "Bạn nhận được yêu cầu đặt lại mật khẩu từ quản trị viên Roomify. " +
                   "Liên kết chỉ dùng một lần và hết hạn sau 20 phút.\n" +
                   "Nếu không yêu cầu, hãy liên hệ quản trị viên.\n" + resetLink,
            IsBodyHtml = false
        };
        using var client = new SmtpClient(host, port)
        {
            EnableSsl = true,
            Credentials = new NetworkCredential(user, password),
            DeliveryMethod = SmtpDeliveryMethod.Network
        };
        // SmtpClient không có overload CancellationToken trên mọi phiên bản .NET.
        ct.ThrowIfCancellationRequested();
        await client.SendMailAsync(message, ct);
    }
}
