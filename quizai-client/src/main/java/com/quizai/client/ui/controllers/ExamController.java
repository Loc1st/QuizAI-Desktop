package com.quizai.client.ui.controllers;

import com.quizai.common.api.ApiException;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Online assigned exams. Only a server ACK marks answers as saved or an attempt as submitted. */
public final class ExamController implements AutoCloseable {
    private record ClassChoice(UUID id,String name){@Override public String toString(){return name;}}
    @FXML private VBox workspace;
    @FXML private BorderPane examRoot;
    private UUID requestedAssignment,requestedClass,requestedAttempt;
    public void context(UUID assignmentId,UUID classId){context(assignmentId,classId,null);}
    public void context(UUID assignmentId,UUID classId,UUID attemptId){requestedAssignment=assignmentId;requestedClass=classId;requestedAttempt=attemptId;}
    private boolean legacy,submitUncertain,assignmentsLoaded;
    private int questionIndex;
    private VBox questionHost;
    private FlowPane navigator;
    private Label summary;
    private ProgressBar answerProgress;
    private List<StudentAssignment> assignmentValues=List.of();
    private final Map<UUID,String> classNames=new HashMap<>();
    private UUID classFilter;
    private String query="",stateFilter="Tất cả trạng thái",sortOrder="Hạn đóng gần nhất";
    private final Set<Dialog<?>> dialogs=new HashSet<>();
    @FXML private Label message;
    @FXML private ProgressIndicator progress;
    private V2ApiClient api;
    private Runnable expired;
    private Consumer<Boolean> onExamState;
    private boolean active=true,busy,deadlineObserved;
    private Attempt attempt;
    private UUID submitRequestId;
    private final Map<UUID,UUID> startRequestIds=new HashMap<>();
    private final Set<UUID> activeAttemptIds=new HashSet<>();
    private final Map<UUID,AnswerState> answers=new LinkedHashMap<>();
    private final List<Node> answerEditors=new ArrayList<>();
    private Timeline countdown;
    private Label clock;
    private Button submit;
    private long serverAnchorNanos;
    private Instant serverAnchor;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private static final class AnswerState {
        final ExamQuestion question;
        final Label status;
        String selected;
        String confirmed;
        long revision;
        long acknowledged;
        int pending;
        boolean failed;
        AnswerState(ExamQuestion question,Label status){this.question=question;this.status=status;selected=question.selectedOptionKey();confirmed=selected;revision=question.answerRevision();acknowledged=revision;}
        boolean dirty(){return failed||pending>0||acknowledged<revision;}
    }
    public void configure(QuizApiClient client,Runnable expired,Consumer<Boolean> onExamState) {
        configure(client,expired,onExamState,false);
    }
    public void configure(QuizApiClient client,Runnable expired,Consumer<Boolean> onExamState,boolean legacy) {
        this.api=client.v2();this.expired=expired;this.onExamState=onExamState;this.legacy=legacy;
        if(!legacy){com.quizai.client.ui.components.StudentExperienceComponents.style(examRoot);message.managedProperty().bind(message.textProperty().isNotEmpty());message.visibleProperty().bind(message.managedProperty());}
        loadAssignments();
        if(!legacy)client.listClasses().whenComplete((v,e)->Platform.runLater(()->{if(!active)return;if(e!=null){handleExpired(e);return;}v.forEach(c->classNames.put(c.id(),c.name()));if(attempt==null&&!busy&&assignmentsLoaded)dashboard();}));
    }
    private void loadAssignments() {
        stopCountdown();attempt=null;answers.clear();assignmentsLoaded=false;
        run(api::studentAssignments,values->{
            activeAttemptIds.clear();values.stream().map(StudentAssignment::activeAttemptId).filter(Objects::nonNull).forEach(activeAttemptIds::add);
            onExamState.accept(!activeAttemptIds.isEmpty());
            values.stream().filter(a->a.activeAttemptId()!=null).forEach(a->startRequestIds.remove(a.id()));
            assignmentValues=values;assignmentsLoaded=true;
            if(!legacy){if(requestedClass!=null)classFilter=requestedClass;dashboard();if(requestedAttempt!=null){UUID requested=requestedAttempt;requestedAttempt=null;requestedAssignment=null;loadAttempt(requested);return;}if(requestedAssignment!=null){UUID requested=requestedAssignment;requestedAssignment=null;values.stream().filter(a->a.id().equals(requested)).findFirst().ifPresent(this::details);}return;}
            workspace.getChildren().setAll(label("Bài kiểm tra và kết quả của bạn","page-title"),
                    label("Chỉ những câu đã được máy chủ xác nhận mới được chấm. Khi mất kết nối, hãy kiểm tra trạng thái lưu trước khi tiếp tục.","muted"),button("Làm mới từ máy chủ",this::loadAssignments));
            if(values.isEmpty())workspace.getChildren().add(label("Chưa có bài kiểm tra được giao.","muted"));
            for(StudentAssignment value:values) {
                VBox card=card(label(value.title(),"section-title"),label(date(value.opensAt())+" → "+date(value.closesAt())+" · "+value.durationMinutes()+" phút · Đã dùng "+value.attemptsUsed()+" / "+value.maxAttempts()+" lượt","caption"),
                        label("Điểm cao nhất: "+(value.scoreAvailable()?score(value.bestScore()):"Chưa công bố"),"small-heading"));
                if(value.activeAttemptId()!=null)card.getChildren().add(button("Tiếp tục lượt đang làm",()->loadAttempt(value.activeAttemptId())));
                else if(value.canStart())card.getChildren().add(button("Bắt đầu lượt mới",()->{
                    UUID requestId=startRequestIds.computeIfAbsent(value.id(),key->UUID.randomUUID());
                    run(()->api.start(value.id(),requestId).whenComplete((v,e)->{if(e!=null&&!LearningStudioModel.unknown(e))Platform.runLater(()->{if(active)startRequestIds.remove(value.id(),requestId);});}),result->{startRequestIds.remove(value.id());showAttempt(result);});
                }));
                else card.getChildren().add(label("Hiện không thể bắt đầu lượt mới.","caption"));
                // The history endpoint returns only the student's own attempts and released fields.
                VBox history=new VBox(8);
                card.getChildren().add(button("Lịch sử / kết quả",()->run(()->api.studentAttempts(value.id()),attempts->{
                    history.getChildren().clear();
                    if(attempts.isEmpty())history.getChildren().add(label("Chưa có lượt làm.","muted"));
                    for(Attempt item:attempts)history.getChildren().add(button("Lượt "+item.attemptNo()+" · "+item.status()+" · "+(item.scoreAvailable()?score(item.normalizedScore()):"Chưa công bố điểm"),()->loadAttempt(item.id())));
                })));
                card.getChildren().add(history);
                if(value.answerAvailable())card.getChildren().add(button("Xem đáp án đã công bố",()->run(()->api.review(value.id()),questions->{
                    VBox review=new VBox(10);
                    for(ExamQuestion question:questions){
                        String correct=question.options().stream().filter(o->Objects.equals(o.key(),question.correctOptionKey())).map(SafeOption::text).findFirst().orElse("Chưa công bố");
                        review.getChildren().add(card(label(question.position()+". "+question.stem(),"small-heading"),label("Đáp án: "+correct,"muted")));
                    }
                    card.getChildren().add(review);
                })));
                workspace.getChildren().add(card);
                if(startRequestIds.containsKey(value.id())&&!value.canStart()&&value.activeAttemptId()==null)workspace.getChildren().add(button("Đối chiếu yêu cầu bắt đầu trước",()->{UUID id=startRequestIds.get(value.id());run(()->api.start(value.id(),id).whenComplete((v,e)->{if(e!=null&&!LearningStudioModel.unknown(e))Platform.runLater(()->{if(active)startRequestIds.remove(value.id(),id);});}),this::showAttempt);}));
            }
        });
    }
    private void loadAttempt(UUID id){run(()->api.attempt(id),this::showAttempt);}
    private void showAttempt(Attempt value) {
        stopCountdown();boolean same=attempt!=null&&attempt.id().equals(value.id());attempt=value;answers.clear();answerEditors.clear();deadlineObserved=false;if(!same){submitRequestId=null;submitUncertain=false;}
        if(!"IN_PROGRESS".equals(value.status()))submitUncertain=false;
        boolean inProgress="IN_PROGRESS".equals(value.status());
        if(inProgress)activeAttemptIds.add(value.id());else activeAttemptIds.remove(value.id());
        onExamState.accept(!activeAttemptIds.isEmpty());
        serverAnchor=value.serverTime();serverAnchorNanos=System.nanoTime();
        clock=label("", "section-title");
        if(!legacy){modernAttempt(value);return;}
        workspace.getChildren().setAll(label("Lượt "+value.attemptNo()+" · "+value.status(),"page-title"),
                label("Hạn từ máy chủ: "+date(value.deadlineAt()),"caption"),clock,
                label("QuizAI không cung cấp hỗ trợ AI trong bài kiểm tra được giao.","muted"));
        if(!inProgress)workspace.getChildren().add(label("Điểm: "+(value.scoreAvailable()?score(value.normalizedScore()):"Chưa công bố"),"section-title"));
        for(ExamQuestion question:value.questions()) {
            Label status=label(question.serverSavedAt()==null?"Chưa có câu trả lời được xác nhận":"Đã được máy chủ xác nhận · "+date(question.serverSavedAt()),"caption");
            AnswerState answer=new AnswerState(question,status);answers.put(question.id(),answer);
            ToggleGroup choices=new ToggleGroup();VBox options=new VBox(9);
            int optionPosition=0;
            for(SafeOption option:question.options()) {
                RadioButton radio=new RadioButton((++optionPosition)+". "+option.text());radio.setWrapText(true);radio.setToggleGroup(choices);
                radio.setSelected(Objects.equals(question.selectedOptionKey(),option.key()));radio.setDisable(!inProgress);
                radio.setOnAction(e->change(answer,option.key()));options.getChildren().add(radio);
            }
            VBox card=card(label(question.position()+". "+question.stem(),"section-title"),options,status);
            answerEditors.add(options);
            if(inProgress){HBox actions=row(button("Bỏ chọn",()->{choices.selectToggle(null);change(answer,null);}),button("Gửi lại câu này",()->retry(answer)));card.getChildren().add(actions);answerEditors.add(actions);}
            if(value.answerAvailable()&&question.correctOptionKey()!=null)card.getChildren().add(label("Đáp án được công bố: "+question.options().stream().filter(o->o.key().equals(question.correctOptionKey())).map(SafeOption::text).findFirst().orElse("—"),"small-heading"));
            workspace.getChildren().add(card);
        }
        submit=button("Nộp những câu đã được xác nhận",this::confirmSubmit);submit.setDisable(!inProgress);
        workspace.getChildren().add(row(submit,button("Đọc lại trạng thái từ máy chủ",()->{
            if(submitUncertain||confirmDiscard())loadAttempt(value.id());
        }),button("Danh sách bài",()->{if(confirmDiscard())loadAssignments();})));
        if(inProgress){
            if(!value.serverTime().isBefore(value.deadlineAt())){
                deadlineObserved=true;answerEditors.forEach(node->node.setDisable(true));updateSubmit();
                clock.setText("Đã đến hạn — chờ máy chủ chốt các câu đã xác nhận. Dùng Đọc lại trạng thái từ máy chủ để kiểm tra.");
            }else{countdown=new Timeline(new KeyFrame(Duration.seconds(1),e->tick()));countdown.setCycleCount(Timeline.INDEFINITE);countdown.play();tick();}
        }
    }
    private void dashboard(){
        examRoot.setCenter(com.quizai.client.ui.components.StudentExperienceComponents.scroll(workspace));examRoot.setBottom(null);
        TextField search=new TextField(query);search.setId("exam-search");search.setPromptText("Tìm tên bài kiểm tra…");search.setPrefWidth(300);
        ComboBox<ClassChoice> classes=new ComboBox<>();classes.getItems().add(new ClassChoice(null,"Tất cả lớp"));assignmentValues.stream().map(StudentAssignment::classId).distinct().forEach(id->classes.getItems().add(new ClassChoice(id,classNames.getOrDefault(id,"Lớp của bài giao · "+id.toString().substring(0,8)))));classes.setValue(classes.getItems().stream().filter(c->Objects.equals(c.id(),classFilter)).findFirst().orElse(classes.getItems().getFirst()));
        ComboBox<String> states=new ComboBox<>();states.getItems().setAll("Tất cả trạng thái","Có thể bắt đầu","Đang có lượt làm","Sắp mở","Đã hết lượt","Đã kết thúc thời gian mở","Hiện không thể bắt đầu");states.setValue(stateFilter);
        ComboBox<String> order=new ComboBox<>();order.getItems().setAll("Hạn đóng gần nhất","Tên A–Z");order.setValue(sortOrder);
        FlowPane toolbar=new FlowPane(12,12,search,classes,states,order,button("Làm mới",this::loadAssignments));VBox cards=new VBox(16);
        Runnable filter=()->{query=search.getText();classFilter=classes.getValue().id();stateFilter=states.getValue();sortOrder=order.getValue();
            var items=assignmentValues.stream().filter(a->a.title().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
            .filter(a->classFilter==null||a.classId().equals(classFilter)).filter(a->"Tất cả trạng thái".equals(stateFilter)||StudentExamModel.status(a,Instant.now()).equals(stateFilter))
            .sorted("Tên A–Z".equals(sortOrder)?Comparator.comparing(StudentAssignment::title,String.CASE_INSENSITIVE_ORDER):Comparator.comparing(StudentAssignment::closesAt,Comparator.nullsLast(Comparator.naturalOrder()))).toList();
            List<Node> nodes=new ArrayList<>();for(var a:items){String state=StudentExamModel.status(a,Instant.now());
                Label tile=label("","ss-icon-tile");tile.setGraphic(com.quizai.client.ui.components.StudentStudyComponents.icon("clipboard"));
                VBox c=com.quizai.client.ui.components.StudentStudyComponents.panel(a.title(),com.quizai.client.ui.components.StudentExperienceComponents.row(tile,com.quizai.client.ui.components.StudentExperienceComponents.badge(state,a.activeAttemptId()!=null?"se-purple":a.canStart()?"se-green":"se-neutral")),
                label(className(a),"ss-muted"),label("Mở: "+date(a.opensAt())+"\nĐóng: "+date(a.closesAt()),"ss-body"),label(a.durationMinutes()+" phút · Đã dùng "+a.attemptsUsed()+" / "+a.maxAttempts()+" lượt","ss-muted"));
                Button go=button(a.activeAttemptId()!=null?"Tiếp tục lượt đang làm":a.canStart()?"Bắt đầu làm bài":"Xem chi tiết",()->{if(a.activeAttemptId()!=null)loadAttempt(a.activeAttemptId());else details(a);});go.getStyleClass().add("ss-primary");
                c.getChildren().add(1,new FlowPane(8,8,go,button("Xem chi tiết",()->details(a)),button("Lịch sử / kết quả",()->history(a,c))));nodes.add(c);
            }
            cards.getChildren().setAll(label(items.size()+" bài kiểm tra","ss-section"));
            if(nodes.isEmpty())cards.getChildren().add(com.quizai.client.ui.components.StudentStudyComponents.empty(assignmentValues.isEmpty()?"Chưa có bài kiểm tra nào":"Không tìm thấy bài kiểm tra",assignmentValues.isEmpty()?"Bài được giảng viên giao sẽ xuất hiện tại đây.":"Thử từ khóa hoặc bộ lọc khác.",this::loadAssignments,"Làm mới từ máy chủ"));else cards.getChildren().add(com.quizai.client.ui.components.StudentExperienceComponents.grid(nodes));};
        search.textProperty().addListener((p,o,n)->filter.run());classes.valueProperty().addListener((p,o,n)->filter.run());states.valueProperty().addListener((p,o,n)->filter.run());order.valueProperty().addListener((p,o,n)->filter.run());
        Instant now=Instant.now();var C=com.quizai.client.ui.components.StudentStudyComponents.class;
        workspace.getChildren().setAll(com.quizai.client.ui.components.StudentExperienceComponents.compactHero("Sẵn sàng cho bài kiểm tra tiếp theo?","Theo dõi lịch mở bài và tiếp tục đúng lượt đang làm. Chỉ câu trả lời đã được máy chủ xác nhận mới được chấm.","Làm mới từ máy chủ",this::loadAssignments),
        com.quizai.client.ui.components.StudentExperienceComponents.compactKpis(
        com.quizai.client.ui.components.StudentStudyComponents.kpi("Bài được giao",""+assignmentValues.size(),"Trong dữ liệu trả về","#7047EB","clipboard","exam-total"),
        com.quizai.client.ui.components.StudentStudyComponents.kpi("Có thể bắt đầu",""+assignmentValues.stream().filter(StudentAssignment::canStart).count(),"Quyền từ máy chủ","#36B78B","check","exam-available"),
        com.quizai.client.ui.components.StudentStudyComponents.kpi("Có lượt đang làm",""+assignmentValues.stream().filter(a->a.activeAttemptId()!=null).count(),"Tiếp tục đúng lượt","#568FE9","clock","exam-active"),
        com.quizai.client.ui.components.StudentStudyComponents.kpi("Hết thời gian mở",""+assignmentValues.stream().filter(a->a.closesAt()!=null&&!now.isBefore(a.closesAt())).count(),"Không có nghĩa đã hoàn thành","#E9AA49","clock","exam-closed")),toolbar,cards);filter.run();
    }
    private String className(StudentAssignment a){return classNames.getOrDefault(a.classId(),"Lớp của bài giao · "+a.classId().toString().substring(0,8));}
    private void details(StudentAssignment a){
        String copy=className(a)+"\n"+a.durationMinutes()+" phút / lượt · Còn tối đa "+Math.max(0,a.maxAttempts()-a.attemptsUsed())+" lượt\nMở: "+date(a.opensAt())+"\nĐóng: "+date(a.closesAt())+"\n\nMỗi câu được lưu online và chỉ tính sau ACK. Hết giờ, máy chủ chốt phần đã ghi nhận. Bạn có thể nộp bài chưa trả lời hết. QuizAI không cung cấp AI trong bài kiểm tra.";
        var d=com.quizai.client.ui.components.StudentExperienceComponents.dialog(examRoot,a.title(),label(copy,"ss-body"),a.activeAttemptId()!=null?"Tiếp tục làm bài":"Xác nhận bắt đầu");
        var yes=d.getDialogPane().getButtonTypes().get(1);d.getDialogPane().lookupButton(yes).setDisable(a.activeAttemptId()==null&&!a.canStart()&&!startRequestIds.containsKey(a.id()));dialogs.add(d);var result=d.showAndWait();dialogs.remove(d);
        if(result.orElse(null)==yes&&active){if(a.activeAttemptId()!=null)loadAttempt(a.activeAttemptId());else{UUID request=startRequestIds.computeIfAbsent(a.id(),k->UUID.randomUUID());run(()->api.start(a.id(),request).whenComplete((v,e)->{if(e!=null&&!LearningStudioModel.unknown(e))Platform.runLater(()->{if(active)startRequestIds.remove(a.id(),request);});}),v->{startRequestIds.remove(a.id());showAttempt(v);});}}
    }
    private void history(StudentAssignment a,VBox parent){run(()->api.studentAttempts(a.id()),items->{VBox rows=new VBox(8);if(items.isEmpty())rows.getChildren().add(label("Chưa có lượt làm.","ss-muted"));for(var item:items)rows.getChildren().add(button("Lượt "+item.attemptNo()+" · "+StudentExamModel.state(item.status())+" · "+(item.scoreAvailable()?StudentExamModel.score(item.normalizedScore()):"Chờ công bố điểm"),()->loadAttempt(item.id())));parent.getChildren().add(rows);});}
    private void modernAttempt(Attempt value){
        boolean live="IN_PROGRESS".equals(value.status());
        questionIndex=Math.min(questionIndex,Math.max(0,value.questions().size()-1));
        for(var q:value.questions()){Label status=label(q.serverSavedAt()==null?"Chưa có câu trả lời được xác nhận":"Đã được máy chủ xác nhận · "+date(q.serverSavedAt()),"ss-muted");answers.put(q.id(),new AnswerState(q,status));}
        String title=assignmentValues.stream().filter(a->a.id().equals(value.assignmentId())).map(StudentAssignment::title).findFirst().orElse("Bài kiểm tra được giao");
        summary=label("","ss-muted");answerProgress=new ProgressBar();answerProgress.setMaxWidth(Double.MAX_VALUE);clock.getStyleClass().add("se-clock");
        VBox header=new VBox(8,com.quizai.client.ui.components.StudentExperienceComponents.row(label(title,"ss-section"),com.quizai.client.ui.components.StudentExperienceComponents.space(),clock),label("Lượt "+value.attemptNo()+" · "+StudentExamModel.state(value.status()),"ss-muted"),summary,answerProgress);header.getStyleClass().add("ss-player-header");
        questionHost=new VBox(16);questionHost.setMinWidth(0);questionHost.getStyleClass().addAll("ss-panel","ss-question");navigator=new FlowPane(8,8);VBox nav=com.quizai.client.ui.components.StudentStudyComponents.panel("Danh sách câu hỏi",navigator,label("Xanh: đã trả lời được xác nhận. Viền tím: đang xem. Dấu …: đang lưu. Dấu !: chưa xác nhận. Không thể hiện đúng/sai.","ss-note"));
        VBox middle=new VBox(16);middle.getStyleClass().add("ss-body-wrap");
        if(!live){middle.getChildren().add(com.quizai.client.ui.components.StudentStudyComponents.panel("SUBMITTED".equals(value.status())?"Nộp bài thành công":"Bài kiểm tra đã kết thúc",label(title,"ss-section"),label(value.scoreAvailable()?"Điểm: "+StudentExamModel.score(value.normalizedScore()):"Điểm đang chờ công bố","ss-result-value"),label(value.questions().size()+" câu hỏi · Lượt "+value.attemptNo(),"ss-muted"),label(value.answerAvailable()?"Đáp án đã được công bố. Chọn Xem đáp án để xem lại bài.":"Đáp án chưa được công bố. Bạn có thể xem khi bài kiểm tra kết thúc an toàn và đến giờ công bố.","ss-muted")));middle.setAlignment(javafx.geometry.Pos.TOP_CENTER);((Region)middle.getChildren().getFirst()).setMaxWidth(860);clock.setText("");summary.setVisible(false);summary.setManaged(false);answerProgress.setVisible(false);answerProgress.setManaged(false);}
        var review=new com.quizai.client.ui.components.StudentStudyComponents.Pair(questionHost,nav,900,.72);
        review.setVisible(live);review.setManaged(live);middle.getChildren().add(review);
        BorderPane player=new BorderPane();player.setTop(header);player.setCenter(com.quizai.client.ui.components.StudentExperienceComponents.scroll(middle));
        submit=button("Nộp những câu đã được xác nhận",this::confirmSubmit);submit.getStyleClass().add("ss-primary");submit.setVisible(live);submit.setManaged(live);
        FlowPane footer=new FlowPane(12,8,button(live?"Danh sách bài":"Quay về danh sách bài kiểm tra",()->{if(confirmDiscard())loadAssignments();}),button(live?"Đọc lại trạng thái từ máy chủ":"Làm mới kết quả",()->{if(submitUncertain||confirmDiscard())loadAttempt(value.id());}),submit);footer.getStyleClass().add("ss-player-footer");player.setBottom(footer);examRoot.setCenter(player);
        renderQuestion();chrome();updateSubmit();
        if(!live&&value.answerAvailable())footer.getChildren().add(button("Xem đáp án",()->{review.setVisible(true);review.setManaged(true);questionIndex=0;renderQuestion();questionHost.requestFocus();}));
        if(live){if(!value.serverTime().isBefore(value.deadlineAt())){deadlineObserved=true;answerEditors.forEach(n->n.setDisable(true));clock.setText("Đã đến hạn · đọc lại trạng thái máy chủ");updateSubmit();}else{countdown=new Timeline(new KeyFrame(Duration.seconds(1),e->tick()));countdown.setCycleCount(Timeline.INDEFINITE);countdown.play();tick();}}
    }
    private void renderQuestion(){
        questionHost.getChildren().clear();answerEditors.clear();if(answers.isEmpty()){questionHost.getChildren().add(label("Không có nội dung được phép hiển thị.","ss-muted"));return;}
        var list=new ArrayList<>(answers.values());var a=list.get(questionIndex);ToggleGroup group=new ToggleGroup();VBox options=new VBox(12);int i=0;
        for(var o:a.question.options()){RadioButton radio=new RadioButton((char)('A'+i++)+".  "+o.text());radio.setToggleGroup(group);radio.setWrapText(true);radio.setMaxWidth(Double.MAX_VALUE);radio.getStyleClass().add("ss-option");radio.setSelected(Objects.equals(a.selected,o.key()));radio.setOnAction(e->change(a,o.key()));options.getChildren().add(radio);}
        HBox actions=row(button("Bỏ chọn",()->{group.selectToggle(null);change(a,null);}),button("Gửi lại câu này",()->retry(a)));
        boolean locked=submitUncertain||deadlineObserved||!"IN_PROGRESS".equals(attempt.status());options.setDisable(locked);actions.setDisable(locked);answerEditors.addAll(List.of(options,actions));
        questionHost.getChildren().addAll(label("Câu "+(questionIndex+1)+" / "+answers.size(),"ss-muted"),label(a.question.stem(),"ss-question-stem"),options,a.status);
        if("IN_PROGRESS".equals(attempt.status()))questionHost.getChildren().add(actions);
        if(attempt.answerAvailable()&&a.question.correctOptionKey()!=null)questionHost.getChildren().add(label("Đáp án được công bố: "+a.question.options().stream().filter(o->o.key().equals(a.question.correctOptionKey())).map(SafeOption::text).findFirst().orElse("—"),"ss-body"));
        Button prev=button("Câu trước",()->{questionIndex--;renderQuestion();chrome();});prev.setDisable(questionIndex==0);Button next=button("Câu tiếp theo",()->{questionIndex++;renderQuestion();chrome();});next.setDisable(questionIndex==list.size()-1);questionHost.getChildren().add(row(prev,com.quizai.client.ui.components.StudentExperienceComponents.space(),next));
    }
    private void chrome(){if(summary==null||navigator==null||attempt==null)return;long count=answers.values().stream().filter(a->a.confirmed!=null).count(),dirty=answers.values().stream().filter(AnswerState::dirty).count();summary.setText(count+" / "+answers.size()+" câu đã trả lời được xác nhận · "+(answers.size()-count)+" chưa trả lời · "+dirty+" đang lưu/chưa xác nhận");answerProgress.setProgress(answers.isEmpty()?0:(double)count/answers.size());navigator.getChildren().clear();int i=0;for(var a:answers.values()){int index=i++;Button b=button(""+(index+1)+(a.pending>0?" …":a.dirty()?" !":""),()->{questionIndex=index;renderQuestion();chrome();});b.getStyleClass().add("ss-question-number");if(a.confirmed!=null)b.getStyleClass().add("ss-answered");if(index==questionIndex)b.getStyleClass().add("ss-current");b.setAccessibleText("Câu "+(index+1)+" · "+(a.dirty()?"Chưa xác nhận":a.confirmed!=null?"Đã trả lời được xác nhận":"Chưa trả lời"));navigator.getChildren().add(b);}}
    private void change(AnswerState answer,String key) {
        if(!active||submitUncertain||attempt==null||deadlineObserved||!"IN_PROGRESS".equals(attempt.status()))return;
        if(Objects.equals(answer.selected,key))return;
        answer.selected=key;answer.revision++;answer.failed=false;send(answer);
    }
    private void retry(AnswerState answer){if(!submitUncertain&&!deadlineObserved&&answer.pending==0&&answer.dirty())send(answer);}
    private void send(AnswerState answer) {
        long revision=answer.revision;String selected=answer.selected;UUID attemptId=attempt.id();answer.pending++;
        answer.status.setText("Đang gửi · chưa được xác nhận (phiên bản "+revision+")");updateSubmit();
        api.save(attemptId,answer.question.id(),selected,revision).whenComplete((ack,error)->Platform.runLater(()->{
            if(!active||attempt==null||!attempt.id().equals(attemptId)||answers.get(answer.question.id())!=answer)return;
            answer.pending--;
            if(error==null){
                if(ack.answerRevision()>=answer.acknowledged)answer.confirmed=ack.selectedOptionKey();
                answer.acknowledged=Math.max(answer.acknowledged,ack.answerRevision());
                if(ack.answerRevision()==answer.revision&&Objects.equals(ack.selectedOptionKey(),answer.selected)){
                    answer.failed=false;answer.status.setText("Đã được máy chủ xác nhận · "+date(ack.serverSavedAt()));
                }else if(answer.pending==0&&(ack.answerRevision()>=answer.revision||answer.acknowledged<answer.revision)){
                    answer.failed=true;answer.status.setText("Có thay đổi chưa được xác nhận. Hãy đọc lại trạng thái máy chủ.");
                }
            }else if(revision==answer.revision){
                answer.failed=true;answer.status.setText("Chưa được xác nhận — "+AuthController.friendly(error)+" Dùng Gửi lại câu này.");handleExpired(error);
            }
            updateSubmit();
        }));
    }
    private void updateSubmit(){if(!legacy)chrome();if(submit!=null)submit.setDisable(busy||deadlineObserved||attempt==null||!"IN_PROGRESS".equals(attempt.status())||answers.values().stream().anyMatch(AnswerState::dirty));}
    private void tick(){
        if(!active||attempt==null)return;
        Instant estimated=serverAnchor.plusNanos(Math.max(0,System.nanoTime()-serverAnchorNanos));
        long remaining=Math.max(0,(java.time.Duration.between(estimated,attempt.deadlineAt()).toMillis()+999)/1000);
        if(!estimated.isBefore(attempt.deadlineAt())){
            deadlineObserved=true;stopCountdown();answerEditors.forEach(node->node.setDisable(true));clock.setText("Đã đến hạn — đang kiểm tra kết quả từ máy chủ.");examRoot.setDisable(true);
            run(()->api.attempt(attempt.id()),value->{examRoot.setDisable(false);showAttempt(value);if("IN_PROGRESS".equals(value.status()))message.setText("Đang chờ máy chủ chốt các câu đã xác nhận. Hãy đọc lại trạng thái.");});
        }else {clock.setText(String.format("Còn %02d:%02d",remaining/60,remaining%60));if(!legacy)clock.setStyle("-fx-text-fill:"+(remaining<60?"#B42332":remaining<300?"#986000":"#5930C9")+";");}
    }
    private void confirmSubmit(){
        if(answers.values().stream().anyMatch(AnswerState::dirty)){message.setText("Còn câu chưa được xác nhận. Gửi lại hoặc đọc trạng thái máy chủ trước khi nộp.");return;}
        if(busy||deadlineObserved||attempt==null||!"IN_PROGRESS".equals(attempt.status()))return;
        long count=answers.values().stream().filter(a->a.confirmed!=null&&!a.dirty()).count();
        var d=com.quizai.client.ui.components.StudentExperienceComponents.dialog(examRoot,"Nộp bài kiểm tra",
            label("Tổng: "+answers.size()+" câu · Đã xác nhận: "+count+" · Chưa trả lời: "+(answers.size()-count)+"\n"+clock.getText()+"\nBạn không thể sửa sau khi nộp.","ss-body"),"Xác nhận nộp bài");
        dialogs.add(d);var result=d.showAndWait();dialogs.remove(d);
        if(result.isPresent()&&result.get().getButtonData()==ButtonBar.ButtonData.OK_DONE&&active&&!busy&&!deadlineObserved&&attempt!=null&&"IN_PROGRESS".equals(attempt.status())&&answers.values().stream().noneMatch(AnswerState::dirty)){
            if(submitRequestId==null)submitRequestId=UUID.randomUUID();UUID requestId=submitRequestId;
            submitUncertain=true;answerEditors.forEach(n->n.setDisable(true));
            run(()->api.submit(attempt.id(),requestId).whenComplete((v,e)->{if(e!=null&&!LearningStudioModel.unknown(e))Platform.runLater(()->{if(active){submitUncertain=false;if(!legacy)renderQuestion();else answerEditors.forEach(n->n.setDisable(deadlineObserved));}});}),value->{showAttempt(value);message.setText("Máy chủ xác nhận: "+StudentExamModel.state(value.status()));});
        }
    }
    private <T> void run(Supplier<CompletableFuture<T>> action,Consumer<T> success){
        if(!active||busy)return;busy=true;examRoot.setDisable(true);progress.setVisible(true);progress.setManaged(true);message.setText("Đang kết nối máy chủ…");
        CompletableFuture<T> future;try{future=action.get();}catch(RuntimeException error){future=CompletableFuture.failedFuture(error);}
        future.whenComplete((value,error)->Platform.runLater(()->{
            if(!active)return;busy=false;examRoot.setDisable(false);progress.setVisible(false);progress.setManaged(false);
            if(error==null){message.setText("");success.accept(value);}else{
                message.setText((submitUncertain?"Kết quả nộp chưa xác nhận. Đọc lại trạng thái; khi thử nộp lại vẫn dùng cùng mã yêu cầu. ":"")+AuthController.friendly(error));handleExpired(error);
                if(!legacy&&!assignmentsLoaded&&attempt==null){workspace.getChildren().setAll(com.quizai.client.ui.components.StudentStudyComponents.empty("Chưa tải được bài kiểm tra","Kiểm tra kết nối và thử lại.",this::loadAssignments,"Thử tải lại"));examRoot.setCenter(com.quizai.client.ui.components.StudentExperienceComponents.scroll(workspace));}
                else if(workspace.getChildren().isEmpty())workspace.getChildren().add(button("Thử tải lại",()->run(action,success)));
            }updateSubmit();
        }));
    }
    private void handleExpired(Throwable error){while(error.getCause()!=null&&!(error instanceof ApiException))error=error.getCause();if(error instanceof ApiException e&&e.status()==401)expired.run();}
    public boolean confirmDiscard(){
        if(busy){message.setText("Đang chờ máy chủ. Vui lòng đợi trước khi rời màn hình.");return false;}
        if(!startRequestIds.isEmpty()){message.setText("Kết quả bắt đầu chưa rõ. Hãy thử lại với cùng mã yêu cầu hoặc làm mới để tìm lượt đã tạo trước khi rời màn hình.");return false;}
        if(submitUncertain){message.setText("Kết quả nộp chưa rõ. Hãy đọc lại trạng thái hoặc thử nộp lại với cùng mã yêu cầu.");return false;}
        if(answers.values().stream().noneMatch(AnswerState::dirty))return true;
        Alert dialog=new Alert(Alert.AlertType.CONFIRMATION,"Có câu trả lời chưa được máy chủ xác nhận. Rời màn hình sẽ bỏ những thay đổi này; chỉ câu đã được máy chủ xác nhận được giữ.",ButtonType.OK,ButtonType.CANCEL);
        dialog.initOwner(examRoot.getScene().getWindow());dialog.getDialogPane().getStyleClass().addAll("theme-light","qa-study");dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());dialog.setHeaderText("Rời lượt đang làm?");dialogs.add(dialog);var result=dialog.showAndWait();dialogs.remove(dialog);return active&&result.orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    private void stopCountdown(){if(countdown!=null){countdown.stop();countdown=null;}}
    @Override public void close(){active=false;stopCountdown();for(var d:List.copyOf(dialogs)){d.setResult(null);d.close();}dialogs.clear();}
    private static Label label(String text,String style){Label value=new Label(text);value.setWrapText(true);value.getStyleClass().add(style);return value;}
    private static Button button(String text,Runnable action){Button value=new Button(text);value.setOnAction(e->action.run());return value;}
    private static VBox card(Node...nodes){VBox value=new VBox(12,nodes);value.getStyleClass().add("card");return value;}
    private static HBox row(Node...nodes){HBox value=new HBox(12,nodes);value.setAlignment(javafx.geometry.Pos.CENTER_LEFT);return value;}
    private static String date(Instant value){return value==null?"—":DATE.format(value);}
    private static String score(BigDecimal value){return value==null?"Chưa có điểm":value.multiply(BigDecimal.TEN).stripTrailingZeros().toPlainString()+" / 10";}
}
