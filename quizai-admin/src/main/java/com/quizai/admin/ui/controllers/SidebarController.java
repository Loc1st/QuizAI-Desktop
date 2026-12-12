package com.quizai.admin.ui.controllers;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import com.quizai.admin.ui.components.LineIcon;
import com.quizai.admin.ui.navigation.Screen;
import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;

public final class SidebarController {
    private Runnable onProfile=()->{};
    public void setOnProfile(Runnable handler){onProfile=handler;}
    @FXML private VBox sidebarRoot;
    @FXML private VBox sidebarNote;
    @FXML private VBox navigation;
    private final ToggleGroup group = new ToggleGroup();
    private final Map<Screen, ToggleButton> buttons = new EnumMap<>(Screen.class);
    private Consumer<Screen> onNavigate = screen -> { };

    @FXML
    private void initialize() {
 javafx.scene.control.Button account=new javafx.scene.control.Button("Hồ sơ cá nhân");account.setId("account-profile");account.setOnAction(e->onProfile.run());sidebarRoot.getChildren().add(account);
        for (Screen screen : new Screen[]{Screen.OVERVIEW, Screen.CLASSES, Screen.BANK, Screen.QUIZZES, Screen.ASSIGN, Screen.RESULTS, Screen.SUMMARY}) {
            if(screen==Screen.CLASSES||screen==Screen.RESULTS){javafx.scene.control.Label heading=new javafx.scene.control.Label(screen==Screen.CLASSES?"GIẢNG DẠY":"THEO DÕI");heading.getStyleClass().add("caption");navigation.getChildren().add(heading);}
            ToggleButton button = new ToggleButton(screen==Screen.QUIZZES?"Tạo bộ đề":screen.title());
            button.setId("nav-" + screen.name().toLowerCase(java.util.Locale.ROOT));
            button.setGraphic(icon(screen.icon()));
            button.setToggleGroup(group);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setMinHeight(44);
            button.setWrapText(true);
            if (screen == Screen.LATE) { button.setDisable(true); button.setTooltip(new javafx.scene.control.Tooltip("Đã hoãn theo CR-001")); }
            button.getStyleClass().add("nav-item");
            button.setOnAction(event -> onNavigate.accept(screen));
            buttons.put(screen, button);
            navigation.getChildren().add(button);
        }
        sidebarRoot.heightProperty().addListener((property, oldHeight, newHeight) -> adaptToHeight(newHeight.doubleValue()));
        adaptToHeight(sidebarRoot.getHeight());
    }

    private void adaptToHeight(double height) {
        boolean compact = height < 740;
        sidebarRoot.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("compact"), compact);
        sidebarRoot.setSpacing(compact ? 14 : 22);
        navigation.setSpacing(compact ? 4 : 6);
        sidebarNote.setVisible(!compact);
        sidebarNote.setManaged(!compact);
        buttons.values().forEach(button -> button.setMinHeight(compact ? 40 : 44));
    }

    private LineIcon icon(String kind) {
        LineIcon icon = new LineIcon();
        icon.setKind(kind);
        return icon;
    }

    public void accountUser(com.quizai.common.api.ApiModels.User user){account(user.label()+"\n"+(user.username()==null?user.email():"@"+user.username())+" · Giảng viên");}
    public void account(String label){((javafx.scene.control.Button)sidebarRoot.lookup("#account-profile")).setText(label+" · Hồ sơ");}
    public void setOnNavigate(Consumer<Screen> handler) { onNavigate = handler; }
    public void select(Screen screen) { group.selectToggle(buttons.get(screen)); }
    public void setSignedIn(boolean value) { navigation.setDisable(!value); }
}
