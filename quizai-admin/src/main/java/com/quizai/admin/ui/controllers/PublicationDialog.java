package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiException;
import com.quizai.common.api.ApiModels.Assignment;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import javafx.util.StringConverter;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

/** One native editor for V6 timestamps. Draft edits never call the server. */
public final class PublicationDialog extends Dialog<Void> {
    private enum Choice {
        KEEP("Giữ nguyên lịch hiện tại"), HIDDEN("Giảng viên công bố thủ công"), OPEN("Ngay sau khi nộp và có điểm"), CLOSE("Khi bài kiểm tra kết thúc an toàn"), SCHEDULE("Hẹn lịch công bố"), NOW("Công bố ngay");
        final String label; Choice(String label){this.label=label;}
        @Override public String toString(){return label;}
    }
    public record Schedule(Instant score,Instant answers,String mode) {}
    public String scoreTiming(){return timing(score.choice.getValue());}
    public String answerTiming(){return timing(answers.choice.getValue());}
    public void draftChoices(String scoreMode,String answerMode){selectDraft(score,scoreMode);selectDraft(answers,answerMode);}
    private void selectDraft(Editor editor,String mode){if(editor.choice.isDisabled())return;editor.choice.setValue(switch(mode){case "OPEN"->Choice.OPEN;case "CLOSE"->Choice.CLOSE;case "MANUAL"->Choice.HIDDEN;default->Choice.SCHEDULE;});}
    private static String timing(Choice choice){return switch(choice){case OPEN->"OPEN";case CLOSE->"CLOSE";case HIDDEN->"MANUAL";default->"FIXED";};}
    private final Assignment original;
    private final Editor score,answers;
    private final Label feedback=label("","publication-feedback");
    private final ProgressIndicator spinner=new ProgressIndicator();
    private final Button save,cancel;
    private boolean pending,uncertain,alive=true;

    public PublicationDialog(Window owner,Assignment original,String context,
            Function<Map<String,Object>,CompletableFuture<Assignment>> writer,Consumer<Assignment> ack,
            Runnable expired,Consumer<Boolean> busy,Runnable unknown) {
        this.original=original;initOwner(owner);setTitle("Cài đặt công bố kết quả");setHeaderText(null);
        getDialogPane().getStyleClass().addAll("qa-design","publication-dialog");
        for(String css:List.of("quizai-design.css","publication.css"))getDialogPane().getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());
        var release=original.release();
        score=new Editor("Điểm",original.scoreReleaseAt(),"results-release-score",release!=null&&release.scoreLocked(),release!=null&&release.canPublishScore());
        answers=new Editor("Đáp án",original.answerReleaseAt(),"results-release-answer",release!=null&&release.answerLocked(),release!=null&&release.canPublishAnswers());
        Label title=label("Cài đặt công bố kết quả","publication-title");
        Label subtitle=label("Chọn thời điểm sinh viên được xem điểm và đáp án.","publication-secondary");
        Label assignment=label(original.title()+(context==null||context.isBlank()?"":" · "+context),"publication-context");
        Label safety=label("Đáp án chỉ mở sau khi bài kết thúc an toàn. Nội dung đã khả dụng không thể thu hồi.","publication-notice");
        if("AFTER_VALID_SUBMISSION".equals(original.answerReleaseMode()))safety.setText(safety.getText()+" Bài này giữ điều kiện cũ: cần một lượt nộp hợp lệ.");
        Label selection=label("","publication-secondary");
        Runnable summarize=()->selection.setText("Điểm: "+score.choice.getValue()+"\nĐáp án: "+answers.choice.getValue());
        score.choice.valueProperty().addListener((p,o,n)->summarize.run());answers.choice.valueProperty().addListener((p,o,n)->summarize.run());summarize.run();
        VBox fields=new VBox(20,score.box,answers.box,selection,safety,label("Giờ địa phương · "+ZoneId.systemDefault(),"publication-secondary"));
        ScrollPane scroll=new ScrollPane(fields);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        double availableHeight=Math.max(230,owner.getHeight()-270);
        Runnable resize=()->scroll.setPrefViewportHeight(Math.min(availableHeight,350+
                (score.choice.getValue()==Choice.SCHEDULE?48:0)+(answers.choice.getValue()==Choice.SCHEDULE?48:0)));
        resize.run();scroll.setMinHeight(150);
        score.choice.valueProperty().addListener((p,o,n)->resize.run());answers.choice.valueProperty().addListener((p,o,n)->resize.run());
        scroll.getStyleClass().add("publication-scroll");
        spinner.setMaxSize(20,20);spinner.setVisible(false);spinner.managedProperty().bind(spinner.visibleProperty());
        feedback.setMinWidth(0);feedback.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(feedback,Priority.ALWAYS);
        VBox content=new VBox(12,new VBox(6,title,subtitle,assignment),scroll,new HBox(8,spinner,feedback));content.setMinWidth(0);
        getDialogPane().setContent(content);getDialogPane().setPrefWidth(Math.min(610,owner.getWidth()-48));
        setResizable(true);
        ButtonType saveType=new ButtonType("Lưu thiết lập",ButtonBar.ButtonData.OK_DONE);
        ButtonType defaults=new ButtonType("Về mặc định",ButtonBar.ButtonData.LEFT);
        getDialogPane().getButtonTypes().setAll(defaults,ButtonType.CANCEL,saveType);
        getDialogPane().lookupButton(defaults).addEventFilter(javafx.event.ActionEvent.ACTION,e->{e.consume();if(!pending)draftChoices(original.opensAt()!=null?"OPEN":"CLOSE","CLOSE");});
        save=(Button)getDialogPane().lookupButton(saveType);save.setId("publication-save");save.getStyleClass().add("qa-primary");
        cancel=(Button)getDialogPane().lookupButton(ButtonType.CANCEL);cancel.setText("Hủy");
        save.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            e.consume();if(pending||uncertain)return;
            final Map<String,Object> body;
            try {
                body=new LinkedHashMap<>();body.put("scoreReleaseAt",score.value());body.put("answerReleaseAt",answers.value());body.put("answerReleaseMode",original.answerReleaseMode());
                body.put("publishScoreNow",score.choice.getValue()==Choice.NOW);body.put("publishAnswersNow",answers.choice.getValue()==Choice.NOW);
                Instant answer=body.get("answerReleaseAt")==null?null:Instant.parse((String)body.get("answerReleaseAt"));
                if(answers.choice.getValue()!=Choice.KEEP&&answers.choice.getValue()!=Choice.NOW&&answer!=null&&answer.isBefore(original.closesAt()))throw new IllegalArgumentException("Hẹn đáp án từ thời điểm kết thúc bài trở đi.");
            }catch(RuntimeException invalid){feedback.setText(invalid.getMessage()==null?"Chọn ngày và giờ hợp lệ.":invalid.getMessage());return;}
            feedback.setText("");
            if((score.choice.getValue()==Choice.NOW||answers.choice.getValue()==Choice.NOW)&&!confirmNow())return;
            pending=true;busy.accept(true);fields.setDisable(true);save.setDisable(true);cancel.setDisable(true);spinner.setVisible(true);feedback.setText("Đang lưu thiết lập…");
            try{writer.apply(body).whenComplete((value,error)->Platform.runLater(()->{
                pending=false;busy.accept(false);if(!alive)return;
                fields.setDisable(false);cancel.setDisable(false);spinner.setVisible(false);
                if(error!=null){
                    Throwable cause=error;while(cause.getCause()!=null)cause=cause.getCause();
                    if(cause instanceof ApiException a&&a.status()==401){close();expired.run();return;}
                    uncertain=!(cause instanceof ApiException a&&a.status()>=400&&a.status()<500);
                    if(uncertain)unknown.run();
                    feedback.setText(uncertain?"Chưa rõ kết quả lưu. Đóng cửa sổ và Làm mới để đối chiếu trước khi lưu lại.":AuthController.friendly(cause));
                    save.setDisable(uncertain);return;
                }
                close();ack.accept(value);
            }));}catch(RuntimeException error){pending=false;busy.accept(false);fields.setDisable(false);cancel.setDisable(false);spinner.setVisible(false);uncertain=true;unknown.run();feedback.setText("Chưa rõ kết quả lưu. Đóng cửa sổ và Làm mới để đối chiếu.");}
        });
        setOnCloseRequest(e->{if(pending)e.consume();});setOnHidden(e->alive=false);
        setOnShown(e->score.choice.requestFocus());
    }

    public static PublicationDialog draft(Window owner,String title,Instant close,Schedule schedule,Consumer<Schedule> ack) {
        return draft(owner,title,null,close,schedule,ack);
    }
    public static PublicationDialog draft(Window owner,String title,Instant open,Instant close,Schedule schedule,Consumer<Schedule> ack) {
        Assignment a=new Assignment(UUID.randomUUID(),null,null,title,open,close,1,1,"DRAFT",schedule.score(),schedule.answers(),schedule.mode());
        PublicationDialog dialog=new PublicationDialog(owner,a,"Thiết lập cho bài mới",body->CompletableFuture.completedFuture(new Assignment(a.id(),null,null,title,null,close,1,1,"DRAFT",parse(body.get("scoreReleaseAt")),parse(body.get("answerReleaseAt")),schedule.mode())),
                updated->ack.accept(new Schedule(updated.scoreReleaseAt(),updated.answerReleaseAt(),updated.answerReleaseMode())),()->{},v->{},()->{});
        dialog.score.choice.getItems().setAll(open==null?List.of(Choice.CLOSE,Choice.SCHEDULE,Choice.HIDDEN):List.of(Choice.OPEN,Choice.CLOSE,Choice.SCHEDULE,Choice.HIDDEN));dialog.answers.choice.getItems().setAll(Choice.CLOSE,Choice.SCHEDULE,Choice.HIDDEN);dialog.draftChoices(open==null?"CLOSE":"OPEN","CLOSE");return dialog;
    }
    private static Instant parse(Object value){return value==null?null:Instant.parse((String)value);}
    public void dispose(){pending=false;alive=false;close();}
    public static String state(String value){return switch(value==null?"UNKNOWN":value){
        case "DRAFT"->"Bản nháp — chưa giao";case "HIDDEN"->"Chưa công bố";case "WAITING_CLOSE"->"Chờ bài kết thúc an toàn";
        case "WAITING_SCHEDULE"->"Chờ đến giờ công bố";case "WAITING_GRADING"->"Chờ kết quả chấm hợp lệ";
        case "WAITING_SUBMISSION"->"Chờ lượt nộp hợp lệ";case "PUBLISHED"->"Đã công bố";default->"Làm mới để xem trạng thái";};}
    public static String summary(Assignment a){return "Điểm: "+(a.release()==null?"Lịch: "+date(a.scoreReleaseAt()):state(a.release().scoreState()))
            +(a.release()!=null&&a.scoreReleaseAt()!=null?" · "+date(a.scoreReleaseAt()):"")
            +"\nĐáp án: "+(a.release()==null?"Lịch: "+date(a.answerReleaseAt()):state(a.release().answerState()))
            +(a.release()!=null&&a.answerReleaseAt()!=null?" · "+date(a.answerReleaseAt()):"");}
    public static String date(Instant value){return value==null?"Chưa công bố":DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy").withZone(ZoneId.systemDefault()).format(value);}
    private boolean confirmNow(){
        String selected=score.choice.getValue()==Choice.NOW?(answers.choice.getValue()==Choice.NOW?"điểm và đáp án":"điểm"):"đáp án";
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION,"Học sinh đủ điều kiện sẽ được xem "+selected+" sau khi máy chủ xác nhận. Không thể thu hồi nội dung đã khả dụng.",ButtonType.CANCEL,ButtonType.OK);
        alert.initOwner(getDialogPane().getScene().getWindow());alert.setTitle("Xác nhận công bố");alert.setHeaderText("Công bố "+selected+" · "+original.title());
        alert.getDialogPane().getStyleClass().addAll("qa-design","publication-dialog");alert.getDialogPane().getStylesheets().addAll(getDialogPane().getStylesheets());
        ((Button)alert.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");Button yes=(Button)alert.getDialogPane().lookupButton(ButtonType.OK);yes.setText("Xác nhận công bố");yes.getStyleClass().add("qa-primary");
        return alert.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    private final class Editor {
        final ComboBox<Choice> choice=new ComboBox<>();final DatePicker day=new DatePicker();
        final Spinner<Integer> hour=new Spinner<>(0,23,8),minute=new Spinner<>(0,59,0);
        final VBox box;final Instant initial;
        Editor(String title,Instant initial,String id,boolean locked,boolean canNow){
            this.initial=initial;choice.setId(id+"-choice");choice.getItems().setAll(Choice.KEEP,Choice.HIDDEN,Choice.CLOSE,Choice.SCHEDULE);if(canNow)choice.getItems().add(Choice.NOW);
            if("Điểm".equals(title)&&original.opensAt()!=null)choice.getItems().add(Choice.OPEN);
            choice.setValue(Choice.KEEP);choice.setMaxWidth(Double.MAX_VALUE);choice.setDisable(locked);choice.setAccessibleText("Cách công bố "+title.toLowerCase());
            day.setId(id+"-date");day.setPromptText("Chọn ngày");day.setEditable(false);day.setAccessibleText("Ngày công bố "+title.toLowerCase());
            day.setConverter(new StringConverter<>(){public String toString(LocalDate d){return d==null?"":d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));}public LocalDate fromString(String v){return v==null||v.isBlank()?null:LocalDate.parse(v,DateTimeFormatter.ofPattern("dd/MM/yyyy"));}});
            hour.setId(id+"-hour");minute.setId(id+"-minute");hour.setPrefWidth(82);minute.setPrefWidth(82);hour.setAccessibleText("Giờ công bố "+title.toLowerCase());minute.setAccessibleText("Phút công bố "+title.toLowerCase());
            Instant seed=initial==null?original.closesAt():initial;LocalDateTime local=LocalDateTime.ofInstant(seed,ZoneId.systemDefault());day.setValue(local.toLocalDate());hour.getValueFactory().setValue(local.getHour());minute.getValueFactory().setValue(local.getMinute());
            Button clock=com.quizai.admin.ui.components.TimePicker.button(()->LocalTime.of(hour.getValue(),minute.getValue()),value->{hour.getValueFactory().setValue(value.getHour());minute.getValueFactory().setValue(value.getMinute());});
            hour.valueProperty().addListener((p,o,n)->clock.setText(String.format("%02d:%02d",n,minute.getValue())));minute.valueProperty().addListener((p,o,n)->clock.setText(String.format("%02d:%02d",hour.getValue(),n)));
            hour.setVisible(false);hour.setManaged(false);minute.setVisible(false);minute.setManaged(false);
            FlowPane time=new FlowPane(8,8,day,clock,hour,minute);time.visibleProperty().bind(choice.valueProperty().isEqualTo(Choice.SCHEDULE));time.managedProperty().bind(time.visibleProperty());
            Label heading=label(title,"publication-section");heading.setLabelFor(choice);
            Label current=label((locked?"Đã khả dụng · Không thể thay đổi. ":"Lịch hiện tại · ")+date(initial),"publication-secondary");
            box=new VBox(8,heading,current,choice,time);
            Runnable edited=()->{if(!pending&&!uncertain)feedback.setText("");};
            choice.valueProperty().addListener((p,o,n)->edited.run());day.valueProperty().addListener((p,o,n)->edited.run());
            hour.valueProperty().addListener((p,o,n)->edited.run());minute.valueProperty().addListener((p,o,n)->edited.run());
        }
        String value(){return switch(choice.getValue()){
            case KEEP,NOW->initial==null?null:initial.toString();case HIDDEN->null;case OPEN->original.opensAt().toString();case CLOSE->original.closesAt().toString();
            case SCHEDULE->{if(day.getValue()==null)throw new IllegalArgumentException("Chọn ngày công bố.");
                LocalDateTime local=LocalDateTime.of(day.getValue(),LocalTime.of(hour.getValue(),minute.getValue()));
                if(ZoneId.systemDefault().getRules().getValidOffsets(local).size()!=1)throw new IllegalArgumentException("Giờ địa phương không tồn tại hoặc trùng do đổi múi giờ. Chọn giờ khác.");
                yield local.atZone(ZoneId.systemDefault()).toInstant().toString();}
        };}
    }
    private static Label label(String text,String style){Label l=new Label(text);l.setWrapText(true);l.getStyleClass().add(style);l.setMinWidth(0);return l;}
}
