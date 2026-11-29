package com.quizai.server.v2.ai;

import java.util.List;
import java.util.UUID;

/** Review-only contracts; previews do not create question, version or quiz identities. */
public final class TeacherAuthoringDtos {
    private TeacherAuthoringDtos() { }
    public record PdfPreviewRequest(UUID documentId, UUID subjectId) { }
    public record Chapter(UUID topicId, int count, String prompt) { }
    public record GenerationPreviewRequest(UUID subjectId, List<Chapter> chapters, String prompt,
                                           String difficulty, UUID documentId) { }
    public record Availability(boolean available, String reason) { }
    public record PreviewOption(String text, boolean correct) { }
    public record PreviewQuestion(int sourceIndex, String stem, List<PreviewOption> options,
                                  UUID subjectId, UUID topicId, String difficulty, List<String> warnings) { }
    public record Preview(UUID sourceDocumentId, List<PreviewQuestion> questions, List<String> warnings) { }
}
