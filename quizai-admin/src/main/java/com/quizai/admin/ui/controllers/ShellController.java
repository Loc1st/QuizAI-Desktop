package com.quizai.admin.ui.controllers;

import com.quizai.admin.ui.navigation.Screen;
import com.quizai.admin.ui.navigation.ViewLoader;
import com.quizai.common.api.QuizApiClient;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.UUID;

public final class ShellController {
    @FXML private SidebarController sidebarController;
    @FXML private Label pageTitle;
    @FXML private Label sessionLabel;
    @FXML private Button logoutButton;
    @FXML private StackPane contentHost;
    private final QuizApiClient api=QuizApiClient.configured("TEACHER");
    private Object current;
    @FXML private javafx.scene.Node sidebar; @FXML private javafx.scene.Node businessTopbar;
    private void chrome(boolean signed){sidebar.setVisible(signed);sidebar.setManaged(signed);businessTopbar.setVisible(signed);businessTopbar.setManaged(signed);}
    private void profile(){if(api.currentUser()==null){showAuth();return;}if(!confirmLeave())return; closeView();var account=new AccountWorkspace(api,this::showAuth,this::refreshAccount,()->false);current=account;javafx.scene.control.ScrollPane scroll=new javafx.scene.control.ScrollPane(account);scroll.setFitToWidth(true);contentHost.getChildren().setAll(scroll);pageTitle.setText("Hồ sơ cá nhân");}
    private void refreshAccount(){if(api.currentUser()!=null){sessionLabel.setText(api.currentUser().label());sidebarController.accountUser(api.currentUser());}}

    private UUID assignmentQuizId;
    private UUID overviewClassId,overviewAssignmentId;
    private com.quizai.common.api.ApiModels.Question bankQuestion;
    private boolean newBankQuestion;
    private Screen currentScreen;
    public boolean confirmLeave(){if(current instanceof AccountWorkspace a)return a.confirmLeave();
        if(current instanceof QuizBuilderController builder)return builder.confirmLeave();
        if(current instanceof TeacherWorkspaceController teacher)return teacher.confirmLeave();
        return !(current instanceof QuestionBankController bank)||bank.confirmLeave();
    }

    @FXML private void initialize(){sidebarController.setOnNavigate(this::navigate);sidebarController.setOnProfile(this::profile);showAuth();}
    private void showAuth(){chrome(false);
        closeView();
        try{
            ViewLoader.LoadedView view=ViewLoader.load("/fxml/auth.fxml");current=view.controller();
            ((AuthController)current).configure(api,()->navigate(Screen.OVERVIEW));contentHost.getChildren().setAll(view.root());
            pageTitle.setText("Đăng nhập / Đăng ký");sessionLabel.setText("Chưa đăng nhập");logoutButton.setVisible(false);logoutButton.setManaged(false);sidebarController.setSignedIn(false);
        }catch(IOException error){throw new IllegalStateException("Cannot load authentication",error);}
    }
    public void navigate(Screen screen){
        if(screen==Screen.REVIEW)screen=Screen.BANK;
        if(!confirmLeave()){if(currentScreen!=null)sidebarController.select(currentScreen);return;}
        if(api.currentUser()==null){showAuth();return;}closeView();
        try{
            ViewLoader.LoadedView view=ViewLoader.load(screen==Screen.QUIZZES?"/fxml/quiz-builder.fxml":screen==Screen.BANK?"/fxml/bank-browse.fxml":screen==Screen.CLASSES?"/fxml/class-management.fxml":"/fxml/workspace.fxml");current=view.controller();
            if(current instanceof QuizBuilderController builder)builder.configure(api,this::showAuth,id->{assignmentQuizId=id;navigate(Screen.ASSIGN);},bankQuestion,newBankQuestion);
            else if(current instanceof QuestionBankController bank)bank.configure(api,this::showAuth);
            else if(current instanceof BankBrowseController bank)bank.configure(api,this::showAuth,q->{bankQuestion=q;newBankQuestion=q==null;navigate(Screen.QUIZZES);bankQuestion=null;newBankQuestion=false;});
            else if(current instanceof ClassManagementController classes)classes.configure(api,this::showAuth);
            else {
                TeacherWorkspaceController teacher=(TeacherWorkspaceController)current;
                teacher.setAssignmentQuizId(assignmentQuizId);
                teacher.setAnalyticsContext(overviewClassId,overviewAssignmentId);overviewClassId=null;overviewAssignmentId=null;
                teacher.setOverviewNavigation((destination,classId,assignmentId)->{overviewClassId=classId;overviewAssignmentId=assignmentId;navigate(destination);});
                teacher.configure(api,this::showAuth,screen,this::navigate);
                assignmentQuizId=null;
            }
            chrome(true);refreshAccount();currentScreen=screen;
            contentHost.getChildren().setAll(view.root());sidebarController.select(screen);sidebarController.setSignedIn(true);
            pageTitle.setText((screen==Screen.OVERVIEW||screen==Screen.BANK||screen==Screen.ASSIGN||screen==Screen.RESULTS||screen==Screen.SUMMARY)?"Giảng dạy":screen.title());sessionLabel.setText(api.currentUser().email());logoutButton.setVisible(true);logoutButton.setManaged(true);
        }catch(IOException error){throw new IllegalStateException("Cannot load destination: "+screen,error);}
    }
    @FXML private void logout(){if(confirmLeave()){api.logout();showAuth();}}
    private void closeView(){if(current instanceof AccountWorkspace a)a.close();if(current instanceof AuthController auth)auth.deactivate();else if(current instanceof AsyncController controller)controller.close();current=null;}
}
