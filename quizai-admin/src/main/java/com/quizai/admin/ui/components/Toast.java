package com.quizai.admin.ui.components;

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/** Brief, nonmodal feedback anchored to the top right of the current window. */
public final class Toast {
    public enum Kind { SUCCESS, ERROR, WARNING, INFO }
    private static final Object KEY = new Object();
    private Toast() { }

    public static void show(Node host, String message, Kind kind) {
        if (host == null || host.getScene() == null || host.getScene().getWindow() == null) return;
        Window owner = host.getScene().getWindow();
        if (!owner.isShowing()) return;
        Object previous = owner.getProperties().remove(KEY);
        if (previous instanceof Popup popup) popup.hide();
        Label label = new Label(message);
        label.setWrapText(true);
        label.setMaxWidth(320);
        label.setId("toast-message");
        label.setStyle("-fx-text-fill: white; -fx-font-size: 14px;");
        VBox content = new VBox(label);
        Label heading=new Label(switch(kind){case SUCCESS->"Thành công";case ERROR->"Không thể hoàn tất";case WARNING->"Cần lưu ý";case INFO->"Thông tin";});heading.setStyle("-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:15px;");content.getChildren().addFirst(heading);
        javafx.scene.shape.SVGPath icon=new javafx.scene.shape.SVGPath();icon.setContent(kind==Kind.SUCCESS?"M2 9 L7 14 L17 3":"M9 1 L17 16 L1 16 Z M9 6 L9 10 M9 13 L9 14");icon.setFill(javafx.scene.paint.Color.TRANSPARENT);icon.setStroke(javafx.scene.paint.Color.WHITE);icon.setStrokeWidth(1.7);heading.setGraphic(icon);
        content.setPadding(new Insets(14, 18, 14, 18));
        String color = switch (kind) { case SUCCESS -> "#176b4a"; case ERROR -> "#a52a35"; case WARNING -> "#865212"; case INFO -> "#254a7a"; };
        content.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian,rgba(0,0,0,0.2),12,0,0,3);");
        Popup popup = new Popup();
        javafx.scene.control.Button close=new javafx.scene.control.Button("Đóng");close.setAccessibleText("Đóng thông báo");close.setOnAction(e->popup.hide());content.getChildren().add(close);
        close.setStyle("-fx-text-fill:white;-fx-background-color:transparent;-fx-border-color:rgba(255,255,255,0.65);-fx-border-radius:6;-fx-background-radius:6;-fx-padding:5 10;");
        popup.getContent().add(content);
        popup.setAutoFix(true);
        javafx.beans.value.ChangeListener<Number> position=(p,o,n)->{popup.setX(owner.getX()+owner.getWidth()-popup.getWidth()-24);popup.setY(owner.getY()+48);};
        owner.xProperty().addListener(position);owner.yProperty().addListener(position);owner.widthProperty().addListener(position);
        popup.setOnHidden(event -> {owner.getProperties().remove(KEY, popup);owner.xProperty().removeListener(position);owner.yProperty().removeListener(position);owner.widthProperty().removeListener(position);});
        owner.getProperties().put(KEY, popup);
        popup.show(owner);
        javafx.animation.FadeTransition fade=new javafx.animation.FadeTransition(Duration.millis(120),content);fade.setFromValue(0);fade.setToValue(1);fade.play();
        popup.setX(owner.getX() + owner.getWidth() - popup.getWidth() - 24);
        popup.setY(owner.getY() + 48);
        PauseTransition expiry = new PauseTransition(Duration.seconds(kind == Kind.ERROR ? 7 : 5));
        expiry.setOnFinished(event -> popup.hide());
        expiry.play();
    }
}
