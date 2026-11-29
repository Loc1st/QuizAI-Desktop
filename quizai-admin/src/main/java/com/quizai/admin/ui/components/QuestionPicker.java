package com.quizai.admin.ui.components;

import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import com.quizai.admin.ui.controllers.BankBrowseModel;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.Consumer;

/** Secondary picker. Only approved owner questions can be selected; catalog is shared. */
public final class QuestionPicker extends VBox {
    private final V2ApiClient api;
    private final Runnable expired;
    private final Consumer<List<Question>> accept;
    private final ComboBox<CatalogItem> subject=new ComboBox<>();
    private final ComboBox<String> difficulty=new ComboBox<>();
    private final TextField search=new TextField();
    private final VBox chapters=new VBox(6),rows=new VBox(8);
    private final Label message=new Label("Đang tải…"),count=new Label();
    private final LinkedHashMap<UUID,Question> selected=new LinkedHashMap<>();
    private final Set<UUID> topicIds=new HashSet<>();
    private List<Question> questions=List.of();
    private long epoch;
    public QuestionPicker(V2ApiClient api,Runnable expired,Consumer<List<Question>> accept) {
        super(10);this.api=api;this.expired=expired;this.accept=accept;
        subject.setPromptText("Chọn môn học");subject.setConverter(new StringConverter<>(){public String toString(CatalogItem c){return c==null?"":c.name();}public CatalogItem fromString(String s){return null;}});
        difficulty.getItems().setAll("Tất cả độ khó","Dễ","Trung bình","Khó");difficulty.getSelectionModel().selectFirst();search.setPromptText("Tìm câu hỏi đã duyệt");
        Button all=new Button("Chọn tất cả kết quả lọc"),done=new Button("Dùng các câu đã chọn");
        all.setOnAction(e->{List<Question> visible=visible();if(visible.isEmpty())return;Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Chọn "+visible.size()+" câu hỏi trong kết quả lọc?",ButtonType.CANCEL,ButtonType.OK);if(a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){for(Question q:visible)if(selected.size()<200)selected.put(q.versionId(),q);render();}});
        done.setOnAction(e->{if(selected.isEmpty()){message.setText("Chọn ít nhất một câu hỏi.");return;}accept.accept(List.copyOf(selected.values()));});
        getChildren().setAll(message,subject,chapters,difficulty,search,count,all,rows,done);
        subject.valueProperty().addListener((p,o,n)->loadChapters());difficulty.setOnAction(e->render());search.textProperty().addListener((p,o,n)->render());
        setDisable(true);api.subjects().thenCombine(api.questions(null),(s,q)->{questions=q;return s;}).whenComplete((s,error)->Platform.runLater(()->{if(getScene()==null)return;setDisable(false);if(error!=null){failure(error);return;}subject.getItems().setAll(s);message.setText("Chọn môn, một hoặc nhiều chương. Tối đa 200 câu đã duyệt.");render();}));
    }
    private void loadChapters(){
        long request=++epoch;topicIds.clear();selected.clear();chapters.getChildren().clear();rows.getChildren().clear();
        if(subject.getValue()==null)return;setDisable(true);
        api.topics(subject.getValue().id()).whenComplete((topics,error)->Platform.runLater(()->{if(request!=epoch||getScene()==null)return;setDisable(false);if(error!=null){failure(error);return;}for(CatalogItem t:topics){CheckBox c=new CheckBox(t.name());c.setOnAction(e->{if(c.isSelected())topicIds.add(t.id());else topicIds.remove(t.id());render();});chapters.getChildren().add(c);}render();}));
    }
    private List<Question> visible(){
        if(subject.getValue()==null)return List.of();String d=List.of("","EASY","MEDIUM","HARD").get(difficulty.getSelectionModel().getSelectedIndex());
        return questions.stream().filter(q->"APPROVED".equals(q.approvalStatus())&&Objects.equals(subject.getValue().id(),q.subjectId()))
            .filter(q->topicIds.isEmpty()||topicIds.contains(q.topicId())).filter(q->d.isEmpty()||d.equals(q.difficulty()))
            .filter(q->q.stem().toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT))).toList();
    }
    private void render(){rows.getChildren().clear();count.setText("Đã chọn "+selected.size()+" / 200 câu");for(Question q:visible()){
        CheckBox c=new CheckBox(q.stem()+" · "+BankBrowseModel.difficulty(q.difficulty()));c.setWrapText(true);c.setSelected(selected.containsKey(q.versionId()));
        c.setOnAction(e->{if(c.isSelected()&&selected.size()<200)selected.put(q.versionId(),q);else{selected.remove(q.versionId());c.setSelected(false);}count.setText("Đã chọn "+selected.size()+" / 200 câu");});rows.getChildren().add(c);
    }if(rows.getChildren().isEmpty())rows.getChildren().add(new Label("Chưa có câu đã duyệt phù hợp."));}
    private void failure(Throwable error){while(error.getCause()!=null)error=error.getCause();if(error instanceof ApiException a&&a.status()==401){expired.run();return;}message.setText("Không tải được câu hỏi. Đóng bộ chọn rồi thử lại.");}
}
