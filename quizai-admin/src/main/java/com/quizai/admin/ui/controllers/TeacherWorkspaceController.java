package com.quizai.admin.ui.controllers;

import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import com.quizai.admin.ui.components.AssignmentQuestionPicker;
import com.quizai.admin.ui.components.AssignmentQuestionSelection;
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
    @javafx.fxml.FXML private BorderPane workspaceRoot;
    @javafx.fxml.FXML private FlowPane assignmentFooter;
    private VBox cachedAssignmentForm;
    private TeacherAnalyticsWorkspace analytics;
    private PublicationDialog publicationDialog;
    private boolean publicationBusy;
    private final Set<UUID> uncertainReleases=new HashSet<>();
    private TeacherOverviewWorkspace overview;
    private UUID analyticsClassId,analyticsAssignmentId;
    private TeacherOverviewWorkspace.Destination overviewNavigation;
    public void setAnalyticsContext(UUID classId,UUID assignmentId){analyticsClassId=classId;analyticsAssignmentId=assignmentId;}
    public void setOverviewNavigation(TeacherOverviewWorkspace.Destination destination){overviewNavigation=destination;}
    private V2ApiClient v2;
    private UUID assignmentQuizId;
    private boolean showAssignmentForm;
    public void setAssignmentQuizId(UUID id){assignmentQuizId=id;}
    public boolean confirmLeave(){
        if(overview!=null)return true;
        if(analytics!=null)return analytics.confirmLeave();
        if(isBusy()||publicationBusy){feedback.setText("Chờ yêu cầu hoàn tất trước khi rời trang.");return false;}
        if(!showAssignmentForm)return true;
        Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Nội dung giao bài chưa lưu. Rời trang sẽ mất nội dung đang nhập.",ButtonType.CANCEL,ButtonType.OK);if(screen==Screen.ASSIGN)styleAssignmentDialog(a,"Rời trang giao bài","Rời trang");return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    private Screen screen;
    private Consumer<Screen> assignmentNavigation;
    private List<Quiz> quizzes=List.of();
    private List<ClassView> classes=List.of();
    private List<Assignment> assignments=List.of();
    private static final DateTimeFormatter DISPLAY=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public void configure(QuizApiClient api, Runnable expired, Screen screen, Consumer<Screen> navigate) {
        configureApi(api,expired); v2=api.v2(); this.screen=screen;
        assignmentNavigation=navigate;
        if(screen==Screen.ASSIGN)feedback.textProperty().addListener((p,o,n)->{if(n!=null&&n.matches("^(Nhập|Chọn|Không|Chưa|Lớp|Thời gian|Máy chủ|Kết quả).*"))com.quizai.admin.ui.components.Toast.show(workspace,n,com.quizai.admin.ui.components.Toast.Kind.ERROR);});
        if(screen==Screen.OVERVIEW){overview=new TeacherOverviewWorkspace(api,expired,navigate,overviewNavigation==null?(target,classId,assignmentId)->navigate.accept(target):overviewNavigation);workspaceRoot.setCenter(overview);assignmentFooter.setVisible(false);assignmentFooter.setManaged(false);return;}
        if(screen==Screen.RESULTS||screen==Screen.SUMMARY){analytics=new TeacherAnalyticsWorkspace(api,expired,screen);analytics.setInitialContext(analyticsClassId,analyticsAssignmentId);workspaceRoot.setCenter(analytics);assignmentFooter.setVisible(false);assignmentFooter.setManaged(false);return;}
        if(screen==Screen.ASSIGN){workspace.setMinWidth(0);workspaceRoot.getStyleClass().addAll("qa-design","assignment-workspace");workspaceRoot.getStylesheets().add(getClass().getResource("/css/quizai-design.css").toExternalForm());workspaceRoot.getStylesheets().add(getClass().getResource("/css/assignment.css").toExternalForm());feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());feedback.visibleProperty().bind(feedback.managedProperty());assignmentFooter.disableProperty().bind(workspace.disableProperty());}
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
        run(()->api.listClasses().thenCompose(c->{classes=c;return v2.quizzes();}).thenCompose(q->{quizzes=q;return v2.assignments();}),a->{assignments=a;uncertainReleases.clear();renderAssignments();});
    }
    private void renderAssignments() {
        assignmentFooter.setVisible(false);assignmentFooter.setManaged(false);
        if(screen==Screen.ASSIGN){assignmentWorkspace();return;}
        renderLegacyAssignments();
    }
    private void renderLegacyAssignments() {
        workspace.getChildren().setAll(label(screen==Screen.ASSIGN?"Tạo và giao bài kiểm tra":"Kết quả bài giao", "page-title"),button("Làm mới",this::loadAssignments));
        if(screen==Screen.ASSIGN){
            if(assignmentQuizId!=null||showAssignmentForm){showAssignmentForm=true;workspace.getChildren().setAll(label("Giao bài cho lớp","page-title"),button("Về danh sách bài giao",()->{if(confirmLeave()){assignmentQuizId=null;showAssignmentForm=false;renderAssignments();}}),assignmentForm());return;}
            workspace.getChildren().add(button("+ Giao bài",()->{showAssignmentForm=true;renderAssignments();}));
        }
        if(assignments.isEmpty())workspace.getChildren().add(label("Chưa có bài giao.","muted"));
        for(Assignment a:assignments){
            VBox detail=new VBox(8);
            VBox box=card(label(a.title(),"section-title"),label(("PUBLISHED".equals(a.status())?"Đã giao":"Bản nháp")+" · "+date(a.opensAt())+" → "+date(a.closesAt())+" · "+a.durationMinutes()+" phút · "+a.maxAttempts()+" lượt","caption"),
                    label(PublicationDialog.summary(a),"caption"));
            HBox actions=row(button("Xem kết quả",()->run(()->v2.results(a.id()),results->renderResults(detail,results))));
            if("DRAFT".equals(a.status()))actions.getChildren().add(button("Giao bài / đóng băng đề",()->{if(confirmPublish(a.title()))run(()->v2.publish(a.id()),v->{loadAssignments();feedback.setText("PUBLISHED".equals(v.status())?"Đã giao bài theo xác nhận máy chủ.":"Máy chủ vẫn giữ bài ở trạng thái bản nháp.");});}));
            actions.getChildren().add(publicationButton(a));
            box.getChildren().addAll(actions,detail);workspace.getChildren().add(box);
        }
    }
    private Button assignmentPrimary(String text,Runnable action){Button b=button(text,action);b.getStyleClass().add("qa-primary");return b;}
    private javafx.scene.Node assignmentIcon(int size){var glyph=new com.quizai.admin.ui.components.LineIcon();glyph.setKind("clipboard");glyph.setScaleX(size/32.0);glyph.setScaleY(size/32.0);StackPane tile=new StackPane(new javafx.scene.Group(glyph));tile.setMinSize(size,size);tile.setMaxSize(size,size);tile.getStyleClass().add("assignment-icon");return tile;}
    private String assignmentState(Assignment a){return "PUBLISHED".equals(a.status())?(a.closesAt()!=null&&a.closesAt().isBefore(Instant.now())?"Đã kết thúc (theo giờ đóng)":"Đã giao"):"Bản nháp";}
    private String className(UUID id){return classes.stream().filter(c->c.id().equals(id)).map(ClassView::name).findFirst().orElse("Lớp chưa tải");}
    private void assignmentWorkspace(){
        if(assignmentQuizId!=null||showAssignmentForm){showAssignmentForm=true;if(cachedAssignmentForm==null)cachedAssignmentForm=assignmentForm();workspace.getChildren().setAll(button("Về danh sách bài giao",()->{if(confirmLeave()){showAssignmentForm=false;assignmentQuizId=null;cachedAssignmentForm=null;renderAssignments();}}),cachedAssignmentForm);assignmentFooter.setVisible(true);assignmentFooter.setManaged(true);return;}
        TextField search=field("Tìm theo tên bài giao");search.setId("assignment-search");search.setPrefWidth(300);
        Button create=assignmentPrimary("+ Giao bài mới",()->{cachedAssignmentForm=null;showAssignmentForm=true;renderAssignments();});create.setAccessibleText("Giao bài mới");
        Button refresh=button("Làm mới",this::loadAssignments);var refreshIcon=new com.quizai.admin.ui.components.LineIcon();refreshIcon.setKind("clock");refresh.setGraphic(refreshIcon);
        BorderPane header=new BorderPane();header.setMinWidth(0);search.setMinWidth(0);HBox.setHgrow(search,Priority.ALWAYS);Label heading=label("Tạo và giao bài","page-title");HBox toolbar=row(search,refresh,create);Runnable arrangeHeader=()->{header.setLeft(null);header.setRight(null);header.setTop(null);header.setBottom(null);if(workspace.getWidth()<850){header.setTop(heading);header.setBottom(toolbar);BorderPane.setMargin(toolbar,new javafx.geometry.Insets(12,0,0,0));}else{header.setLeft(heading);header.setRight(toolbar);}};workspace.widthProperty().addListener((p,o,n)->arrangeHeader.run());arrangeHeader.run();
        ComboBox<String> status=new ComboBox<>();status.getItems().setAll("Tất cả","Bản nháp","Đã giao","Đã kết thúc (theo giờ đóng)");status.setId("assignment-state-filter");status.setValue("Tất cả");
        ComboBox<ClassView> group=combo(classes,ClassView::name);group.setPromptText("Tất cả lớp");Button clear=button("Bỏ lọc lớp",()->group.setValue(null));
        Label stats=label("Tổng: "+assignments.size()+" · Đã giao: "+assignments.stream().filter(a->"PUBLISHED".equals(a.status())).count()+" · Đã kết thúc theo giờ đóng: "+assignments.stream().filter(a->"PUBLISHED".equals(a.status())&&a.closesAt()!=null&&a.closesAt().isBefore(Instant.now())).count(),"muted");
        VBox rows=new VBox(12);rows.setMinWidth(0);Runnable display=()->{rows.getChildren().clear();
            var filtered=assignments.stream().filter(a->a.title().toLowerCase(Locale.ROOT).contains(search.getText().strip().toLowerCase(Locale.ROOT))).filter(a->group.getValue()==null||group.getValue().id().equals(a.classId())).filter(a->status.getValue().equals("Tất cả")||status.getValue().equals(assignmentState(a))).toList();
            if(filtered.isEmpty()){VBox empty=new VBox(16,assignmentIcon(80),label(assignments.isEmpty()?"Chưa có bài kiểm tra nào":"Không tìm thấy bài kiểm tra","section-title"),label(assignments.isEmpty()?"Chọn một bộ đề và thiết lập lịch làm bài để giao cho lớp.":"Thử xóa từ khóa hoặc thay đổi bộ lọc.","muted"),assignments.isEmpty()?assignmentPrimary("Giao bài kiểm tra đầu tiên",()->create.fire()):button("Xóa bộ lọc",()->{search.clear();group.setValue(null);status.setValue("Tất cả");}));empty.setAlignment(javafx.geometry.Pos.CENTER);empty.getStyleClass().addAll("card","assignment-empty");rows.getChildren().add(empty);}
            for(Assignment a:filtered){VBox detail=new VBox(8);Label badge=label(assignmentState(a),"qa-badge");badge.setWrapText(false);badge.getStyleClass().add("PUBLISHED".equals(a.status())?"qa-easy":"qa-medium");
                VBox info=new VBox(8,label(a.title(),"section-title"),label(className(a.classId())+" · "+date(a.opensAt())+" → "+date(a.closesAt()),"muted"),label(a.durationMinutes()+" phút · "+a.maxAttempts()+" lượt","muted"),label(PublicationDialog.summary(a),"caption"));info.setMinWidth(0);
                VBox actions=new VBox(8,button("Xem kết quả",()->run(()->v2.results(a.id()),r->renderResults(detail,r))),publicationButton(a));actions.setMinWidth(200);
                if("DRAFT".equals(a.status()))actions.getChildren().add(assignmentPrimary("Giao bài / đóng băng đề",()->{if(confirmPublish(a.title()))run(()->v2.publish(a.id()),v->loadAssignments());}));
                GridPane row=new GridPane();row.setMinWidth(0);row.setHgap(16);ColumnConstraints icon=new ColumnConstraints(48),text=new ColumnConstraints(),controls=new ColumnConstraints(210);text.setHgrow(Priority.ALWAYS);text.setMinWidth(120);row.getColumnConstraints().setAll(icon,text,controls);row.add(assignmentIcon(48),0,0);row.add(info,1,0);row.add(new VBox(12,badge,actions),2,0);VBox card=card(row,detail);rows.getChildren().add(card);
            }
        };search.textProperty().addListener((p,o,n)->display.run());group.setOnAction(e->display.run());status.setOnAction(e->display.run());
        workspace.getChildren().setAll(header,label("Chuẩn bị đề, thiết lập người nhận và theo dõi các bài kiểm tra của lớp.","muted"),stats,new FlowPane(12,8,status,group,clear),rows);display.run();
    }
    private static String releaseDescription(String mode){return "AFTER_VALID_SUBMISSION".equals(mode)?"Đáp án sau lượt nộp hợp lệ và đến giờ công bố":"Đáp án sau khi đóng bài và đến giờ công bố";}
    private VBox assignmentForm() {
        TextField title=field("Tên bài kiểm tra");ComboBox<ClassView> group=combo(classes,ClassView::name);group.setPromptText("Chọn lớp");
        ComboBox<Quiz> quiz=combo(quizzes,q->q.title()+" · "+q.questionVersionIds().size()+" câu");quiz.setPromptText("Chọn bộ đề đã duyệt");
        quizzes.stream().filter(q->q.id().equals(assignmentQuizId)).findFirst().ifPresent(quiz::setValue);
        if(quiz.getValue()!=null)title.setText(quiz.getValue().title());
        title.setId("teacher-assignment-title");group.setId("teacher-assignment-class");quiz.setId("teacher-assignment-quiz");
        VBox picker=new VBox(10),preview=new VBox(8);picker.getStyleClass().add("assignment-picker");List<Question> chosen=new ArrayList<>();
        Label recipientCount=label("Chưa chọn lớp / người nhận","caption");
        final UUID[] preparedQuiz={null};final boolean[] uncertain={false};
        final UUID[] preparedAssignment={null};
        AssignmentQuestionPicker[] bankPicker={null};
        Runnable[] sourceChanged={()->{}};
        java.util.function.BooleanSupplier directValid=()->bankPicker[0]!=null&&bankPicker[0].validSelection()
                &&AssignmentQuestionSelection.valid(bankPicker[0].subjectId(),chosen);
        java.util.function.Consumer<Boolean> inspectRequest=show->{
            if(quiz.getValue()==null){feedback.setText("Chọn bộ đề có sẵn trước khi xem.");return;}
            Quiz selectedQuiz=quiz.getValue();
            run(()->v2.questions(null).thenCompose(latest->{
                Map<UUID,Question> versions=new java.util.concurrent.ConcurrentHashMap<>();
                return java.util.concurrent.CompletableFuture.allOf(latest.stream().map(q->v2.versions(q.questionId()).thenAccept(history->history.forEach(v->versions.put(v.versionId(),v)))).toArray(java.util.concurrent.CompletableFuture[]::new)).thenApply(ignore->selectedQuiz.questionVersionIds().stream().map(id->{Question q=versions.get(id);if(q==null)throw new IllegalStateException("Không tải đủ câu hỏi.");return q;}).toList());
            }),values->{showQuestionPreview(preview,values);if(show)showAssignmentPreview(values,selectedQuiz.title());});
        };
        Button inspect=button("Xem toàn bộ đề",()->inspectRequest.accept(true));
        quiz.setOnAction(e->{if(quiz.getValue()!=null){if(title.getText().isBlank())title.setText(quiz.getValue().title());chosen.clear();preparedQuiz[0]=null;preview.getChildren().clear();}sourceChanged[0].run();});
        TextField opens=field("Mở: yyyy-MM-dd HH:mm");TextField closes=field("Đóng: yyyy-MM-dd HH:mm");
        for(TextField time:List.of(opens,closes))time.textProperty().addListener((p,o,n)->{if("Thời gian đóng phải sau thời gian mở hợp lệ.".equals(feedback.getText()))feedback.setText("");});
        opens.setText(LocalDateTime.now().plusMinutes(1).withSecond(0).withNano(0).toString().replace('T',' '));
        closes.setText(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0).toString().replace('T',' '));
        Spinner<Integer> duration=new Spinner<>(1,1440,20);Spinner<Integer> maximum=new Spinner<>(1,100,1);
        duration.setId("teacher-assignment-duration");maximum.setId("teacher-assignment-max-attempts");
        TextField score=field("Công bố điểm: yyyy-MM-dd HH:mm (để trống: giữ kín)");TextField answers=field("Công bố đáp án: yyyy-MM-dd HH:mm (để trống: giữ kín)");
        ComboBox<String> mode=releaseMode("AFTER_ASSIGNMENT_CLOSE");
        mode.setId("teacher-assignment-release-mode");
        boolean[] followClosingTime={true};String[] scoreTiming={"OPEN"},answerTiming={"CLOSE"};
        score.setText(opens.getText());answers.setText(closes.getText());
        closes.textProperty().addListener((p,o,n)->{if("CLOSE".equals(scoreTiming[0]))score.setText(n);if("CLOSE".equals(answerTiming[0]))answers.setText(n);});
        com.quizai.admin.ui.components.AssignmentSchedule scheduling=new com.quizai.admin.ui.components.AssignmentSchedule(timeInput("Thời điểm mở bài",opens),timeInput("Hạn đóng bài",closes),opens,closes,duration,maximum);
        opens.textProperty().addListener((p,o,n)->{if("OPEN".equals(scoreTiming[0]))score.setText(n);});
        VBox recipients=new VBox(8);Map<UUID,CheckBox> selectedStudents=new LinkedHashMap<>();
        CheckBox all=new CheckBox("Giao cho tất cả thành viên hiện tại");all.setSelected(true);
        boolean[] recipientsLoaded={false};
        group.setOnAction(e->{recipientsLoaded[0]=false;recipients.getChildren().clear();selectedStudents.clear();recipientCount.setText(group.getValue()==null?"Chưa chọn lớp":"Đang tải thành viên…");if(group.getValue()!=null)run(()->api.listMembers(group.getValue().id()),members->{recipientsLoaded[0]=true;for(Member member:members){CheckBox choice=new CheckBox(member.email());selectedStudents.put(member.studentId(),choice);recipients.getChildren().add(choice);}recipientCount.setText(members.isEmpty()?"Lớp học chưa có sinh viên. Hãy thêm sinh viên hoặc chọn lớp khác.":members.size()+" thành viên hiện tại; số người nhận được kiểm tra trước khi giao.");recipients.setDisable(all.isSelected());if(members.isEmpty())com.quizai.admin.ui.components.Toast.show(workspace,"Không thể giao bài. Lớp học chưa có sinh viên.",com.quizai.admin.ui.components.Toast.Kind.ERROR);},failure->{recipientCount.setText("Không tải được danh sách sinh viên. Chọn lại lớp để thử lại.");feedback.setText(recipientCount.getText());});});
        all.setOnAction(e->recipients.setDisable(all.isSelected()));recipients.visibleProperty().bind(all.selectedProperty().not());recipients.managedProperty().bind(all.selectedProperty().not());
        TextField recipientSearch=field("Tìm sinh viên trong lớp");recipientSearch.textProperty().addListener((p,o,n)->selectedStudents.values().forEach(c->{boolean match=c.getText().toLowerCase(Locale.ROOT).contains(n.toLowerCase(Locale.ROOT));c.setVisible(match);c.setManaged(match);}));
        VBox recipientPanel=new VBox(8,recipientSearch,new FlowPane(8,8,button("Chọn tất cả sinh viên",()->selectedStudents.values().forEach(c->c.setSelected(true))),button("Bỏ chọn tất cả sinh viên",()->selectedStudents.values().forEach(c->c.setSelected(false)))),recipients);recipientPanel.visibleProperty().bind(all.selectedProperty().not());recipientPanel.managedProperty().bind(recipientPanel.visibleProperty());
        Button publishReview=assignmentPrimary("Xác nhận giao bài",()->{
                    if(uncertain[0]){feedback.setText("Kết quả yêu cầu trước chưa rõ. Kiểm tra danh sách bài giao / bộ đề trước khi tạo lại.");return;}
                    if(title.getText().isBlank()||group.getValue()==null||(quiz.getValue()==null&&chosen.isEmpty())){feedback.setText("Nhập tên, chọn lớp và bộ đề hoặc câu hỏi.");return;}
                    if(quiz.getValue()==null&&!directValid.getAsBoolean()){feedback.setText("Chọn các câu đã duyệt trong cùng một môn trước khi giao.");return;}
                    if(preview.getChildren().isEmpty()){feedback.setText("Xem trước toàn bộ bộ đề trước khi xác nhận giao.");return;}
                    try {
                        Map<String,Object> body=new LinkedHashMap<>();body.put("title",title.getText().trim());body.put("classId",group.getValue().id());
                        body.put("opensAt",parseTime(opens.getText()));body.put("closesAt",parseTime(closes.getText()));body.put("durationMinutes",duration.getValue());body.put("maxAttempts",maximum.getValue());
                        scheduling.apply(body); body.put("scoreTiming",scoreTiming[0]);body.put("answerTiming",answerTiming[0]);
                        body.put("scoreReleaseAt",optionalTime(score.getText()));body.put("answerReleaseAt",optionalTime(answers.getText()));body.put("answerReleaseMode",mode.getValue());
                        if(!all.isSelected()){List<UUID> ids=selectedStudents.entrySet().stream().filter(v->v.getValue().isSelected()).map(Map.Entry::getKey).toList();if(ids.isEmpty()){feedback.setText("Chọn ít nhất một sinh viên hoặc chọn giao cả lớp.");return;}body.put("studentIds",ids);}
                        int recipientsNumber=all.isSelected()?selectedStudents.size():((List<?>)body.get("studentIds")).size();
                        if(recipientsNumber==0){feedback.setText("Lớp chưa có người nhận hợp lệ.");return;}
                        Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Giao “"+title.getText().trim()+"” cho "+recipientsNumber+" sinh viên? Đề sẽ được đóng băng; điểm và đáp án theo lịch đã chọn.",ButtonType.CANCEL,ButtonType.OK);
                        confirm.initOwner(workspace.getScene().getWindow());confirm.setTitle("Xác nhận giao bài");confirm.setGraphic(assignmentIcon(48));confirm.setHeaderText("Kiểm tra người nhận trước khi giao");confirm.getDialogPane().getStyleClass().addAll("qa-design","assignment-workspace");confirm.getDialogPane().getStylesheets().add(getClass().getResource("/css/quizai-design.css").toExternalForm());confirm.getDialogPane().getStylesheets().add(getClass().getResource("/css/assignment.css").toExternalForm());((Button)confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Xác nhận giao bài");confirm.getDialogPane().lookupButton(ButtonType.OK).getStyleClass().add("qa-primary");((Button)confirm.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");
                        if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                        run(()->{
                            java.util.concurrent.CompletableFuture<UUID> ready=quiz.getValue()!=null?java.util.concurrent.CompletableFuture.completedFuture(quiz.getValue().id()):preparedQuiz[0]!=null?java.util.concurrent.CompletableFuture.completedFuture(preparedQuiz[0]):v2.createQuiz(title.getText().trim(),chosen.stream().map(Question::versionId).toList()).thenApply(q->{preparedQuiz[0]=q.id();return q.id();});
                            return ready.thenCompose(id->{body.put("quizId",id);return v2.createAssignment(body);}).thenCompose(a->{preparedAssignment[0]=a.id();return v2.publish(a.id());});
                        },a->{showAssignmentForm=false;assignmentQuizId=null;cachedAssignmentForm=null;loadAssignments();com.quizai.admin.ui.components.Toast.show(workspace,"PUBLISHED".equals(a.status())?"Đã giao bài theo xác nhận máy chủ.":"Đã tạo bản nháp; chưa xác nhận giao bài.",com.quizai.admin.ui.components.Toast.Kind.SUCCESS);},error->{
                            boolean rejected=error instanceof com.quizai.common.api.ApiException a&&a.status()>=400&&a.status()<500;
                            uncertain[0]=!rejected||preparedAssignment[0]!=null;
                            feedback.setText(preparedAssignment[0]!=null?"Bản nháp đã được tạo; chưa xác nhận giao bài. Mở danh sách bài giao để đối chiếu và giao bản nháp này.":rejected?"Máy chủ từ chối cấu hình. Kiểm tra tên, giờ mở/đóng và người nhận rồi thử lại; bộ đề đã lưu được giữ.":"Chưa xác định kết quả giao bài. Giữ nguyên nội dung; kiểm tra danh sách bài giao và bộ đề trước khi tạo lại.");
                        });
                    }catch(RuntimeException error){feedback.setText("Thời gian chưa hợp lệ. Chọn lại ngày bằng lịch và giờ bằng biểu tượng đồng hồ.");}
                });
        VBox choice=new VBox(16);choice.setMinWidth(0);
        TextField quizSearch=field("Tìm tên bộ đề, môn hoặc chương");quizSearch.setId("assignment-quiz-search");quizSearch.setMinWidth(0);HBox.setHgrow(quizSearch,Priority.ALWAYS);
        VBox summary=new VBox(12);summary.setMaxHeight(Region.USE_PREF_SIZE);GridPane.setValignment(summary,javafx.geometry.VPos.TOP);summary.getStyleClass().add("card");
        Runnable updateSummary=()->{int number=all.isSelected()?selectedStudents.size():(int)selectedStudents.values().stream().filter(CheckBox::isSelected).count();summary.getChildren().setAll(label("Tóm tắt bài giao","section-title"),label(title.getText().isBlank()?"Chưa nhập tên bài kiểm tra":title.getText(),"small-heading"),label(quiz.getValue()==null?"Câu đã chọn: "+chosen.size():quiz.getValue().title()+" · "+quiz.getValue().questionVersionIds().size()+" câu","muted"),label((group.getValue()==null?"Chưa chọn lớp":group.getValue().name())+" · "+number+" người nhận","muted"),label((scheduling.immediate.isSelected()?"Mở ngay khi giao":opens.getText())+" · "+(scheduling.relative.isSelected()?"Đóng sau "+scheduling.interval.getValue()+" phút":closes.getText()),"muted"),label(duration.getValue()+" phút / lượt · "+maximum.getValue()+" lượt","muted"),label("Điểm: "+("OPEN".equals(scoreTiming[0])?"Ngay sau khi nộp và có điểm":"CLOSE".equals(scoreTiming[0])?"Khi kết thúc":"MANUAL".equals(scoreTiming[0])?"Giảng viên công bố":score.getText())+"\nĐáp án: "+("CLOSE".equals(answerTiming[0])?"Khi kết thúc an toàn":"MANUAL".equals(answerTiming[0])?"Giảng viên công bố":answers.getText())+"\n"+releaseDescription(mode.getValue()),"muted"));};
        for(TextField f:List.of(title,opens,closes,score,answers))f.textProperty().addListener((p,o,n)->updateSummary.run());group.valueProperty().addListener((p,o,n)->{group.setStyle("");updateSummary.run();});title.textProperty().addListener((p,o,n)->title.setStyle(""));quiz.valueProperty().addListener((p,o,n)->updateSummary.run());all.selectedProperty().addListener((p,o,n)->updateSummary.run());recipientCount.textProperty().addListener((p,o,n)->{selectedStudents.values().forEach(c->c.selectedProperty().addListener((x,y,z)->updateSummary.run()));updateSummary.run();});duration.valueProperty().addListener((p,o,n)->updateSummary.run());maximum.valueProperty().addListener((p,o,n)->updateSummary.run());mode.valueProperty().addListener((p,o,n)->updateSummary.run());updateSummary.run();scheduling.immediate.selectedProperty().addListener((p,o,n)->updateSummary.run());scheduling.relative.selectedProperty().addListener((p,o,n)->updateSummary.run());
        VBox settings=new VBox(16,card(label("Thông tin bài kiểm tra","section-title"),label("Tên bài kiểm tra","small-heading"),title),card(label("Lớp và người nhận","section-title"),group,all,recipientCount,recipientPanel),card(label("Thời gian thi","section-title"),scheduling),card(label("Công bố kết quả","section-title"),label("Mặc định: điểm sau khi nộp và chấm xong; đáp án khi kết thúc an toàn. Lựa chọn đang dùng được hiển thị trong Tóm tắt bài giao.","muted"),button("Cài đặt công bố",()->{
            try{
                publicationDialog=PublicationDialog.draft(workspace.getScene().getWindow(),title.getText().isBlank()?"Bài kiểm tra mới":title.getText(),Instant.parse(parseTime(opens.getText())),Instant.parse(parseTime(closes.getText())),new PublicationDialog.Schedule(score.getText().isBlank()?null:Instant.parse(parseTime(score.getText())),answers.getText().isBlank()?null:Instant.parse(parseTime(answers.getText())),mode.getValue()),schedule->{
                    scoreTiming[0]=publicationDialog.scoreTiming();answerTiming[0]=publicationDialog.answerTiming();followClosingTime[0]=false;score.setText(schedule.score()==null?"":localInput(schedule.score()));answers.setText(schedule.answers()==null?"":localInput(schedule.answers()));mode.setValue(schedule.mode());
                });publicationDialog.draftChoices(scoreTiming[0],answerTiming[0]);publicationDialog.show();
            }catch(RuntimeException invalid){feedback.setText("Chọn giờ kết thúc bài hợp lệ trước khi cài đặt công bố.");}
        })));
        if(classes.isEmpty())settings.getChildren().addFirst(card(label("Chưa có lớp học","section-title"),label("Tạo lớp và thêm sinh viên trước khi giao bài. Nội dung chưa lưu sẽ cần xác nhận trước khi rời trang.","muted"),button("Quản lý lớp học",()->assignmentNavigation.accept(Screen.CLASSES))));
        GridPane setup=new GridPane();setup.setMaxWidth(1240);setup.setHgap(16);setup.setVgap(16);settings.setMinWidth(0);summary.setMinWidth(0);Runnable arrange=()->{setup.getChildren().clear();setup.getColumnConstraints().clear();boolean wide=workspace.getWidth()>850;ColumnConstraints left=new ColumnConstraints();left.setPercentWidth(wide?65:100);setup.getColumnConstraints().add(left);if(wide){ColumnConstraints right=new ColumnConstraints();right.setPercentWidth(35);setup.getColumnConstraints().add(right);}setup.add(settings,0,0);setup.add(summary,wide?1:0,wide?0:1);};workspace.widthProperty().addListener((p,o,n)->arrange.run());arrange.run();
        ListView<Quiz> quizList=new ListView<>();quizList.setId("assignment-quiz-list");quizList.setPrefHeight(330);quizList.setMinWidth(0);
        quizList.setPlaceholder(new VBox(12,label("Không có bộ đề phù hợp. Thử xóa từ khóa hoặc tạo và duyệt bộ đề trước khi giao.","muted"),button("Tạo bộ đề",()->assignmentNavigation.accept(Screen.QUIZZES))));
        quizList.setCellFactory(list->new ListCell<>(){@Override protected void updateItem(Quiz value,boolean empty){super.updateItem(value,empty);setText(null);setGraphic(null);if(!empty&&value!=null){VBox item=new VBox(6,label(value.title(),"section-title"),label(value.questionVersionIds().size()+" câu hỏi","muted"));String metadata=assignmentQuizMetadata.getOrDefault(value.id(),"");if(!metadata.isEmpty())item.getChildren().add(label(metadata,"muted"));if(assignmentQuizProblems.containsKey(value.id()))item.getChildren().add(label(assignmentQuizProblems.get(value.id()),"feedback"));item.prefWidthProperty().bind(quizList.widthProperty().subtract(56));setGraphic(item);}}});
        ComboBox<CatalogItem> subjectFilter=combo(assignmentSubjects,CatalogItem::name),topicFilter=combo(List.<CatalogItem>of(),CatalogItem::name);subjectFilter.setPromptText("Tất cả môn");topicFilter.setPromptText("Tất cả chương");
        Runnable filterQuizzes=()->{String query=quizSearch.getText().strip().toLowerCase(Locale.ROOT);quizList.getItems().setAll(quizzes.stream().filter(q->subjectFilter.getValue()==null||assignmentQuizSubjects.getOrDefault(q.id(),Set.of()).contains(subjectFilter.getValue().id())).filter(q->topicFilter.getValue()==null||assignmentQuizTopics.getOrDefault(q.id(),Set.of()).contains(topicFilter.getValue().id())).filter(q->(q.title()+" "+assignmentQuizMetadata.getOrDefault(q.id(),"")).toLowerCase(Locale.ROOT).contains(query)).toList());if(quiz.getValue()!=null)quizList.getSelectionModel().select(quiz.getValue());};
        subjectFilter.setOnAction(e->{topicFilter.setValue(null);topicFilter.getItems().setAll(assignmentTopics.stream().filter(t->subjectFilter.getValue()!=null&&Objects.equals(t.subjectId(),subjectFilter.getValue().id())).toList());filterQuizzes.run();});topicFilter.setOnAction(e->filterQuizzes.run());
        quizList.getSelectionModel().selectedItemProperty().addListener((p,o,n)->{if(n!=null&&!Objects.equals(n,quiz.getValue()))quiz.setValue(n);});
        quizSearch.textProperty().addListener((p,o,n)->filterQuizzes.run());quiz.setVisible(false);quiz.setManaged(false);
        Label selectedQuizLabel=label("Chưa chọn bộ đề","muted");
        Runnable refreshQuizzes=()->{UUID previous=quiz.getValue()==null?null:quiz.getValue().id();run(this::loadAssignmentQuizCatalog,values->{quizzes=values;quiz.getItems().setAll(values);quiz.setValue(values.stream().filter(q->q.id().equals(previous)).findFirst().orElse(null));filterQuizzes.run();sourceChanged[0].run();});};
        Button quizRefresh=button("Làm mới bộ đề",refreshQuizzes);var refreshGlyph=new com.quizai.admin.ui.components.LineIcon();refreshGlyph.setKind("clock");quizRefresh.setGraphic(refreshGlyph);
        selectedQuizLabel.setMinWidth(0);BorderPane quizContext=new BorderPane();quizContext.setCenter(selectedQuizLabel);quizContext.setRight(inspect);BorderPane.setAlignment(selectedQuizLabel,javafx.geometry.Pos.CENTER_LEFT);
        VBox quizPage=new VBox(12,label("Chọn bộ đề có sẵn","section-title"),row(quizSearch,quizRefresh),new FlowPane(8,8,subjectFilter,topicFilter,button("Bỏ lọc phân loại",()->{subjectFilter.setValue(null);topicFilter.setValue(null);filterQuizzes.run();})),quizContext,quizList,quiz);quizPage.setMinWidth(0);quizPage.setId("assignment-quiz-browser");
        VBox bankPage=new VBox(12,picker);bankPage.setMinWidth(0);
        String[] source={"QUIZ"};
        Runnable[] renderStepRef={()->{}};
        java.util.function.Consumer<String> chooseSource=method->{
            source[0]=method;
            if(method.equals("QUIZ"))refreshQuizzes.run();
            if(method.equals("BANK")&&bankPicker[0]==null){
                bankPicker[0]=new AssignmentQuestionPicker(v2,onExpired,values->{
                    if(!chosen.equals(values)){preparedQuiz[0]=null;chosen.clear();chosen.addAll(values);}
                    if(!chosen.isEmpty())quiz.setValue(null);
                    showQuestionPreview(preview,chosen);updateSummary.run();sourceChanged[0].run();
                });
                bankPicker[0].readyProperty().addListener((p,o,n)->sourceChanged[0].run());
                picker.getChildren().setAll(bankPicker[0]);
            }
            renderStepRef[0].run();
        };
        GridPane sourceCards=new GridPane();sourceCards.setId("assignment-source-cards");sourceCards.setHgap(16);sourceCards.setMaxWidth(1000);
        quizPage.getChildren().add(button("Chọn từ ngân hàng câu hỏi",()->chooseSource.accept("BANK")));
        for(int i=0;i<2;i++){ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(50);sourceCards.getColumnConstraints().add(c);}
        sourceCards.add(assignmentMethodCard("Bộ đề có sẵn","Chọn bộ đề đã lưu để giao cho lớp. Có thể dùng bộ đề gồm nhiều môn.","file","Chọn bộ đề có sẵn",()->chooseSource.accept("QUIZ")),0,0);
        sourceCards.add(assignmentMethodCard("Từ ngân hàng câu hỏi","Chọn câu đã duyệt từ một hoặc nhiều chương trong cùng một môn học.","layers","Chọn từ ngân hàng câu hỏi",()->chooseSource.accept("BANK")),1,0);
        StackPane centered=new StackPane(sourceCards);
        VBox methods=new VBox(16,label("Chọn nguồn câu hỏi","section-title"),label("Chọn một phương thức để bắt đầu. Nội dung được giữ khi quay lại giữa các bước.","muted"),centered);
        choice.getChildren().setAll(methods,quizPage,bankPage);filterQuizzes.run();
        VBox reviewPage=new VBox(16,label("Kiểm tra toàn bộ đề trước khi giao","section-title"));Label finalSummary=label("","muted");reviewPage.getChildren().add(1,finalSummary);
        int[] current={assignmentQuizId!=null&&quiz.getValue()!=null?2:1};Label stepTitle=label("","page-title");HBox stepper=new HBox(12);stepper.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        choice.setId("assignment-step1");setup.setId("assignment-step2");reviewPage.setId("assignment-step3");VBox pages=new VBox(16,choice,setup,reviewPage);BorderPane wizardHeading=new BorderPane();stepper.setMaxWidth(600);stepper.setFillHeight(false);
        Runnable arrangeHeading=()->{wizardHeading.setLeft(null);wizardHeading.setRight(null);wizardHeading.setTop(null);wizardHeading.setBottom(null);if(workspace.getWidth()>=900){wizardHeading.setLeft(stepTitle);wizardHeading.setRight(stepper);BorderPane.setAlignment(stepTitle,javafx.geometry.Pos.CENTER_LEFT);}else{wizardHeading.setTop(stepTitle);wizardHeading.setBottom(stepper);BorderPane.setMargin(stepper,new javafx.geometry.Insets(12,0,0,0));}};workspace.widthProperty().addListener((p,o,n)->arrangeHeading.run());arrangeHeading.run();
        VBox root=new VBox(16,wizardHeading,pages);root.setId("assignment-wizard");
        Button back=button("Quay lại",()->{}),next=assignmentPrimary("Tiếp tục",()->{});
        sourceChanged[0]=()->{next.setDisable(current[0]==1&&(source[0].equals("METHODS")||(source[0].equals("BANK")?!directValid.getAsBoolean():quiz.getValue()==null||quiz.getValue().questionVersionIds().isEmpty())));inspect.setDisable(quiz.getValue()==null);selectedQuizLabel.setText(quiz.getValue()==null?"Chưa chọn bộ đề":"Đang chọn: "+quiz.getValue().title()+" · "+quiz.getValue().questionVersionIds().size()+" câu");};
        Runnable renderStep=()->{
            next.setText(current[0]==2?"Kiểm tra & giao":"Tiếp tục");
            if(current[0]==3){if(!reviewPage.getChildren().contains(preview))reviewPage.getChildren().add(preview);}else reviewPage.getChildren().remove(preview);
            stepTitle.setText("Tạo và giao bài");stepper.getChildren().clear();String[] names={"Chọn bộ đề","Thiết lập bài giao","Kiểm tra & giao"};
            for(int i=1;i<=3;i++){
                Label circle=label(String.valueOf(i),i==current[0]?"assignment-step-circle-active":"assignment-step-circle");circle.setWrapText(false);
                VBox item=new VBox(6,circle,label(names[i-1],i==current[0]?"assignment-step-caption-active":"assignment-step-caption"));item.setAlignment(javafx.geometry.Pos.CENTER);item.setMinWidth(110);
                stepper.getChildren().add(item);if(i<3){Region line=new Region();line.getStyleClass().add("assignment-step-connector");line.setPrefSize(48,2);line.setMinWidth(24);line.setMaxWidth(80);HBox.setHgrow(line,Priority.SOMETIMES);stepper.getChildren().add(line);}
            }
            choice.setVisible(current[0]==1);choice.setManaged(current[0]==1);setup.setVisible(current[0]==2);setup.setManaged(current[0]==2);reviewPage.setVisible(current[0]==3);reviewPage.setManaged(current[0]==3);
            methods.setVisible(source[0].equals("METHODS"));methods.setManaged(methods.isVisible());quizPage.setVisible(source[0].equals("QUIZ"));quizPage.setManaged(quizPage.isVisible());bankPage.setVisible(source[0].equals("BANK"));bankPage.setManaged(bankPage.isVisible());
            updateSummary.run();finalSummary.setText(summary.getChildren().stream().filter(n->n instanceof Label).map(n->((Label)n).getText()).reduce("",(a,b)->a+b+"\n"));
            back.setDisable(current[0]==1&&source[0].equals("METHODS"));assignmentFooter.getChildren().setAll(back,current[0]==3?publishReview:next);sourceChanged[0].run();
        };
        renderStepRef[0]=renderStep;
        back.setOnAction(e->{
            if(current[0]>1)current[0]--;
            else if(!source[0].equals("METHODS")){
                if(quiz.getValue()!=null||!chosen.isEmpty()){
                    Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Đổi phương thức sẽ bỏ nội dung đang chọn. Bạn có muốn tiếp tục không?",ButtonType.CANCEL,ButtonType.OK);styleAssignmentDialog(confirm,"Đổi phương thức","Đổi phương thức");if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                }
                source[0]="METHODS";quiz.setValue(null);quizList.getSelectionModel().clearSelection();if(bankPicker[0]!=null)bankPicker[0].clearSelection();chosen.clear();preparedQuiz[0]=null;preview.getChildren().clear();
            }
            renderStep.run();
        });
        next.setOnAction(e->{
            if(current[0]==1){
                if(source[0].equals("METHODS")||(quiz.getValue()==null&&!directValid.getAsBoolean())){feedback.setText("Chọn bộ đề hoặc các câu đã duyệt trong cùng một môn.");return;}
                if(quiz.getValue()!=null&&assignmentQuizProblems.containsKey(quiz.getValue().id())){feedback.setText(assignmentQuizProblems.get(quiz.getValue().id()));return;}if(quiz.getValue()!=null&&preview.getChildren().isEmpty())inspectRequest.accept(false);current[0]=2;renderStep.run();
            }else{
                if(title.getText().isBlank()||group.getValue()==null){title.setStyle(title.getText().isBlank()?"-fx-border-color:#B42332;":"");group.setStyle(group.getValue()==null?"-fx-border-color:#B42332;":"");feedback.setText("Nhập tên bài kiểm tra và chọn lớp.");(title.getText().isBlank()?title:group).requestFocus();return;}if(quiz.getValue()!=null&&assignmentQuizProblems.containsKey(quiz.getValue().id())){feedback.setText(assignmentQuizProblems.get(quiz.getValue().id()));return;}
                try{if(!Instant.parse(parseTime(closes.getText())).isAfter(Instant.parse(parseTime(opens.getText()))))throw new IllegalArgumentException();}catch(RuntimeException invalid){feedback.setText("Thời gian đóng phải sau thời gian mở hợp lệ.");return;}
                if(!recipientsLoaded[0]||selectedStudents.isEmpty()){feedback.setText(!recipientsLoaded[0]?"Chưa tải được danh sách sinh viên. Chọn lại lớp để thử lại.":"Lớp học chưa có sinh viên. Hãy thêm sinh viên hoặc chọn lớp khác.");com.quizai.admin.ui.components.Toast.show(workspace,feedback.getText(),com.quizai.admin.ui.components.Toast.Kind.ERROR);return;}
                if(!all.isSelected()&&selectedStudents.values().stream().noneMatch(CheckBox::isSelected)){feedback.setText("Chọn ít nhất một sinh viên hoặc chọn giao cả lớp.");recipientSearch.requestFocus();return;}
                try{if("FIXED".equals(answerTiming[0])&&!answers.getText().isBlank()&&Instant.parse(parseTime(answers.getText())).isBefore(Instant.parse(parseTime(closes.getText())))){feedback.setText("Không thể công bố đáp án trước hạn đóng bài. Mở Cài đặt công bố để chọn lại.");return;}}catch(RuntimeException invalid){feedback.setText("Thời gian công bố chưa hợp lệ. Chọn lại bằng lịch và đồng hồ.");return;}
                if(preview.getChildren().isEmpty()){feedback.setText("Xem trước toàn bộ bộ đề trước khi tiếp tục.");return;}
                if(quiz.getValue()==null&&!directValid.getAsBoolean()){feedback.setText("Danh sách phải chỉ gồm câu đã duyệt trong cùng một môn.");return;}
                feedback.setText("");current[0]=3;renderStep.run();
            }
        });
        if(current[0]==2)javafx.application.Platform.runLater(()->inspectRequest.accept(false));renderStep.run();return root;
    }
    private VBox assignmentMethodCard(String title,String description,String kind,String action,Runnable run){
        var glyph=new com.quizai.admin.ui.components.LineIcon();glyph.setKind(kind);glyph.setScaleX(2.6);glyph.setScaleY(2.6);StackPane tile=new StackPane(new javafx.scene.Group(glyph));tile.setMinSize(80,80);tile.setMaxSize(80,80);tile.getStyleClass().add("assignment-icon");
        Label heading=label(title,"assignment-method-title"),help=label(description,"muted");heading.setAlignment(javafx.geometry.Pos.CENTER);help.setAlignment(javafx.geometry.Pos.CENTER);help.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);help.setMaxWidth(340);help.setMinHeight(48);
        Button button=assignmentPrimary(action,run);button.setWrapText(true);button.setMaxWidth(300);button.setPrefWidth(280);
        VBox card=card(tile,heading,help,button);card.getStyleClass().add("assignment-method-card");card.setAlignment(javafx.geometry.Pos.CENTER);card.setMinWidth(0);return card;
    }
    private Map<UUID,String> assignmentQuizMetadata=Map.of();
    private Map<UUID,String> assignmentQuizProblems=Map.of();
    private List<CatalogItem> assignmentSubjects=List.of(),assignmentTopics=List.of();
    private Map<UUID,Set<UUID>> assignmentQuizSubjects=Map.of(),assignmentQuizTopics=Map.of();
    private java.util.concurrent.CompletableFuture<List<Quiz>> loadAssignmentQuizCatalog(){
        return v2.quizzes().thenCompose(values->{if(values.isEmpty())return java.util.concurrent.CompletableFuture.completedFuture(values);
            return v2.subjects().thenCompose(subjects->{
                assignmentSubjects=List.copyOf(subjects);
                List<java.util.concurrent.CompletableFuture<List<CatalogItem>>> topics=subjects.stream().map(c->v2.topics(c.id())).toList();
                return java.util.concurrent.CompletableFuture.allOf(topics.toArray(java.util.concurrent.CompletableFuture[]::new)).thenCompose(done->v2.questions(null)).thenCompose(latest->{
                    List<java.util.concurrent.CompletableFuture<List<Question>>> histories=latest.stream().map(q->v2.versions(q.questionId())).toList();
                    return java.util.concurrent.CompletableFuture.allOf(histories.toArray(java.util.concurrent.CompletableFuture[]::new)).thenApply(done->{
                        Map<UUID,String> names=new HashMap<>();subjects.forEach(c->names.put(c.id(),c.name()));topics.forEach(t->t.join().forEach(c->names.put(c.id(),c.name())));
                        Map<UUID,Question> versions=new HashMap<>();histories.forEach(h->h.join().forEach(q->versions.put(q.versionId(),q)));Map<UUID,String> metadata=new HashMap<>();
                        assignmentTopics=topics.stream().flatMap(t->t.join().stream()).toList();Map<UUID,Set<UUID>> subjectIds=new HashMap<>(),topicIds=new HashMap<>();
                        Map<UUID,String> problems=new HashMap<>();for(Quiz value:values){Set<String> labels=new LinkedHashSet<>();Set<UUID> ss=new HashSet<>(),tt=new HashSet<>();if(value.questionVersionIds().isEmpty())problems.put(value.id(),"Bộ đề chưa có câu hỏi.");for(UUID version:value.questionVersionIds()){Question q=versions.get(version);if(q==null||!"APPROVED".equals(q.approvalStatus()))problems.put(value.id(),"Bộ đề còn câu chưa được xác nhận duyệt hoặc chưa tải đủ phiên bản.");if(q!=null){if(q.subjectId()!=null)ss.add(q.subjectId());if(q.topicId()!=null)tt.add(q.topicId());if(names.containsKey(q.subjectId()))labels.add(names.get(q.subjectId()));if(names.containsKey(q.topicId()))labels.add(names.get(q.topicId()));}}subjectIds.put(value.id(),Set.copyOf(ss));topicIds.put(value.id(),Set.copyOf(tt));metadata.put(value.id(),String.join(" · ",labels));}assignmentQuizSubjects=Map.copyOf(subjectIds);assignmentQuizTopics=Map.copyOf(topicIds);assignmentQuizMetadata=Map.copyOf(metadata);assignmentQuizProblems=Map.copyOf(problems);return values;
                    });
                });
            });
        });
    }
    private void showAssignmentPreview(List<Question> questions,String title){
        VBox content=new VBox(12);showQuestionPreview(content,questions);ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);scroll.setPrefViewportWidth(Math.min(820,workspace.getScene().getWidth()-100));scroll.setPrefViewportHeight(Math.min(560,workspace.getScene().getHeight()-180));
        Dialog<Void> dialog=new Dialog<>();dialog.initOwner(workspace.getScene().getWindow());dialog.setTitle(title);dialog.setHeaderText("Xem toàn bộ đề — "+questions.size()+" câu");dialog.getDialogPane().getStyleClass().addAll("qa-design","assignment-workspace");for(String css:List.of("quizai-design.css","assignment.css"))dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());dialog.getDialogPane().setContent(scroll);dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CLOSE);((Button)dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Đóng");dialog.setResizable(true);dialog.showAndWait();
    }
    private VBox timeInput(String caption,TextField model){
        DatePicker datePicker=new DatePicker();datePicker.setConverter(new StringConverter<>(){public String toString(LocalDate d){return d==null?"":d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));}public LocalDate fromString(String v){return v==null||v.isBlank()?null:LocalDate.parse(v,DateTimeFormatter.ofPattern("dd/MM/yyyy"));}});datePicker.setPromptText("dd/MM/yyyy");datePicker.setEditable(false);datePicker.setOnMouseClicked(e->datePicker.show());datePicker.setPrefWidth(160);TextField time=field("HH:mm");time.setPrefColumnCount(5);time.setMinWidth(70);time.setPrefWidth(80);time.setMaxWidth(80);boolean[] syncing={false};
        Runnable toView=()->{if(syncing[0])return;syncing[0]=true;try{LocalDateTime value=LocalDateTime.parse(model.getText().replace(' ','T'));datePicker.setValue(value.toLocalDate());time.setText(value.toLocalTime().toString());}catch(RuntimeException empty){if(model.getText().isBlank()){datePicker.setValue(null);time.clear();}}syncing[0]=false;};toView.run();model.textProperty().addListener((p,o,n)->toView.run());
        Runnable toModel=()->{if(syncing[0])return;syncing[0]=true;model.setText(datePicker.getValue()==null?"":datePicker.getValue()+" "+time.getText());syncing[0]=false;};datePicker.valueProperty().addListener((p,o,n)->toModel.run());time.textProperty().addListener((p,o,n)->toModel.run());model.setVisible(false);model.setManaged(false);time.setVisible(false);time.setManaged(false);Button clock=com.quizai.admin.ui.components.TimePicker.button(()->{try{return LocalTime.parse(time.getText());}catch(RuntimeException invalid){return LocalTime.of(8,0);}},value->time.setText(value.toString()));time.textProperty().addListener((p,o,n)->clock.setText(n));FlowPane line=new FlowPane(8,8,datePicker,clock,time);line.setPrefWrapLength(248);VBox box=new VBox(8,label(caption,"small-heading"),line,model);box.setPrefWidth(248);box.setMinWidth(0);box.setMaxWidth(248);return box;
    }
    private void showQuestionPreview(VBox preview,List<Question> questions){
        preview.getChildren().clear();
        for(int i=0;i<questions.size();i++){
            Question q=questions.get(i);VBox content=new VBox(6,label((i+1)+". "+q.stem(),"small-heading"));
            content.getStyleClass().add("card");for(QuestionOption option:q.options()){Label choice=label((char)('A'+option.position()-1)+". "+option.text()+(option.correct()?" — Đáp án đúng":""),option.correct()?"qa-correct":"qa-option");choice.setMaxWidth(Double.MAX_VALUE);content.getChildren().add(choice);}
            preview.getChildren().add(content);
        }
    }
    private void styleAssignmentDialog(Alert dialog,String title,String action){
        dialog.initOwner(workspace.getScene().getWindow());dialog.setTitle(title);dialog.setHeaderText(title);dialog.setGraphic(assignmentIcon(48));
        dialog.getDialogPane().getStyleClass().addAll("qa-design","assignment-workspace");
        for(String css:List.of("quizai-design.css","assignment.css"))dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());
        ((Button)dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Hủy");
        Button primary=(Button)dialog.getDialogPane().lookupButton(ButtonType.OK);primary.setText(action);primary.getStyleClass().add("qa-primary");
    }
    private boolean confirmPublish(String title){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Giao bài “"+title+"” cho người nhận của bản nháp?",ButtonType.CANCEL,ButtonType.OK);if(screen==Screen.ASSIGN)styleAssignmentDialog(a,"Xác nhận giao bản nháp","Xác nhận giao bài");return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    private Button publicationButton(Assignment a){
        Button button=button("Cài đặt công bố",()->{
            if(publicationBusy||uncertainReleases.contains(a.id()))return;
            publicationDialog=new PublicationDialog(workspace.getScene().getWindow(),a,className(a.classId()),
                body->v2.releases(a.id(),body),ack->{
                    assignments=assignments.stream().map(item->item.id().equals(ack.id())?ack:item).toList();
                    renderAssignments();feedback.setText("Đã lưu thiết lập công bố theo xác nhận máy chủ.");
                },onExpired,value->publicationBusy=value,()->{uncertainReleases.add(a.id());renderAssignments();});
            publicationDialog.show();
        });
        button.setDisable(uncertainReleases.contains(a.id()));return button;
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
    private static String parseTime(String value){LocalDateTime local=LocalDateTime.parse(value.trim().replace(' ','T'));ZoneId zone=ZoneId.systemDefault();if(zone.getRules().getValidOffsets(local).size()!=1)throw new IllegalArgumentException("Giờ địa phương không tồn tại hoặc bị trùng. Chọn giờ khác.");return local.atZone(zone).toInstant().toString();}
    private static String optionalTime(String value){return value.isBlank()?null:parseTime(value);}
    private static String score(BigDecimal value){return value==null?"Chưa có điểm":value.multiply(BigDecimal.TEN).stripTrailingZeros().toPlainString()+" / 10";}
    @Override public void close(){if(publicationDialog!=null)publicationDialog.dispose();if(overview!=null)overview.close();if(analytics!=null)analytics.close();super.close();}

}
