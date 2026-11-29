package com.quizai.admin.ui.controllers;

import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

/** Teacher workflows consume REST; all results are rendered only after a completed request. */
public final class TeacherWorkspaceController extends AsyncController {
    private V2ApiClient v2;
    private UUID assignmentQuizId;
    public void setAssignmentQuizId(UUID id){assignmentQuizId=id;}
    private Screen screen;
    private List<Quiz> quizzes=List.of();
    private List<ClassView> classes=List.of();
    private List<Assignment> assignments=List.of();
    private static final DateTimeFormatter DISPLAY=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public void configure(QuizApiClient api, Runnable expired, Screen screen, Consumer<Screen> navigate) {
        configureApi(api,expired); v2=api.v2(); this.screen=screen;
        workspace.getChildren().setAll(label(screen.title(),"page-title"),button("Thử tải lại",()->{
            if(screen==Screen.CLASSES)loadClasses();
            else if(screen==Screen.SUMMARY)loadSummary();
            else if(screen==Screen.ASSIGN||screen==Screen.RESULTS)loadAssignments();
        }));
        if(screen==Screen.OVERVIEW) {
            workspace.getChildren().setAll(label("Không gian giảng dạy", "page-title"),
                    label(api.currentUser().email(), "muted"),
                    card(label("Chuẩn bị và giao bài", "section-title"),label("Tạo lớp, duyệt câu hỏi và tạo bộ đề trước khi giao cho sinh viên.","muted"),
                            row(button("Quản lý lớp",()->navigate.accept(Screen.CLASSES)),button("Bộ đề",()->navigate.accept(Screen.QUIZZES)),button("Ngân hàng câu hỏi",()->navigate.accept(Screen.BANK)),button("Giao bài",()->navigate.accept(Screen.ASSIGN)))),
                    card(label("Kết quả từ máy chủ", "section-title"),button("Xem kết quả bài giao",()->navigate.accept(Screen.RESULTS))));
        } else if(screen==Screen.CLASSES) loadClasses();
        else if(screen==Screen.SUMMARY) loadSummary();
        else if(screen==Screen.ASSIGN||screen==Screen.RESULTS) loadAssignments();
        else workspace.getChildren().setAll(label(screen.title(),"page-title"),label(screen==Screen.LATE?"Duyệt bài muộn được hoãn theo CR-001. Bài thi hiện tại chỉ nhận câu trả lời đã được máy chủ xác nhận đúng hạn.":"Thống kê tự học chưa được kết nối trong bước triển khai này.","muted"));
    }

    private void loadClasses() { run(api::listClasses, values->{classes=values;renderClasses();}); }
    private void renderClasses() {
        TextField name=field("Tên lớp"); name.setId("teacher-class-name");
        workspace.getChildren().setAll(label("Lớp của bạn", "page-title"),
                card(row(name,button("Tạo lớp",()->{
                    if(name.getText().isBlank()){feedback.setText("Nhập tên lớp.");return;}
                    run(()->api.createClass(name.getText().trim()),value->{classes=new ArrayList<>(classes);classes.add(value);renderClasses();feedback.setText("Đã tạo lớp. Mã tham gia: "+value.joinCode());});
                }),button("Làm mới",this::loadClasses))));
        if(classes.isEmpty()) workspace.getChildren().add(label("Chưa có lớp. Tạo lớp để lấy mã tham gia cho sinh viên.","muted"));
        for(ClassView item:classes) {
            Label code=label(item.joinCode()==null?"Mã hiện tại được giữ kín; đổi mã để lấy mã mới.":"Mã tham gia: "+item.joinCode(),"small-heading");
            TextField rename=field("Tên lớp mới"); rename.setText(item.name());
            VBox members=new VBox(8);
            VBox box=card(label(item.name(),"section-title"),code,
                    row(rename,button("Đổi tên",()->run(()->api.updateClass(item.id(),rename.getText().trim(),"ACTIVE"),v->loadClasses()))),
                    row(button(item.joinEnabled()?"Tắt mã tham gia":"Bật mã tham gia",()->run(()->api.setJoinEnabled(item.id(),!item.joinEnabled()),this::replaceClass)),
                            button("Đổi mã",()->run(()->api.rotateJoinCode(item.id()),this::replaceClass)),
                            button("Thành viên",()->run(()->api.listMembers(item.id()),values->{members.getChildren().clear(); if(values.isEmpty())members.getChildren().add(label("Chưa có thành viên đang tham gia.","muted"));for(Member m:values)members.getChildren().add(label(m.email()+" · "+date(m.joinedAt()),"muted"));}))),members);
            workspace.getChildren().add(box);
        }
    }
    private void replaceClass(ClassView updated){classes=classes.stream().map(value->value.id().equals(updated.id())?updated:value).toList();renderClasses();feedback.setText(updated.joinCode()==null?"Đã cập nhật lớp.":"Mã tham gia mới: "+updated.joinCode());}

    private void loadSummary() {
        run(api::listClasses,values->{
            classes=values;
            ComboBox<ClassView> group=combo(classes,ClassView::name);group.setPromptText("Chọn lớp để xem thống kê");group.setId("teacher-summary-class");
            VBox summaries=new VBox(12);summaries.setId("teacher-study-summary");
            Runnable refresh=()->{
                if(group.getValue()==null){feedback.setText("Chọn lớp để xem thống kê tự học.");return;}
                summaries.getChildren().setAll(label("Chưa có thống kê được tải cho lớp đã chọn.","muted"));
                run(()->v2.studySummary(group.getValue().id()),items->renderStudySummary(summaries,items));
            };
            Button refreshButton=button("Làm mới thống kê",refresh);refreshButton.setDisable(classes.isEmpty());
            if(classes.isEmpty())refreshButton.setTooltip(new Tooltip("Tạo lớp trước khi xem thống kê sinh viên."));
            group.setOnAction(e->refresh.run());
            workspace.getChildren().setAll(label("Thống kê tự học tổng hợp", "page-title"),
                    label("Chỉ tổng hợp các lượt luyện tập đã hoàn thành trong thời gian tham gia lớp của thành viên hiện tại. Không hiển thị tài liệu, câu hỏi, câu trả lời hoặc chat riêng của sinh viên.","muted"),
                    row(group,refreshButton),button("Làm mới danh sách lớp",this::loadSummary),summaries);
            if(classes.isEmpty())summaries.getChildren().setAll(label("Chưa có lớp. Tạo lớp và mời sinh viên tham gia để xem thống kê.","muted"));
            else summaries.getChildren().setAll(label("Chọn một lớp ở trên để tải thống kê từ máy chủ.","muted"));
        });
    }
    private void renderStudySummary(VBox host,List<StudentStudySummary> values) {
        host.getChildren().clear();
        if(values.isEmpty())host.getChildren().add(label("Lớp chưa có thành viên đang tham gia.","muted"));
        for(StudentStudySummary value:values){
            String accuracy=value.accuracy()==null?"Chưa có dữ liệu":value.accuracy().movePointRight(2).stripTrailingZeros().toPlainString()+"%";
            host.getChildren().add(card(label(value.email(),"section-title"),
                    label("Lượt luyện tập đã hoàn thành: "+value.completedSessions()+" · Tổng số câu: "+value.totalQuestions()+" · Trả lời đúng: "+value.correctAnswers(),"muted"),
                    label("Tỷ lệ đúng: "+accuracy,"caption")));
        }
    }

    private void loadAssignments() {
        run(()->api.listClasses().thenCompose(c->{classes=c;return v2.quizzes();}).thenCompose(q->{quizzes=q;return v2.assignments();}),a->{assignments=a;renderAssignments();});
    }
    private void renderAssignments() {
        workspace.getChildren().setAll(label(screen==Screen.ASSIGN?"Tạo và giao bài kiểm tra":"Kết quả bài giao", "page-title"),button("Làm mới",this::loadAssignments));
        if(screen==Screen.ASSIGN)workspace.getChildren().add(assignmentForm());
        if(assignments.isEmpty())workspace.getChildren().add(label("Chưa có bài giao.","muted"));
        for(Assignment a:assignments){
            VBox detail=new VBox(8);
            VBox box=card(label(a.title(),"section-title"),label(a.status()+" · "+date(a.opensAt())+" → "+date(a.closesAt())+" · "+a.durationMinutes()+" phút · "+a.maxAttempts()+" lượt","caption"),
                    label("Điểm: "+date(a.scoreReleaseAt())+" · Đáp án: "+date(a.answerReleaseAt())+" · "+a.answerReleaseMode(),"caption"));
            HBox actions=row(button("Xem kết quả",()->run(()->v2.results(a.id()),results->renderResults(detail,results))));
            if("DRAFT".equals(a.status()))actions.getChildren().add(button("Giao bài / đóng băng đề",()->run(()->v2.publish(a.id()),v->loadAssignments())));
            actions.getChildren().add(button("Công bố điểm / đáp án",()->detail.getChildren().setAll(releaseForm(a))));
            box.getChildren().addAll(actions,detail);workspace.getChildren().add(box);
        }
    }
    private VBox assignmentForm() {
        TextField title=field("Tên bài kiểm tra");ComboBox<ClassView> group=combo(classes,ClassView::name);group.setPromptText("Chọn lớp");
        ComboBox<Quiz> quiz=combo(quizzes,Quiz::title);quiz.setPromptText("Chọn bộ đề đã duyệt");
        quizzes.stream().filter(q->q.id().equals(assignmentQuizId)).findFirst().ifPresent(quiz::setValue);
        title.setId("teacher-assignment-title");group.setId("teacher-assignment-class");quiz.setId("teacher-assignment-quiz");
        TextField opens=field("Mở: yyyy-MM-dd HH:mm");TextField closes=field("Đóng: yyyy-MM-dd HH:mm");
        opens.setText(LocalDateTime.now().plusMinutes(1).withSecond(0).withNano(0).toString().replace('T',' '));
        closes.setText(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0).toString().replace('T',' '));
        Spinner<Integer> duration=new Spinner<>(1,1440,20);Spinner<Integer> maximum=new Spinner<>(1,100,1);
        duration.setId("teacher-assignment-duration");maximum.setId("teacher-assignment-max-attempts");
        TextField score=field("Công bố điểm: yyyy-MM-dd HH:mm (để trống: giữ kín)");TextField answers=field("Công bố đáp án: yyyy-MM-dd HH:mm (để trống: giữ kín)");
        ComboBox<String> mode=releaseMode("AFTER_ASSIGNMENT_CLOSE");
        mode.setId("teacher-assignment-release-mode");
        VBox recipients=new VBox(8);Map<UUID,CheckBox> selectedStudents=new LinkedHashMap<>();
        CheckBox all=new CheckBox("Giao cho tất cả thành viên hiện tại");all.setSelected(true);
        group.setOnAction(e->{if(group.getValue()!=null)run(()->api.listMembers(group.getValue().id()),members->{recipients.getChildren().clear();selectedStudents.clear();for(Member member:members){CheckBox choice=new CheckBox(member.email());selectedStudents.put(member.studentId(),choice);recipients.getChildren().add(choice);}recipients.setDisable(all.isSelected());});});
        all.setOnAction(e->recipients.setDisable(all.isSelected()));
        return card(label("Bài giao mới", "section-title"),title,row(group,quiz),row(label("Giờ địa phương: "+ZoneId.systemDefault(),"caption")),row(opens,closes),
                row(label("Phút / lượt", "caption"),duration,label("Số lượt tối đa", "caption"),maximum),score,answers,mode,all,recipients,
                label("Nếu công bố đáp án khi còn lượt làm, sinh viên có thể xem đáp án trước lượt tiếp theo.","caption"),button("Tạo bản nháp bài giao",()->{
                    if(title.getText().isBlank()||group.getValue()==null||quiz.getValue()==null){feedback.setText("Nhập tên, chọn lớp và bộ đề.");return;}
                    try {
                        Map<String,Object> body=new LinkedHashMap<>();body.put("title",title.getText().trim());body.put("classId",group.getValue().id());body.put("quizId",quiz.getValue().id());
                        body.put("opensAt",parseTime(opens.getText()));body.put("closesAt",parseTime(closes.getText()));body.put("durationMinutes",duration.getValue());body.put("maxAttempts",maximum.getValue());
                        body.put("scoreReleaseAt",optionalTime(score.getText()));body.put("answerReleaseAt",optionalTime(answers.getText()));body.put("answerReleaseMode",mode.getValue());
                        if(!all.isSelected()){List<UUID> ids=selectedStudents.entrySet().stream().filter(v->v.getValue().isSelected()).map(Map.Entry::getKey).toList();if(ids.isEmpty()){feedback.setText("Chọn ít nhất một sinh viên hoặc chọn giao cả lớp.");return;}body.put("studentIds",ids);}
                        run(()->v2.createAssignment(body),a->loadAssignments());
                    }catch(RuntimeException error){feedback.setText("Thời gian chưa hợp lệ. Dùng yyyy-MM-dd HH:mm theo giờ địa phương.");}
                }));
    }
    private VBox releaseForm(Assignment a) {
        TextField score=field("Công bố điểm: yyyy-MM-dd HH:mm");TextField answer=field("Công bố đáp án: yyyy-MM-dd HH:mm");
        if(a.scoreReleaseAt()!=null)score.setText(localInput(a.scoreReleaseAt()));if(a.answerReleaseAt()!=null)answer.setText(localInput(a.answerReleaseAt()));
        ComboBox<String> mode=releaseMode(a.answerReleaseMode());
        return card(label("Lịch công bố (giờ địa phương)","section-title"),score,answer,mode,button("Lưu lịch công bố",()->{
            try{Map<String,Object> body=new LinkedHashMap<>();body.put("scoreReleaseAt",optionalTime(score.getText()));body.put("answerReleaseAt",optionalTime(answer.getText()));body.put("answerReleaseMode",mode.getValue());run(()->v2.releases(a.id(),body),value->loadAssignments());}
            catch(RuntimeException error){feedback.setText("Thời gian chưa hợp lệ.");}
        }));
    }
    private void renderResults(VBox host,List<StudentResult> results) {
        host.getChildren().clear();if(results.isEmpty())host.getChildren().add(label("Chưa có người nhận bài.","muted"));
        for(StudentResult result:results){
            VBox box=card(label(result.email(),"small-heading"),label("Đã dùng "+result.attemptsUsed()+" lượt · Điểm cao nhất: "+score(result.bestScore()),"muted"));
            for(ResultAttempt a:result.attempts())box.getChildren().add(label("Lượt "+a.attemptNo()+" · "+a.status()+" · "+score(a.normalizedScore())+" · "+date(a.submittedAt()),"caption"));
            host.getChildren().add(box);
        }
    }
    private static ComboBox<String> releaseMode(String value){ComboBox<String> mode=new ComboBox<>();mode.getItems().setAll("AFTER_VALID_SUBMISSION","AFTER_ASSIGNMENT_CLOSE");mode.setValue(value);return mode;}
    private static <T> ComboBox<T> combo(List<T> values,Function<T,String> name){ComboBox<T> result=new ComboBox<>();result.getItems().setAll(values);result.setConverter(new StringConverter<>(){public String toString(T value){return value==null?"":name.apply(value);}public T fromString(String value){return null;}});return result;}
    private static String date(Instant value){return value==null?"Chưa công bố":DISPLAY.format(value);}
    private static String localInput(Instant value){return LocalDateTime.ofInstant(value,ZoneId.systemDefault()).withSecond(0).withNano(0).toString().replace('T',' ');}
    private static String parseTime(String value){return LocalDateTime.parse(value.trim().replace(' ','T')).atZone(ZoneId.systemDefault()).toInstant().toString();}
    private static String optionalTime(String value){return value.isBlank()?null:parseTime(value);}
    private static String score(BigDecimal value){return value==null?"Chưa có điểm":value.multiply(BigDecimal.TEN).stripTrailingZeros().toPlainString()+" / 10";}
}
