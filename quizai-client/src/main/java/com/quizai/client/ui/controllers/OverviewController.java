package com.quizai.client.ui.controllers;
import com.quizai.client.ui.navigation.*;
import com.quizai.common.api.QuizApiClient;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import java.util.function.Consumer;
/** Lifecycle adapter; all overview data is loaded through existing owner-scoped API clients. */
public final class OverviewController implements AutoCloseable {
 @FXML private BorderPane overviewRoot;private StudentOverviewWorkspace view;
 public void configure(QuizApiClient api,Runnable expired,Consumer<StudyRoute> study,Consumer<StudentRoute> student,Consumer<Boolean> examState){view=new StudentOverviewWorkspace(api,expired,study,student,examState);overviewRoot.setCenter(view);}
 @Override public void close(){if(view!=null)view.close();}
}
