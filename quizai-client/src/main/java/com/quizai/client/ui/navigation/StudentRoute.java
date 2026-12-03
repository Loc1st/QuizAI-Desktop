package com.quizai.client.ui.navigation;
import java.util.UUID;
/** Session-local navigation only; an exact attempt route is a GET, never an exam start. */
public record StudentRoute(Screen screen,UUID assignmentId,UUID classId,UUID practiceSessionId,UUID attemptId,ResultsTab resultsTab){
 public enum ResultsTab { OFFICIAL, SELF_STUDY }
 public StudentRoute(Screen screen,UUID assignmentId,UUID classId,UUID practiceSessionId){this(screen,assignmentId,classId,practiceSessionId,null,ResultsTab.OFFICIAL);}
 public StudentRoute(Screen screen){this(screen,null,null,null);}
}
