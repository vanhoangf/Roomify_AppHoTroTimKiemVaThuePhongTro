using System.Security.Cryptography;

namespace Roomify.API.Helpers;

/// <summary>
/// Sinh mật khẩu tạm thời bằng bộ tạo số ngẫu nhiên
/// an toàn về mặt mật mã.
/// </summary>
public static class TemporaryPasswordGenerator
{
    private const string UpperCase =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private const string LowerCase =
        "abcdefghijklmnopqrstuvwxyz";

    private const string Digits =
        "0123456789";

    private const string SpecialCharacters =
        "!@#$%&*";

    private const string AllCharacters =
        UpperCase + LowerCase + Digits + SpecialCharacters;

    public const int DefaultLength = 16;

    // ======================================================
    // SINH MẬT KHẨU TẠM THỜI
    // ======================================================

    public static string Generate(
        int length = DefaultLength)
    {
        if (length < 8 || length > 100)
        {
            throw new ArgumentOutOfRangeException(
                nameof(length),
                "Độ dài mật khẩu phải từ 8 đến 100 ký tự.");
        }

        var password = new char[length];

        // Đảm bảo đầy đủ bốn nhóm ký tự bắt buộc.
        password[0] = GetRandomCharacter(UpperCase);
        password[1] = GetRandomCharacter(LowerCase);
        password[2] = GetRandomCharacter(Digits);
        password[3] = GetRandomCharacter(SpecialCharacters);

        // Sinh ngẫu nhiên các ký tự còn lại.
        for (var i = 4; i < password.Length; i++)
        {
            password[i] = GetRandomCharacter(AllCharacters);
        }

        // Xáo trộn để tránh vị trí ký tự cố định.
        Shuffle(password);

        var result = new string(password);

        // Kiểm tra lại bằng chính sách mật khẩu hiện có.
        if (!PasswordValidator.IsValid(result))
        {
            throw new InvalidOperationException(
                "Không thể tạo mật khẩu tạm thời hợp lệ.");
        }

        return result;
    }

    // ======================================================
    // LẤY KÝ TỰ NGẪU NHIÊN
    // ======================================================

    private static char GetRandomCharacter(string characters)
    {
        var index = RandomNumberGenerator.GetInt32(
            characters.Length);

        return characters[index];
    }

    // ======================================================
    // XÁO TRỘN MẬT KHẨU — FISHER-YATES
    // ======================================================

    private static void Shuffle(char[] characters)
    {
        for (var i = characters.Length - 1; i > 0; i--)
        {
            var j = RandomNumberGenerator.GetInt32(i + 1);

            (characters[i], characters[j]) =
                (characters[j], characters[i]);
        }
    }
}