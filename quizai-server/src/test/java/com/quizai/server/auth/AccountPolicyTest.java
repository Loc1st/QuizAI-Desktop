package com.quizai.server.auth;

import org.junit.jupiter.api.Test;
import com.quizai.server.web.ApiException;
import static org.junit.jupiter.api.Assertions.*;

class AccountPolicyTest {
    @Test void namespacesAndVietnamesePhoneAreCanonical() {
        assertEquals("hoc.vien_1", AccountPolicy.username(" HOC.VIEN_1 "));
        assertEquals("+84912345678", AccountPolicy.phone("0912 345-678"));
        assertEquals("+84912345678", AccountPolicy.phone("+84.912.345.678"));
        assertEquals("Nguyễn Văn An", AccountPolicy.displayName(" Nguyễn Văn An "));
        assertEquals("EMAIL", AccountPolicy.identifier(" AN@EXAMPLE.COM ").kind());
        assertEquals("PHONE", AccountPolicy.identifier("0912345678").kind());
        assertEquals("USERNAME", AccountPolicy.identifier("Hoc.Vien").kind());
    }
    @Test void invalidInputsAreRejectedWithoutGuessingOrDiscardingCharacters() {
        for (String value : new String[]{"12abc", "a@b", "ab", "+84912345678", "họcviên", "abc-123"})
            assertThrows(ApiException.class, () -> AccountPolicy.username(value));
        for (String value : new String[]{"0912x345678", "0912/345678", "084912345678", "0123456789", "09123456789"})
            assertThrows(ApiException.class, () -> AccountPolicy.phone(value));
        assertThrows(ApiException.class, () -> AccountPolicy.displayName("  "));
        assertThrows(ApiException.class, () -> AccountPolicy.password("é".repeat(37)));
        assertThrows(ApiException.class, () -> AccountPolicy.email("invalid"));
    }
}
