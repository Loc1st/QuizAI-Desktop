package com.quizai.admin.ui.controllers;

import com.quizai.admin.ui.components.AnalyticsComponents;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;
import static com.quizai.admin.ui.components.AnalyticsComponents.*;
import static com.quizai.admin.ui.controllers.TeacherAnalyticsModel.*;

/** Separate REST dashboards. Assignment authoring and private student data never enter these views. */
public final class TeacherAnalyticsWorkspace extends StackPane implements AutoCloseable {
    private final QuizApiClient api;
    private final V2ApiClient v2;
    private final Runnable expired;
    private final boolean learning;
    private final BorderPane host=new BorderPane();
    private final VBox content=new VBox(16), status=new VBox(8);
    private final ScrollPane scroll=new ScrollPane(content);
    private final ComboBox<ClassView> classes=new ComboBox<>();
    private final ComboBox<Assignment> assignments=new ComboBox<>();
    private final TextField assignmentSearch=new TextField(),studentSearch=new TextField();
    private final Button refresh,release;
    private final ProgressIndicator progress=new ProgressIndicator();
    private final Label message=label("","qa-status");
    private final VBox drawer=new VBox(12);
    private List<ClassView> classSnapshot=List.of();
    private List<Assignment> assignmentSnapshot=List.of();
    private List<StudentResult> resultSnapshot=List.of();
    private List<StudentStudySummary> learningSnapshot=List.of();
    private Assignment loadedAssignment;
    private UUID initialClassId,initialAssignmentId;
    public void setInitialContext(UUID classId,UUID assignmentId){initialClassId=classId;initialAssignmentId=assignmentId;}
    private final Set<UUID> uncertainReleases=new HashSet<>();
    private boolean active=true,synchronizing,catalogBusy,readBusy,writing,drawerOpen;
    private long catalogEpoch,dataEpoch;
    private Dialog<Void> releaseDialog;
    private Runnable resultFilter=()->{},learningFilter=()->{};
    private TableView<StudentResult> resultTable;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    public TeacherAnalyticsWorkspace(QuizApiClient api,Runnable expired,Screen screen){
        this.api=api;this.v2=api.v2();this.expired=expired;learning=screen==Screen.SUMMARY;
        setId(learning?"learning-dashboard":"results-dashboard");getStyleClass().addAll("qa-design","analytics-workspace");
        for(String css:List.of("quizai-design.css","analytics.css"))getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());
        setMinWidth(0);content.setId("analytics-content");content.getStyleClass().add("analytics-content");content.setMinWidth(0);
        scroll.setId("analytics-scroll");scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        refresh=button(learning?"Làm mới thống kê":"Làm mới",()->{if(learning&&classes.getValue()!=null)loadLearning();else loadCatalog();});
        refresh.setGraphic(icon("clock"));
        release=primary("Công bố điểm / đáp án",this::publication);release.setDisable(true);
        Label title=label(learning?"Thống kê học tập":"Kết quả kiểm tra","qa-page-title");
        Label description=label(learning?"Theo dõi hoạt động luyện tập đã hoàn thành của thành viên trong lớp.":"Theo dõi điểm cao nhất và lịch sử lượt làm của từng bài kiểm tra.","qa-secondary");
        VBox heading=new VBox(4,title,description);heading.setMinWidth(0);HBox.setHgrow(heading,Priority.ALWAYS);
        HBox actions=new HBox(8,refresh);actions.setAlignment(Pos.CENTER_RIGHT);if(!learning)actions.getChildren().add(release);
        BorderPane headingRow=new BorderPane();headingRow.setCenter(heading);headingRow.setRight(actions);
        BorderPane.setMargin(actions,new Insets(0,0,0,16));
        classes.setId(learning?"teacher-summary-class":"results-class");classes.setPromptText(learning?"Chọn lớp học":"Tất cả lớp học");
        classes.setPrefWidth(230);classes.setMinWidth(170);classes.setMaxWidth(260);classes.setConverter(converter(ClassView::name));
        classes.setOnAction(e->{if(!synchronizing){clearData();if(learning)loadLearning();else {filterAssignments();if(assignments.getValue()!=null)loadResults();}}});
        assignments.setId("results-assignment");assignments.setPromptText("Chọn bài kiểm tra đã giao");
        assignments.setPrefWidth(350);assignments.setMinWidth(220);assignments.setMaxWidth(440);assignments.setConverter(converter(Assignment::title));
        assignments.setOnAction(e->{if(!synchronizing)loadResults();});
        assignmentSearch.setId("results-assignment-search");assignmentSearch.setPromptText("Tìm tên bài kiểm tra");
        assignmentSearch.setPrefWidth(230);assignmentSearch.textProperty().addListener((p,o,n)->filterAssignments());
        studentSearch.setId("analytics-student-search");studentSearch.setPromptText("Tìm sinh viên / email");studentSearch.setPrefWidth(260);
        studentSearch.textProperty().addListener((p,o,n)->{if(learning)learningFilter.run();else resultFilter.run();});
        FlowPane filters=new FlowPane(12,8,classes);
        if(learning){
            Button clear=button("Xóa tìm kiếm",studentSearch::clear);clear.disableProperty().bind(studentSearch.textProperty().isEmpty());
            Button reloadClasses=button("Làm mới danh sách lớp",this::loadCatalog);reloadClasses.getStyleClass().add("qa-tertiary");
            filters.getChildren().addAll(studentSearch,clear,reloadClasses);
        }else{
            Button clear=button("Tất cả lớp",()->classes.setValue(null));clear.getStyleClass().add("qa-tertiary");
            filters.getChildren().addAll(assignments,assignmentSearch,clear);
        }
        progress.setMaxSize(22,22);progress.setVisible(false);progress.setManaged(false);progress.setId("analytics-progress");
        HBox statusRow=new HBox(8,progress,message);statusRow.setAlignment(Pos.CENTER_LEFT);status.getChildren().add(statusRow);
        status.managedProperty().bind(progress.visibleProperty().or(message.textProperty().isNotEmpty()));status.visibleProperty().bind(status.managedProperty());
        VBox header=new VBox(12,headingRow,filters,status);header.getStyleClass().add("analytics-header");
        host.setTop(header);host.setCenter(scroll);getChildren().add(host);
        widthProperty().addListener((p,o,n)->arrangeDrawer());
        setOnKeyPressed(e->{if(e.getCode()==KeyCode.ESCAPE&&drawerOpen){closeDrawer();e.consume();}});
        showEmpty(learning?"Chọn lớp để xem thống kê":"Chọn bài kiểm tra để xem kết quả","Dữ liệu được tải từ máy chủ theo quyền của giảng viên.");
        Platform.runLater(this::loadCatalog);
    }

    private void loadCatalog(){
        if(!active||catalogBusy||writing)return;
        UUID oldClass=classes.getValue()==null?initialClassId:classes.getValue().id(),oldAssignment=assignments.getValue()==null?initialAssignmentId:assignments.getValue().id();
        long request=++catalogEpoch;clearData();catalogBusy=true;classes.setDisable(true);assignments.setDisable(true);
        setLoading("Đang tải danh sách lớp"+(learning?"…":" và bài kiểm tra…"));
        api.listClasses().thenCombine(learning?CompletableFuture.completedFuture(List.<Assignment>of()):v2.assignments(),
                (c,a)->new Catalog(c,a)).whenComplete((snapshot,error)->Platform.runLater(()->{
            if(!active||request!=catalogEpoch)return;catalogBusy=false;
            if(error!=null){finishLoading();failure(error,this::loadCatalog);return;}
            classSnapshot=snapshot.classes();assignmentSnapshot=snapshot.assignments();uncertainReleases.clear();
            initialClassId=null;initialAssignmentId=null;
            synchronizing=true;classes.getItems().setAll(classSnapshot);
            classes.setValue(classSnapshot.stream().filter(c->c.id().equals(oldClass)).findFirst().orElse(null));synchronizing=false;
            classes.setDisable(classSnapshot.isEmpty());assignments.setDisable(false);finishLoading();
            if(classSnapshot.isEmpty()){showEmpty("Chưa có lớp học","Tạo lớp trong Quản lý lớp học để bắt đầu theo dõi.");return;}
            if(learning){if(classes.getValue()!=null)loadLearning();else showEmpty("Chọn lớp để xem thống kê","Chỉ sử dụng số liệu tổng hợp được máy chủ cho phép.");}
            else{
                filterAssignments();
                Assignment keep=assignments.getItems().stream().filter(a->a.id().equals(oldAssignment)).findFirst().orElse(null);
                if(keep!=null){synchronizing=true;assignments.setValue(keep);synchronizing=false;loadResults();}
            }
        }));
    }
    private record Catalog(List<ClassView> classes,List<Assignment> assignments){}
    private void filterAssignments(){
        if(learning||synchronizing)return;
        Assignment old=assignments.getValue();String query=assignmentSearch.getText().strip().toLowerCase(Locale.ROOT);
        List<Assignment> visible=assignmentSnapshot.stream().filter(a->"PUBLISHED".equals(a.status()))
                .filter(a->classes.getValue()==null||a.classId().equals(classes.getValue().id()))
                .filter(a->a.title().toLowerCase(Locale.ROOT).contains(query)).toList();
        synchronizing=true;assignments.setValue(null);assignments.getItems().setAll(visible);
        Assignment keep=old==null?null:visible.stream().filter(a->a.id().equals(old.id())).findFirst().orElse(null);assignments.setValue(keep);synchronizing=false;
        if(keep==null){
            if(old!=null){clearData();finishLoading();}
            if(visible.isEmpty())showEmpty(query.isBlank()?"Chưa có bài kiểm tra đã giao":"Không tìm thấy bài kiểm tra",
                    "Thay đổi bộ lọc hoặc giao bài trong Tạo và giao bài. Bản nháp được quản lý tại đó.");
            else showEmpty("Chọn bài kiểm tra để xem kết quả",visible.size()+" bài đã giao trong phạm vi bộ lọc.");
        }else if(!Objects.equals(old,keep))loadResults();
    }
    private void clearData(){
        ++dataEpoch;readBusy=false;loadedAssignment=null;resultSnapshot=List.of();learningSnapshot=List.of();release.setDisable(true);
        resultFilter=()->{};learningFilter=()->{};closeDrawer();content.getChildren().clear();scroll.setVvalue(0);
    }
    private void loadResults(){
        if(!active||learning)return;Assignment selected=assignments.getValue();clearData();
        if(selected==null){showEmpty("Chọn bài kiểm tra để xem kết quả","Chỉ các bài đã giao thuộc quyền của bạn được hiển thị.");finishLoading();return;}
        long request=++dataEpoch;readBusy=true;setLoading("Đang tải kết quả: "+selected.title()+"…");
        showEmpty("Đang tải kết quả","Kết quả trước được ẩn trong khi chờ phản hồi mới.");
        v2.results(selected.id()).whenComplete((rows,error)->Platform.runLater(()->{
            if(!active||request!=dataEpoch)return;readBusy=false;finishLoading();
            if(error!=null){failure(error,this::loadResults);return;}
            try{TeacherAnalyticsModel.results(rows);}catch(RuntimeException invalid){failure(invalid,this::loadResults);return;}
            loadedAssignment=selected;resultSnapshot=List.copyOf(rows);release.setDisable(uncertainReleases.contains(selected.id()));renderResults();
        }));
    }
    private void loadLearning(){
        if(!active||!learning)return;ClassView group=classes.getValue();clearData();
        if(group==null){showEmpty("Chọn lớp để xem thống kê","Phạm vi: thành viên hiện tại theo dữ liệu tổng hợp của máy chủ.");finishLoading();return;}
        long request=++dataEpoch;readBusy=true;setLoading("Đang tải thống kê: "+group.name()+"…");
        showEmpty("Đang tải thống kê","Số liệu lớp trước được ẩn trong khi chờ phản hồi mới.");
        v2.studySummary(group.id()).whenComplete((rows,error)->Platform.runLater(()->{
            if(!active||request!=dataEpoch)return;readBusy=false;finishLoading();
            if(error!=null){failure(error,this::loadLearning);return;}
            try{TeacherAnalyticsModel.learning(rows);}catch(RuntimeException invalid){failure(invalid,this::loadLearning);return;}
            learningSnapshot=List.copyOf(rows);renderLearning();
        }));
    }
    private void setLoading(String text){progress.setVisible(true);progress.setManaged(true);message.setText(text);message.getStyleClass().remove("qa-error");refresh.setDisable(true);}
    private void finishLoading(){progress.setVisible(false);progress.setManaged(false);message.setText("");refresh.setDisable(writing);}
    private void failure(Throwable error,Runnable retry){
        while(error.getCause()!=null)error=error.getCause();
        if(error instanceof ApiException a&&a.status()==401){expired.run();return;}
        String text=error instanceof IllegalArgumentException?"Số liệu trả về chưa hợp lệ. Vui lòng làm mới để tải lại.":AuthController.friendly(error);
        message.setText(text);if(!message.getStyleClass().contains("qa-error"))message.getStyleClass().add("qa-error");
        VBox empty=empty("Không tải được dữ liệu",text);empty.getChildren().add(button("Thử lại",retry));content.getChildren().setAll(empty);
    }
    private void showEmpty(String title,String description){content.getChildren().setAll(empty(title,description));}
    private void renderResults(){
        Results stats=results(resultSnapshot);
        Label scope=label(loadedAssignment.title()+" · "+className(loadedAssignment.classId())+" · KPI và biểu đồ tính trên toàn bộ người nhận.","qa-secondary");
        scope.setId("results-scope");
        TilePane kpis=kpis(kpi("Tổng người nhận",String.valueOf(stats.recipients()),"Người được giao bài",BLUE,"users","results-kpi-recipients"),
                kpi("Đã có điểm",String.valueOf(stats.graded()),"Điểm hợp lệ, gồm điểm 0",GREEN,"check","results-kpi-graded"),
                kpi("Điểm trung bình",stats.average()==null?"Chưa có điểm":number(score10(stats.average()),2),"Thang 10 · chỉ người có điểm",PURPLE,"chart","results-kpi-average"),
                kpi("Điểm cao nhất",stats.highest()==null?"Chưa có điểm":number(score10(stats.highest()),5),"Thang 10 · tốt nhất trong bài",AMBER,"chart","results-kpi-highest"));
        VBox distribution=distribution(stats.bins(),stats.graded());distribution.setId("results-distribution");
        VBox coverage=donut("Tình trạng điểm","Theo người nhận bài, không phải tỷ lệ nộp.",
                List.of(new Slice("Đã có điểm hợp lệ",stats.graded(),GREEN),new Slice("Chưa có điểm",stats.recipients()-stats.graded(),NEUTRAL)),
                stats.graded()+"/"+stats.recipients(),"đã có điểm");coverage.setId("results-donut");
        Panels charts=new Panels(distribution,coverage,850,.60);
        content.getChildren().setAll(scope,kpis,charts,resultTable());
        if(stats.recipients()==0)message.setText("Bài kiểm tra chưa có người nhận trong kết quả máy chủ.");
    }
    private VBox resultTable(){
        resultTable=new TableView<>();resultTable.setId("results-table");resultTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        resultTable.setPrefHeight(350);resultTable.setMinHeight(220);resultTable.setPlaceholder(label(resultSnapshot.isEmpty()?"Bài kiểm tra chưa có người nhận.":"Không có sinh viên khớp tìm kiếm.","qa-secondary"));
        var email=column("Sinh viên / email",StudentResult::email,170);email.setPrefWidth(300);
        email.setCellFactory(c->textCell(Function.identity()));
        var used=column("Đã dùng",StudentResult::attemptsUsed,64);
        var maximum=column("Tối đa",(StudentResult r)->loadedAssignment.maxAttempts(),64);
        var best=column("Điểm cao nhất",StudentResult::bestScore,110);best.setComparator(Comparator.nullsLast(BigDecimal::compareTo));best.setCellFactory(c->textCell(TeacherAnalyticsModel::score));
        var state=column("Trạng thái",TeacherAnalyticsModel::resultStatus,110);state.setCellFactory(c->new TableCell<>(){
            @Override protected void updateItem(String value,boolean empty){super.updateItem(value,empty);setText(null);setGraphic(null);if(!empty&&value!=null){Label badge=label(value,"analytics-status-badge");badge.getStyleClass().add(value.equals("Đã có điểm")?"analytics-graded":"analytics-pending");badge.setWrapText(false);setGraphic(badge);}}
        });
        TableColumn<StudentResult,StudentResult> detail=column("Chi tiết",Function.identity(),80);detail.setSortable(false);detail.setCellFactory(c->new TableCell<>(){
            private final Button view=button("Xem",()->{if(getItem()!=null)showStudent(getItem());});
            @Override protected void updateItem(StudentResult value,boolean empty){super.updateItem(value,empty);setGraphic(empty?null:view);}
        });
        resultTable.getColumns().setAll(List.of(email,used,maximum,best,state,detail));
        resultTable.setRowFactory(t->{TableRow<StudentResult> row=new TableRow<>();row.setOnMouseClicked(e->{if(e.getClickCount()==2&&!row.isEmpty())showStudent(row.getItem());});return row;});
        resultTable.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER&&resultTable.getSelectionModel().getSelectedItem()!=null){showStudent(resultTable.getSelectionModel().getSelectedItem());e.consume();}});
        FilteredList<StudentResult> filtered=new FilteredList<>(FXCollections.observableArrayList(resultSnapshot));
        SortedList<StudentResult> sorted=new SortedList<>(filtered);installSorting(resultTable,sorted,best,r->r.bestScore()==null);resultTable.setItems(sorted);
        Label count=label("","qa-secondary");resultFilter=()->{String query=studentSearch.getText().strip().toLowerCase(Locale.ROOT);filtered.setPredicate(r->r.email().toLowerCase(Locale.ROOT).contains(query));count.setText(filtered.size()+" / "+resultSnapshot.size()+" sinh viên · Tìm kiếm chỉ lọc bảng.");};resultFilter.run();
        Button clear=button("Xóa",studentSearch::clear);clear.disableProperty().bind(studentSearch.textProperty().isEmpty());
        FlowPane toolbar=new FlowPane(12,8,studentSearch,clear,count);
        return panel("Bảng điểm sinh viên","Nhấn tiêu đề cột để sắp xếp. Enter hoặc Xem để mở lịch sử lượt làm.",new VBox(12,toolbar,resultTable));
    }
    private void showStudent(StudentResult student){
        drawer.getChildren().clear();drawer.getStyleClass().setAll("analytics-detail");
        Button close=button("Đóng",this::closeDrawer);
        BorderPane title=new BorderPane();title.setCenter(label("Chi tiết sinh viên","qa-section-title"));title.setRight(close);
        VBox rows=new VBox(12,label(student.email(),"qa-section-title"),label("Điểm cao nhất: "+score(student.bestScore()),"analytics-detail-score"),
                label("Đã dùng "+student.attemptsUsed()+" / "+loadedAssignment.maxAttempts()+" lượt","qa-secondary"),
                label("Lịch sử lượt làm","qa-section-title"));
        if(student.attempts().isEmpty())rows.getChildren().add(label("Chưa có lượt làm.","qa-secondary"));
        List<ResultAttempt> attempts=student.attempts().stream().sorted(Comparator.comparingInt(ResultAttempt::attemptNo)).toList();
        for(ResultAttempt attempt:attempts){
            VBox item=new VBox(6,label("Lượt "+attempt.attemptNo()+" · "+attemptStatus(attempt.status()),"analytics-row-title"),
                    label(score(attempt.normalizedScore()),"analytics-detail-score"),label("Nộp: "+date(attempt.submittedAt()),"qa-secondary"),
                    label("Bắt đầu: "+date(attempt.startedAt())+"\nHạn lượt: "+date(attempt.deadlineAt()),"qa-secondary"));
            item.getStyleClass().add("analytics-attempt");rows.getChildren().add(item);
        }
        List<ResultAttempt> graded=attempts.stream().filter(TeacherAnalyticsModel::terminalScore).toList();
        if(graded.size()>1)rows.getChildren().add(panel("Điểm theo lượt","Chỉ các lượt đã chấm.",bars(graded.stream().map(a->"Lượt "+a.attemptNo()).toList(),
                graded.stream().map(a->score10(a.normalizedScore())).toList(),List.of(BLUE,PURPLE,GREEN),"Điểm / 10",true)));
        ScrollPane detailScroll=new ScrollPane(rows);detailScroll.setFitToWidth(true);detailScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(detailScroll,Priority.ALWAYS);drawer.getChildren().setAll(title,detailScroll);drawer.setId("results-detail");drawerOpen=true;arrangeDrawer();close.requestFocus();
    }
    private void arrangeDrawer(){
        if(!drawerOpen)return;
        boolean dock=getWidth()>=1250;
        if(drawer.getParent()!=null){host.setRight(null);getChildren().remove(drawer);}
        drawer.setPrefWidth(Math.min(420,getWidth()-48));drawer.setMaxWidth(Math.min(420,getWidth()-48));
        if(dock){host.setRight(drawer);BorderPane.setMargin(drawer,new Insets(12,16,12,0));}
        else{getChildren().add(drawer);StackPane.setAlignment(drawer,Pos.CENTER_RIGHT);StackPane.setMargin(drawer,new Insets(12,16,12,0));}
    }
    private void closeDrawer(){drawerOpen=false;host.setRight(null);getChildren().remove(drawer);if(resultTable!=null)resultTable.requestFocus();}

    private void renderLearning(){
        Learning stats=learning(learningSnapshot);
        Label scope=label(className(classes.getValue().id())+" · Thành viên hiện tại; lượt hoàn thành trong các đợt tham gia lớp. Không hiển thị tài liệu, đề riêng, câu trả lời hoặc chat AI của sinh viên.","qa-secondary");scope.setId("learning-scope");
        TilePane kpis=kpis(kpi("Có lượt hoàn thành",stats.participating()+" / "+stats.members(),"Thành viên trong thống kê",BLUE,"users","learning-kpi-participation"),
                kpi("Lượt luyện tập",String.valueOf(stats.sessions()),"Chỉ các lượt đã hoàn thành",PURPLE,"check","learning-kpi-sessions"),
                kpi("Câu đã luyện tập",String.valueOf(stats.questions()),"Tổng từ các lượt hoàn thành",CYAN,"book","learning-kpi-questions"),
                kpi("Tỷ lệ đúng tổng hợp",percent(stats.weightedAccuracy()),"Tổng câu đúng / tổng số câu",GREEN,"chart","learning-kpi-accuracy"));
        if(stats.members()==0){
            VBox emptyMembers=empty("Lớp chưa có thành viên trong thống kê","Chọn lớp khác hoặc làm mới để kiểm tra danh sách thành viên.");
            emptyMembers.setId("learning-empty-members");content.getChildren().setAll(scope,kpis,emptyMembers);return;
        }
        VBox answers=donut("Kết quả luyện tập","Tính theo số câu, không lấy trung bình tỷ lệ cá nhân.",
                List.of(new Slice("Trả lời đúng",stats.correct(),GREEN),new Slice("Còn lại",stats.remainder(),ROSE)),
                percent(stats.weightedAccuracy()),"trả lời đúng");answers.setId("learning-answer-donut");
        VBox participation=donut("Mức độ tham gia","Theo lượt luyện tập đã hoàn thành.",
                List.of(new Slice("Có lượt hoàn thành",stats.participating(),PURPLE),new Slice("Chưa có lượt hoàn thành",stats.members()-stats.participating(),NEUTRAL)),
                stats.participating()+"/"+stats.members(),"thành viên");participation.setId("learning-participation-donut");
        Label remainder=label("“Còn lại” có thể gồm câu bỏ trống; không đồng nghĩa tất cả là trả lời sai.","qa-secondary");
        VBox activity=activity();VBox table=learningTable();
        content.getChildren().setAll(scope,kpis,new Panels(answers,participation,850,.50),remainder,activity,table);
        learningFilter.run();
    }
    private ComboBox<String> metric,order,limit;
    private ListView<StudentStudySummary> activityList;
    private Label activityCount;
    private Runnable tableLearningFilter=()->{};
    private VBox activity(){
        metric=new ComboBox<>();metric.setId("learning-metric");metric.getItems().setAll("Lượt hoàn thành","Số câu luyện tập","Tỷ lệ đúng");metric.setValue("Lượt hoàn thành");
        order=new ComboBox<>();order.setId("learning-order");order.getItems().setAll("Giảm dần","Tăng dần","Email A–Z");order.setValue("Giảm dần");
        limit=new ComboBox<>();limit.setId("learning-limit");limit.getItems().setAll("10 sinh viên","20 sinh viên","Tất cả");limit.setValue("10 sinh viên");
        activityCount=label("","qa-secondary");
        activityList=new ListView<>();activityList.setId("learning-activity");activityList.setPrefHeight(344);activityList.setMinWidth(0);
        activityList.setPlaceholder(label(learningSnapshot.isEmpty()?"Lớp chưa có thành viên trong thống kê.":"Không có sinh viên khớp tìm kiếm.","qa-secondary"));
        activityList.setFixedCellSize(50);activityList.setCellFactory(list->new ListCell<>(){
            @Override protected void updateItem(StudentStudySummary row,boolean empty){
                super.updateItem(row,empty);setText(null);setGraphic(null);if(empty||row==null)return;
                Double value=metricValue(row);double max=metric.getValue().equals("Tỷ lệ đúng")?1:activityList.getItems().stream().map(TeacherAnalyticsWorkspace.this::metricValue).filter(Objects::nonNull).mapToDouble(Double::doubleValue).max().orElse(0);
                String description=metricText(row),color=COLORS.get(Math.floorMod(row.studentId().hashCode(),COLORS.size()));
                Label name=label(row.email(),"analytics-activity-name");name.setWrapText(false);name.setTooltip(new Tooltip(row.email()));
                ProgressBar bar=progress(value==null||max==0?0:value/max,color,row.email()+": "+description);
                bar.setVisible(value!=null);bar.setManaged(value!=null);Label number=label(description,"analytics-legend-value");number.setWrapText(false);
                GridPane line=new GridPane();line.setHgap(12);
                ColumnConstraints person=new ColumnConstraints(content.getWidth()<850?150:225),track=new ColumnConstraints(),count=new ColumnConstraints(120);track.setHgrow(Priority.ALWAYS);track.setMinWidth(0);
                line.getColumnConstraints().setAll(person,track,count);line.add(name,0,0);line.add(bar,1,0);line.add(number,2,0);
                line.prefWidthProperty().bind(activityList.widthProperty().subtract(50));setGraphic(line);setAccessibleText(row.email()+": "+description);
            }
        });
        metric.setOnAction(e->learningFilter.run());order.setOnAction(e->learningFilter.run());limit.setOnAction(e->learningFilter.run());
        FlowPane toolbar=new FlowPane(12,8,metric,order,limit,activityCount);
        learningFilter=()->{filterActivity();tableLearningFilter.run();};
        return panel("Hoạt động của sinh viên","Độ dài thanh theo chỉ số đã chọn. Danh sách không phải xếp hạng năng lực.",new VBox(12,toolbar,activityList));
    }
    private Double metricValue(StudentStudySummary row){
        return switch(metric.getValue()){case "Số câu luyện tập"->(double)row.totalQuestions();case "Tỷ lệ đúng"->row.accuracy()==null?null:row.accuracy().doubleValue();default->(double)row.completedSessions();};
    }
    private String metricText(StudentStudySummary row){return switch(metric.getValue()){case "Số câu luyện tập"->row.totalQuestions()+" câu";case "Tỷ lệ đúng"->percent(row.accuracy());default->row.completedSessions()+" lượt";};}
    private void filterActivity(){
        String query=studentSearch.getText().strip().toLowerCase(Locale.ROOT);
        Comparator<StudentStudySummary> comparator=Comparator.comparing(this::metricValue,Comparator.nullsLast(Double::compareTo));
        if(order.getValue().equals("Giảm dần"))comparator=(a,b)->Comparator.nullsLast(Comparator.<Double>reverseOrder()).compare(metricValue(a),metricValue(b));
        if(order.getValue().equals("Email A–Z"))comparator=Comparator.comparing(StudentStudySummary::email,String.CASE_INSENSITIVE_ORDER);
        List<StudentStudySummary> filtered=learningSnapshot.stream().filter(r->r.email().toLowerCase(Locale.ROOT).contains(query)).sorted(comparator.thenComparing(StudentStudySummary::email)).toList();
        int maximum=limit.getValue().equals("Tất cả")?filtered.size():limit.getValue().startsWith("20")?20:10;
        activityList.getItems().setAll(filtered.subList(0,Math.min(maximum,filtered.size())));activityList.refresh();
        activityCount.setText("Hiển thị "+activityList.getItems().size()+" / "+filtered.size()+" sinh viên");
    }
    private VBox learningTable(){
        TableView<StudentStudySummary> table=new TableView<>();table.setId("learning-table");table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);table.setPrefHeight(360);table.setMinHeight(220);
        table.setPlaceholder(label(learningSnapshot.isEmpty()?"Lớp chưa có thành viên trong thống kê.":"Không có sinh viên khớp tìm kiếm.","qa-secondary"));
        var email=column("Sinh viên / email",StudentStudySummary::email,165);email.setPrefWidth(300);email.setCellFactory(c->textCell(Function.identity()));
        var sessions=column("Lượt hoàn thành",StudentStudySummary::completedSessions,86);
        var total=column("Tổng số câu",StudentStudySummary::totalQuestions,82);
        var correct=column("Số câu đúng",StudentStudySummary::correctAnswers,82);
        var accuracy=column("Tỷ lệ đúng",StudentStudySummary::accuracy,100);accuracy.setComparator(Comparator.nullsLast(BigDecimal::compareTo));accuracy.setCellFactory(c->{TableCell<StudentStudySummary,BigDecimal> cell=textCell(TeacherAnalyticsModel::percent);cell.setWrapText(true);cell.getStyleClass().add("analytics-ratio-cell");return cell;});
        TableColumn<StudentStudySummary,BigDecimal> progress=column("Trực quan",StudentStudySummary::accuracy,125);progress.setSortable(false);progress.setCellFactory(c->new TableCell<>(){
            @Override protected void updateItem(BigDecimal value,boolean empty){super.updateItem(value,empty);setGraphic(null);setText(null);if(empty)return;if(value==null){setText("Chưa có dữ liệu");}else setGraphic(AnalyticsComponents.progress(value.doubleValue(),GREEN,percent(value)));}
        });
        table.getColumns().setAll(List.of(email,sessions,total,correct,accuracy,progress));
        FilteredList<StudentStudySummary> filtered=new FilteredList<>(FXCollections.observableArrayList(learningSnapshot));
        SortedList<StudentStudySummary> sorted=new SortedList<>(filtered);installSorting(table,sorted,accuracy,r->r.accuracy()==null);table.setItems(sorted);
        Label count=label("","qa-secondary");
        tableLearningFilter=()->{String query=studentSearch.getText().strip().toLowerCase(Locale.ROOT);filtered.setPredicate(r->r.email().toLowerCase(Locale.ROOT).contains(query));count.setText(filtered.size()+" / "+learningSnapshot.size()+" thành viên · KPI và biểu đồ tổng hợp vẫn tính toàn lớp.");};
        return panel("Thống kê chi tiết","Nhấn tiêu đề cột để sắp xếp. Chưa có dữ liệu khác với tỷ lệ đúng 0%.",new VBox(12,count,table));
    }

    private void publication(){
        if(loadedAssignment==null||writing||readBusy||uncertainReleases.contains(loadedAssignment.id()))return;Assignment original=loadedAssignment;
        releaseDialog=new Dialog<>();Dialog<Void> dialog=releaseDialog;dialog.initOwner(getScene().getWindow());dialog.setTitle("Công bố điểm và đáp án");dialog.setHeaderText("Công bố điểm và đáp án");
        dialog.getDialogPane().getStyleClass().addAll("qa-design","analytics-workspace","analytics-dialog");
        for(String css:List.of("quizai-design.css","analytics.css"))dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());
        DateTimeInput score=new DateTimeInput("Lịch công bố điểm",original.scoreReleaseAt(),"results-release-score");
        DateTimeInput answers=new DateTimeInput("Lịch công bố đáp án",original.answerReleaseAt(),"results-release-answer");
        ComboBox<String> mode=new ComboBox<>();mode.setId("results-release-mode");mode.getItems().setAll("AFTER_VALID_SUBMISSION","AFTER_ASSIGNMENT_CLOSE");mode.setValue(original.answerReleaseMode());mode.setConverter(converter(TeacherAnalyticsWorkspace::releaseName));mode.setMaxWidth(Double.MAX_VALUE);
        Label notice=label("Để trống từng lịch để giữ kín. Điểm và đáp án độc lập. Máy chủ không cho thu hồi hoặc dời nội dung đã khả dụng.","qa-secondary");
        notice.setPrefWidth(540);notice.setMinHeight(Region.USE_PREF_SIZE);
        Label feedback=label("","qa-status");ProgressIndicator pending=new ProgressIndicator();pending.setMaxSize(22,22);pending.setVisible(false);pending.setManaged(false);
        feedback.setMaxWidth(Double.MAX_VALUE);feedback.setMinHeight(Region.USE_PREF_SIZE);HBox.setHgrow(feedback,Priority.ALWAYS);
        VBox fields=new VBox(12,label(original.title(),"qa-section-title"),notice,score.box,answers.box,label("Điều kiện công bố đáp án","analytics-row-title"),mode,label("Giờ địa phương: "+ZoneId.systemDefault(),"qa-secondary"));
        dialog.getDialogPane().setContent(new VBox(12,fields,new HBox(8,pending,feedback)));dialog.getDialogPane().setPrefWidth(Math.min(620,getScene().getWidth()-80));
        ButtonType saveType=new ButtonType("Lưu lịch công bố",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().setAll(ButtonType.CANCEL,saveType);
        Button save=(Button)dialog.getDialogPane().lookupButton(saveType),cancel=(Button)dialog.getDialogPane().lookupButton(ButtonType.CANCEL);save.getStyleClass().add("qa-primary");cancel.setText("Hủy");
        boolean[] uncertain={false};
        save.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            e.consume();if(writing||uncertain[0])return;
            try{
                Map<String,Object> body=new LinkedHashMap<>();body.put("scoreReleaseAt",score.value());body.put("answerReleaseAt",answers.value());body.put("answerReleaseMode",mode.getValue());
                writing=true;fields.setDisable(true);save.setDisable(true);cancel.setDisable(true);pending.setVisible(true);pending.setManaged(true);feedback.getStyleClass().remove("qa-error");feedback.setText("Đang lưu lịch công bố…");
                v2.releases(original.id(),body).whenComplete((ack,error)->Platform.runLater(()->{
                    writing=false;if(!active)return;fields.setDisable(false);cancel.setDisable(false);pending.setVisible(false);pending.setManaged(false);
                    if(error!=null){
                        Throwable cause=error;while(cause.getCause()!=null)cause=cause.getCause();
                        if(cause instanceof ApiException a&&a.status()==401){dialog.close();expired.run();return;}
                        uncertain[0]=!(cause instanceof ApiException a&&a.status()>=400&&a.status()<500);
                        if(uncertain[0]){uncertainReleases.add(original.id());release.setDisable(true);}
                        feedback.setText(uncertain[0]?"Chưa rõ kết quả lưu. Đóng dialog và Làm mới để đối chiếu trước khi lưu lại.":AuthController.friendly(cause));
                        feedback.getStyleClass().add("qa-error");save.setDisable(uncertain[0]);return;
                    }
                    assignmentSnapshot=assignmentSnapshot.stream().map(a->a.id().equals(ack.id())?ack:a).toList();
                    loadedAssignment=ack;synchronizing=true;assignments.setValue(ack);synchronizing=false;
                    dialog.close();message.setText("Đã lưu lịch công bố theo xác nhận máy chủ.");
                }));
            }catch(RuntimeException invalid){feedback.setText("Nhập ngày và giờ HH:mm hợp lệ, hoặc để trống cả ngày và giờ để giữ kín.");feedback.getStyleClass().add("qa-error");}
        });
        dialog.setOnCloseRequest(e->{if(writing)e.consume();});dialog.showAndWait();releaseDialog=null;
    }
    private static final class DateTimeInput{
        private static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);
        final DatePicker date=new DatePicker();final TextField hour=new TextField();final VBox box;final Instant original;final String originalDay,originalHour;
        DateTimeInput(String title,Instant value,String id){
            original=value;originalDay=value==null?"":LocalDateTime.ofInstant(value,ZoneId.systemDefault()).toLocalDate().format(DAY);originalHour=value==null?"":LocalDateTime.ofInstant(value,ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0).toString();
            date.setId(id+"-date");hour.setId(id+"-time");hour.setPromptText("HH:mm");hour.setPrefWidth(95);hour.setMaxWidth(95);
            date.setPromptText("dd/MM/yyyy");date.setConverter(new StringConverter<>(){
                public String toString(LocalDate d){return d==null?"":d.format(DAY);}
                public LocalDate fromString(String v){return v==null||v.isBlank()?null:LocalDate.parse(v,DAY);}
            });
            if(value!=null){LocalDateTime local=LocalDateTime.ofInstant(value,ZoneId.systemDefault());date.setValue(local.toLocalDate());hour.setText(local.toLocalTime().withSecond(0).withNano(0).toString());}
            Button clear=button("Giữ kín",()->{date.setValue(null);date.getEditor().clear();hour.clear();});
            FlowPane row=new FlowPane(8,8,date,hour,clear);box=new VBox(6,label(title,"analytics-row-title"),row);
        }
        String value(){
            if(original!=null&&originalDay.equals(date.getEditor().getText())&&originalHour.equals(hour.getText()))return original.toString();
            if(date.getEditor().getText().isBlank()&&hour.getText().isBlank())return null;
            LocalDate day=LocalDate.parse(date.getEditor().getText(),DAY);
            return LocalDateTime.of(day,LocalTime.parse(hour.getText().strip(),DateTimeFormatter.ofPattern("HH:mm"))).atZone(ZoneId.systemDefault()).toInstant().toString();
        }
    }
    private static String releaseName(String mode){return "AFTER_VALID_SUBMISSION".equals(mode)?"Sau lượt nộp hợp lệ và đến giờ công bố":"Sau khi đóng bài và đến giờ công bố";}
    private String className(UUID id){return classSnapshot.stream().filter(c->c.id().equals(id)).map(ClassView::name).findFirst().orElse("Lớp chưa tải");}
    private static String date(Instant value){return value==null?"Chưa có":DATE.format(value);}
    private static <T>StringConverter<T> converter(Function<T,String> display){return new StringConverter<>(){public String toString(T value){return value==null?"":display.apply(value);}public T fromString(String value){return null;}};}
    private static <T,V> TableColumn<T,V> column(String title,Function<T,V> value,double minimum){
        TableColumn<T,V> column=new TableColumn<>(title);column.setMinWidth(minimum);column.setPrefWidth(minimum+8);column.setCellValueFactory(c->new ReadOnlyObjectWrapper<>(value.apply(c.getValue())));return column;
    }
    private static <T> void installSorting(TableView<T> table,SortedList<T> rows,TableColumn<T,?> nullable,Predicate<T> missing){
        table.setSortPolicy(t->{Comparator<T> comparator=t.getComparator();if(comparator!=null&&!t.getSortOrder().isEmpty()&&t.getSortOrder().getFirst()==nullable)comparator=Comparator.<T,Boolean>comparing(missing::test).thenComparing(comparator);rows.setComparator(comparator);return true;});
    }
    private static <T,V> TableCell<T,V> textCell(Function<V,String> format){return new TableCell<>(){
        @Override protected void updateItem(V value,boolean empty){super.updateItem(value,empty);setGraphic(null);String text=empty?null:format.apply(value);setText(text);setTooltip(text==null?null:new Tooltip(text));}
    };}
    public boolean confirmLeave(){return !writing;}
    @Override public void close(){active=false;++catalogEpoch;++dataEpoch;writing=false;if(releaseDialog!=null)releaseDialog.close();}
}
