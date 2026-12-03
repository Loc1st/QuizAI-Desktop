package com.quizai.client.ui.controllers;
import com.quizai.common.api.QuizApiClient;
import com.quizai.client.ui.navigation.*;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import java.util.function.Consumer;
public final class ClassesController {
 @FXML private BorderPane classesRoot;private StudentClassesWorkspace view;
 public void configure(QuizApiClient api,Runnable expired){configure(api,expired,r->{});}
 public void configure(QuizApiClient api,Runnable expired,Consumer<StudentRoute> navigate){view=new StudentClassesWorkspace(api,expired,navigate);classesRoot.setCenter(view);}
 public void deactivate(){if(view!=null)view.close();}
}
