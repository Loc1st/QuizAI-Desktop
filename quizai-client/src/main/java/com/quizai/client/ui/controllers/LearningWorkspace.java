package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
abstract class LearningWorkspace extends BorderPane implements AutoCloseable {
    protected final StudyApiClient api;
    protected boolean active=true;
    private final java.util.Set<Dialog<ButtonType>> dialogs=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final Runnable expired;
    LearningWorkspace(QuizApiClient client,Runnable expired) {
        this.api=client.study();
        this.expired=expired;
        getStyleClass().addAll("qa-study","learning-studio");
        getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());
        getStylesheets().add(getClass().getResource("/css/learning-studio.css").toExternalForm());
        setMinWidth(0);
    }
    protected <T>void receive(CompletableFuture<T> future,BiConsumer<T,Throwable> done) {
        future.whenComplete((v,e)->Platform.runLater(()-> {
            if(!active)return;
            if(e!=null&&LearningStudioModel.status(e)==401) {
                expired.run();
                return;
            }
            done.accept(v,e);
        }));
    }
    protected Dialog<ButtonType> dialog(String title) {
        Dialog<ButtonType>d=new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(title);
        d.initOwner(getScene().getWindow());
        d.getDialogPane().getStyleClass().addAll("theme-light","qa-study","learning-studio");
        d.getDialogPane().getStylesheets().addAll(getStylesheets());
        d.getDialogPane().setPrefWidth(580);
        dialogs.add(d);
        d.setOnHidden(e->dialogs.remove(d));
        return d;
    }
    protected boolean confirm(String title,String copy) {
        Dialog<ButtonType>d=dialog(title);
        d.getDialogPane().setContent(text(copy,"ss-body"));
        ButtonType yes=new ButtonType("Tiếp tục",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().setAll(new ButtonType("Ở lại",ButtonBar.ButtonData.CANCEL_CLOSE),yes);
        return d.showAndWait().orElse(null)==yes;
    }
    public abstract boolean confirmLeave();
    @Override public void close() {
        active=false;
        for(var d:java.util.List.copyOf(dialogs)) {
            d.setOnCloseRequest(null);
            clearInputs(d.getDialogPane());
            d.setResult(ButtonType.CANCEL);
            d.close();
        }
        dialogs.clear();
    }
    private void clearInputs(javafx.scene.Node n) {
        if(n instanceof TextInputControl c)c.clear();
        if(n instanceof javafx.scene.Parent p)for(var child:p.getChildrenUnmodifiable())clearInputs(child);
    }
}
