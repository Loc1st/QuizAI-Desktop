package com.quizai.client.ui.controllers;

import com.quizai.client.ui.components.LineIcon;
import com.quizai.client.ui.navigation.Screen;
import javafx.beans.property.*;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.function.Consumer;

/** Global navigation only. Collapse never asks the shell to load a workspace. */
public final class SidebarController {
    @FXML private Label accountName;
    public void accountUser(com.quizai.common.api.ApiModels.User user){account(user.label());accountName.setText(user.label());accountEmail.setText(user.username()==null?user.email():"@"+user.username());}
    private Runnable onProfile=()->{};
    public void setOnProfile(Runnable handler){onProfile=handler;}
    @FXML private VBox sidebarRoot,navigation,sidebarNote,brandText,profileText;
    @FXML private HBox brand,profile;
    @FXML private Label accountEmail,avatar;
    @FXML private Button studentLogout;
    private final ToggleGroup group=new ToggleGroup();
    private final Map<Screen,ToggleButton> buttons=new EnumMap<>(Screen.class);
    private final List<Label> groupLabels=new ArrayList<>();
    private final BooleanProperty collapsed=new SimpleBooleanProperty(false);
    private Consumer<Screen> onNavigate=s->{};
    private Runnable onLogout=()->{};

    @FXML private void initialize(){profile.setFocusTraversable(true);profile.setAccessibleText("Hồ sơ cá nhân");profile.setOnMouseClicked(e->onProfile.run());profile.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER||e.getCode()==javafx.scene.input.KeyCode.SPACE)onProfile.run();});
        addGroup("TỔNG QUAN",Screen.OVERVIEW);
        addGroup("KHÔNG GIAN TỰ HỌC",Screen.PRACTICE,Screen.QUIZZES,Screen.DOCUMENTS,Screen.TUTOR);
        addGroup("LỚP HỌC & KIỂM TRA",Screen.CLASSES,Screen.EXAMS);
        addGroup("THEO DÕI TIẾN ĐỘ",Screen.RESULTS);
        studentLogout.setId("student-logout");
        studentLogout.setGraphic(icon("logout"));
        studentLogout.setAccessibleText("Đăng xuất");
        studentLogout.setTooltip(new Tooltip("Đăng xuất"));
        studentLogout.setOnAction(e->onLogout.run());
        collapsed.addListener((p,o,n)->arrange());
        sidebarRoot.heightProperty().addListener((p,o,n)->arrange());
        arrange();
    }
    private void addGroup(String title,Screen... screens){
        Label heading=new Label(title);heading.getStyleClass().add("student-nav-group");groupLabels.add(heading);
        VBox section=new VBox(4,heading);section.getStyleClass().add("student-nav-section");
        for(Screen screen:screens){
            ToggleButton button=new ToggleButton(screen.title(),icon(screen.icon()));
            button.setId("nav-"+screen.name().toLowerCase(Locale.ROOT));
            button.setToggleGroup(group);button.setMaxWidth(Double.MAX_VALUE);button.setMinHeight(42);
            button.setWrapText(false);button.setAccessibleText(screen.title());button.setAccessibleRole(AccessibleRole.TOGGLE_BUTTON);
            button.setTooltip(new Tooltip(screen.title()));button.getStyleClass().add("student-nav-item");
            button.setOnAction(e->onNavigate.accept(screen));buttons.put(screen,button);section.getChildren().add(button);
        }
        navigation.getChildren().add(section);
    }
    private void arrange(){
        boolean shortWindow=sidebarRoot.getHeight()<740;sidebarRoot.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("short"),shortWindow);navigation.setSpacing(shortWindow?6:12);navigation.getChildren().forEach(n->{if(n instanceof VBox section)section.setSpacing(shortWindow?3:4);});
        boolean small=collapsed.get();double width=small?72:248;
        sidebarRoot.setMinWidth(width);sidebarRoot.setPrefWidth(width);sidebarRoot.setMaxWidth(width);
        sidebarRoot.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("collapsed"),small);
        brandText.setVisible(!small);brandText.setManaged(!small);profileText.setVisible(!small);profileText.setManaged(!small);
        groupLabels.forEach(l->{l.setVisible(!small);l.setManaged(!small);});
        boolean note=!small&&sidebarRoot.getHeight()>=920;sidebarNote.setVisible(note);sidebarNote.setManaged(note);
        buttons.forEach((screen,button)->{button.setText(small?"":screen.title());button.setAlignment(small?Pos.CENTER:Pos.CENTER_LEFT);});
        brand.setAlignment(small?Pos.CENTER:Pos.CENTER_LEFT);profile.setAlignment(small?Pos.CENTER:Pos.CENTER_LEFT);
        studentLogout.setText(small?"":"Đăng xuất");studentLogout.setAlignment(small?Pos.CENTER:Pos.CENTER_LEFT);
    }
    public void toggleCollapsed(){collapsed.set(!collapsed.get());}
    public ReadOnlyBooleanProperty collapsedProperty(){return collapsed;}
    public void setOnNavigate(Consumer<Screen> handler){onNavigate=handler;}
    public void setOnLogout(Runnable handler){onLogout=handler;}
    public void select(Screen screen){group.selectToggle(screen==null?null:buttons.get(screen));}
    public void setSignedIn(boolean value){navigation.setDisable(!value);studentLogout.setVisible(value);studentLogout.setManaged(value);}
    public void account(String email){
        if(accountName!=null)accountName.setText(email==null?"":email);String value=email==null?"Chưa đăng nhập":email;
        accountEmail.setText(value);accountEmail.setTooltip(new Tooltip(value));
        avatar.setText(email==null?"Q":new String(Character.toChars(Character.toUpperCase(email.codePointAt(0)))));
        avatar.setTooltip(new Tooltip(value));
    }
    private static LineIcon icon(String kind){LineIcon i=new LineIcon();i.setKind(kind);return i;}
}
