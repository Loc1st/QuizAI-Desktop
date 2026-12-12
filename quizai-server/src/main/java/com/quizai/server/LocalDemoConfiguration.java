package com.quizai.server;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import tools.jackson.databind.json.JsonMapper;

/** Local desktop entry point only. Never used by Spring tests or deployment runners. */
final class LocalDemoConfiguration {
    private LocalDemoConfiguration() { }

    static Map<String, Object> defaults(String[] args) {
        boolean explicit = Arrays.asList(args).contains("--quizai.local.enabled=true");
        boolean profileSelected = Arrays.stream(args).anyMatch(a -> a.startsWith("--spring.profiles.active="))
                || System.getProperty("spring.profiles.active") != null || System.getenv("SPRING_PROFILES_ACTIVE") != null;
        if (Arrays.asList(args).contains("--quizai.local.enabled=false") || profileSelected && !explicit) return Map.of();
        Path root = root(Path.of(System.getProperty("user.dir")));
        String override = System.getenv("QUIZAI_LOCAL_CONFIG");
        Path config = override == null || override.isBlank() ? root.resolve("config/quizai-local.json") : Path.of(override).toAbsolutePath();
        if (!Files.isRegularFile(config)) {
            if (explicit) throw invalid("LOCAL_CONFIG_MISSING: fill config/quizai-local.json from the example");
            return Map.of();
        }
        var values = load(config, path -> existingHmac(root.resolve("scripts/Read-QuizAiHmac.ps1"), path));
        // The official existing runner starts in quizai-server. Keep its private documents
        // reachable even when IDEA starts the main class with the repository as working dir.
        values.put("QUIZAI_V2_DOCUMENT_DIR", root.resolve("quizai-server/.quizai-private-documents").toString());
        return values;
    }

    static Path root(Path start) {
        for (Path p = start.toAbsolutePath().normalize(); p != null; p = p.getParent())
            if (Files.isRegularFile(p.resolve("settings.gradle"))) return p;
        return start.toAbsolutePath().normalize();
    }

    static Map<String, Object> load(Path path, Function<Path, String> hmacReader) {
        try {
            if (Files.size(path) > 32_768) throw invalid("LOCAL_CONFIG_TOO_LARGE");
            var node = JsonMapper.builder().build().readTree(Files.readString(path, StandardCharsets.UTF_8).replaceFirst("^\uFEFF", ""));
            if (!node.isObject()) throw invalid("LOCAL_CONFIG_INVALID_JSON");
            var values = new LinkedHashMap<String, Object>();
            for (String target : List.of("DEV", "TEST")) {
                String name = "quizai_v2_" + target.toLowerCase(Locale.ROOT);
                String prefix = "QUIZAI_V2_" + target + "_DB_";
                String url = node.path(prefix + "URL").asText("");
                if (!url.matches("jdbc:postgresql://(?:127\\.0\\.0\\.1|localhost):5432/" + name)
                        || !name.equals(node.path(prefix + "USERNAME").asText(""))) throw invalid("LOCAL_CONFIG_" + target + "_TARGET_REJECTED");
                values.put(prefix + "URL", url);
                values.put(prefix + "USERNAME", name);
                String password = node.path(prefix + "PASSWORD").asText("");
                // TEST is configured once too, but is not required to start the DEV application.
                if ("DEV".equals(target) && password.isBlank()) throw invalid("LOCAL_CONFIG_DEV_PASSWORD_MISSING");
                values.put(prefix + "PASSWORD", password);
            }
            int port = node.path("QUIZAI_BACKEND_PORT").asInt(0);
            if (port < 1024 || port > 65535) throw invalid("LOCAL_CONFIG_PORT_INVALID");
            String base = node.path("QUIZAI_API_BASE_URL").asText("");
            if (!base.equals("http://127.0.0.1:" + port) && !base.equals("http://localhost:" + port)) throw invalid("LOCAL_CONFIG_API_URL_MISMATCH");
            values.put("server.port", port);
            values.put("server.address", "127.0.0.1");
            values.put("spring.profiles.active", "v2-dev");
            values.put("QUIZAI_GEMINI_API_KEY", node.path("QUIZAI_GEMINI_API_KEY").asText(""));
            values.put("QUIZAI_GEMINI_ALLOWED_MODELS", node.path("QUIZAI_GEMINI_ALLOWED_MODELS").asText(""));
            values.put("QUIZAI_TEACHER_AI_ACCEPTED", node.path("QUIZAI_TEACHER_AI_ACCEPTED").asBoolean(false));
            String hmacPath = node.path("QUIZAI_HMAC_FILE").asText("");
            String local = System.getenv("LOCALAPPDATA");
            if (local != null) hmacPath = hmacPath.replace("%LOCALAPPDATA%", local);
            if (hmacPath.isBlank() || hmacPath.contains("%")) throw invalid("LOCAL_HMAC_PATH_INVALID");
            String key = hmacReader.apply(Path.of(hmacPath));
            if (key == null || key.getBytes(StandardCharsets.UTF_8).length < 32) throw invalid("LOCAL_HMAC_EXISTING_KEY_INVALID");
            values.put("QUIZAI_CLASS_JOIN_CODE_KEY", key);
            return values;
        } catch (IllegalStateException e) { throw e; }
        catch (Exception ignored) { throw invalid("LOCAL_CONFIG_INVALID_JSON_OR_UNREADABLE: values withheld"); }
    }

    private static String existingHmac(Path script, Path keyPath) {
        try {
            if (!Files.isRegularFile(script) || !Files.isRegularFile(keyPath)) throw invalid("LOCAL_HMAC_FILE_MISSING");
            String windows = System.getenv("SystemRoot");
            Path powershell = Path.of(windows == null ? "C:/Windows" : windows, "System32/WindowsPowerShell/v1.0/powershell.exe");
            Process process = new ProcessBuilder(powershell.toString(), "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-File", script.toString(), "-Path", keyPath.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            if (!process.waitFor(8, TimeUnit.SECONDS)) { process.destroyForcibly(); throw invalid("LOCAL_HMAC_READ_TIMEOUT"); }
            byte[] output = process.getInputStream().readNBytes(8193);
            try {
                if (process.exitValue() != 0 || output.length > 8192) throw invalid("LOCAL_HMAC_DECRYPT_FAILED: use the original Windows user and machine");
                byte[] decoded = Base64.getDecoder().decode(new String(output, StandardCharsets.US_ASCII).strip());
                try { return new String(decoded, StandardCharsets.UTF_8); }
                finally { Arrays.fill(decoded, (byte) 0); }
            } finally { Arrays.fill(output, (byte) 0); }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw invalid("LOCAL_HMAC_READ_INTERRUPTED"); }
        catch (IllegalStateException e) { throw e; }
        catch (Exception ignored) { throw invalid("LOCAL_HMAC_DECRYPT_FAILED: values withheld"); }
    }

    private static IllegalStateException invalid(String code) { return new IllegalStateException(code); }
}
