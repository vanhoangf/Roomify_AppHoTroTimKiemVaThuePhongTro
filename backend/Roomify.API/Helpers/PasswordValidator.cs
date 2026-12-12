namespace Roomify.API.Helpers;

/// <summary>
/// Kiểm tra mật khẩu theo chính sách bảo mật của Roomify.
/// Sử dụng chung cho đăng ký, đổi và cấp lại mật khẩu.
/// </summary>
public static class PasswordValidator
{
    public const int MinLength = 8;
    public const int MaxLength = 100;

    private const string SpecialCharacters =
        "!@#$%^&*()_+-=[]{};':\"\\|,.<>/?`~";

    /// <summary>
    /// Kiểm tra mật khẩu có độ dài hợp lệ.
    /// </summary>
    public static bool HasValidLength(string? password)
    {
        return password is not null
            && password.Length >= MinLength
            && password.Length <= MaxLength;
    }

    /// <summary>
    /// Kiểm tra mật khẩu có ít nhất một chữ hoa.
    /// </summary>
    public static bool HasUpperCase(string? password)
    {
        return password?.Any(
            c => c >= 'A' && c <= 'Z') == true;
    }

    /// <summary>
    /// Kiểm tra mật khẩu có ít nhất một chữ thường.
    /// </summary>
    public static bool HasLowerCase(string? password)
    {
        return password?.Any(
            c => c >= 'a' && c <= 'z') == true;
    }

    /// <summary>
    /// Kiểm tra mật khẩu có ít nhất một chữ số.
    /// </summary>
    public static bool HasDigit(string? password)
    {
        return password?.Any(
            c => c >= '0' && c <= '9') == true;
    }

    /// <summary>
    /// Kiểm tra mật khẩu có ký tự đặc biệt hợp lệ.
    /// </summary>
    public static bool HasSpecialCharacter(string? password)
    {
        return password?.Any(
            c => SpecialCharacters.Contains(c)) == true;
    }

    /// <summary>
    /// Kiểm tra toàn bộ điều kiện mật khẩu mạnh.
    /// </summary>
    public static bool IsValid(string? password)
    {
        return HasValidLength(password)
            && HasUpperCase(password)
            && HasLowerCase(password)
            && HasDigit(password)
            && HasSpecialCharacter(password);
    }

    /// <summary>
    /// Trả về danh sách điều kiện mật khẩu chưa đáp ứng.
    /// </summary>
    public static List<string> GetValidationErrors(
        string? password)
    {
        var errors = new List<string>();

        if (string.IsNullOrWhiteSpace(password))
        {
            errors.Add("Mật khẩu không được để trống.");
            return errors;
        }

        if (!HasValidLength(password))
        {
            errors.Add(
                $"Mật khẩu phải từ {MinLength} đến {MaxLength} ký tự.");
        }

        if (!HasUpperCase(password))
        {
            errors.Add(
                "Mật khẩu phải có ít nhất một chữ hoa.");
        }

        if (!HasLowerCase(password))
        {
            errors.Add(
                "Mật khẩu phải có ít nhất một chữ thường.");
        }

        if (!HasDigit(password))
        {
            errors.Add(
                "Mật khẩu phải có ít nhất một chữ số.");
        }

        if (!HasSpecialCharacter(password))
        {
            errors.Add(
                "Mật khẩu phải có ít nhất một ký tự đặc biệt.");
        }

        return errors;
    }
}