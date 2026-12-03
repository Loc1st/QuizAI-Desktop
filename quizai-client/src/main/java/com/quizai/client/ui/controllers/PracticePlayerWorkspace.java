package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import com.quizai.common.api.StudyModels.*;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.function.Consumer;

import static com.quizai.client.ui.components.StudentStudyComponents.*;
/** One immutable snapshot, serialized online writes, canonical ACK display. */

public final class PracticePlayerWorkspace extends BorderPane implements AutoCloseable {
    private final StudyApiClient api;
    private final Runnable expired,back,dashboard;
    private final Consumer<UUID> restart;
    private final String title;
    private Practice confirmed;
    private int index;
    private volatile boolean active=true;
    private boolean pending,uncertain,aiBusy,aiUncertain;
    private long readEpoch,aiEpoch;
    private volatile Conversation conversation;
    private final VBox question=new VBox(12),review=new VBox(12),ai=new VBox(12),navContent=new VBox(10),header=new VBox(12),footer=new VBox(10);
    private final ScrollPane questionScroll=new ScrollPane(question);
    private final Label status=text("Lựa chọn được xác nhận trực tiếp từ máy chủ.","ss-muted"),position=text("","ss-section"),progressText=text("","ss-muted");
    private final ProgressIndicator saving=new ProgressIndicator();
    private final ProgressBar progress=new ProgressBar();
    private final FlowPane numbers=new FlowPane(8,8),smallNumbers=new FlowPane(8,8);
    private final ScrollPane navScroll=new ScrollPane(navContent);
    private final Button complete,previous,next,reread,aiButton;
    private final TitledPane collapsedNav=new TitledPane("Danh sách câu hỏi",new ScrollPane(smallNumbers));
    private Boolean wide;
    private List<RadioButton> choices=new ArrayList<>();
    public PracticePlayerWorkspace(StudyApiClient api,Practice snapshot,String title,Runnable expired,Runnable back,Runnable dashboard,Consumer<UUID> restart) {
        this.api=api;
        confirmed=snapshot;
        this.title=title;
        this.expired=expired;
        this.back=back;
        this.dashboard=dashboard;
        this.restart=restart;
        setId("practice-player");
        getStyleClass().addAll("qa-study","ss-player");
        getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());
        setMinWidth(0);
        Button goBack=button("Quay lại",()-> {
            if(confirmLeave())back.run();
        });
        reread=button("Đọc lại trạng thái",this::reconcile);
        Label name=text(title,"ss-page-title");
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name,Priority.ALWAYS);
        HBox titleRow=new HBox(12,goBack,name,reread);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("ss-progress");
        saving.setMaxSize(20,20);
        header.getChildren().setAll(titleRow,new HBox(10,saving,status),progressText,progress,review);
        header.getStyleClass().add("ss-player-header");
        setTop(header);
        questionScroll.setFitToWidth(true);
        questionScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        questionScroll.setId("practice-question-scroll");
        question.getStyleClass().add("ss-question");
        setCenter(questionScroll);
        previous=button("Câu trước",()->select(index-1));
        next=button("Câu tiếp theo",()->select(index+1));
        complete=primary("Hoàn thành luyện tập",this::confirmComplete);
        complete.setId("practice-complete");
        aiButton=button("Hỏi AI giải thích câu này",this::explain);
        aiButton.setGraphic(icon("spark"));
        FlowPane actions=new FlowPane(12,8,previous,next,complete,button("Về danh sách",()-> {
            if(confirmLeave())back.run();
        }));
        actions.setAlignment(Pos.CENTER_RIGHT);
        footer.getChildren().add(actions);
        footer.getStyleClass().add("ss-player-footer");
        setBottom(footer);
        navContent.getChildren().setAll(text("Đi đến câu hỏi","ss-section"),numbers,text("Xanh: đã trả lời được xác nhận, không phải đáp án đúng.","ss-muted"));
        navContent.getStyleClass().add("ss-navigator");
        navScroll.setFitToWidth(true);
        navScroll.setPrefWidth(240);
        navScroll.setMinWidth(200);
        navScroll.setMaxWidth(240);
        ((ScrollPane)collapsedNav.getContent()).setFitToWidth(true);
        ((ScrollPane)collapsedNav.getContent()).setPrefHeight(120);
        footer.getChildren().add(0,collapsedNav);
        collapsedNav.setExpanded(false);
        widthProperty().addListener((p,o,n)->arrange());
        arrange();
        renderAll();
    }

    private boolean completed() {
        return "COMPLETED".equals(confirmed.status());
    }

    private void arrange() {
        boolean nextWide=getWidth()>=1000;
        if(Objects.equals(wide,nextWide))return;
        wide=nextWide;
        setRight(nextWide?navScroll:null);
        collapsedNav.setVisible(!nextWide);
        collapsedNav.setManaged(!nextWide);
    }

    private void renderAll() {
        updateHeader();
        renderQuestion(false);
    }

    private void updateHeader() {
        long answered=StudentStudyModel.answered(confirmed);
        progress.setProgress(confirmed.questions().isEmpty()?0:(double)answered/confirmed.questions().size());
        progressText.setText(answered+" / "+confirmed.questions().size()+" câu đã có lựa chọn được máy chủ xác nhận");
        review.getChildren().clear();
        if(completed()) {
            VBox info=new VBox(10);
            Label score=text(StudentStudyModel.score(confirmed),"ss-result-value");
            score.setId("practice-result-score");
            info.getChildren().add(score);
            var breakdown=StudentStudyModel.review(confirmed);
            if(breakdown!=null)info.getChildren().add(text("Chọn chưa đúng: "+breakdown.wrong()+"   ·   Bỏ trống: "+breakdown.skipped(),"ss-muted"));
            info.getChildren().add(new FlowPane(12,8,primary("Luyện tập lại",()->restart.accept(confirmed.quizId())),button("Về Dashboard",dashboard)));
            if(StudentStudyModel.valid(confirmed))review.getChildren().add(new com.quizai.client.ui.components.StudentStudyComponents.Pair(info,miniResult(confirmed.correctCount(),confirmed.totalQuestions(),StudentStudyModel.percent(StudentStudyModel.ratio(confirmed))),650,.55));
            else review.getChildren().add(info);
        }
        numbers.getChildren().clear();
        smallNumbers.getChildren().clear();
        for(int i=0;i<confirmed.questions().size();i++) {
            int n=i;
            Button b=button(String.valueOf(i+1),()->select(n));
            b.setAccessibleText("Câu "+(i+1)+(confirmed.questions().get(i).selectedOptionId()!=null?", đã trả lời":", chưa trả lời"));
            b.getStyleClass().add("ss-question-number");
            if(confirmed.questions().get(i).selectedOptionId()!=null)b.getStyleClass().add("ss-answered");
            if(i==index)b.getStyleClass().add("ss-current");
            numbers.getChildren().add(b);
            Button small=button(String.valueOf(i+1),()->select(n));
            small.getStyleClass().setAll(b.getStyleClass());
            small.setAccessibleText(b.getAccessibleText());
            smallNumbers.getChildren().add(small);
        }
        updateControls();
    }

    private void updateControls() {
        saving.setVisible(pending);
        saving.setManaged(pending);
        previous.setDisable(index==0);
        next.setDisable(index>=confirmed.questions().size()-1);
        complete.setVisible(!completed());
        complete.setManaged(!completed());
        complete.setDisable(pending||uncertain);
        reread.setDisable(pending);
        aiButton.setDisable(aiBusy||pending||aiUncertain);
        choices.forEach(c->c.setDisable(completed()||pending||uncertain));
    }

    private void select(int nextIndex) {
        if(nextIndex<0||nextIndex>=confirmed.questions().size())return;
        index=nextIndex;
        ++aiEpoch;
        ai.getChildren().clear();
        if(aiUncertain)ai.getChildren().setAll(panel("Đối chiếu yêu cầu AI trước",button("Đọc lại hội thoại",this::readExplanation)));
        renderQuestion(true);
        updateHeader();
    }

    private void renderQuestion(boolean resetScroll) {
        double scroll=resetScroll?0:questionScroll.getVvalue();
        question.getChildren().clear();
        choices=new ArrayList<>();
        if(confirmed.questions().isEmpty()) {
            question.getChildren().add(text("Lượt chưa có câu hỏi trong dữ liệu trả về.","ss-section"));
            updateControls();
            return;
        }
        PracticeQuestion q=confirmed.questions().get(index);
        position.setText((completed()?"Xem lại · ":"")+"Câu "+(index+1)+" / "+confirmed.questions().size());
        question.getChildren().addAll(position,text(q.stem(),"ss-question-stem"));
        ToggleGroup group=new ToggleGroup();
        int n=0;
        for(PracticeOption option:q.options()) {
            String letter=n<26?String.valueOf((char)('A'+n)):String.valueOf(n+1);
            String caption=letter+".  "+option.text();
            boolean chosen=option.id().equals(q.selectedOptionId());
            if(completed()) {
                if(Boolean.TRUE.equals(option.correct()))caption+="   · Đáp án đúng";
                if(chosen)caption+="   · Bạn đã chọn";
            }
            RadioButton choice=new RadioButton(caption);
            choice.setToggleGroup(group);
            choice.setSelected(chosen);
            choice.setWrapText(true);
            choice.setMaxWidth(Double.MAX_VALUE);
            choice.getStyleClass().add("ss-option");
            choice.setAccessibleText(caption);
            if(completed()&&Boolean.TRUE.equals(option.correct()))choice.getStyleClass().add("ss-correct");
            choice.setOnAction(e->save(q.id(),option.id()));
            choices.add(choice);
            question.getChildren().add(choice);
            n++;
        }
        if(completed()) {
            question.getChildren().addAll(aiButton,ai);
        }
        questionScroll.setVvalue(scroll);
        Platform.runLater(()-> {
            if(active)questionScroll.setVvalue(scroll);
        });
        updateControls();
    }

    private boolean unauthorized(Throwable error) {
        while(error.getCause()!=null)error=error.getCause();
        if(error instanceof ApiException a&&a.status()==401) {
            expired.run();
            return true;
        }
        return false;
    }

    private void save(UUID questionId,UUID optionId) {
        if(completed()||pending||uncertain) {
            renderQuestion(false);
            return;
        }
        boolean restoreFocus=getScene()!=null&&choices.contains(getScene().getFocusOwner());
        int savedIndex=index;
        pending=true;
        status.setText("Đang lưu lựa chọn… Chỉ lựa chọn đã xác nhận được hiển thị.");
        renderQuestion(false);
        updateControls();
        Practice before=confirmed;
        api.save(before.id(),questionId,optionId).whenComplete((ack,error)->Platform.runLater(()-> {
            if(!active)return;
            pending=false;
            if(error==null&&StudentStudyModel.sameSnapshot(before,ack)&&ack.questions().stream().anyMatch(q->q.id().equals(questionId)&&optionId.equals(q.selectedOptionId()))) {
                confirmed=ack;
                uncertain=false;
                status.setText("Đã lưu · Máy chủ đã xác nhận câu trả lời.");
            }
            else {
                uncertain=true;
                status.setText("Lựa chọn mới chưa được xác nhận. Đang hiển thị lựa chọn xác nhận gần nhất; đọc lại trạng thái trước khi tiếp tục.");
                if(error!=null&&unauthorized(error))return;
            }
            updateHeader();
            renderQuestion(false);
            if(restoreFocus)Platform.runLater(()-> {
                if(!active||index!=savedIndex||pending)return;
                if(uncertain)reread.requestFocus();
                else choices.stream().filter(RadioButton::isSelected).findFirst().ifPresent(Node::requestFocus);
            });
        }));
    }

    private void reconcile() {
        if(pending)return;
        long request=++readEpoch;
        pending=true;
        status.setText("Đang đọc lại trạng thái từ máy chủ…");
        updateControls();
        Practice before=confirmed;
        api.practice(before.id()).whenComplete((ack,error)->Platform.runLater(()-> {
            if(!active||request!=readEpoch)return;
            pending=false;
            if(error==null&&StudentStudyModel.sameSnapshot(before,ack)) {
                confirmed=ack;
                uncertain=false;
                status.setText(completed()?"Đã xác nhận hoàn thành từ máy chủ.":"Đã đối chiếu trạng thái lưu trên máy chủ.");
            }
            else {
                uncertain=true;
                status.setText("Chưa đọc được trạng thái. Giữ nguyên lựa chọn được xác nhận; vui lòng thử đọc lại.");
                if(error!=null&&unauthorized(error))return;
            }
            renderAll();
        }));
    }

    private void confirmComplete() {
        if(pending||uncertain||completed())return;
        long answered=StudentStudyModel.answered(confirmed);
        Dialog<ButtonType> d=dialog("Hoàn thành luyện tập?",new VBox(12,text("Tổng số câu: "+confirmed.questions().size(),"ss-section"),text("Đã trả lời được xác nhận: "+answered+"\nChưa trả lời: "+(confirmed.questions().size()-answered),"ss-body")));
        ButtonType done=new ButtonType("Hoàn thành",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().setAll(new ButtonType("Quay lại làm tiếp",ButtonBar.ButtonData.CANCEL_CLOSE),done);
        d.getDialogPane().lookupButton(done).getStyleClass().add("ss-primary");
        d.showAndWait().filter(done::equals).ifPresent(x->complete());
    }

    private void complete() {
        if(pending||uncertain||completed())return;
        pending=true;
        status.setText("Đang xác nhận hoàn thành…");
        updateControls();
        Practice before=confirmed;
        api.complete(before.id()).whenComplete((ack,error)->Platform.runLater(()-> {
            if(!active)return;
            pending=false;
            if(error==null&&StudentStudyModel.sameSnapshot(before,ack)&&"COMPLETED".equals(ack.status())) {
                confirmed=ack;
                uncertain=false;
                status.setText("Máy chủ đã xác nhận hoàn thành luyện tập.");
            }
            else {
                uncertain=true;
                status.setText("Chưa rõ kết quả hoàn thành. Đọc lại đúng lượt này trước thao tác tiếp theo.");
                if(error!=null&&unauthorized(error))return;
            }
            renderAll();
        }));
    }

    private Dialog<ButtonType> dialog(String title,Node content) {
        Dialog<ButtonType>d=new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(title);
        d.initOwner(getScene().getWindow());
        d.getDialogPane().getStyleClass().addAll("theme-light","qa-study");
        d.getDialogPane().getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());
        d.getDialogPane().setContent(content);
        d.getDialogPane().setPrefWidth(500);
        return d;
    }

    public boolean confirmLeave() {
        if(pending) {
            status.setText("Chờ máy chủ phản hồi trước khi rời lượt luyện tập.");
            return false;
        }
        if(!uncertain)return true;
        Dialog<ButtonType>d=dialog("Rời lượt chưa đối chiếu?",text("Thay đổi chưa được xác nhận. Lần mở sau cần đọc lại đúng lượt trên máy chủ.","ss-body"));
        d.getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL,ButtonType.OK);
        ((Button)d.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Ở lại");
        ((Button)d.getDialogPane().lookupButton(ButtonType.OK)).setText("Rời lượt");
        return d.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }

    private void explain() {
        if(!completed()||aiBusy||aiUncertain||confirmed.questions().isEmpty())return;
        PracticeQuestion q=confirmed.questions().get(index);
        long request=++aiEpoch;
        aiBusy=true;
        ai.getChildren().setAll(loading("Đang yêu cầu AI giải thích câu "+(index+1)+"…"));
        updateControls();
        var c=conversation==null?api.conversation("PRACTICE_SESSION",null,confirmed.id()):java.util.concurrent.CompletableFuture.completedFuture(conversation);
        c.thenCompose(value-> {
            if(!active)return java.util.concurrent.CompletableFuture.<Message>failedFuture(new java.util.concurrent.CancellationException());
            conversation=value;
            return api.send(value.id(),"Giải thích câu hỏi này và đáp án đúng.",q.id());
        }).whenComplete((reply,error)->Platform.runLater(()-> {
            if(!active)return;
            aiBusy=false;
            if(error!=null)aiUncertain=true;
            updateControls();
            if(request!=aiEpoch) {
                if(error!=null)ai.getChildren().setAll(panel("Yêu cầu AI trước cần đối chiếu",button("Đọc lại hội thoại",this::readExplanation)));
                return;
            }
            if(error==null)ai.getChildren().setAll(panel("QuizAI · Giải thích câu hỏi",text(reply.content(),"ss-body")));
            else {
                aiUncertain=true;
                updateControls();
                if(unauthorized(error))return;
                ai.getChildren().setAll(panel("AI chưa sẵn sàng hoặc yêu cầu chưa được xác nhận",text("Yêu cầu trước có thể đã được xử lý. Đọc lại hội thoại trước khi hỏi tiếp.","ss-muted"),button("Đọc lại hội thoại",this::readExplanation)));
            }
        }));
    }

    private void readExplanation() {
        if(aiBusy)return;
        long request=++aiEpoch;
        UUID practiceId=confirmed.id(),questionId=confirmed.questions().get(index).id();
        aiBusy=true;
        ai.getChildren().setAll(loading("Đang đọc hội thoại…"));
        updateControls();
        var read=conversation!=null?api.messages(conversation.id()):api.conversations().thenCompose(list-> {
            if(!active)return java.util.concurrent.CompletableFuture.<List<Message>>failedFuture(new java.util.concurrent.CancellationException());
            conversation=list.stream().filter(c->"PRACTICE_SESSION".equals(c.type())&&practiceId.equals(c.practiceSessionId())).findFirst().orElse(null);
            return conversation==null?java.util.concurrent.CompletableFuture.completedFuture(List.<Message>of()):api.messages(conversation.id());
        });
        read.whenComplete((messages,error)->Platform.runLater(()-> {
            if(!active)return;
            aiBusy=false;
            updateControls();
            if(request!=aiEpoch)return;
            ai.getChildren().clear();
            if(error!=null) {
                if(unauthorized(error))return;
                ai.getChildren().add(panel("Chưa đọc được hội thoại",button("Đọc lại hội thoại",this::readExplanation)));
                return;
            }
            aiUncertain=false;
            updateControls();
            for(Message m:messages)if("ASSISTANT".equalsIgnoreCase(m.role())&&questionId.equals(m.practiceQuestionId()))ai.getChildren().add(panel("QuizAI",text(m.content(),"ss-body")));
            ai.getChildren().add(text("Đã đọc lại lịch sử. Bạn có thể chủ động yêu cầu giải thích khi Gemini khả dụng.","ss-muted"));
        }));
    }
    @Override public void close() {
        active=false;
        ++readEpoch;
        ++aiEpoch;
        confirmed=null;
        conversation=null;
        choices.clear();
        question.getChildren().clear();
    }
}
