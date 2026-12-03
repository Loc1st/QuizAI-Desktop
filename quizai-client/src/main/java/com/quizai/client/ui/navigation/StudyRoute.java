package com.quizai.client.ui.navigation;
import java.util.UUID;
/** Session-local handoff. Selecting a route never creates a conversation or practice session. */
public record StudyRoute(Screen screen, UUID documentId, UUID quizId, UUID practiceSessionId) {
    public StudyRoute(Screen screen,UUID documentId,UUID quizId){this(screen,documentId,quizId,null); }
    public StudyRoute(Screen screen) {
        this(screen,null,null,null);
    }
}
