package com.quizai.admin.ui.components;

import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.CatalogItem;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/** Native shared-catalog creation, including resumable subject-created / chapter-failed state. */
public final class CatalogDialogs {
    private CatalogDialogs(){}
    public static void show(Window owner,V2ApiClient api,CatalogItem subject,Runnable expired,BiConsumer<CatalogItem,CatalogItem> accept){
        boolean chapter=subject!=null;
        Dialog<Void> dialog=new Dialog<>();dialog.initOwner(owner);dialog.setTitle(chapter?"Thêm chương / chuyên đề":"Tạo môn học mới");
        DialogPane pane=dialog.getDialogPane();pane.getStyleClass().addAll("qa-design","quiz-catalog-dialog");pane.getStylesheets().add(CatalogDialogs.class.getResource("/css/quizai-design.css").toExternalForm());
        TextField name=new TextField(),first=new TextField();name.setPromptText(chapter?"Tên chương / chuyên đề":"Tên môn học");first.setPromptText("Chương đầu tiên (không bắt buộc)");
        CheckBox general=new CheckBox("Tạo chương Kiến thức chung");
        general.setOnAction(e->{first.setDisable(general.isSelected());});
        Label error=new Label(),context=new Label(chapter?"Môn học: "+subject.name():"Danh mục dùng chung. Tên đã tồn tại sẽ được tái sử dụng.");context.setWrapText(true);context.getStyleClass().add("qa-secondary");error.setWrapText(true);error.getStyleClass().add("qa-error");
        ProgressIndicator loading=new ProgressIndicator();loading.setMaxSize(24,24);loading.setVisible(false);loading.managedProperty().bind(loading.visibleProperty());
        VBox content=new VBox(12,context,new Label(chapter?"Tên chương *":"Tên môn học *"),name);
        if(chapter){Button quick=new Button("Kiến thức chung");quick.getStyleClass().add("qa-button");quick.setOnAction(e->name.setText("Kiến thức chung"));content.getChildren().add(quick);}
        else content.getChildren().addAll(new Label("Chương đầu tiên"),first,general);
        content.getChildren().addAll(error,loading);ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);scroll.setPrefViewportHeight(chapter?240:360);pane.setContent(scroll);pane.setPrefWidth(480);
        pane.getButtonTypes().setAll(ButtonType.CANCEL,ButtonType.OK);Button submit=(Button)pane.lookupButton(ButtonType.OK),cancel=(Button)pane.lookupButton(ButtonType.CANCEL);submit.setText("Tạo và chọn");cancel.setText("Hủy");submit.getStyleClass().add("qa-primary");
        boolean[] pending={false};CatalogItem[] acknowledged={subject};
        dialog.setOnCloseRequest(e->{if(pending[0])e.consume();});
        submit.addEventFilter(javafx.event.ActionEvent.ACTION,event->{
            event.consume();if(pending[0])return;
            String value=name.getText().strip(),chapterName=chapter?value:general.isSelected()?"Kiến thức chung":first.getText().strip();
            if(value.isEmpty()||value.length()>200||chapterName.length()>200){error.setText("Nhập tên từ 1 đến 200 ký tự.");name.requestFocus();return;}
            pending[0]=true;submit.setDisable(true);cancel.setDisable(true);content.setDisable(true);loading.setVisible(true);error.setText("");
            CompletableFuture<CatalogItem> parent=acknowledged[0]!=null?CompletableFuture.completedFuture(acknowledged[0]):api.subjects().thenCompose(values->existing(values,value).map(CompletableFuture::completedFuture).orElseGet(()->api.createSubject(CatalogSelection.code(value),value)));
            parent.thenCompose(created->{acknowledged[0]=created;
                if(!chapter&&chapterName.isEmpty())return CompletableFuture.completedFuture(new Selection(created,null));
                return api.topics(created.id()).thenCompose(values->existing(values,chapterName).map(CompletableFuture::completedFuture).orElseGet(()->api.createTopic(created.id(),CatalogSelection.code(chapterName),chapterName))).thenApply(topic->new Selection(created,topic));
            }).whenComplete((result,failure)->Platform.runLater(()->{
                pending[0]=false;submit.setDisable(false);cancel.setDisable(false);content.setDisable(false);first.setDisable(general.isSelected());loading.setVisible(false);
                if(failure==null){accept.accept(result.subject(),result.topic());dialog.close();return;}
                Throwable cause=failure;while(cause.getCause()!=null)cause=cause.getCause();
                if(cause instanceof ApiException a&&a.status()==401){dialog.close();expired.run();return;}
                if(!chapter&&acknowledged[0]!=null){name.setDisable(true);accept.accept(acknowledged[0],null);error.setText("Môn đã được lưu và chọn. Chưa tạo được chương; thử lại tại đây hoặc thêm chương sau. Không tạo lại môn.");}
                else error.setText("Chưa lưu được danh mục. Kiểm tra kết nối hoặc tên/mã đã tồn tại rồi thử lại; không gửi lại tự động.");
            }));
        });dialog.setOnShown(e->name.requestFocus());dialog.show();
    }
    private record Selection(CatalogItem subject,CatalogItem topic){}
    private static Optional<CatalogItem> existing(List<CatalogItem> items,String name){return items.stream().filter(c->c.name().strip().equalsIgnoreCase(name)).findFirst();}
}
