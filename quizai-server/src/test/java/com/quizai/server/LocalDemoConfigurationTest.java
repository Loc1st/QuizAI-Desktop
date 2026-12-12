package com.quizai.server;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LocalDemoConfigurationTest {
    @TempDir Path directory;
    Path fixture(String changeFrom, String changeTo) throws Exception {
        String source = Files.readString(Path.of("../config/quizai-local.example.json"));
        source = source.replace("\"QUIZAI_V2_DEV_DB_PASSWORD\": \"\"", "\"QUIZAI_V2_DEV_DB_PASSWORD\": \"private-password\"")
                .replace("%LOCALAPPDATA%", directory.toString().replace("\\", "\\\\"));
        Path file = directory.resolve("private.json");
        Files.writeString(file, source.replace(changeFrom, changeTo));
        return file;
    }
    @Test void readsExistingHmacWithoutNormalizingOrGeneratingIt() throws Exception {
        String key = "  old-ключ-existing-key-12345678901234567890  ";
        Path file = fixture("unused-value", "unused-value");
        var readPaths = new ArrayList<Path>();
        var values = LocalDemoConfiguration.load(file, path -> { readPaths.add(path); return key; });
        assertEquals(key, values.get("QUIZAI_CLASS_JOIN_CODE_KEY"));
        assertEquals("v2-dev", values.get("spring.profiles.active"));
        assertEquals(18081, values.get("server.port"));
        assertEquals(true, values.get("QUIZAI_TEACHER_AI_ACCEPTED"));
        assertEquals(1, readPaths.size());
        assertEquals("private-password", values.get("QUIZAI_V2_DEV_DB_PASSWORD"));
        assertTrue(values.get("QUIZAI_GEMINI_ALLOWED_MODELS").toString().split(",").length >= 3);
        assertFalse(values.containsKey("spring.flyway.enabled"));
    }
    @Test void rejectsLegacyDatabaseBeforeReadingHmac() throws Exception {
        Path file = fixture("5432/quizai_v2_dev", "5432/quizai_dev");
        assertEquals("LOCAL_CONFIG_DEV_TARGET_REJECTED", assertThrows(IllegalStateException.class,
                () -> LocalDemoConfiguration.load(file, p -> { fail("No HMAC read on rejected target"); return ""; })).getMessage());
    }
    @Test void rejectsMismatchedDesktopPortAndDoesNotEchoPrivateJson() throws Exception {
        Path file = fixture("http://127.0.0.1:18081", "http://127.0.0.1:9999");
        String message = assertThrows(IllegalStateException.class, () -> LocalDemoConfiguration.load(file, p -> "unused")).getMessage();
        assertEquals("LOCAL_CONFIG_API_URL_MISMATCH", message);
        assertFalse(message.contains("private-password"));
    }
    @Test void malformedSecretIsNotIncludedInParseException() throws Exception {
        Path file = directory.resolve("bad.json"); Files.writeString(file, "{\"secret\":\"DO_NOT_ECHO");
        var exception = assertThrows(IllegalStateException.class, () -> LocalDemoConfiguration.load(file, p -> "unused"));
        assertFalse(exception.toString().contains("DO_NOT_ECHO")); assertNull(exception.getCause());
    }
    @Test void emptyDevPasswordFailsWithoutAttemptingDatabaseConnection() throws Exception {
        Path file = fixture("private-password", "");
        assertEquals("LOCAL_CONFIG_DEV_PASSWORD_MISSING", assertThrows(IllegalStateException.class,
                () -> LocalDemoConfiguration.load(file, p -> "unused")).getMessage());
    }
    @Test void explicitLegacyProfileOrDisabledLocalDoesNotLoadPrivateConfiguration() {
        assertTrue(LocalDemoConfiguration.defaults(new String[]{"--spring.profiles.active=test"}).isEmpty());
        assertTrue(LocalDemoConfiguration.defaults(new String[]{"--quizai.local.enabled=false"}).isEmpty());
    }
}
