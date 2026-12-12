package com.quizai.client.ui.controllers;

import com.quizai.client.ui.components.*;
import com.quizai.client.ui.navigation.*;
import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.StudyModels.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
import static com.quizai.client.ui.components.StudentExperienceComponents.*;

/** Five independent owner-scoped metadata reads. No document text, AI, attempt fanout or writes. */
public final class StudentOverviewWorkspace extends StudentAreaWorkspace {
    private static final class Slot<T> {
        final String name;final Supplier<CompletableFuture<List<T>>> fetch;
        List<T> data;boolean loading=true,failed;long serial;
        Slot(String name,Supplier<CompletableFuture<List<T>>> fetch){this.name=name;this.fetch=fetch;}
        boolean ready(){return data!=null&&!loading&&!failed;}
        List<T> values(){return data==null?List.of():data;}
    }
    private final Slot<ClassView> classes;
    private final Slot<StudentAssignment> assignments;
    private final Slot<PrivateQuiz> quizzes;
    private final Slot<Practice> history;
    private final Slot<Document> documents;
    private final List<Slot<?>> slots;
    private final Consumer<StudyRoute> studyRoute;
    private final Consumer<StudentRoute> studentRoute;
    private final Consumer<Boolean> examState;
    private final VBox metrics=new VBox(),examPanel=new VBox(),continuePanel=new VBox(),activityPanel=new VBox(),effectPanel=new VBox(),resultsPanel=new VBox(),documentsPanel=new VBox();
    private final StudentOverviewComponents.Panels panels;
    private final VBox onboarding=new VBox(12);
    private final Button begin,tutor,refresh;

    public StudentOverviewWorkspace(QuizApiClient api,Runnable expired,Consumer<StudyRoute> study,Consumer<StudentRoute> navigate,Consumer<Boolean> guard){
        super(api,expired);studyRoute=study;studentRoute=navigate;examState=guard;
        setId("student-overview");getStyleClass().add("student-overview");getStylesheets().add(getClass().getResource("/css/student-overview.css").toExternalForm());
        classes=new Slot<>("classes",client::listClasses);
        assignments=new Slot<>("assignments",client.v2()::studentAssignments);
        quizzes=new Slot<>("quizzes",client.study()::quizzes);
        history=new Slot<>("history",client.study()::history);
        documents=new Slot<>("documents",client.study()::documents);
        slots=List.of(classes,assignments,quizzes,history,documents);
        begin=primary("Bắt đầu học",this::beginLearning);begin.setId("overview-begin");begin.setGraphic(icon("book"));
        tutor=button("Gia sư AI",()->studyRoute.accept(new StudyRoute(Screen.TUTOR)));tutor.setId("overview-tutor");tutor.setGraphic(icon("spark"));
        refresh=button("Làm mới",this::refresh);refresh.setId("overview-refresh");refresh.setGraphic(icon("refresh"));
        VBox copy=new VBox(12,text("Chào "+api.currentUser().label()+"! Cùng học hôm nay nhé.","ov-hero-title"),text("Tiếp nối việc học của bạn, sẵn sàng cho bài kiểm tra tiếp theo.","ov-hero-copy"),new FlowPane(12,10,begin,tutor,refresh));copy.setMinWidth(0);HBox.setHgrow(copy,Priority.ALWAYS);
        var art=StudentOverviewComponents.illustration();HBox hero=new HBox(24,copy,art);hero.setAlignment(javafx.geometry.Pos.CENTER_LEFT);hero.getStyleClass().add("ov-hero");hero.widthProperty().addListener((p,o,n)->{boolean visible=n.doubleValue()>950;art.setVisible(visible);art.setManaged(visible);});
        panels=new StudentOverviewComponents.Panels(examPanel,continuePanel,activityPanel,effectPanel,resultsPanel,documentsPanel);
        onboarding.getStyleClass().add("ss-panel");onboarding.setId("overview-empty-guide");onboarding.getChildren().setAll(text("Bắt đầu hành trình học tập của bạn","ss-section"),text("Tham gia lớp bằng mã giảng viên cung cấp, hoặc nhập tài liệu để tạo bộ đề riêng.","ss-body"),new FlowPane(12,12,button("Tham gia lớp",()->navigate(Screen.CLASSES)),button("Nhập tài liệu",()->navigate(Screen.DOCUMENTS)),primary("Tạo bộ đề đầu tiên",()->navigate(Screen.DOCUMENTS))));
        VBox shortcuts=new VBox(10,text("Truy cập nhanh","ss-section"),kpis(shortcut("Tạo bộ đề AI","spark",Screen.DOCUMENTS),shortcut("Tài liệu học tập","file",Screen.DOCUMENTS),shortcut("Bộ đề cá nhân","layers",Screen.QUIZZES),shortcut("Tham gia lớp","users",Screen.CLASSES)));
        body.getChildren().setAll(hero,metrics,onboarding,panels,shortcuts);refresh();
    }
    private Button shortcut(String title,String icon,Screen screen){Button b=button(title,()->navigate(screen));b.setGraphic(icon(icon));b.setMaxWidth(Double.MAX_VALUE);b.getStyleClass().add("ov-shortcut");return b;}
    private void navigate(Screen screen){if(screen==Screen.DOCUMENTS||screen==Screen.PRACTICE||screen==Screen.QUIZZES||screen==Screen.TUTOR)studyRoute.accept(new StudyRoute(screen));else studentRoute.accept(new StudentRoute(screen));}
    private void beginLearning(){var active=assignments.values().stream().filter(a->a.activeAttemptId()!=null).findFirst();if(active.isPresent())openExam(active.get());else navigate(Screen.PRACTICE);}
    private void openExam(StudentAssignment a){studentRoute.accept(new StudentRoute(Screen.EXAMS,a.id(),a.classId(),null,a.activeAttemptId(),StudentRoute.ResultsTab.OFFICIAL));}
    private void openResults(boolean study){studentRoute.accept(new StudentRoute(Screen.RESULTS,null,null,null,null,study?StudentRoute.ResultsTab.SELF_STUDY:StudentRoute.ResultsTab.OFFICIAL));}
    private void refresh(){for(var slot:slots){slot.data=null;slot.failed=false;slot.loading=true;}render();for(var slot:slots)load(slot,false);}
    private <T>void load(Slot<T> slot,boolean update){long request=++slot.serial;slot.loading=true;slot.failed=false;slot.data=null;if(update)render();CompletableFuture<List<T>> future;try{future=slot.fetch.get();}catch(RuntimeException e){future=CompletableFuture.failedFuture(e);}future.whenComplete((v,e)->Platform.runLater(()->{
        if(!active||request!=slot.serial)return;
        if(e!=null&&LearningStudioModel.status(e)==401){expired.run();return;}
        slot.loading=false;slot.failed=e!=null;slot.data=e==null?List.copyOf(v):null;
        if(slot==assignments&&e==null)examState.accept(assignments.values().stream().anyMatch(a->a.activeAttemptId()!=null));render();
    }));}
    private boolean pending(VBox target,String title,Slot<?> slot){if(slot.ready())return false;VBox box=panel(title);if(slot.loading)box.getChildren().add(loading("Đang tải dữ liệu…"));else{Button retry=button("Thử tải lại",()->load(slot,true));retry.setId("overview-retry-"+slot.name);box.getChildren().addAll(text("Chưa tải được dữ liệu. Kiểm tra kết nối rồi thử lại.","ss-muted"),retry);}target.getChildren().setAll(box);return true;}
    private VBox metric(String label,String value,String scope,String color,String icon,String id,Runnable action){
        VBox content=kpi(label,value,scope,color,icon,id);
        VBox box=new VBox(){@Override public void executeAccessibleAction(javafx.scene.AccessibleAction kind,Object... args){if(kind==javafx.scene.AccessibleAction.FIRE)action.run();else super.executeAccessibleAction(kind,args);}};
        box.setSpacing(content.getSpacing());box.getStyleClass().addAll(content.getStyleClass());box.getStyleClass().add("ov-kpi");var children=List.copyOf(content.getChildren());content.getChildren().clear();box.getChildren().setAll(children);box.setMinWidth(0);box.setMaxWidth(Double.MAX_VALUE);box.setFocusTraversable(true);box.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);box.setAccessibleText(label+": "+value+". "+scope);
        box.setOnMouseClicked(e->{if(e.getButton()==javafx.scene.input.MouseButton.PRIMARY){box.requestFocus();action.run();}});box.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER||e.getCode()==KeyCode.SPACE){e.consume();action.run();}});return box;
    }
    private String count(Slot<?> slot){return slot.loading?"…":slot.failed?"Chưa tải được":""+slot.values().size();}
    private void render(){
        boolean activeExam=assignments.values().stream().anyMatch(a->a.activeAttemptId()!=null);
        begin.setText(activeExam?"Tiếp tục bài kiểm tra":"Bắt đầu học");tutor.setDisable(!assignments.ready()||activeExam);tutor.setTooltip(new Tooltip(activeExam?"Gia sư AI không khả dụng khi có lượt kiểm tra đang làm.":!assignments.ready()?"Đợi kiểm tra trạng thái bài kiểm tra từ máy chủ.":"Hỏi đáp từ tài liệu PDF của bạn"));
        var summary=StudentStudyModel.summary(history.values());
        String eligible=assignments.loading?"…":assignments.failed?"Chưa tải được":""+assignments.values().stream().filter(StudentAssignment::canStart).count();
        String accuracy=history.loading?"…":history.failed?"Chưa tải được":StudentStudyModel.percent(summary.accuracy());
        GridPane stats=kpis(metric("Lớp đang tham gia",count(classes),"Các lớp đang tham gia",PURPLE,"users","overview-class-count",()->navigate(Screen.CLASSES)),metric("Có thể bắt đầu",eligible,"Quyền từ máy chủ",BLUE,"clipboard","overview-exam-count",()->navigate(Screen.EXAMS)),metric("Bộ đề cá nhân",count(quizzes),"Tối đa 100 bộ đề đã tải",GREEN,"layers","overview-quiz-count",()->navigate(Screen.QUIZZES)),metric("Tỷ lệ đúng tự học",accuracy,"Tổng đúng / tổng câu · 50 lượt",AMBER,"chart","overview-accuracy",()->openResults(true)));
        stats.widthProperty().addListener((p,o,n)->Platform.runLater(()->{if(active){metrics.requestLayout();body.requestLayout();if(getCenter() instanceof ScrollPane scroll)scroll.requestLayout();requestLayout();}}));metrics.setId("overview-metrics");panels.setId("overview-panels");metrics.getChildren().setAll(stats);
        boolean newAccount=slots.stream().allMatch(s->s.ready()&&s.values().isEmpty());onboarding.setVisible(newAccount);onboarding.setManaged(newAccount);panels.setVisible(!newAccount);panels.setManaged(!newAccount);
        renderExams();renderContinue();renderActivity();renderEffect();renderResults();renderDocuments();
    }
    private VBox heading(String title,Runnable all){Button more=button("Xem tất cả",all);more.getStyleClass().add("ov-link");VBox box=new VBox(12,row(text(title,"ss-section"),space(),more));box.getStyleClass().add("ss-panel");box.setMinWidth(0);return box;}
    private void renderExams(){if(pending(examPanel,"Bài kiểm tra cần chú ý",assignments))return;VBox box=heading("Bài kiểm tra cần chú ý",()->navigate(Screen.EXAMS));var list=StudentOverviewModel.attention(assignments.values(),Instant.now());if(list.isEmpty())box.getChildren().addAll(text("Không có bài cần bắt đầu hoặc tiếp tục trong dữ liệu hiện tại.","ss-muted"),text("Bài đã hết thời gian mở vẫn được giữ ở danh sách bài kiểm tra.","ss-note"));for(var a:list){String status=StudentExamModel.status(a,Instant.now());VBox copy=new VBox(4,text(a.title(),"ss-row-title"),text(StudentOverviewModel.className(a.classId(),classes.values()),"ss-muted"),text((a.activeAttemptId()!=null||a.canStart()?"Hạn đóng: ":"Mở: ")+LearningStudioModel.date(a.activeAttemptId()!=null||a.canStart()?a.closesAt():a.opensAt()),"ss-note"),badge(status,a.activeAttemptId()!=null?"se-purple":a.canStart()?"se-green":"se-neutral"));copy.setMinWidth(0);HBox.setHgrow(copy,Priority.ALWAYS);Button action=button(a.activeAttemptId()!=null?"Tiếp tục":a.canStart()?"Bắt đầu":"Chi tiết",()->openExam(a));action.setId("overview-exam-"+a.id());action.setMinWidth(88);if(a.activeAttemptId()!=null)action.getStyleClass().add("ss-primary");HBox line=row(icon("clipboard"),copy,action);line.getStyleClass().add("ov-data-row");box.getChildren().add(line);}examPanel.getChildren().setAll(box);}
    private void renderContinue(){if(pending(continuePanel,"Tiếp tục luyện tập",history))return;VBox box=heading("Tiếp tục luyện tập",()->navigate(Screen.PRACTICE));var ongoing=StudentOverviewModel.continuation(history.values());if(ongoing.isEmpty())box.getChildren().addAll(text("Chưa có lượt luyện tập đang làm.","ss-muted"),button("Chọn bộ đề luyện tập",()->navigate(Screen.QUIZZES)));for(var p:ongoing){VBox copy=new VBox(4,text(StudentOverviewModel.quizTitle(p.quizId(),quizzes.values()),"ss-row-title"),text("Bắt đầu: "+LearningStudioModel.date(p.startedAt()),"ss-note"),text("Đang luyện tập","ss-muted"));copy.setMinWidth(0);HBox.setHgrow(copy,Priority.ALWAYS);Button resume=button("Tiếp tục",()->studentRoute.accept(new StudentRoute(Screen.PRACTICE,null,null,p.id())));resume.setId("overview-practice-"+p.id());resume.setMinWidth(88);box.getChildren().add(row(copy,resume));}continuePanel.getChildren().setAll(box);}
    private void renderActivity(){if(history.ready()&&history.values().isEmpty()){activityPanel.getChildren().clear();activityPanel.setVisible(false);activityPanel.setManaged(false);return;}activityPanel.setVisible(!history.ready()||!history.values().isEmpty());activityPanel.setManaged(activityPanel.isVisible());if(pending(activityPanel,"Hoạt động luyện tập",history))return;VBox box=panel("Hoạt động trong 7 ngày đã tải",StudentOverviewComponents.activity(StudentStudyModel.days(history.values(),LocalDate.now(),ZoneId.systemDefault())));activityPanel.getChildren().setAll(box);}
    private void renderEffect(){if(history.ready()&&history.values().isEmpty()){effectPanel.getChildren().clear();effectPanel.setVisible(false);effectPanel.setManaged(false);return;}effectPanel.setVisible(!history.ready()||!history.values().isEmpty());effectPanel.setManaged(effectPanel.isVisible());if(pending(effectPanel,"Hiệu quả tự học",history))return;var s=StudentStudyModel.summary(history.values());VBox box=donut("Hiệu quả tự học",List.of(new Slice("Trả lời đúng",s.correct(),GREEN),new Slice("Còn lại (gồm bỏ trống)",s.questions()-s.correct(),ROSE)),StudentStudyModel.percent(s.accuracy()));box.getChildren().addAll(text("Chỉ lượt hoàn thành có dữ liệu tổng hợp hợp lệ · 50 lượt gần nhất.","ss-note"),button("Xem thống kê tự học",()->openResults(true)));effectPanel.getChildren().setAll(box);}
    private void renderResults(){if(pending(resultsPanel,"Kết quả kiểm tra",assignments))return;var score=StudentExamModel.scores(assignments.values());VBox box=heading("Kết quả kiểm tra",()->openResults(false));if(score.published()==0)box.getChildren().add(text("Chưa có điểm đã công bố. Điểm chưa công bố không được tính thành 0.","ss-muted"));else{box.getChildren().addAll(text(score.published()+" bài có điểm đã công bố","ss-muted"),text("Trung bình: "+StudentExamModel.score(score.average())+"  ·  Cao nhất: "+StudentExamModel.score(score.highest()),"ov-score-summary"));assignments.values().stream().filter(a->StudentExamModel.released(a)!=null).sorted(Comparator.comparing(StudentAssignment::title)).limit(3).forEach(a->{Label name=text(a.title(),"ss-body");name.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(name,Priority.ALWAYS);box.getChildren().add(row(name,text(StudentExamModel.score(StudentExamModel.released(a)),"ss-row-title")));});box.getChildren().add(text("Mỗi bài một điểm tốt nhất. Danh sách sắp theo tên; không suy diễn thời điểm đạt điểm.","ss-note"));}resultsPanel.getChildren().setAll(box);}
    private void renderDocuments(){if(pending(documentsPanel,"Tài liệu mới nhập",documents))return;VBox box=heading("Tài liệu mới nhập",()->navigate(Screen.DOCUMENTS));if(documents.values().isEmpty())box.getChildren().addAll(text("Thư viện tài liệu đang trống.","ss-muted"),button("Nhập tài liệu đầu tiên",()->navigate(Screen.DOCUMENTS)));for(var d:StudentOverviewModel.documents(documents.values())){Label file=text(LearningStudioModel.type(d.inputType()),"ov-file");file.setStyle("-fx-background-color:"+LearningStudioModel.tint(d.inputType())+";-fx-text-fill:"+LearningStudioModel.color(d.inputType())+";");VBox copy=new VBox(4,text(LearningStudioModel.name(d),"ss-row-title"),text(LearningStudioModel.state(d)+" · "+LearningStudioModel.date(d.createdAt()),"ss-note"));copy.setMinWidth(0);HBox.setHgrow(copy,Priority.ALWAYS);Button open=button("Mở",()->studyRoute.accept(new StudyRoute(Screen.DOCUMENTS,d.id(),null)));open.setId("overview-document-"+d.id());box.getChildren().add(row(file,copy,open));}box.getChildren().add(text("Theo ngày nhập · tối đa 100 tài liệu đã tải.","ss-note"));documentsPanel.getChildren().setAll(box);}
    @Override public void close(){for(var s:slots){s.serial++;s.data=null;}for(var p:List.of(examPanel,continuePanel,activityPanel,effectPanel,resultsPanel,documentsPanel))p.getChildren().clear();super.close();}
}
