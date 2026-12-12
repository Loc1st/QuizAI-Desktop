package com.quizai.admin;

import com.quizai.admin.ui.navigation.ViewLoader;
import javafx.application.Application;
import javafx.stage.Stage;

public class QuizAIAdminApplication extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        stage.setTitle("QuizAI Desktop - Teacher Admin");
        var shell=ViewLoader.load("/fxml/shell.fxml");
        var scene=new javafx.scene.Scene(shell.root(),1280,800);
        scene.getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        stage.setScene(scene);
        stage.setOnCloseRequest(event->{if(!((com.quizai.admin.ui.controllers.ShellController)shell.controller()).confirmLeave())event.consume();});
        stage.setMinWidth(1024);
        stage.setMinHeight(700);
        stage.show();
        System.out.println("QUIZAI_DESKTOP_READY Teacher");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
