package com.quizai.admin.ui;

import com.quizai.admin.ui.components.AssignmentQuestionSelection;
import com.quizai.common.api.ApiModels.Question;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AssignmentQuestionSelectionTest {
    final UUID subject = UUID.randomUUID(), other = UUID.randomUUID(), chapter = UUID.randomUUID();
    Question q(UUID s, UUID t, String difficulty, String status) {
        return new Question(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 1,
                "Câu hỏi " + difficulty, s, t, difficulty, status, "MANUAL", List.of());
    }

    @Test void filtersDoNotLoseExactVersionsOrOrderAcrossChapters() {
        var model = new AssignmentQuestionSelection();
        var a = q(subject, chapter, "EASY", "APPROVED");
        var b = q(subject, null, "HARD", "APPROVED");
        model.reload(List.of(a, b));
        assertTrue(model.visible(null, false, "", "").isEmpty());
        model.changeSubject(subject);
        assertTrue(model.select(a)); assertTrue(model.select(b));
        assertEquals(List.of(b), model.visible(null, true, "HARD", "HARD"));
        assertTrue(model.visible(chapter, false, "MEDIUM", "").isEmpty());
        assertEquals(List.of(a, b), model.selected());
        assertTrue(model.valid());
        model.move(b.questionId(), -1);
        assertEquals(List.of(b.versionId(), a.versionId()), model.selected().stream().map(Question::versionId).toList());
        model.remove(b.questionId());
        assertEquals(List.of(a), model.selected());
        model.clear(); assertFalse(model.valid());
    }

    @Test void rejectsForeignUnclassifiedPendingInaccessibleAndDuplicateQuestions() {
        var model = new AssignmentQuestionSelection();
        var a = q(subject, chapter, "EASY", "APPROVED");
        var foreign = q(other, chapter, "EASY", "APPROVED");
        var pending = q(subject, chapter, "EASY", "DRAFT");
        var unclassified = q(null, null, "EASY", "APPROVED");
        var historical = new Question(a.questionId(), UUID.randomUUID(), a.bankId(), 2, a.stem(),
                subject, chapter, "EASY", "APPROVED", "MANUAL", List.of());
        model.reload(List.of(a, foreign, pending, unclassified, historical));
        model.changeSubject(subject);
        assertTrue(model.select(a)); assertFalse(model.select(historical));
        assertFalse(model.select(foreign)); assertFalse(model.select(pending)); assertFalse(model.select(unclassified));
        assertFalse(model.select(q(subject, chapter, "EASY", "APPROVED")));
        assertFalse(AssignmentQuestionSelection.valid(subject, List.of(a, foreign)));
        assertFalse(AssignmentQuestionSelection.valid(subject, List.of(a, historical)));
        assertEquals(List.of(a), model.selected());
        model.changeSubject(other); assertTrue(model.selected().isEmpty());
        assertTrue(model.select(foreign)); assertTrue(model.valid());
        model.reload(List.of(a)); assertTrue(model.selected().isEmpty());
    }

    @Test void capsBulkSelectionWithoutChangingPreviouslySelectedVersions() {
        var model = new AssignmentQuestionSelection();
        var questions = new ArrayList<Question>();
        for (int i = 0; i < 205; i++) questions.add(q(subject, chapter, "MEDIUM", "APPROVED"));
        model.reload(questions); model.changeSubject(subject);
        questions.forEach(model::select);
        assertEquals(200, model.selected().size()); assertTrue(model.valid());
        model.reload(questions);
        assertEquals(questions.subList(0, 200), model.selected());
    }
}
