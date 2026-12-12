package com.quizai.client.ui.controllers;

import com.quizai.client.ui.navigation.Screen;
import com.quizai.client.ui.navigation.StudyRoute;
import com.quizai.client.ui.navigation.StudentRoute;
import com.quizai.client.ui.navigation.ViewLoader;
import com.quizai.common.api.QuizApiClient;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public final class ShellController {
    @FXML private SidebarController sidebarController;
    @FXML private Label pageTitle;
    @FXML private Label accountTopbar;
    @FXML private Button sidebarToggle;
    private Alert navigationAlert;
    @FXML private StackPane contentHost;
    private final QuizApiClient api=QuizApiClient.configured("STUDENT");
    private Object current;
    @FXML private javafx.scene.Node sidebar; @FXML private javafx.scene.Node businessTopbar;
    private void chrome(boolean signed){sidebar.setVisible(signed);sidebar.setManaged(signed);businessTopbar.setVisible(signed);businessTopbar.setManaged(signed);}
    private void profile(){if(api.currentUser()==null){showAuth();return;}if(current instanceof ExamController e&&!e.confirmDiscard())return;if(current instanceof StudyController s&&!s.confirmLeave())return;if(current instanceof AccountWorkspace a&&!a.confirmLeave())return; closeView();var account=new AccountWorkspace(api,this::showAuth,this::refreshAccount,()->assignedExamActive);current=account;javafx.scene.control.ScrollPane scroll=new javafx.scene.control.ScrollPane(account);scroll.setFitToWidth(true);contentHost.getChildren().setAll(scroll);pageTitle.setText("Hồ sơ cá nhân");}
    private void refreshAccount(){if(api.currentUser()!=null){accountTopbar.setText(api.currentUser().label());sidebarController.accountUser(api.currentUser());}}

    private boolean assignedExamActive;
    private Screen currentScreen;
    private StudentRoute destination;
    public void navigate(StudentRoute route){destination=route;try{navigate(new StudyRoute(route.screen(),null,null,route.practiceSessionId()));}finally{destination=null;}}
    private void restoreSelection(){if(currentScreen!=null)sidebarController.select(currentScreen);}

    @FXML private void initialize(){sidebarController.setOnNavigate(this::navigate);sidebarController.setOnProfile(this::profile);sidebarController.setOnLogout(this::logout);sidebarController.collapsedProperty().addListener((p,o,n)->updateCollapse());updateCollapse();showAuth();}
    @FXML private void toggleSidebar(){sidebarController.toggleCollapsed();}
    private void updateCollapse(){boolean small=sidebarController.collapsedProperty().get();var icon=new com.quizai.client.ui.components.LineIcon();icon.setKind(small?"expand":"collapse");sidebarToggle.setGraphic(icon);String title=small?"Mở rộng thanh điều hướng":"Thu gọn thanh điều hướng";sidebarToggle.setTooltip(new Tooltip(title));sidebarToggle.setAccessibleText(title);}
    private void showAuth(){chrome(false);accountTopbar.setText("");
        closeView();assignedExamActive=false;currentScreen=null;sidebarController.select(null);sidebarController.account(null);if(navigationAlert!=null){navigationAlert.close();navigationAlert=null;}
        try{
            ViewLoader.LoadedView view=ViewLoader.load("/fxml/auth.fxml");current=view.controller();
            ((AuthController)current).configure(api,()->navigate(Screen.OVERVIEW));contentHost.getChildren().setAll(view.root());
            pageTitle.setText("Đăng nhập / Đăng ký");sidebarController.setSignedIn(false);
        }catch(IOException error){throw new IllegalStateException("Cannot load authentication",error);}
    }
    public void navigate(Screen screen){navigate(new StudyRoute(screen));}
    public void navigate(StudyRoute route){
        Screen screen=route.screen();if(current instanceof AccountWorkspace a&&!a.confirmLeave())return;
        if(api.currentUser()==null){showAuth();return;}
        restoreSelection();
        if(current instanceof ExamController exam&&!exam.confirmDiscard()){restoreSelection();return;}
        if(current instanceof StudyController study&&!study.confirmLeave()){restoreSelection();return;}
        if(assignedExamActive&&(screen==Screen.TUTOR||screen==Screen.PRACTICE||screen==Screen.QUIZZES||screen==Screen.DOCUMENTS)){
            restoreSelection();Alert alert=new Alert(Alert.AlertType.INFORMATION,"Hỗ trợ AI không khả dụng trong khi có lượt kiểm tra đang làm. Quay lại Bài kiểm tra để hoàn tất hoặc đọc lại trạng thái.");alert.initOwner(contentHost.getScene().getWindow());alert.setTitle("Đang có bài kiểm tra");alert.setHeaderText("Hoàn tất lượt kiểm tra trước");alert.getDialogPane().getStyleClass().addAll("theme-light","qa-study");alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());navigationAlert=alert;alert.showAndWait();navigationAlert=null;restoreSelection();return;
        }
        closeView();
        try{
            ViewLoader.LoadedView view;
            if(screen==Screen.CLASSES){view=ViewLoader.load("/fxml/classes.fxml");((ClassesController)view.controller()).configure(api,this::showAuth,this::navigate);}
            else if(screen==Screen.RESULTS){view=ViewLoader.load("/fxml/results.fxml");((StudentResultsController)view.controller()).configure(api,this::showAuth,this::navigate,v->assignedExamActive=v,destination==null?null:destination.assignmentId(),destination!=null&&destination.resultsTab()==StudentRoute.ResultsTab.SELF_STUDY);}
            else if(screen==Screen.OVERVIEW){view=ViewLoader.load("/fxml/overview.fxml");((OverviewController)view.controller()).configure(api,this::showAuth,this::navigate,this::navigate,v->assignedExamActive=v);}
            else if(screen==Screen.EXAMS){
                view=ViewLoader.load("/fxml/exams.fxml");((ExamController)view.controller()).configure(api,this::showAuth,value->assignedExamActive=value,false);
                if(screen==Screen.EXAMS&&destination!=null)((ExamController)view.controller()).context(destination.assignmentId(),destination.classId(),destination.attemptId());
            }else{
                view=ViewLoader.load("/fxml/study.fxml");((StudyController)view.controller()).configure(api,this::showAuth,route,this::navigate);
            }
            chrome(true);currentScreen=screen;current=view.controller();contentHost.getChildren().setAll(view.root());sidebarController.select(screen);sidebarController.setSignedIn(true);
            pageTitle.setText(screen.title());refreshAccount();
        }catch(IOException error){throw new IllegalStateException("Cannot load destination: "+screen,error);}
    }
    @FXML private void logout(){if(current instanceof AccountWorkspace a&&!a.confirmLeave())return;if(current instanceof ExamController exam&&!exam.confirmDiscard()){restoreSelection();return;}
        if(current instanceof StudyController study&&!study.confirmLeave()){restoreSelection();return;}api.logout();assignedExamActive=false;showAuth();}
    private void closeView(){if(current instanceof AccountWorkspace a)a.close();if(current instanceof AuthController auth)auth.deactivate();else if(current instanceof ClassesController classes)classes.deactivate();else if(current instanceof ExamController exam)exam.close();else if(current instanceof OverviewController overview)overview.close();else if(current instanceof StudentResultsController results)results.close();else if(current instanceof AsyncController controller)controller.close();current=null;}
}
