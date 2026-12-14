namespace Roomify.API.Services.Interfaces;
public interface IPasswordResetEmailSender
{
    Task SendAsync(string email, string resetLink, CancellationToken cancellationToken);
}
