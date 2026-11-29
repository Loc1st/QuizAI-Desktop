package com.quizai.admin.ui.controllers;

import com.quizai.admin.ui.components.Toast;
import com.quizai.common.api.ApiException;
import com.quizai.common.api.ApiModels.ClassView;
import com.quizai.common.api.QuizApiClient;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Class dialogs render acknowledged server state; join-code plaintext stays in the API session. */
public final class ClassManagementController extends AsyncController {
    private final Set<Dialog<?>> dialogs = new HashSet<>();
    private List<ClassView> classes = List.of();
    private static final DateTimeFormatter JOINED = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public void configure(QuizApiClient api, Runnable expired) {
        configureApi(api, expired);
        render();
        load();
    }

    private void load() {
        run(api::listClasses, values -> {
            classes = values.stream().map(ClassManagementController::withoutCode).toList();
            render();
        }, error -> fail(error, "Không tải được danh sách lớp. Nhấn Làm mới để thử lại."));
    }

    private void render() {
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        Button create = button("+ Tạo lớp", () -> nameDialog(null));
        create.setId("class-create");create.getStyleClass().add("primary-button");
        workspace.getChildren().setAll(row(label("Lớp của bạn", "page-title"), spacer, create, button("Làm mới", this::load)),
                label("Quản lý lớp và mời sinh viên tham gia bằng mã. Bật lại mã sẽ tạo mã mới.", "muted"));
        if (classes.isEmpty()) workspace.getChildren().add(card(label("Chưa có lớp", "section-title"),
                label("Nhấn + Tạo lớp để bắt đầu, sau đó sao chép mã gửi cho sinh viên.", "muted")));
        for (ClassView item : classes) {
            CheckBox toggle = new CheckBox("Cho phép tham gia bằng mã");toggle.setId("class-join-toggle");
            toggle.setSelected(item.joinEnabled());
            toggle.setTooltip(new Tooltip("Bật mã tạo mã mới; tắt mã ngăn sinh viên mới tham gia."));
            toggle.setOnAction(event -> {
                boolean next = toggle.isSelected();
                toggle.setSelected(item.joinEnabled());
                write(() -> api.setJoinEnabled(item.id(), next), value -> {
                    replace(value);
                    toast(value.joinEnabled() ? "Đã bật mã tham gia mới." : "Đã tắt mã tham gia.");
                });
            });
            Button copy = button("Sao chép mã", () -> copy(item));copy.setId("class-copy-code");
            Button rotate = button("Tạo mã mới", () -> confirmRotation(item));
            copy.setDisable(!item.joinEnabled());rotate.setDisable(!item.joinEnabled());
            if (!item.joinEnabled()) {
                copy.setTooltip(new Tooltip("Bật mã tham gia trước khi sao chép."));
                rotate.setTooltip(new Tooltip("Bật mã tham gia để nhận mã mới."));
            }
            FlowPane actions = new FlowPane(10, 10, button("Đổi tên", () -> nameDialog(item)), toggle,
                    button("Thành viên", () -> membersDialog(item)), copy, rotate);
            workspace.getChildren().add(card(label(item.name(), "section-title"),
                    label(item.joinEnabled() ? "Đã bật mã" : "Đã tắt mã", "caption"), actions));
        }
    }

    private void nameDialog(ClassView item) {
        if (isBusy()) return;
        boolean creating = item == null;
        Dialog<Void> dialog = dialog(creating ? "Tạo lớp" : "Đổi tên lớp");
        TextField name = field("Tên lớp (1–200 ký tự)");name.setId("class-dialog-name");
        if (!creating) name.setText(item.name());
        Label error = label("", "feedback");error.setId("class-dialog-error");
        VBox content = new VBox(12, label("Tên lớp", "small-heading"), name, error);content.setPadding(new Insets(8));
        dialog.getDialogPane().setContent(content);
        ButtonType saveType = new ButtonType(creating ? "Tạo lớp" : "Lưu tên", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(cancelType, saveType);
        Button save = (Button) dialog.getDialogPane().lookupButton(saveType);
        Button cancel = (Button) dialog.getDialogPane().lookupButton(cancelType);
        boolean[] pending = {false};
        dialog.setOnCloseRequest(event -> { if (pending[0]) event.consume(); });
        save.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            if (pending[0] || isBusy()) return;
            String value = name.getText().trim();
            if (value.isEmpty() || value.length() > 200) { error.setText("Nhập tên lớp từ 1 đến 200 ký tự.");name.requestFocus();return; }
            pending[0] = true;save.setDisable(true);cancel.setDisable(true);name.setDisable(true);error.setText("Đang chờ máy chủ xác nhận…");
            run(() -> creating ? api.createClass(value) : api.updateClass(item.id(), value, "ACTIVE"), updated -> {
                pending[0] = false;dialog.close();
                if (creating) { List<ClassView> next = new ArrayList<>(classes);next.add(withoutCode(updated));classes = List.copyOf(next);render(); }
                else replace(updated);
                toast(creating ? "Đã tạo lớp." : "Đã đổi tên lớp.");
            }, failure -> {
                pending[0] = false;cancel.setDisable(false);name.setDisable(false);
                boolean unknown = failure instanceof ApiException problem && problem.status() == 0;
                save.setDisable(unknown);
                String message = unknown ? "Chưa nhận được xác nhận. Hãy Hủy và làm mới danh sách để kiểm tra trước khi gửi lại." : AuthController.friendly(failure);
                error.setText(message);Toast.show(workspace, message, Toast.Kind.ERROR);name.requestFocus();
            });
        });
        dialog.setOnShown(event -> { name.requestFocus();name.selectAll(); });dialog.show();
    }

    private void membersDialog(ClassView item) {
        if (isBusy()) return;
        Dialog<Void> dialog = dialog("Thành viên · " + item.name());
        VBox members = new VBox(10);members.setPadding(new Insets(8));
        ScrollPane scroll = new ScrollPane(members);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(280);
        Runnable refresh = () -> {
            members.getChildren().setAll(label("Đang tải thành viên…", "muted"));
            run(() -> api.listMembers(item.id()), values -> {
                if (!dialog.isShowing()) return;
                members.getChildren().clear();
                if (values.isEmpty()) members.getChildren().add(label("Chưa có thành viên đang tham gia.", "muted"));
                for (var member : values) members.getChildren().add(card(label(member.email(), "small-heading"),
                        label(member.joinedAt() == null ? "" : "Tham gia: " + JOINED.format(member.joinedAt()), "caption")));
            }, error -> {
                if (!dialog.isShowing()) return;
                members.getChildren().setAll(label("Không tải được thành viên. " + AuthController.friendly(error), "feedback"));
                Toast.show(workspace, "Không tải được danh sách thành viên.", Toast.Kind.ERROR);
            });
        };
        dialog.getDialogPane().setContent(new VBox(12, scroll, button("Thử tải lại", refresh)));
        dialog.getDialogPane().getButtonTypes().setAll(new ButtonType("Đóng", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.show();refresh.run();
    }

    private void copy(ClassView item) {
        run(() -> api.verifiedJoinCode(item.id()), code -> {
            if (code.isEmpty()) { confirmRotation(item);return; }
            try {
                Clipboard clipboard = Clipboard.getSystemClipboard();
                ClipboardContent content = new ClipboardContent();content.putString(code.get());
                if (clipboard.setContent(content) && code.get().equals(clipboard.getString())) toast("Đã sao chép mã tham gia.");
                else Toast.show(workspace, "Chưa sao chép được mã. Vui lòng thử lại.", Toast.Kind.ERROR);
            } catch (RuntimeException error) { Toast.show(workspace, "Không thể truy cập bộ nhớ tạm. Vui lòng thử lại.", Toast.Kind.ERROR); }
        }, error -> fail(error, "Chưa xác minh được mã tham gia. " + AuthController.friendly(error)));
    }

    private void confirmRotation(ClassView item) {
        if (isBusy()) return;
        Dialog<Void> dialog = dialog("Tạo mã mới?");
        dialog.getDialogPane().setContent(label("Mã hiện tại được bảo vệ và có thể không còn khả dụng trong phiên này. Tạo mã mới sẽ làm mã cũ mất hiệu lực. Sinh viên đã tham gia vẫn ở trong lớp.", "muted"));
        ButtonType rotateType = new ButtonType("Tạo mã mới", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(cancelType, rotateType);
        Button rotate = (Button)dialog.getDialogPane().lookupButton(rotateType);
        Button cancel = (Button)dialog.getDialogPane().lookupButton(cancelType);
        boolean[] pending = {false};
        dialog.setOnCloseRequest(event -> { if (pending[0]) event.consume(); });
        rotate.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();if (pending[0] || isBusy()) return;
            pending[0] = true;rotate.setDisable(true);cancel.setDisable(true);
            run(() -> api.rotateJoinCode(item.id()), updated -> {
                pending[0] = false;dialog.close();replace(updated);toast("Đã tạo mã tham gia mới. Nhấn Sao chép mã để sử dụng.");
            }, error -> {
                pending[0] = false;cancel.setDisable(false);
                boolean unknown = error instanceof ApiException problem && problem.status() == 0;
                rotate.setDisable(unknown);
                String message = unknown ? "Chưa nhận được xác nhận. Hủy và làm mới lớp trước khi tạo mã lần nữa." : AuthController.friendly(error);
                dialog.getDialogPane().setContent(label(message, "feedback"));Toast.show(workspace, message, Toast.Kind.ERROR);
            });
        });
        dialog.show();
    }

    private <T> void write(Supplier<CompletableFuture<T>> action, Consumer<T> success) {
        run(action, success, error -> {fail(error, AuthController.friendly(error));load();});
    }
    private void fail(Throwable error, String message) { feedback.setText(message);Toast.show(workspace, message, Toast.Kind.ERROR); }
    private void toast(String message) { Toast.show(workspace, message, Toast.Kind.SUCCESS); }
    private void replace(ClassView updated) { classes = classes.stream().map(value -> value.id().equals(updated.id()) ? withoutCode(updated) : value).toList();render(); }
    private Dialog<Void> dialog(String title) {
        Dialog<Void> dialog = new Dialog<>();dialog.setTitle(title);dialog.setHeaderText(title);dialog.setResizable(true);
        dialog.initOwner(workspace.getScene().getWindow());dialog.getDialogPane().setPrefWidth(480);
        dialog.getDialogPane().getStyleClass().add("theme-light");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        dialogs.add(dialog);dialog.setOnHidden(event -> dialogs.remove(dialog));return dialog;
    }
    private static ClassView withoutCode(ClassView value) { return new ClassView(value.id(), value.teacherId(), value.name(), value.status(), value.joinEnabled(), null, value.membershipId(), value.joinedAt()); }
    @Override public void close() { super.close();for(Dialog<?> dialog : List.copyOf(dialogs)) { dialog.setOnCloseRequest(null);dialog.close(); }classes = List.of(); }
}
