package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import tools.jackson.databind.json.JsonMapper;

/** Explicit real-provider check only. Synthetic public study context, no database/session writes. */
public final class GeminiLiveCheck {
    public static void main(String[] args) throws Exception {
        var json = JsonMapper.builder().build();
        Path root = Path.of(args[0]).toAbsolutePath();
        Path report = root.resolve(".gradle/task013-live/provider-" + Instant.now().toEpochMilli() + "-" + UUID.randomUUID());
        Files.createDirectories(report);
        var results = new LinkedHashMap<String, Object>();
        results.put("Provider", "REAL_GOOGLE"); results.put("Database", "NOT_RUN");
        results.put("TeacherBusinessFlow", "NOT_RUN"); results.put("StudentBusinessFlow", "NOT_RUN");
        results.put("GuiAcceptance", "NOT_RUN");
        int exit = 1;
        GeminiClient client = null;
        try {
            Path config = root.resolve("config/quizai-local.json");
            if (Files.size(config) > 32768) throw new IllegalArgumentException();
            var values = json.readTree(Files.readString(config).replaceFirst("^\uFEFF", ""));
            String key = values.path("QUIZAI_GEMINI_API_KEY").asText("");
            if (key.isBlank()) { results.put("Result", "BLOCKED_MISSING_LOCAL_KEY"); }
            else {
                client = new GeminiClient(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
                        .followRedirects(HttpClient.Redirect.NEVER).build(), URI.create("https://generativelanguage.googleapis.com/v1beta/models/"),
                        key, "", Duration.ofSeconds(25), values.path("QUIZAI_GEMINI_ALLOWED_MODELS").asText(""), Clock.systemUTC());
                results.put("TeacherFormat", "RUNNING");
                client.questions("Create exactly 5 single-choice beginner Java questions. Return questions with stem and exactly four options, each option text and correct boolean; exactly one true per question. Use Vietnamese. No additional fields.", 5, 4, Duration.ofSeconds(60));
                results.put("TeacherFormat", "PASS_5_VALID_MCQS");
                client.questions("Create exactly 5 single-choice questions about basic fractions for personal practice. Return questions with stem and exactly four options, each option text and correct boolean; exactly one true per question. Use Vietnamese. No additional fields.", 5, 4, Duration.ofSeconds(60));
                results.put("StudentFormat", "PASS_5_VALID_MCQS");
                String tutor = client.generate("Explain why one half equals two quarters in Vietnamese, in at most 50 words.", false);
                if (tutor.isBlank()) throw new IllegalStateException();
                results.put("TutorFormat", "PASS_TEXT");
                results.put("Model", client.status().model());
                results.put("VerifiedModels", client.status().verifiedModels());
                results.put("LastSuccessfulCheck", String.valueOf(client.status().lastSuccessfulCheck()));
                results.put("Result", "PASS_REAL_PROVIDER_FORMATS_ONLY"); exit = 0;
            }
        } catch (ApiException error) {
            results.put("Result", "FAIL_REAL_PROVIDER"); results.put("Status", error.status());
            results.put("Code", error.code() == null ? "AI_PROVIDER_CHECK_FAILED" : error.code());
            if(client!=null&&client.failureDiagnostic()!=null)results.put("FailureDiagnostic",client.failureDiagnostic());
        } catch (Exception ignored) { results.put("Result", "BLOCKED_LOCAL_CONFIGURATION_OR_CHECK_FAILURE"); }
        results.put("SecretOrContentWritten", false);
        Files.writeString(report.resolve("summary.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(results));
        System.out.println("Gemini live check: " + results.get("Result") + "; sanitized evidence: " + report.resolve("summary.json"));
        System.exit(exit);
    }
}
