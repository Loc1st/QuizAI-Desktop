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
    private boolean showAssignmentForm;
    public void setAssignmentQuizId(UUID id){assignmentQuizId=id;}
    public boolean confirmLeave(){
        if(isBusy()){feedback.setText("Chờ yêu cầu hoàn tất trước khi rời trang.");return false;}
        if(!showAssignmentForm)return true;
        Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Nội dung giao bài chưa lưu. Rời trang sẽ mất nội dung đang nhập.",ButtonType.CANCEL,ButtonType.OK);return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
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
        if(screen==Screen.ASSIGN){
            if(assignmentQuizId!=null||showAssignmentForm){showAssignmentForm=true;workspace.getChildren().setAll(label("Giao bài cho lớp","page-title"),button("Về danh sách bài giao",()->{if(confirmLeave()){assignmentQuizId=null;showAssignmentForm=false;renderAssignments();}}),assignmentForm());return;}
            workspace.getChildren().add(button("+ Giao bài",()->{showAssignmentForm=true;renderAssignments();}));
        }
        if(assignments.isEmpty())workspace.getChildren().add(label("Chưa có bài giao.","muted"));
        for(Assignment a:assignments){
            VBox detail=new VBox(8);
            VBox box=card(label(a.title(),"section-title"),label(("PUBLISHED".equals(a.status())?"Đã giao":"Bản nháp")+" · "+date(a.opensAt())+" → "+date(a.closesAt())+" · "+a.durationMinutes()+" phút · "+a.maxAttempts()+" lượt","caption"),
                    label("Điểm: "+date(a.scoreReleaseAt())+" · Đáp án: "+date(a.answerReleaseAt())+" · "+a.answerReleaseMode(),"caption"));
            HBox actions=row(button("Xem kết quả",()->run(()->v2.results(a.id()),results->renderResults(detail,results))));
            if("DRAFT".equals(a.status()))actions.getChildren().add(button("Giao bài / đóng băng đề",()->{if(confirmPublish(a.title()))run(()->v2.publish(a.id()),v->{loadAssignments();feedback.setText("PUBLISHED".equals(v.status())?"Đã giao bài theo xác nhận máy chủ.":"Máy chủ vẫn giữ bài ở trạng thái bản nháp.");});}));
            actions.getChildren().add(button("Công bố điểm / đáp án",()->detail.getChildren().setAll(releaseForm(a))));
            box.getChildren().addAll(actions,detail);workspace.getChildren().add(box);
        }
    }
    private VBox assignmentForm() {
        TextField title=field("Tên bài kiểm tra");ComboBox<ClassView> group=combo(classes,ClassView::name);group.setPromptText("Chọn lớp");
        ComboBox<Quiz> quiz=combo(quizzes,Quiz::title);quiz.setPromptText("Chọn bộ đề đã duyệt");
        quizzes.stream().filter(q->q.id().equals(assignmentQuizId)).findFirst().ifPresent(quiz::setValue);
        title.setId("teacher-assignment-title");group.setId("teacher-assignment-class");quiz.setId("teacher-assignment-quiz");
        VBox picker=new VBox(10),preview=new VBox(8);List<Question> chosen=new ArrayList<>();
        Label recipientCount=label("Chưa chọn lớp / người nhận","caption");
        final UUID[] preparedQuiz={null};final boolean[] uncertain={false};
        final UUID[] preparedAssignment={null};
        Button chooseQuestions=button("Chọn câu hỏi theo môn / chương",()->picker.getChildren().setAll(new com.quizai.admin.ui.components.QuestionPicker(v2,onExpired,values->{chosen.clear();chosen.addAll(values);preparedQuiz[0]=null;quiz.setValue(null);showQuestionPreview(preview,values);picker.getChildren().clear();})));
        Button inspect=button("Xem trước bộ đề",()->{
            if(quiz.getValue()==null){feedback.setText("Chọn bộ đề có sẵn hoặc chọn câu hỏi.");return;}
            run(()->v2.questions(null).thenCompose(latest->{
                Map<UUID,Question> versions=new java.util.concurrent.ConcurrentHashMap<>();
                return java.util.concurrent.CompletableFuture.allOf(latest.stream().map(q->v2.versions(q.questionId()).thenAccept(history->history.forEach(v->versions.put(v.versionId(),v)))).toArray(java.util.concurrent.CompletableFuture[]::new)).thenApply(ignore->quiz.getValue().questionVersionIds().stream().map(id->{Question q=versions.get(id);if(q==null)throw new IllegalStateException("Không tải đủ câu hỏi.");return q;}).toList());
            }),values->{preview.getChildren().clear();for(int i=0;i<values.size();i++)preview.getChildren().add(label((i+1)+". "+values.get(i).stem()+"\n"+values.get(i).options().stream().map(o->o.text()+(o.correct()?" ✓":"")).reduce("",(a,b)->a+"\n"+b),"muted"));});
        });
        quiz.setOnAction(e->{if(quiz.getValue()!=null){chosen.clear();preparedQuiz[0]=null;preview.getChildren().clear();}});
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
        group.setOnAction(e->{recipients.getChildren().clear();selectedStudents.clear();recipientCount.setText("Đang tải thành viên…");if(group.getValue()!=null)run(()->api.listMembers(group.getValue().id()),members->{for(Member member:members){CheckBox choice=new CheckBox(member.email());selectedStudents.put(member.studentId(),choice);recipients.getChildren().add(choice);}recipientCount.setText(members.size()+" thành viên hiện tại; số người nhận được kiểm tra trước khi giao.");recipients.setDisable(all.isSelected());});});
        all.setOnAction(e->recipients.setDisable(all.isSelected()));
        TitledPane advanced=new TitledPane("Nâng cao — công bố điểm và đáp án độc lập",new VBox(8,label("Để trống để giữ kín. Thời gian theo múi giờ địa phương.","caption"),score,answers,mode));advanced.setExpanded(false);
        return card(label("Bài giao mới", "section-title"),label("1. Chọn lớp và người nhận","small-heading"),group,all,recipientCount,recipients,
                label("2. Bộ đề có sẵn hoặc câu hỏi đã duyệt","small-heading"),quiz,chooseQuestions,picker,inspect,preview,
                label("3. Thiết lập và xác nhận","small-heading"),title,row(label("Giờ địa phương: "+ZoneId.systemDefault(),"caption")),row(opens,closes),
                row(label("Phút / lượt", "caption"),duration,label("Số lượt tối đa", "caption"),maximum),advanced,
                label("Nếu công bố đáp án khi còn lượt làm, sinh viên có thể xem đáp án trước lượt tiếp theo.","caption"),button("Kiểm tra & giao bài",()->{
                    if(uncertain[0]){feedback.setText("Kết quả yêu cầu trước chưa rõ. Kiểm tra danh sách bài giao / bộ đề trước khi tạo lại.");return;}
                    if(title.getText().isBlank()||group.getValue()==null||(quiz.getValue()==null&&chosen.isEmpty())){feedback.setText("Nhập tên, chọn lớp và bộ đề hoặc câu hỏi.");return;}
                    if(preview.getChildren().isEmpty()){feedback.setText("Xem trước toàn bộ bộ đề trước khi xác nhận giao.");return;}
                    try {
                        Map<String,Object> body=new LinkedHashMap<>();body.put("title",title.getText().trim());body.put("classId",group.getValue().id());
                        body.put("opensAt",parseTime(opens.getText()));body.put("closesAt",parseTime(closes.getText()));body.put("durationMinutes",duration.getValue());body.put("maxAttempts",maximum.getValue());
                        body.put("scoreReleaseAt",optionalTime(score.getText()));body.put("answerReleaseAt",optionalTime(answers.getText()));body.put("answerReleaseMode",mode.getValue());
                        if(!all.isSelected()){List<UUID> ids=selectedStudents.entrySet().stream().filter(v->v.getValue().isSelected()).map(Map.Entry::getKey).toList();if(ids.isEmpty()){feedback.setText("Chọn ít nhất một sinh viên hoặc chọn giao cả lớp.");return;}body.put("studentIds",ids);}
                        int recipientsNumber=all.isSelected()?selectedStudents.size():((List<?>)body.get("studentIds")).size();
                        if(recipientsNumber==0){feedback.setText("Lớp chưa có người nhận hợp lệ.");return;}
                        Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Giao “"+title.getText().trim()+"” cho "+recipientsNumber+" sinh viên? Đề sẽ được đóng băng; điểm và đáp án theo lịch đã chọn.",ButtonType.CANCEL,ButtonType.OK);
                        if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                        run(()->{
                            java.util.concurrent.CompletableFuture<UUID> ready=quiz.getValue()!=null?java.util.concurrent.CompletableFuture.completedFuture(quiz.getValue().id()):preparedQuiz[0]!=null?java.util.concurrent.CompletableFuture.completedFuture(preparedQuiz[0]):v2.createQuiz(title.getText().trim(),chosen.stream().map(Question::versionId).toList()).thenApply(q->{preparedQuiz[0]=q.id();return q.id();});
                            return ready.thenCompose(id->{body.put("quizId",id);return v2.createAssignment(body);}).thenCompose(a->{preparedAssignment[0]=a.id();return v2.publish(a.id());});
                        },a->{showAssignmentForm=false;assignmentQuizId=null;loadAssignments();com.quizai.admin.ui.components.Toast.show(workspace,"PUBLISHED".equals(a.status())?"Đã giao bài theo xác nhận máy chủ.":"Đã tạo bản nháp; chưa xác nhận giao bài.",com.quizai.admin.ui.components.Toast.Kind.SUCCESS);},error->{
                            boolean rejected=error instanceof com.quizai.common.api.ApiException a&&a.status()>=400&&a.status()<500;
                            uncertain[0]=!rejected||preparedAssignment[0]!=null;
                            feedback.setText(preparedAssignment[0]!=null?"Bản nháp đã được tạo; chưa xác nhận giao bài. Mở danh sách bài giao để đối chiếu và giao bản nháp này.":rejected?"Máy chủ từ chối cấu hình. Kiểm tra tên, giờ mở/đóng và người nhận rồi thử lại; bộ đề đã lưu được giữ.":"Chưa xác định kết quả giao bài. Giữ nguyên nội dung; kiểm tra danh sách bài giao và bộ đề trước khi tạo lại.");
                        });
                    }catch(RuntimeException error){feedback.setText("Thời gian chưa hợp lệ. Dùng yyyy-MM-dd HH:mm theo giờ địa phương.");}
                }));
    }
    private void showQuestionPreview(VBox preview,List<Question> questions){
        preview.getChildren().clear();
        for(int i=0;i<questions.size();i++){
            Question q=questions.get(i);VBox content=new VBox(6,label((i+1)+". "+q.stem(),"small-heading"));
            for(QuestionOption option:q.options())content.getChildren().add(label((char)('A'+option.position()-1)+". "+option.text()+(option.correct()?" — Đáp án đúng":""),"muted"));
            preview.getChildren().add(content);
        }
    }
    private boolean confirmPublish(String title){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Giao bài “"+title+"” cho người nhận của bản nháp?",ButtonType.CANCEL,ButtonType.OK);return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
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
    private static ComboBox<String> releaseMode(String value){ComboBox<String> mode=new ComboBox<>();mode.getItems().setAll("AFTER_VALID_SUBMISSION","AFTER_ASSIGNMENT_CLOSE");mode.setValue(value);mode.setConverter(new StringConverter<>(){public String toString(String s){return "AFTER_VALID_SUBMISSION".equals(s)?"Đáp án sau lượt nộp hợp lệ và đến giờ công bố":"Đáp án sau khi đóng bài và đến giờ công bố";}public String fromString(String s){return null;}});return mode;}
    private static <T> ComboBox<T> combo(List<T> values,Function<T,String> name){ComboBox<T> result=new ComboBox<>();result.getItems().setAll(values);result.setConverter(new StringConverter<>(){public String toString(T value){return value==null?"":name.apply(value);}public T fromString(String value){return null;}});return result;}
    private static String date(Instant value){return value==null?"Chưa công bố":DISPLAY.format(value);}
    private static String localInput(Instant value){return LocalDateTime.ofInstant(value,ZoneId.systemDefault()).withSecond(0).withNano(0).toString().replace('T',' ');}
    private static String parseTime(String value){return LocalDateTime.parse(value.trim().replace(' ','T')).atZone(ZoneId.systemDefault()).toInstant().toString();}
    private static String optionalTime(String value){return value.isBlank()?null:parseTime(value);}
    private static String score(BigDecimal value){return value==null?"Chưa có điểm":value.multiply(BigDecimal.TEN).stripTrailingZeros().toPlainString()+" / 10";}
}
