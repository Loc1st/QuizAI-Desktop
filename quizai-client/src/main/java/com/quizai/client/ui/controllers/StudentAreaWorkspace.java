package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
import static com.quizai.client.ui.components.StudentExperienceComponents.*;
abstract class StudentAreaWorkspace extends BorderPane implements AutoCloseable {
 protected final QuizApiClient client;protected final Runnable expired;protected boolean active=true;protected long epoch;
 protected final VBox body=new VBox(16);protected final Label notice=text("","ss-muted");
 private final Set<Dialog<?>> dialogs=new HashSet<>();
 StudentAreaWorkspace(QuizApiClient c,Runnable x){client=c;expired=x;style(this);setMinWidth(0);body.getStyleClass().add("ss-body-wrap");setCenter(scroll(body));body.widthProperty().addListener((p,o,n)->Platform.runLater(()->{if(active){body.requestLayout();requestLayout();}}));notice.managedProperty().bind(notice.textProperty().isNotEmpty());notice.visibleProperty().bind(notice.managedProperty());}
 protected <T>void receive(CompletableFuture<T> f,BiConsumer<T,Throwable> done){f.whenComplete((v,e)->Platform.runLater(()->{if(!active)return;if(e!=null&&LearningStudioModel.status(e)==401){expired.run();return;}done.accept(v,e);}));}
 protected static String error(Throwable e){return switch(LearningStudioModel.status(e)){case 400,422->"Dữ liệu chưa hợp lệ. Kiểm tra mã và thử lại.";case 403,404->"Lớp không khả dụng hoặc bạn không có quyền truy cập. Hãy làm mới.";case 409->"Trạng thái đã thay đổi. Đọc lại danh sách trước thao tác tiếp theo.";case 429->"Có quá nhiều yêu cầu. Chờ một lúc rồi thử lại.";default->"Chưa kết nối được máy chủ. Hãy đọc lại trạng thái trước khi gửi lại yêu cầu ghi.";};}
 protected Dialog<ButtonType> owned(String title,javafx.scene.Node n,String cta){var d=dialog(this,title,n,cta);dialogs.add(d);d.setOnHidden(e->dialogs.remove(d));return d;}
 @Override public void close(){active=false;epoch++;for(var d:List.copyOf(dialogs)){d.setOnCloseRequest(null);d.setResult(null);d.close();}dialogs.clear();body.getChildren().clear();}
}
