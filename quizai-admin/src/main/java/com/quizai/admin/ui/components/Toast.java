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
    public enum Kind { SUCCESS, ERROR, INFO }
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
        content.setPadding(new Insets(14, 18, 14, 18));
        content.setMouseTransparent(true);
        String color = switch (kind) { case SUCCESS -> "#176b4a"; case ERROR -> "#a52a35"; case INFO -> "#254a7a"; };
        content.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10; -fx-effect: dropshadow(gaussian,rgba(0,0,0,0.2),12,0,0,3);");
        Popup popup = new Popup();
        popup.getContent().add(content);
        popup.setAutoFix(true);
        popup.setOnHidden(event -> owner.getProperties().remove(KEY, popup));
        owner.getProperties().put(KEY, popup);
        popup.show(owner);
        popup.setX(owner.getX() + owner.getWidth() - popup.getWidth() - 24);
        popup.setY(owner.getY() + 48);
        PauseTransition expiry = new PauseTransition(Duration.seconds(kind == Kind.ERROR ? 7 : 5));
        expiry.setOnFinished(event -> popup.hide());
        expiry.play();
    }
}
