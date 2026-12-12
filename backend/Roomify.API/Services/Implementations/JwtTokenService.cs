using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;
using Roomify.API.Entities;
using Roomify.API.Options;
using Roomify.API.Services.Interfaces;

namespace Roomify.API.Services.Implementations;

public class JwtTokenService : IJwtTokenService
{
    private readonly JwtOptions _jwtOptions;

    public JwtTokenService(
        IOptions<JwtOptions> jwtOptions)
    {
        _jwtOptions = jwtOptions.Value;
    }

    public (string Token, DateTime ExpiresAt) GenerateAccessToken(
        User user,
        string roleCode,
        Guid sessionId)
    {
        // Không cho phép sinh token với mã phiên không hợp lệ.
        if (sessionId == Guid.Empty)
        {
            throw new ArgumentException(
                "Mã phiên đăng nhập không hợp lệ.",
                nameof(sessionId));
        }

        var now = DateTime.UtcNow;

        var expiresAt = now.AddMinutes(
            _jwtOptions.AccessTokenMinutes);

        // ==================================================
        // THÔNG TIN XÁC THỰC
        // ==================================================

        var claims = new List<Claim>
        {
            new(
                JwtRegisteredClaimNames.Sub,
                user.UserId.ToString()),

            new(
                JwtRegisteredClaimNames.Email,
                user.Email),

            new(
                "name",
                user.FullName),

            new(
                "role",
                roleCode),

            // Phiên bản bảo mật của tài khoản.
            new(
                "security_version",
                user.SecurityVersion.ToString(),
                ClaimValueTypes.Integer32),

            // Mã định danh của phiên đăng nhập.
            new(
                "session_id",
                sessionId.ToString("D")),

            // Mã định danh riêng của Access Token.
            new(
                JwtRegisteredClaimNames.Jti,
                Guid.NewGuid().ToString())
        };

        // ==================================================
        // KÝ VÀ SINH JWT
        // ==================================================

        var securityKey =
            new SymmetricSecurityKey(
                Encoding.UTF8.GetBytes(
                    _jwtOptions.Key));

        var credentials =
            new SigningCredentials(
                securityKey,
                SecurityAlgorithms.HmacSha256);

        var token = new JwtSecurityToken(
            issuer: _jwtOptions.Issuer,
            audience: _jwtOptions.Audience,
            claims: claims,
            notBefore: now,
            expires: expiresAt,
            signingCredentials: credentials
        );

        var tokenString =
            new JwtSecurityTokenHandler()
                .WriteToken(token);

        return (
            tokenString,
            expiresAt
        );
    }
}