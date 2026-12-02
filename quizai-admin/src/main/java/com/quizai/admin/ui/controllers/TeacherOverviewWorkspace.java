package com.quizai.admin.ui.controllers;
import com.quizai.admin.ui.components.*;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;
import static com.quizai.admin.ui.components.AnalyticsComponents.*;
import static com.quizai.admin.ui.components.DashboardComponents.*;
import static com.quizai.admin.ui.controllers.TeacherAnalyticsModel.*;

/** Session-local overview. Four independent catalog reads; selected aggregate reads only. */
public final class TeacherOverviewWorkspace extends BorderPane implements AutoCloseable {
 public interface Destination {void open(Screen screen,UUID classId,UUID assignmentId);}
 private final QuizApiClient api;private final V2ApiClient v2;private final Runnable expired;private final Consumer<Screen> navigate;private final Destination detail;
 private boolean active=true,synchronizing;private long resultEpoch,practiceEpoch;private int catalogPending;
 private final VBox body=new VBox(16),assignmentChart=new VBox(),difficultyChart=new VBox(),tasks=new VBox(),recent=new VBox(),resultBody=new VBox(),practiceBody=new VBox();
 private final DashboardComponents.KpiRow kpiHost=new DashboardComponents.KpiRow();
 private UUID resultSelection,practiceSelection;
 private final ScrollPane scroll=new ScrollPane(body);private final Button refresh;
 private final ComboBox<Assignment> resultChoice=new ComboBox<>();private final ComboBox<ClassView> practiceChoice=new ComboBox<>();
 private final Label time=label("Đang đồng bộ dữ liệu…","qa-secondary");
 private final javafx.animation.PauseTransition timeTick=new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1));
 private String timeSignature="";
 private final Slot<ClassView> classes;private final Slot<Quiz> quizzes;private final Slot<Assignment> assignments;private final Slot<Question> questions;
 private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
 public TeacherOverviewWorkspace(QuizApiClient api,Runnable expired,Consumer<Screen> navigate,Destination detail){
  this.api=api;v2=api.v2();this.expired=expired;this.navigate=navigate;this.detail=detail;
  setId("overview-dashboard");getStyleClass().addAll("qa-design","analytics-workspace","overview-workspace");
  for(String css:List.of("quizai-design.css","analytics.css","overview.css"))getStylesheets().add(getClass().getResource("/css/"+css).toExternalForm());
  setMinWidth(0);body.getStyleClass().add("dashboard-body");scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);scroll.setId("overview-scroll");setCenter(scroll);
  body.widthProperty().addListener((p,o,n)->Platform.runLater(()->{if(active){body.requestLayout();scroll.requestLayout();requestLayout();}}));
  refresh=button("Làm mới",this::reload);refresh.setId("overview-refresh");refresh.setGraphic(icon("clock"));
  Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);HBox toolbar=new HBox(12,label("Tổng quan giảng dạy","qa-page-title"),space,time,refresh);toolbar.setAlignment(Pos.CENTER_LEFT);toolbar.getStyleClass().add("dashboard-toolbar");setTop(toolbar);
  classes=new Slot<>(api::listClasses,()->{updatePracticeChoice();renderKpis();renderRecent();});quizzes=new Slot<>(v2::quizzes,this::renderKpis);
  assignments=new Slot<>(v2::assignments,()->{renderAssignments();renderKpis();renderTasks();renderRecent();updateResultChoice();});questions=new Slot<>(()->v2.questions(null),()->{renderQuestions();renderKpis();renderTasks();});
  resultChoice.setId("overview-result-choice");resultChoice.setPromptText("Chọn bài kiểm tra đã giao");resultChoice.setConverter(display(Assignment::title));resultChoice.setMaxWidth(Double.MAX_VALUE);resultChoice.setMinWidth(0);
  practiceChoice.setId("overview-practice-choice");practiceChoice.setPromptText("Chọn lớp học");practiceChoice.setConverter(display(ClassView::name));practiceChoice.setMaxWidth(Double.MAX_VALUE);practiceChoice.setMinWidth(0);
  resultChoice.setOnAction(e->{if(!synchronizing){resultSelection=resultChoice.getValue()==null?null:resultChoice.getValue().id();loadResults();}});practiceChoice.setOnAction(e->{if(!synchronizing){practiceSelection=practiceChoice.getValue()==null?null:practiceChoice.getValue().id();loadPractice();}});
  VBox results=section("Kết quả kiểm tra nổi bật","chart",resultChoice,resultBody);VBox practice=section("Hoạt động tự học","book",practiceChoice,practiceBody);
  AnalyticsComponents.Panels charts=new Panels(assignmentChart,difficultyChart,850,.5);
  VBox quick=quickActions();Panels lower=new Panels(practice,quick,850,.56);
  body.getChildren().setAll(hero(navigate),kpiHost,new Panels(charts,tasks,1300,.70),new Panels(recent,results,850,.55),lower);
  timeTick.setOnFinished(e->{if(active){refreshTimeViews();timeTick.playFromStart();}});timeTick.play();
  renderKpis();renderAssignments();renderQuestions();renderTasks();renderRecent();chooseEmpty(resultBody,"Chọn một bài kiểm tra","Xem nhanh điểm cao nhất của từng người nhận.");chooseEmpty(practiceBody,"Chọn một lớp học","Chỉ tải thống kê tổng hợp của lớp bạn chọn.");
  Platform.runLater(this::reload);
 }
 private void reload(){if(!active||catalogPending>0)return;classes.load();quizzes.load();assignments.load();questions.load();}
 private Instant now(){return api.estimatedServerTime().orElse(null);}
 private void showTime(){Instant now=now();time.setText(now==null?"Chưa đồng bộ giờ máy chủ":"Giờ máy chủ · "+DATE.format(now));time.setTooltip(new Tooltip("Mốc HTTP Date + thời gian trôi đơn điệu; dữ liệu tại lần tải, không chứng minh sinh viên đang thi."));}
 private void refreshTimeViews(){
  showTime();if(!assignments.ready())return;
  Instant clock=now();String signature=(clock!=null)+assignments.rows.stream().map(a->TeacherOverviewModel.state(a,clock)).toList().toString();
  if(!signature.equals(timeSignature)){timeSignature=signature;renderKpis();renderAssignments();renderRecent();}
 }
 private final class Slot<T>{
  final Supplier<CompletableFuture<List<T>>> read;final Runnable changed;List<T> rows;Throwable error;boolean loading;long epoch;
  Slot(Supplier<CompletableFuture<List<T>>> read,Runnable changed){this.read=read;this.changed=changed;}
  void load(){if(!active||loading)return;long request=++epoch;loading=true;error=null;rows=null;++catalogPending;refresh.setDisable(true);changed.run();
   read.get().whenComplete((value,failure)->Platform.runLater(()->{if(!active||request!=epoch)return;loading=false;--catalogPending;refresh.setDisable(catalogPending>0);error=failure;
    if(failure==null)rows=List.copyOf(value);else if(unauthorized(failure))return;
    showTime();changed.run();refreshTimeViews();}));
  }
  boolean ready(){return rows!=null;}
  String count(ToLongFunction<List<T>> f){return ready()?String.valueOf(f.applyAsLong(rows)):loading?"…":"—";}
 }
 private boolean unauthorized(Throwable e){while(e.getCause()!=null)e=e.getCause();if(e instanceof ApiException a&&a.status()==401){expired.run();return true;}return false;}
 private void slotState(VBox host,Slot<?> slot,String title){
  if(slot.loading){host.getChildren().setAll(loading(title));return;}
  if(slot.error!=null){host.getChildren().setAll(readError(title,slot::load));return;}
  host.getChildren().setAll(chooseMessage(title,"Dữ liệu xuất hiện sau khi tải từ máy chủ."));
 }
 private VBox loading(String title){ProgressIndicator spinner=new ProgressIndicator();spinner.setMaxSize(22,22);HBox row=new HBox(10,spinner,label("Đang tải…","qa-secondary"));row.setAlignment(Pos.CENTER_LEFT);return section(title,"clock",row);}
 private VBox readError(String title,Runnable retry){return section(title,"clock",label("Không tải được dữ liệu. Các khu vực khác vẫn có thể sử dụng.","qa-secondary"),button("Thử lại",retry));}
 private VBox chooseMessage(String title,String text){VBox b=new VBox(7,label(title,"dashboard-row-title"),label(text,"qa-secondary"));b.getStyleClass().add("dashboard-guidance");return b;}
 private void chooseEmpty(VBox host,String title,String text){host.getChildren().setAll(chooseMessage(title,text));}
 private void renderKpis(){
  Instant clock=now();String open=assignments.ready()&&clock==null?"—":assignments.count(r->r.stream().filter(a->TeacherOverviewModel.state(a,clock).equals("Đang mở")).count());
  kpiHost.setCards(kpiAction("Lớp đang quản lý",classes.count(r->r.stream().filter(c->"ACTIVE".equals(c.status())).map(ClassView::id).distinct().count()),"Lớp đang hoạt động",PURPLE,"users","overview-kpi-classes",Screen.CLASSES,classes),
   kpiAction("Bộ đề đã tạo",quizzes.count(r->r.stream().map(Quiz::id).distinct().count()),"Bộ đề đã lưu trên máy chủ",BLUE,"layers","overview-kpi-quizzes",Screen.QUIZZES,quizzes),
   kpiAction("Bài giao đang mở",open,clock==null?"Cần đồng bộ giờ máy chủ":"Đã giao · trong giờ mở bài",GREEN,"arrow","overview-kpi-open",Screen.ASSIGN,assignments),
   kpiAction("Câu hỏi chờ duyệt",questions.count(r->TeacherOverviewModel.questions(r).pending()),"Chỉ phiên bản mới nhất",AMBER,"clipboard","overview-kpi-pending",Screen.BANK,questions));
 }
 private Button kpiAction(String title,String value,String note,String color,String kind,String id,Screen destination,Slot<?> slot){
  VBox content=kpi(title,value,note,color,kind,id);content.getStyleClass().remove("analytics-kpi");content.getStyleClass().add("dashboard-kpi-content");
  Button button=new Button();button.setGraphic(content);button.setMaxWidth(Double.MAX_VALUE);button.setMinWidth(0);button.getStyleClass().add("dashboard-kpi");button.setOnAction(e->navigate.accept(destination));content.prefWidthProperty().bind(button.widthProperty().subtract(2));button.setAccessibleText(title+": "+value+". "+note);button.setTooltip(new Tooltip(slot.error!=null?"Không tải được số liệu; chọn để mở màn hình quản lý.":note));return button;
 }
 private void renderAssignments(){
  if(!assignments.ready()){slotState(assignmentChart,assignments,"Trạng thái bài giao");return;}
  Instant clock=now();List<Long> bins=TeacherOverviewModel.assignmentBins(assignments.rows,clock);
  if(assignments.rows.isEmpty()){assignmentChart.getChildren().setAll(section("Trạng thái bài giao","chart",chooseMessage("Chưa có bài giao","Chuẩn bị bộ đề và giao bài cho lớp khi sẵn sàng."),button("Giao bài mới",()->navigate.accept(Screen.ASSIGN))));return;}
  var chart=bars(clock==null?List.of("Bản nháp","Đã giao"):List.of("Bản nháp","Sắp mở","Đang mở","Đã kết thúc"),bins,List.of(AMBER,BLUE,GREEN,LIGHT_PURPLE),"Số bài giao",false);
  chart.setId("overview-assignment-chart");chart.getXAxis().setLabel("Trạng thái");
  assignmentChart.getChildren().setAll(section("Trạng thái bài giao","chart",chart,label(clock==null?"Chưa có mốc giờ máy chủ; chỉ hiển thị trạng thái đã lưu.":assignments.rows.size()+" bài · Trạng thái thời gian được suy ra, không phải trạng thái chấm điểm.","qa-secondary")));
 }
 private void renderQuestions(){
  if(!questions.ready()){slotState(difficultyChart,questions,"Độ khó câu hỏi");return;}
  var q=TeacherOverviewModel.questions(questions.rows);List<Slice> slices=new ArrayList<>();String[] names={"Dễ","Trung bình","Khó","Chưa xác định"};String[] colors={GREEN,PURPLE,ROSE,NEUTRAL};for(int i=0;i<4;i++)if(q.difficulties().get(i)>0)slices.add(new Slice(names[i],q.difficulties().get(i),colors[i]));
  VBox chart=donut("Độ khó câu hỏi","Một phiên bản mới nhất cho mỗi câu hỏi.",slices,String.valueOf(q.total()),"câu hỏi");chart.setId("overview-difficulty-chart");difficultyChart.getChildren().setAll(chart);
 }
 private void renderTasks(){
  VBox content=section("Việc cần xử lý","clipboard");int count=0;
  if(questions.ready()){var q=TeacherOverviewModel.questions(questions.rows);if(q.pending()>0){content.getChildren().add(task("Câu hỏi chờ duyệt","Rà soát phiên bản mới nhất",String.valueOf(q.pending()),"clipboard",AMBER,()->navigate.accept(Screen.BANK)));count++;}if(q.unclassified()>0){content.getChildren().add(task("Câu chưa phân loại","Thiếu môn hoặc chương",String.valueOf(q.unclassified()),"layers",ROSE,()->navigate.accept(Screen.BANK)));count++;}}
  else content.getChildren().add(label(questions.loading?"Đang kiểm tra câu hỏi…":"Chưa tải được việc liên quan câu hỏi.","qa-secondary"));
  if(assignments.ready()){long drafts=assignments.rows.stream().filter(a->"DRAFT".equals(a.status())).count();if(drafts>0){content.getChildren().add(task("Bài giao bản nháp","Kiểm tra trước khi công bố",String.valueOf(drafts),"file",BLUE,()->navigate.accept(Screen.ASSIGN)));count++;}}
  if(count==0&&questions.ready()&&assignments.ready())content.getChildren().add(chooseMessage("Mọi thứ đã gọn gàng","Không có câu chờ duyệt, thiếu phân loại hoặc bài giao bản nháp."));
  content.getChildren().add(label("Không thay đổi trạng thái khi xem hoặc điều hướng.","qa-secondary"));tasks.getChildren().setAll(content);
 }
 private void renderRecent(){
  if(!assignments.ready()){slotState(recent,assignments,"Bài kiểm tra theo hạn nộp");return;}
  VBox panel=section("Bài kiểm tra theo hạn nộp","file");List<Assignment> rows=TeacherOverviewModel.deadlines(assignments.rows,now());
  if(rows.isEmpty())panel.getChildren().add(chooseMessage("Chưa có bài kiểm tra đã giao","Các bài nháp nằm trong Tạo và giao bài."));
  for(Assignment a:rows){
   String className=classes.ready()?classes.rows.stream().filter(c->c.id().equals(a.classId())).map(ClassView::name).findFirst().orElse("Lớp chưa có trong danh sách"):"Đang tải tên lớp";
   Label name=label(a.title(),"dashboard-row-title");name.setTooltip(new Tooltip(a.title()));
   VBox text=new VBox(4,name,label(className+" · Hạn: "+DATE.format(a.closesAt()),"qa-secondary"));text.setMinWidth(0);HBox.setHgrow(text,Priority.ALWAYS);
   String state=TeacherOverviewModel.state(a,now());Label badge=label(state,"analytics-status-badge");badge.getStyleClass().add(state.equals("Đang mở")?"analytics-graded":"analytics-pending");badge.setWrapText(false);badge.setMinWidth(95);
   Button view=button("Xem",()->detail.open(Screen.RESULTS,a.classId(),a.id()));view.setAccessibleText("Xem kết quả "+a.title());view.setMinWidth(60);
   HBox row=new HBox(12,icon("file"),text,badge,view);row.setAlignment(Pos.CENTER_LEFT);row.getStyleClass().add("dashboard-assignment-row");panel.getChildren().add(row);
  }
  panel.getChildren().add(button("Xem tất cả bài giao",()->navigate.accept(Screen.ASSIGN)));recent.getChildren().setAll(panel);
 }
 private void updateResultChoice(){
  UUID selected=resultSelection;++resultEpoch;
  synchronizing=true;resultChoice.setValue(null);resultChoice.getItems().setAll(assignments.ready()?assignments.rows.stream().filter(a->"PUBLISHED".equals(a.status())).toList():List.of());resultChoice.setValue(resultChoice.getItems().stream().filter(a->a.id().equals(selected)).findFirst().orElse(null));synchronizing=false;resultChoice.setDisable(!assignments.ready()||resultChoice.getItems().isEmpty());
  if(resultChoice.getValue()!=null)loadResults();else chooseEmpty(resultBody,assignments.ready()&&resultChoice.getItems().isEmpty()?"Chưa có bài kiểm tra đã giao":"Chọn một bài kiểm tra","Chỉ tải kết quả của bài được chọn.");
 }
 private void updatePracticeChoice(){
  UUID selected=practiceSelection;++practiceEpoch;synchronizing=true;practiceChoice.setValue(null);practiceChoice.getItems().setAll(classes.ready()?classes.rows:List.of());practiceChoice.setValue(practiceChoice.getItems().stream().filter(c->c.id().equals(selected)).findFirst().orElse(null));synchronizing=false;practiceChoice.setDisable(!classes.ready()||practiceChoice.getItems().isEmpty());
  if(practiceChoice.getValue()!=null)loadPractice();else chooseEmpty(practiceBody,classes.ready()&&classes.rows.isEmpty()?"Chưa có lớp học":"Chọn một lớp học","Thành viên hiện tại; lượt hoàn thành trong các đợt tham gia hợp lệ.");
 }
 private void loadResults(){
  Assignment a=resultChoice.getValue();long request=++resultEpoch;if(a==null){chooseEmpty(resultBody,"Chọn một bài kiểm tra","Xem điểm theo bài đã giao.");return;}resultBody.getChildren().setAll(loading("Đang tải kết quả"));
  v2.results(a.id()).whenComplete((rows,error)->Platform.runLater(()->{if(!active||request!=resultEpoch)return;if(error!=null){if(!unauthorized(error))resultBody.getChildren().setAll(readError("Kết quả chưa tải được",this::loadResults));return;}
   try{var stats=results(rows);Label metrics=label("Người nhận: "+stats.recipients()+"   ·   Đã có điểm: "+stats.graded()+"\nTrung bình: "+(stats.average()==null?"Chưa có điểm":number(score10(stats.average()),2)+" / 10")+"   ·   Cao nhất: "+score(stats.highest()),"dashboard-spotlight");metrics.setId("overview-result-metrics");
    VBox plot=donut("Tình trạng điểm","Theo điểm cao nhất hợp lệ, không phải tỷ lệ nộp.",List.of(new Slice("Đã có điểm",stats.graded(),GREEN),new Slice("Chưa có điểm",stats.recipients()-stats.graded(),NEUTRAL)),stats.graded()+"/"+stats.recipients(),"có điểm");plot.getStyleClass().add("dashboard-inline-chart");
    resultBody.getChildren().setAll(metrics,plot,button("Xem kết quả chi tiết",()->detail.open(Screen.RESULTS,a.classId(),a.id())));
   }catch(RuntimeException invalid){resultBody.getChildren().setAll(readError("Số liệu chưa hợp lệ",this::loadResults));}
  }));
 }
 private void loadPractice(){
  ClassView group=practiceChoice.getValue();long request=++practiceEpoch;if(group==null)return;practiceBody.getChildren().setAll(loading("Đang tải hoạt động tự học"));
  v2.studySummary(group.id()).whenComplete((rows,error)->Platform.runLater(()->{if(!active||request!=practiceEpoch)return;if(error!=null){if(!unauthorized(error))practiceBody.getChildren().setAll(readError("Thống kê chưa tải được",this::loadPractice));return;}
   try{var stats=learning(rows);Label metrics=label(stats.sessions()+" lượt hoàn thành   ·   "+stats.participating()+" / "+stats.members()+" thành viên có lượt hoàn thành","dashboard-spotlight");metrics.setId("overview-practice-metrics");
    Label ratio=label("Tỷ lệ đúng tổng hợp: "+percent(stats.weightedAccuracy()),"dashboard-row-title");ratio.setId("overview-practice-accuracy");ProgressBar bar=progress(stats.weightedAccuracy()==null?0:stats.weightedAccuracy().doubleValue(),CYAN,ratio.getText());bar.setVisible(stats.weightedAccuracy()!=null);bar.setManaged(stats.weightedAccuracy()!=null);
    practiceBody.getChildren().setAll(metrics,ratio,bar,label(stats.correct()+" câu đúng / "+stats.questions()+" câu đã luyện tập. Thành viên hiện tại; các đợt tham gia hợp lệ.","qa-secondary"),button("Xem thống kê chi tiết",()->detail.open(Screen.SUMMARY,group.id(),null)));
   }catch(RuntimeException invalid){practiceBody.getChildren().setAll(readError("Số liệu chưa hợp lệ",this::loadPractice));}
  }));
 }
 private VBox quickActions(){
  GridPane grid=new GridPane();grid.setHgap(12);grid.setVgap(12);for(int i=0;i<2;i++){ColumnConstraints col=new ColumnConstraints();col.setPercentWidth(50);col.setMinWidth(0);grid.getColumnConstraints().add(col);}
  String[] titles={"Quản lý lớp","Ngân hàng câu hỏi","Tạo bộ đề","Tạo và giao bài","Kết quả kiểm tra","Thống kê học tập"},notes={"Kết nối sinh viên","Phân loại và rà soát","Chuẩn bị nội dung","Thiết lập bài kiểm tra","Điểm và lịch sử lượt làm","Hoạt động luyện tập"},icons={"users","layers","file","arrow","check","chart"};Screen[] routes={Screen.CLASSES,Screen.BANK,Screen.QUIZZES,Screen.ASSIGN,Screen.RESULTS,Screen.SUMMARY};
  for(int i=0;i<6;i++){Screen target=routes[i];Button b=shortcut(titles[i],notes[i],icons[i],()->navigate.accept(target));b.setId("overview-quick-"+target.name().toLowerCase(Locale.ROOT));grid.add(b,i%2,i/2);}
  return section("Truy cập nhanh","spark",grid);
 }
 private static <T>StringConverter<T> display(Function<T,String> text){return new StringConverter<>(){public String toString(T value){return value==null?"":text.apply(value);}public T fromString(String value){return null;}};}
 @Override public void close(){active=false;timeTick.stop();++resultEpoch;++practiceEpoch;classes.rows=null;quizzes.rows=null;assignments.rows=null;questions.rows=null;body.getChildren().clear();}
}
