package com.quizai.admin.ui.components;

import com.quizai.admin.ui.controllers.BankBrowseModel;
import com.quizai.common.api.ApiException;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.V2ApiClient;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.Consumer;

/**
 * Assignment-specific mode of bank selection. The legacy QuestionPicker used by Quiz Builder
 * remains independent, including its multi-subject authoring workflow.
 */
public final class AssignmentQuestionPicker extends VBox {
    private final V2ApiClient api;
    private final Runnable expired;
    private final Consumer<List<Question>> changed;
    private final AssignmentQuestionSelection selection = new AssignmentQuestionSelection();
    private final ReadOnlyBooleanWrapper ready = new ReadOnlyBooleanWrapper(false);
    private final FlowPane subjects = new FlowPane(8, 8), difficulties = new FlowPane(8, 8);
    private final ComboBox<CatalogItem> chapter = new ComboBox<>();
    private final TextField search = new TextField();
    private final Label message = text("", "qa-status"), count = text("", "small-heading");
    private final Label selectionTitle = text("", "section-title"), subjectName = text("", "small-heading");
    private final Label chapterCounts = text("", "muted"), difficultyCounts = text("", "muted");
    private final ListView<Question> results = new ListView<>(), selected = new ListView<>();
    private final ProgressIndicator loading = new ProgressIndicator();
    private final Button refresh, selectAll, deselectVisible, clearAll, preview;
    private final VBox left, summary;
    private final VBox subjectPrompt;
    private final FlowPane resultActions;
    private final ScrollPane chapterStats = new ScrollPane(chapterCounts);
    private final VBox body = new VBox(16);
    private final HBox columns = new HBox(16);
    private Boolean wideLayout;
    private final javafx.beans.value.ChangeListener<Number> heightListener=(p,o,n)->resizeLists();
    private List<CatalogItem> catalog = List.of(), topics = List.of();
    private String difficulty = "";
    private boolean busy, synchronizing, loaded;
    private long epoch;
    private static final UUID UNCLASSIFIED = new UUID(0, 0);
    private static final CatalogItem ALL = new CatalogItem(null, "", "Tất cả chương", null);

    public AssignmentQuestionPicker(V2ApiClient api, Runnable expired, Consumer<List<Question>> changed) {
        super(12);
        this.api = api; this.expired = expired; this.changed = changed;
        setId("assignment-bank-picker"); setMinWidth(0);
        getStyleClass().add("assignment-bank-picker");
        search.setId("assignment-bank-search"); search.setPromptText("Tìm nội dung trong môn đang chọn");
        search.setMinWidth(0); HBox.setHgrow(search, Priority.ALWAYS);
        refresh = action("Làm mới", this::reload); refresh.setGraphic(icon("clock"));
        Button clearSearch = action("Xóa từ khóa", search::clear);
        clearSearch.disableProperty().bind(search.textProperty().isEmpty());
        HBox toolbar = new HBox(8, search, clearSearch, refresh);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        loading.setMaxSize(24, 24); loading.setVisible(false); loading.setManaged(false);
        HBox status = new HBox(8, loading, message); status.setAlignment(Pos.CENTER_LEFT);
        status.managedProperty().bind(loading.visibleProperty().or(message.textProperty().isNotEmpty()));status.visibleProperty().bind(status.managedProperty());
        message.managedProperty().bind(message.textProperty().isNotEmpty());
        message.visibleProperty().bind(message.managedProperty());

        ScrollPane subjectScroll = new ScrollPane(subjects);
        subjectScroll.setFitToWidth(true); subjectScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        subjectScroll.setPrefHeight(86); subjectScroll.setMinHeight(62);
        subjects.setPrefWrapLength(260); subjects.setMinWidth(0);
        chapter.setId("assignment-bank-chapter"); chapter.setPromptText("Chọn môn học trước");
        chapter.setMaxWidth(Double.MAX_VALUE); chapter.setMinWidth(0);
        chapter.setConverter(new StringConverter<>() {
            public String toString(CatalogItem c) { return c == null ? "" : c.name(); }
            public CatalogItem fromString(String s) { return null; }
        });
        chapter.valueProperty().addListener((p, o, n) -> { if (!synchronizing) renderResults(); });
        String[] names = {"Tất cả", "Dễ", "Trung bình", "Khó"}, codes = {"", "EASY", "MEDIUM", "HARD"};
        ToggleGroup difficultyGroup = new ToggleGroup();
        for (int i = 0; i < names.length; i++) {
            String code = codes[i];
            ToggleButton button = new ToggleButton(names[i]); button.setToggleGroup(difficultyGroup);
            button.getStyleClass().add("qa-select"); button.setUserData(code); button.setSelected(i == 0);
            button.setOnAction(e -> {
                if (!button.isSelected()) button.setSelected(true);
                difficulty = code; renderResults();
            });
            difficulties.getChildren().add(button);
        }
        GridPane filters = new GridPane(); filters.setHgap(12);filters.setMinHeight(166);filters.setPrefHeight(166);filters.setMaxHeight(166);
        for (double percent : new double[]{40, 30, 30}) {
            ColumnConstraints column = new ColumnConstraints(); column.setPercentWidth(percent);
            filters.getColumnConstraints().add(column);
        }
        filters.add(panel("Môn học", subjectScroll), 0, 0);
        filters.add(panel("Chương / Chuyên đề", chapter,
                text("Đổi chương vẫn giữ các câu đã chọn.", "caption")), 1, 0);
        filters.add(panel("Độ khó", difficulties), 2, 0);

        results.setId("assignment-bank-results"); results.setMinWidth(0); results.setPrefHeight(310);
        results.setCellFactory(list -> new QuestionCell());
        results.setOnKeyPressed(e -> {
            Question q = results.getSelectionModel().getSelectedItem();
            if (q != null && e.getCode() == KeyCode.SPACE) { toggle(q); e.consume(); }
            if (q != null && e.getCode() == KeyCode.ENTER) { showPreview(List.of(q), "Chi tiết câu hỏi"); e.consume(); }
        });
        selectAll = action("Chọn tất cả kết quả", () -> {
            List<Question> visible = visible();
            visible.forEach(selection::select);
            if (selection.selected().size() == AssignmentQuestionSelection.LIMIT)
                message.setText("Tối đa 200 câu. Các câu đã chọn được giữ nguyên.");
            selectionChanged();
        });
        deselectVisible = action("Bỏ chọn kết quả", () -> { visible().forEach(q -> selection.remove(q.questionId())); selectionChanged(); });
        resultActions = new FlowPane(8, 8, count, selectAll, deselectVisible);
        subjectPrompt = panel("Chọn một môn học để bắt đầu",text("Các câu đã duyệt sẽ xuất hiện ở đây. Bạn có thể chọn lần lượt từ nhiều chương trong cùng môn.","muted"));
        left = new VBox(12, filters, subjectPrompt, resultActions, results); left.setMinWidth(0);

        selected.setId("assignment-bank-selected"); selected.setMinWidth(0); selected.setPrefHeight(286);
        selected.setCellFactory(list -> new SelectedCell());
        selected.setPlaceholder(text("Chọn câu hỏi ở danh sách bên trái.", "muted"));
        selected.setOnKeyPressed(e -> {
            Question q = selected.getSelectionModel().getSelectedItem();
            if (q == null) return;
            if (e.getCode() == KeyCode.DELETE) { selection.remove(q.questionId()); selectionChanged(); e.consume(); }
            if (e.isAltDown() && (e.getCode() == KeyCode.UP || e.getCode() == KeyCode.DOWN)) {
                selection.move(q.questionId(), e.getCode() == KeyCode.UP ? -1 : 1);
                selectionChanged(); selected.getSelectionModel().select(q); e.consume();
            }
        });
        clearAll = action("Bỏ tất cả", () -> { selection.clear(); selectionChanged(); });
        preview = primary("Xem toàn bộ câu đã chọn", () -> showPreview(selection.selected(), "Các câu hỏi đã chọn"));
        preview.setWrapText(true); preview.setMaxWidth(Double.MAX_VALUE);
        HBox selectionHeader=new HBox(8,selectionTitle,clearAll);selectionHeader.setAlignment(Pos.CENTER_LEFT);HBox.setHgrow(selectionTitle,Priority.ALWAYS);selectionTitle.setMaxWidth(Double.MAX_VALUE);
        chapterStats.setFitToWidth(true);chapterStats.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);chapterStats.setMinHeight(18);chapterStats.setMaxHeight(86);
        summary = panel("", selectionHeader, subjectName, chapterStats, difficultyCounts, selected, preview);
        summary.getChildren().removeFirst(); summary.getStyleClass().add("assignment-selection-summary");
        body.setMinWidth(0);columns.setFillHeight(false);
        widthProperty().addListener((p, o, n) -> arrange());
        sceneProperty().addListener((p,oldScene,newScene)->{if(oldScene!=null)oldScene.heightProperty().removeListener(heightListener);if(newScene!=null)newScene.heightProperty().addListener(heightListener);resizeLists();});arrange();
        search.textProperty().addListener((p, o, n) -> renderResults());
        getChildren().setAll(text("Chọn câu hỏi từ ngân hàng", "section-title"), toolbar, status, body,
                text("Chỉ chọn câu đã duyệt trong một môn. Muốn kết hợp nhiều môn, hãy tạo bộ đề trước. Câu thiếu môn cần được phân loại trong Tạo bộ đề.", "caption"));
        Platform.runLater(this::reload);
    }

    public List<Question> selectedQuestions() { return selection.selected(); }
    public UUID subjectId() { return selection.subject(); }
    public boolean validSelection() { return !busy && loaded && selection.valid(); }
    public ReadOnlyBooleanProperty readyProperty() { return ready.getReadOnlyProperty(); }
    public void clearSelection() { selection.clear(); selectionChanged(); }

    private void arrange() {
        boolean wide=getWidth()>=900;
        if(!Objects.equals(wideLayout,wide)){
            wideLayout=wide;body.getChildren().clear();columns.getChildren().clear();
            left.prefWidthProperty().unbind();summary.prefWidthProperty().unbind();
            left.setMaxWidth(Double.MAX_VALUE);summary.setMaxWidth(Double.MAX_VALUE);
            if(wide){
                left.prefWidthProperty().bind(body.widthProperty().subtract(16).multiply(.70));
                summary.prefWidthProperty().bind(body.widthProperty().subtract(16).multiply(.30));
                columns.getChildren().setAll(left,summary);body.getChildren().setAll(columns);
            }else{
                left.setPrefWidth(Region.USE_COMPUTED_SIZE);summary.setPrefWidth(Region.USE_COMPUTED_SIZE);
                body.getChildren().setAll(left,summary);
            }
        }
        resizeLists();
    }
    private void resizeLists(){
        double height=getScene()==null?760:getScene().getHeight();
        results.setPrefHeight(Math.max(220,Math.min(400,height-460)));
        selected.setPrefHeight(Math.max(150,Math.min(300,height-580)));
    }

    private boolean live() { return getScene() != null && getScene().getWindow() != null && getScene().getWindow().isShowing(); }
    private void setBusy(boolean value) {
        busy = value; loading.setVisible(value); loading.setManaged(value);
        left.setDisable(value); summary.setDisable(value); refresh.setDisable(value); search.setDisable(value);
        ready.set(validSelection());
    }
    private void reload() {
        if (busy) return;
        long request = ++epoch; loaded = false; setBusy(true); message.getStyleClass().remove("qa-error");
        message.setText("Đang tải danh mục và câu hỏi đã duyệt…");
        api.subjects().thenCombine(api.questions(null), (s, q) -> {
            return new Object[]{s, q};
        }).whenComplete((data, error) -> Platform.runLater(() -> {
            if (request != epoch || !live()) return;
            if (error != null) { fail(error); return; }
            @SuppressWarnings("unchecked") List<CatalogItem> s = (List<CatalogItem>) data[0];
            @SuppressWarnings("unchecked") List<Question> q = (List<Question>) data[1];
            catalog = List.copyOf(s); selection.reload(q);
            if (selection.subject() != null && catalog.stream().noneMatch(c -> c.id().equals(selection.subject())))
                selection.changeSubject(null);
            renderSubjects();
            if (selection.subject() == null) {
                topics = List.of(); setBusy(false); message.setText(catalog.isEmpty()
                        ? "Chưa có môn học. Phân loại câu hỏi trong Tạo bộ đề rồi làm mới."
                        : "Chọn một môn học để xem các câu hỏi đã duyệt.");
                renderChapters(null); selectionChanged();
            } else loadTopics();
        }));
    }
    private void renderSubjects() {
        subjects.getChildren().clear();
        for (CatalogItem item : catalog) {
            ToggleButton button = new ToggleButton(item.name()); button.setWrapText(true);
            button.setMaxWidth(260); button.getStyleClass().add("qa-select");
            button.setAccessibleText("Môn học: " + item.name());
            button.setSelected(item.id().equals(selection.subject()));
            button.setOnAction(e -> requestSubject(item)); subjects.getChildren().add(button);
        }
    }
    private void requestSubject(CatalogItem item) {
        if (Objects.equals(item.id(), selection.subject())) { renderSubjects(); return; }
        if (!selection.selected().isEmpty()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Đổi môn học sẽ bỏ các câu hỏi đang chọn. Bạn có muốn tiếp tục không?",
                    ButtonType.CANCEL, ButtonType.OK);
            styleDialog(confirm, "Đổi môn học");
            ((Button) confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Đổi môn và bỏ lựa chọn");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) { renderSubjects(); return; }
        }
        selection.changeSubject(item.id()); topics = List.of();
        search.clear(); difficulty = "";
        for (Node node : difficulties.getChildren()) ((ToggleButton) node).setSelected("".equals(node.getUserData()));
        renderSubjects(); renderChapters(null); selectionChanged(); loadTopics();
    }
    private void loadTopics() {
        long request = ++epoch; UUID subject = selection.subject();
        UUID previous = chapter.getValue() == null ? null : chapter.getValue().id();
        setBusy(true); message.setText("Đang tải chương của môn đã chọn…");
        api.topics(subject).whenComplete((values, error) -> Platform.runLater(() -> {
            if (request != epoch || !live()) return;
            if (error != null) { fail(error); return; }
            loaded = true;
            topics = values.stream().filter(t -> subject.equals(t.subjectId())).toList();
            renderChapters(previous); setBusy(false); message.setText(""); selectionChanged();
        }));
    }
    private void renderChapters(UUID previous) {
        synchronizing = true;
        chapter.getSelectionModel().clearSelection();chapter.setValue(null);
        chapter.getItems().setAll(ALL); chapter.getItems().addAll(topics);
        chapter.getItems().add(new CatalogItem(UNCLASSIFIED, "", "Chưa phân loại chương", selection.subject()));
        chapter.getSelectionModel().select(chapter.getItems().stream().filter(c -> Objects.equals(previous, c.id())).findFirst().orElse(ALL));
        chapter.setDisable(selection.subject() == null); synchronizing = false;
    }
    private List<Question> visible() {
        CatalogItem topic = chapter.getValue(); UUID id = topic == null ? null : topic.id();
        return selection.visible(UNCLASSIFIED.equals(id) ? null : id, UNCLASSIFIED.equals(id), difficulty, search.getText());
    }
    private void renderResults() {
        List<Question> visible = visible();
        results.getItems().setAll(visible);
        boolean hasSubject=selection.subject()!=null;results.setVisible(hasSubject);results.setManaged(hasSubject);resultActions.setVisible(hasSubject);resultActions.setManaged(hasSubject);subjectPrompt.setVisible(!hasSubject);subjectPrompt.setManaged(!hasSubject);
        results.setPlaceholder(text(selection.subject() == null ? "Chọn một môn học để bắt đầu."
                : "Không có câu đã duyệt khớp bộ lọc. Thử xóa từ khóa hoặc đổi chương / độ khó.", "muted"));
        count.setText(visible.size() + " câu phù hợp");
        selectAll.setDisable(busy || visible.isEmpty() || selection.selected().size() >= AssignmentQuestionSelection.LIMIT);
        deselectVisible.setDisable(busy || visible.stream().noneMatch(selection::contains));
    }
    private void selectionChanged() {
        renderResults(); selected.getItems().setAll(selection.selected());
        int size = selection.selected().size();
        selectionTitle.setText("Đã chọn " + size + " câu");
        subjectName.setText(catalog.stream().filter(c -> c.id().equals(selection.subject())).map(CatalogItem::name)
                .findFirst().orElse("Chưa chọn môn"));
        Map<String, Long> counts = new LinkedHashMap<>();
        selection.selected().forEach(q -> counts.merge(topicName(q.topicId()), 1L, Long::sum));
        chapterCounts.setText(counts.isEmpty() ? "Chưa có câu hỏi trong danh sách." : counts.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue()).reduce((a, b) -> a + "\n" + b).orElse(""));
        difficultyCounts.setText("Dễ: " + difficultyCount("EASY") + " · Trung bình: " + difficultyCount("MEDIUM")
                + " · Khó: " + difficultyCount("HARD"));
        chapterStats.setPrefHeight(Math.min(86,Math.max(20,counts.size()*19)));
        selected.setVisible(size>0);selected.setManaged(size>0);clearAll.setDisable(size == 0); preview.setDisable(size == 0);preview.setVisible(size>0);preview.setManaged(size>0);
        ready.set(validSelection()); changed.accept(selection.selected());
    }
    private long difficultyCount(String code) { return selection.selected().stream().filter(q -> code.equals(q.difficulty())).count(); }
    private String topicName(UUID id) {
        return id == null ? "Chưa phân loại chương" : topics.stream().filter(t -> t.id().equals(id))
                .map(CatalogItem::name).findFirst().orElse("Chương không còn trong danh mục");
    }
    private void toggle(Question q) {
        if (selection.contains(q)) selection.remove(q.questionId());
        else if (!selection.select(q)) message.setText("Chỉ chọn tối đa 200 câu đã duyệt, không trùng câu, trong môn đang xem.");
        selectionChanged();
    }
    private void fail(Throwable error) {
        while (error.getCause() != null) error = error.getCause();
        setBusy(false);
        if (error instanceof ApiException apiError && apiError.status() == 401) { expired.run(); return; }
        message.getStyleClass().add("qa-error");
        message.setText("Không tải được danh mục hoặc câu hỏi. Lựa chọn được giữ; nhấn Làm mới để thử lại.");
        // Keep selections, but require a successful catalog read before proceeding.
        ready.set(false);
    }
    private final class QuestionCell extends ListCell<Question> {
        @Override protected void updateItem(Question q, boolean empty) {
            super.updateItem(q, empty); setText(null); setGraphic(null);
            if (empty || q == null) return;
            CheckBox check = new CheckBox(); check.setSelected(selection.contains(q));
            check.setAccessibleText("Chọn câu hỏi: " + q.stem()); check.setOnAction(e -> toggle(q));
            Label stem = text(q.stem().length() > 220 ? q.stem().substring(0, 220) + "…" : q.stem(), "qa-body");
            VBox info = new VBox(6, stem, text(topicName(q.topicId()) + " · Phiên bản " + q.versionNo(), "muted")); info.setMinWidth(0);
            Label badge = text(BankBrowseModel.difficulty(q.difficulty()), "qa-badge");
            badge.setWrapText(false); badge.getStyleClass().add(switch (q.difficulty()) {
                case "EASY" -> "qa-easy"; case "HARD" -> "qa-hard"; default -> "qa-medium";
            });
            Button detail = glyph("Xem chi tiết câu hỏi", "M3 12 Q12 1 21 12 Q12 23 3 12 Z M12 8 A4 4 0 1 1 11.99 8",
                    () -> showPreview(List.of(q), "Chi tiết câu hỏi"));
            VBox meta = new VBox(8, badge, detail); meta.setAlignment(Pos.TOP_RIGHT);
            GridPane row = new GridPane(); row.setHgap(12); row.setMinWidth(0);
            ColumnConstraints c1 = new ColumnConstraints(24), c2 = new ColumnConstraints(), c3 = new ColumnConstraints(94);
            c2.setHgrow(Priority.ALWAYS); c2.setMinWidth(0); row.getColumnConstraints().setAll(c1, c2, c3);
            row.add(check, 0, 0); row.add(info, 1, 0); row.add(meta, 2, 0);
            row.prefWidthProperty().bind(results.widthProperty().subtract(42)); setGraphic(row);
        }
    }
    private final class SelectedCell extends ListCell<Question> {
        @Override protected void updateItem(Question q, boolean empty) {
            super.updateItem(q, empty); setText(null); setGraphic(null);
            if (empty || q == null) return;
            int index = selection.selected().indexOf(q);
            Label stem = text((index + 1) + ". " + (q.stem().length() > 100 ? q.stem().substring(0, 100) + "…" : q.stem()), "small-heading");
            Button up = glyph("Đưa câu lên", "M5 15 L12 8 L19 15", () -> { selection.move(q.questionId(), -1); selectionChanged(); });
            Button down = glyph("Đưa câu xuống", "M5 9 L12 16 L19 9", () -> { selection.move(q.questionId(), 1); selectionChanged(); });
            Button remove = glyph("Bỏ câu đã chọn", "M6 6 L18 18 M18 6 L6 18", () -> { selection.remove(q.questionId()); selectionChanged(); });
            up.setDisable(index == 0); down.setDisable(index == selection.selected().size() - 1);
            VBox row = new VBox(6, stem, text(topicName(q.topicId()) + " · Phiên bản " + q.versionNo(), "muted"), new HBox(4, up, down, remove));
            row.prefWidthProperty().bind(selected.widthProperty().subtract(42)); row.setMinWidth(0); setGraphic(row);
        }
    }
    public void showPreview(List<Question> questions, String title) {
        if (questions.isEmpty()) return;
        VBox content = new VBox(12);
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            VBox question = new VBox(8, text((i + 1) + ". " + q.stem(), "small-heading"),
                    text(topicName(q.topicId()) + " · " + BankBrowseModel.difficulty(q.difficulty()), "muted"));
            for (QuestionOption option : q.options()) question.getChildren().add(text((char) ('A' + option.position() - 1)
                    + ". " + option.text() + (option.correct() ? " — Đáp án đúng" : ""), option.correct() ? "qa-correct" : "qa-option"));
            question.getStyleClass().add("card"); content.getChildren().add(question);
        }
        Dialog<Void> dialog = new Dialog<>(); styleDialog(dialog, title);
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(Math.min(820, getScene().getWidth() - 100));
        scroll.setPrefViewportHeight(Math.min(560, getScene().getHeight() - 180));
        dialog.getDialogPane().setContent(scroll); dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Đóng");
        dialog.showAndWait();
    }
    private void styleDialog(Dialog<?> dialog, String title) {
        dialog.initOwner(getScene().getWindow()); dialog.setTitle(title); dialog.setHeaderText(title);
        dialog.getDialogPane().getStyleClass().addAll("qa-design", "assignment-workspace");
        for (String css : List.of("quizai-design.css", "assignment.css"))
            dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/" + css).toExternalForm());
        Node cancel = dialog.getDialogPane().lookupButton(ButtonType.CANCEL), ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (cancel instanceof Button b) b.setText("Hủy");
        if (ok != null) ok.getStyleClass().add("qa-primary");
        if (dialog instanceof Alert alert) alert.setGraphic(icon("layers"));
    }
    private static Label text(String value, String style) {
        Label label = new Label(value); label.setWrapText(true); label.getStyleClass().add(style);if(style.equals("qa-option")||style.equals("qa-correct"))label.setMaxWidth(Double.MAX_VALUE);if(style.equals("caption"))label.setMinHeight(Region.USE_PREF_SIZE); return label;
    }
    private static VBox panel(String title, Node... nodes) {
        Label heading=text(title,"qa-panel-title");heading.setMinHeight(Region.USE_PREF_SIZE);
        VBox box = new VBox(10, heading); box.getChildren().addAll(nodes);
        box.setMinWidth(0); box.getStyleClass().add("qa-panel"); return box;
    }
    private static LineIcon icon(String kind) { LineIcon icon = new LineIcon(); icon.setKind(kind); return icon; }
    private static Button action(String label, Runnable action) {
        Button button = new Button(label); button.setOnAction(e -> action.run()); return button;
    }
    private static Button primary(String label, Runnable action) {
        Button button = action(label, action); button.getStyleClass().add("qa-primary"); return button;
    }
    private static Button glyph(String label, String path, Runnable action) {
        Button button = action("", action); SVGPath glyph = new SVGPath(); glyph.setContent(path);
        glyph.getStyleClass().add("icon-stroke"); glyph.setScaleX(.65); glyph.setScaleY(.65);
        button.setGraphic(new GroupIcon(glyph)); button.setAccessibleText(label); button.setTooltip(new Tooltip(label));
        button.getStyleClass().add("assignment-small-icon"); return button;
    }
    private static final class GroupIcon extends StackPane {
        GroupIcon(Node glyph) { super(glyph); setMinSize(18, 18); setPrefSize(18, 18); setMaxSize(18, 18); }
    }
}
