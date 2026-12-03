package com.quizai.client.ui.controllers;
import com.quizai.client.ui.navigation.*;
import com.quizai.common.api.QuizApiClient;
import javafx.fxml.FXML;
import javafx.scene.layout.BorderPane;
import java.util.function.Consumer;
/** Owns the route/lifecycle only; each workspace owns its session-local interaction state. */
public final class StudyController extends AsyncController {
    @FXML private BorderPane studyRoot;
    private StudentStudyWorkspace privateStudy;
    private LearningWorkspace learning;
    public boolean confirmLeave() {
        return (privateStudy==null||privateStudy.confirmLeave())&&(learning==null||learning.confirmLeave());
    }
    @Override public void close() {
        if(privateStudy!=null)privateStudy.close();
        if(learning!=null)learning.close();
        super.close();
    }
    public void configure(QuizApiClient api,Runnable expired,Screen screen) {
        configure(api,expired,new StudyRoute(screen),route->configure(api,expired,route,r->configure(api,expired,r.screen())));
    }
    public void configure(QuizApiClient api,Runnable expired,Screen screen,Consumer<Screen> navigate) {
        configure(api,expired,new StudyRoute(screen),route->navigate.accept(route.screen()));
    }
    public void configure(QuizApiClient api,Runnable expired,StudyRoute route,Consumer<StudyRoute> navigate) {
        configureApi(api,expired);
        if(privateStudy!=null) {
            privateStudy.close();
            privateStudy=null;
        }
        if(learning!=null) {
            learning.close();
            learning=null;
        }
        if(route.screen()==Screen.PRACTICE||route.screen()==Screen.QUIZZES) {
            privateStudy=new StudentStudyWorkspace(api,expired,route.screen(),screen->navigate.accept(new StudyRoute(screen)),route.quizId());
            studyRoot.setCenter(privateStudy);
            if(route.practiceSessionId()!=null)privateStudy.openSession(route.practiceSessionId());
        }
        else {
            learning=route.screen()==Screen.DOCUMENTS?new DocumentWorkspace(api,expired,navigate):new AiTutorWorkspace(api,expired,route,navigate);
            studyRoot.setCenter(learning);
            if(learning instanceof DocumentWorkspace documents&&route.documentId()!=null)documents.selectDocument(route.documentId());
        }
    }
}
