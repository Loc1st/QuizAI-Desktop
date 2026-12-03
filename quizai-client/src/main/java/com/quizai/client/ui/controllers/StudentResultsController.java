package com.quizai.client.ui.controllers;
import com.quizai.client.ui.navigation.*;
import com.quizai.common.api.QuizApiClient;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import java.util.UUID;
import java.util.function.Consumer;
public final class StudentResultsController implements AutoCloseable {
 @FXML private BorderPane resultsRoot;private StudentResultsWorkspace view;
 public void configure(QuizApiClient c,Runnable expired,Consumer<StudentRoute> navigate,Consumer<Boolean> guard,UUID assignment){configure(c,expired,navigate,guard,assignment,false);}
 public void configure(QuizApiClient c,Runnable expired,Consumer<StudentRoute> navigate,Consumer<Boolean> guard,UUID assignment,boolean practice){view=new StudentResultsWorkspace(c,expired,navigate,guard,assignment,practice);resultsRoot.setCenter(view);}
 @Override public void close(){if(view!=null)view.close();}
}
