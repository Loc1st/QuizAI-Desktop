package com.quizai.admin.ui.components;

import com.quizai.common.api.ApiModels.Question;
import java.util.*;

/** Assignment quick selection only. Quiz Builder deliberately does not use this restriction. */
public final class AssignmentQuestionSelection {
    public static final int LIMIT = 200;
    private UUID subject;
    private List<Question> accessible = List.of();
    private final LinkedHashMap<UUID, Question> selected = new LinkedHashMap<>();

    public UUID subject() { return subject; }
    public List<Question> selected() { return List.copyOf(selected.values()); }
    public boolean contains(Question question) { return selected.containsKey(question.questionId()); }
    public void changeSubject(UUID id) { subject = id; selected.clear(); }
    public void clear() { selected.clear(); }
    public void remove(UUID id) { selected.remove(id); }

    public void reload(List<Question> questions) {
        accessible = List.copyOf(questions);
        Set<UUID> ownerIds = new HashSet<>();
        accessible.forEach(q -> ownerIds.add(q.questionId()));
        selected.keySet().removeIf(id -> !ownerIds.contains(id));
    }

    public boolean select(Question question) {
        if (subject == null || !subject.equals(question.subjectId())
                || !"APPROVED".equals(question.approvalStatus())
                || selected.size() >= LIMIT || contains(question)) return false;
        boolean allowed = accessible.stream().anyMatch(q -> q.questionId().equals(question.questionId())
                && q.versionId().equals(question.versionId()) && q.equals(question));
        if (!allowed) return false;
        selected.put(question.questionId(), question);
        return true;
    }

    public List<Question> visible(UUID topic, boolean unclassifiedTopic, String difficulty, String search) {
        if (subject == null) return List.of();
        String query = search.strip().toLowerCase(Locale.ROOT);
        Set<UUID> seen = new HashSet<>();
        return accessible.stream()
                .filter(q -> subject.equals(q.subjectId()) && "APPROVED".equals(q.approvalStatus()))
                .filter(q -> !unclassifiedTopic || q.topicId() == null)
                .filter(q -> topic == null || topic.equals(q.topicId()))
                .filter(q -> difficulty.isEmpty() || difficulty.equals(q.difficulty()))
                .filter(q -> q.stem().toLowerCase(Locale.ROOT).contains(query))
                .filter(q -> seen.add(q.questionId())).toList();
    }

    public void move(UUID id, int offset) {
        List<Question> order = new ArrayList<>(selected());
        int from = -1;
        for (int i = 0; i < order.size(); i++) if (id.equals(order.get(i).questionId())) from = i;
        int to = from + offset;
        if (from < 0 || to < 0 || to >= order.size()) return;
        Collections.swap(order, from, to);
        selected.clear();
        order.forEach(q -> selected.put(q.questionId(), q));
    }

    public boolean valid() {
        Set<UUID> ownerIds = new HashSet<>();
        accessible.forEach(q -> ownerIds.add(q.questionId()));
        return valid(subject, selected()) && selected.keySet().stream().allMatch(ownerIds::contains);
    }

    /** Rechecked before advancing and immediately before the existing write point. */
    public static boolean valid(UUID subject, List<Question> questions) {
        if (subject == null || questions.isEmpty() || questions.size() > LIMIT) return false;
        Set<UUID> ids = new HashSet<>(), versions = new HashSet<>();
        return questions.stream().allMatch(q -> subject.equals(q.subjectId())
                && "APPROVED".equals(q.approvalStatus()) && ids.add(q.questionId())
                && versions.add(q.versionId()));
    }
}
