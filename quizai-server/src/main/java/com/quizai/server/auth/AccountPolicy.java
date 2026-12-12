package com.quizai.server.auth;

import com.quizai.server.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/** Canonical V2 identity namespaces; no ownership verification is implied. */
public final class AccountPolicy {
    private AccountPolicy() { }
    private record EmailValue(@jakarta.validation.constraints.Email String value) { }
    private static final jakarta.validation.Validator EMAIL_VALIDATOR = jakarta.validation.Validation.buildDefaultValidatorFactory().getValidator();
    public record Identifier(String kind, String value) { }
    public static String username(String raw) {
        String value = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
        if (!value.matches("[a-z][a-z0-9_.]{2,31}")) throw invalid("Username: 3–32 ký tự, bắt đầu bằng chữ cái; chỉ chữ ASCII, số, _ và dấu chấm.");
        return value;
    }
    public static String phone(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (!value.matches("\\+?[0-9]+(?:[ .-][0-9]+)*")) throw invalid("Số điện thoại chỉ hỗ trợ chữ số, khoảng trắng, dấu chấm hoặc gạch ngang.");
        value = value.replace(" ", "").replace(".", "").replace("-", "");
        if (value.matches("0[35789][0-9]{8}")) value = "+84" + value.substring(1);
        if (!value.matches("\\+84[35789][0-9]{8}")) throw invalid("Nhập số di động Việt Nam hợp lệ (0 hoặc +84).");
        return value;
    }
    public static String email(String raw) {
        String value = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !EMAIL_VALIDATOR.validate(new EmailValue(value)).isEmpty() || !Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matcher(value).matches()) throw invalid("Email không hợp lệ.");
        return value;
    }
    public static String displayName(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > 100 || value.codePoints().anyMatch(Character::isISOControl)) throw invalid("Họ và tên phải có từ 1 đến 100 ký tự.");
        return value;
    }
    public static void password(String value) {
        if (value == null || value.isBlank() || value.length() < 8 || value.getBytes(StandardCharsets.UTF_8).length > 72) throw invalid("Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8.");
    }
    public static Identifier identifier(String raw) {
        if (raw == null || raw.length() > 254) throw invalid("Định danh không hợp lệ.");
        String value = raw.strip();
        if (value.contains("@")) return new Identifier("EMAIL", email(value));
        if (value.startsWith("+") || (!value.isEmpty() && Character.isDigit(value.charAt(0)))) return new Identifier("PHONE", phone(value));
        return new Identifier("USERNAME", username(value));
    }
    private static ApiException invalid(String message) { return new ApiException(400, message); }
}
