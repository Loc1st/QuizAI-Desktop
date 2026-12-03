package com.quizai.client.ui;
import com.quizai.client.ui.controllers.ShellController;
import com.quizai.client.ui.navigation.*;
import com.quizai.client.ui.navigation.Screen;
import com.sun.net.httpserver.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
public final class StudentOverviewBehavior {
 static final String ID=ExamExperienceBehavior.ID,SESSION="30000000-0000-0000-0000-000000000003";
 static final boolean BEFORE=Boolean.getBoolean("quizai.overview.before");
 static Parent root;static Stage stage;static ShellController shell;
 static volatile boolean empty,historyError,holdReads,holdHistory;static final AtomicBoolean blockHistory=new AtomicBoolean();
 static final Map<String,AtomicInteger> reads=new ConcurrentHashMap<>();static volatile String lastPracticeRead,lastAttemptRead;static volatile int historyVariant;
 public static void main(String[] args)throws Exception{
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);var pool=Executors.newCachedThreadPool();server.setExecutor(pool);server.createContext("/",StudentOverviewBehavior::respond);server.start();System.setProperty("quizai.api.base-url","http://127.0.0.1:"+server.getAddress().getPort());Platform.startup(()->Platform.setImplicitExit(false));ExamExperienceBehavior.canStart=true;
  try{fx(()->{FXMLLoader l=new FXMLLoader(StudentOverviewBehavior.class.getResource("/fxml/shell.fxml"));root=l.load();shell=l.getController();stage=new Stage();Scene scene=new Scene(root,1280,800);scene.getStylesheets().add(StudentOverviewBehavior.class.getResource("/css/theme.css").toExternalForm());stage.setScene(scene);stage.setTitle("TASK010H — NATIVE HTTP FIXTURE ONLY");stage.show();((TextField)root.lookup("#auth-email")).setText("student@fixture.invalid");((PasswordField)root.lookup("#auth-password")).setText("fixture");((Button)root.lookup("#auth-submit")).fire();return null;});await(()->root.lookup("#auth-submit")==null,"login");Thread.sleep(250);capture("overview-expanded");if(!BEFORE)scenarios();}
  catch(Throwable e){e.printStackTrace();System.exit(1);}finally{holdReads=false;holdHistory=false;ExamExperienceBehavior.holdSave=false;server.stop(0);pool.shutdownNow();Platform.exit();}System.exit(0);
 }
 static void scenarios()throws Exception{
  check(fx(()->root.lookup("#student-overview")!=null),"Overview must be a distinct real workspace, not ExamController");ready();
  for(String path:List.of("/api/classes/joined","/api/v2/student/assignments","/api/v2/practice/quizzes","/api/v2/practice","/api/v2/documents"))check(reads.get(path).get()==1,"Initial request budget: "+path);
  check(fx(()->labels().contains("Trung bình: 4 / 10")&&!labels().contains("9.99")),"Official zero included, hidden score excluded");
  check(value("overview-class-count").equals("6"),"Real current class count");check(value("overview-accuracy").equals("10%"),"Weighted accuracy 1/10, not 50% average");
  Node overview=fx(()->root.lookup("#student-overview"));int budget=readCount();toggle();check(fx(()->root.lookup("#student-overview")==overview),"Collapse must preserve workspace");check(readCount()==budget&&ExamExperienceBehavior.writes==0,"Collapse must not call REST or write");capture("overview-collapsed");toggle();
  fx(()->{for(var v:nodes(root,ScrollPane.class))if(v.getContent()!=null&&v.getContent().getStyleClass().contains("ss-body-wrap"))v.setVvalue(1);return null;});snapshot("overview-lower-1920x1080");
  fx(()->{Node card=root.lookup("#overview-class-count").getParent();card.requestFocus();card.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",javafx.scene.input.KeyCode.ENTER,false,false,false,false));return null;});await(()->root.lookup("#student-classes")!=null,"KPI keyboard navigation");
  for(Screen screen:Screen.values()){
   go(screen);await(()->((Label)root.lookup("#pageTitle")).getText().equals(screen.title())&&!loading(),"destination "+screen);Thread.sleep(100);frame(1280,800);snapshot("destination-"+screen.name().toLowerCase()+"-expanded-1280x800");Node content=fx(()->root.lookup("#contentHost"));Node page=fx(()->((javafx.scene.layout.StackPane)content).getChildren().getFirst());toggle();snapshot("destination-"+screen.name().toLowerCase()+"-collapsed-1280x800");check(fx(()->((javafx.scene.layout.StackPane)content).getChildren().getFirst()==page),"Collapse recreates "+screen);check(fx(()->((ToggleButton)root.lookup("#nav-"+screen.name().toLowerCase())).isSelected()),"Selected "+screen);check(fx(()->((ToggleButton)root.lookup("#nav-"+screen.name().toLowerCase())).getTooltip().getText().equals(screen.title())),"Collapsed tooltip "+screen);toggle();
  }
  check(ExamExperienceBehavior.writes==0,"All eight destinations are reads only");
  go(Screen.DOCUMENTS);await(()->root.lookup("#document-list")!=null&&!((ListView<?>)root.lookup("#document-list")).getItems().isEmpty(),"document draft");fx(()->{((ListView<?>)root.lookup("#document-list")).getSelectionModel().selectFirst();((TextField)root.lookup("#generator-title")).setText("Bản đang soạn cần giữ");return null;});toggle();check(fx(()->((TextField)root.lookup("#generator-title")).getText().equals("Bản đang soạn cần giữ")),"Document input survives collapse");toggle();
  fx(()->{((TextField)root.lookup("#generator-title")).clear();return null;});go(Screen.OVERVIEW);ready();
  click("overview-practice-"+SESSION);await(()->lastPracticeRead!=null,"exact practice GET");check(lastPracticeRead.equals("/api/v2/practice/"+SESSION),"Resume exact session");check(ExamExperienceBehavior.writes==0,"Practice resume must not POST start");toggle();toggle();
  go(Screen.OVERVIEW);ready();click("overview-document-40000000-0000-0000-0000-000000000003");await(()->root.lookup("#document-list")!=null&&((ListView<?>)root.lookup("#document-list")).getSelectionModel().getSelectedItem()!=null,"document ID route");check(fx(()->((com.quizai.common.api.StudyModels.Document)((ListView<?>)root.lookup("#document-list")).getSelectionModel().getSelectedItem()).id().toString().endsWith("003")),"Exact document selection");go(Screen.OVERVIEW);ready();
  fx(()->{nodes(root,Button.class).stream().filter(b->b.getText().equals("Xem thống kê tự học")).findFirst().orElseThrow().fire();return null;});await(()->root.lookup("#study-accuracy")!=null,"Results private tab handoff");check(fx(()->root.lookup("#results-average")==null),"Private statistics are not official results");
  partialAndStale();examAndLogout();System.out.println("STUDENT_OVERVIEW_NATIVE_PASS: 5-read budget,8 destinations,collapsed identity/draft/timer/ACK,exact routes,weighted KPI,partial/stale/empty/loading,AI guard,logout; NO REAL DEV/TEST/GEMINI");
 }
 static void partialAndStale()throws Exception{
  historyError=true;go(Screen.OVERVIEW);await(()->root.lookup("#overview-retry-history")!=null,"partial history error");check(value("overview-class-count").equals("6"),"Partial failure keeps real class KPI");check(value("overview-accuracy").equals("Chưa tải được"),"Failure is not 0%");capture("overview-partial-error");historyError=false;click("overview-retry-history");ready();
  holdHistory=true;blockHistory.set(true);int previous=reads.get("/api/v2/practice").get();click("overview-refresh");await(()->reads.get("/api/v2/practice").get()>previous,"old read held");historyVariant=1;click("overview-refresh");await(()->valueUnchecked("overview-accuracy").equals("100%"),"new refresh response");holdHistory=false;Thread.sleep(150);check(value("overview-accuracy").equals("100%"),"Late response must not replace latest scope");historyVariant=0;
  empty=true;go(Screen.OVERVIEW);await(()->root.lookup("#overview-empty-guide")!=null&&root.lookup("#overview-empty-guide").isVisible()&&!loading(),"new account empty");check(value("overview-class-count").equals("0"),"Confirmed empty count is 0");capture("overview-empty");empty=false;
  holdReads=true;go(Screen.OVERVIEW);capture("overview-loading");holdReads=false;ready();
 }
 static void examAndLogout()throws Exception{
  ExamExperienceBehavior.canStart=false;go(Screen.OVERVIEW);ready();check(fx(()->((Button)root.lookup("#overview-tutor")).isDisabled()),"Overview AI disabled during active exam");capture("overview-active-exam");Node page=fx(()->root.lookup("#student-overview"));Platform.runLater(()->((ToggleButton)root.lookup("#nav-tutor")).fire());await(()->dialog()!=null,"AI route blocked");check(fx(()->((ToggleButton)root.lookup("#nav-overview")).isSelected()&&root.lookup("#student-overview")==page),"Denied AI restores selected Overview");fx(()->{nodes(dialog(),Button.class).getFirst().fire();return null;});
  click("overview-exam-"+ID);await(()->lastAttemptRead!=null&&!nodes(root,RadioButton.class).isEmpty(),"exact attempt");check(lastAttemptRead.equals("/api/v2/student/attempts/"+ID),"Resume exact activeAttemptId");Node player=fx(()->root.lookup("#examRoot"));int attemptReads=reads.get(lastAttemptRead).get();long before=remaining();ExamExperienceBehavior.holdSave=true;fx(()->{nodes(root,RadioButton.class).getFirst().fire();return null;});await(()->ExamExperienceBehavior.writes==1,"answer pending");Platform.runLater(()->((ToggleButton)root.lookup("#nav-classes")).fire());await(()->dialog()!=null,"dirty exam discard confirmation");fx(()->{nodes(dialog(),Button.class).stream().filter(Button::isCancelButton).findFirst().orElseThrow().fire();return null;});check(fx(()->root.lookup("#examRoot")==player&&((ToggleButton)root.lookup("#nav-exams")).isSelected()),"Cancel dirty navigation preserves exam and selected destination");toggle();capture("sidebar-during-exam-collapsed");check(fx(()->root.lookup("#examRoot")==player&&nodes(root,RadioButton.class).getFirst().isSelected()),"Pending answer and controller survive collapse");check(remaining()<=before,"Collapse must not reset timer");check(reads.get(lastAttemptRead).get()==attemptReads&&ExamExperienceBehavior.writes==1,"Collapse must not reload attempt or resend answer");ExamExperienceBehavior.holdSave=false;await(()->labels().contains("Đã được máy chủ xác nhận"),"answer ACK after collapse");toggle();
  go(Screen.OVERVIEW);ready();holdHistory=true;blockHistory.set(true);click("overview-refresh");click("student-logout");await(()->root.lookup("#auth-submit")!=null,"logout");holdHistory=false;Thread.sleep(150);check(fx(()->root.lookup("#student-overview")==null&&!labels().contains("student@fixture.invalid")),"Logout ignores late callbacks and clears account footer");
 }
 static long remaining()throws Exception{return fx(()->{String s=nodes(root,Label.class).stream().map(Label::getText).filter(t->t.matches("Còn [0-9]+:[0-9]+" )).findFirst().orElseThrow();String[] p=s.substring(4).split(":");return Long.parseLong(p[0])*60+Long.parseLong(p[1]);});}
 static boolean loading(){return nodes(root,ProgressIndicator.class).stream().anyMatch(p->!(p instanceof ProgressBar)&&p.isVisible()&&p.isManaged());}
 static void ready()throws Exception{await(()->root.lookup("#student-overview")!=null&&!loading()&&!valueUnchecked("overview-accuracy").equals("…"),"loaded overview");}
 static String valueUnchecked(String id){Node n=root.lookup("#"+id);return n instanceof Label l?l.getText():"";}
 static String value(String id)throws Exception{return fx(()->valueUnchecked(id));}
 static String labels(){return nodes(root,Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);}
 static int readCount(){return reads.values().stream().mapToInt(AtomicInteger::get).sum();}
 static void go(Screen screen)throws Exception{fx(()->{shell.navigate(screen);return null;});}
 static void click(String id)throws Exception{fx(()->{ButtonBase b=(ButtonBase)root.lookup("#"+id);check(b!=null&&!b.isDisabled(),"Action enabled "+id);b.fire();return null;});}
 static void toggle()throws Exception{click("sidebar-toggle");}
 static Parent dialog(){return Window.getWindows().stream().filter(w->w!=stage&&w.isShowing()).map(w->w.getScene().getRoot()).findFirst().orElse(null);}
 static void frame(int width,int height)throws Exception{fx(()->{stage.setMinWidth(width);stage.setMaxWidth(width);stage.setMinHeight(height);stage.setMaxHeight(height);stage.setWidth(width);stage.setHeight(height);return null;});Thread.sleep(250);}

 static void respond(HttpExchange x)throws java.io.IOException{
  String p=x.getRequestURI().getPath();if(x.getRequestMethod().equals("GET"))reads.computeIfAbsent(p,k->new AtomicInteger()).incrementAndGet();
  if(x.getRequestMethod().equals("GET")&&p.matches("/api/v2/student/attempts/[0-9a-fA-F-]+"))lastAttemptRead=p;
  String b=null;int status=200;
  if(p.equals("/api/v2/practice/quizzes"))b=empty?"[]":"[{\"id\":\""+ID+"\",\"title\":\"Ôn tập Java cá nhân\",\"status\":\"READY\",\"questionCount\":10}]";
  if(p.equals("/api/v2/student/assignments"))b=empty?"[]":assignments();
  if(p.equals("/api/v2/documents"))b=empty?"[]":"["+document(1,"PDF","Lập trình hướng đối tượng.pdf")+","+document(2,"DOCX","Bài ghi chép.docx")+","+document(3,"TXT","Thuật ngữ.txt")+"]";
  if(p.equals("/api/v2/practice")){b=empty?"[]":historyVariant==0?"["+ExamExperienceBehavior.practice(1,1,1)+","+ExamExperienceBehavior.practice(2,9,0)+",{\"id\":\""+SESSION+"\",\"quizId\":\""+ID+"\",\"status\":\"IN_PROGRESS\",\"startedAt\":\""+Instant.now().minusSeconds(1200)+"\",\"questions\":[]}]":"["+ExamExperienceBehavior.practice(1,2,2)+"]";if(blockHistory.getAndSet(false))while(holdHistory)pause();if(historyError){status=503;b="{}";}}
  if(p.startsWith("/api/v2/practice/")&&!p.endsWith("quizzes")){lastPracticeRead=p;b="{\"id\":\""+SESSION+"\",\"quizId\":\""+ID+"\",\"status\":\"IN_PROGRESS\",\"startedAt\":\""+Instant.now().minusSeconds(1200)+"\",\"totalQuestions\":1,\"questions\":[{\"id\":\""+ExamExperienceBehavior.Q+"\",\"position\":1,\"stem\":\"Câu hỏi trong lượt luyện tập đang làm.\",\"options\":[{\"id\":\""+ID+"\",\"position\":1,\"text\":\"Lựa chọn thứ nhất\"},{\"id\":\""+ExamExperienceBehavior.Q+"\",\"position\":2,\"text\":\"Lựa chọn thứ hai\"}]}]}";}
  while(holdReads&&x.getRequestMethod().equals("GET"))pause();
  if(b==null){ExamExperienceBehavior.empty=empty;ExamExperienceBehavior.respond(x);return;}
  byte[] data=b.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json");x.sendResponseHeaders(status,data.length);x.getResponseBody().write(data);x.close();
 }
 static String assignments(){String data=ExamExperienceBehavior.assignments();String first=data.substring(1,data.length()-1);List<String> out=new ArrayList<>();out.add(first);for(int i=2;i<=4;i++){String next="10000000-0000-0000-0000-00000000000"+i;String item=first.replace(ID,next).replace("Chương 4","Kết quả bài "+i).replace("\"canStart\":true","\"canStart\":false").replace("\"activeAttemptId\":\""+next+"\"","\"activeAttemptId\":null").replace("2099-01-01T00:00:00Z","2026-11-02T00:00:00Z");item=item.replace("\"scoreAvailable\":false","\"scoreAvailable\":"+(i<4)+",\"bestScore\":"+(i==2?"0":i==3?"0.8":"0.999"));out.add(item);}return "["+String.join(",",out)+"]";}
 static String document(int n,String type,String name){return "{\"id\":\"40000000-0000-0000-0000-00000000000"+n+"\",\"inputType\":\""+type+"\",\"fileName\":\""+name+"\",\"sizeBytes\":12000,\"extractionStatus\":\"READY\",\"createdAt\":\"2026-12-0"+n+"T08:00:00Z\"}";}
 static void pause(){try{Thread.sleep(20);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
 static void capture(String name)throws Exception{for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){fx(()->{stage.setResizable(false);stage.setMinWidth(size[0]);stage.setMaxWidth(size[0]);stage.setMinHeight(size[1]);stage.setMaxHeight(size[1]);stage.setWidth(size[0]);stage.setHeight(size[1]);return null;});Thread.sleep(450);snapshot(name+"-"+size[0]+"x"+size[1]);}}
 static void snapshot(String name)throws Exception{fx(()->{root.applyCss();root.layout();geometry();check(List.of(1024.0,1280.0,1920.0).contains(stage.getWidth()),"Stage width");check(List.of(720.0,800.0,1080.0).contains(stage.getHeight()),"Stage height");var img=stage.getScene().snapshot(null);BufferedImage out=new BufferedImage((int)img.getWidth(),(int)img.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<out.getHeight();y++)for(int z=0;z<out.getWidth();z++)out.setRGB(z,y,img.getPixelReader().getArgb(z,y));Path p=Path.of("docs/v2/task010h-student-overview-sidebar",BEFORE?"before":"after",name+".png");Files.createDirectories(p.getParent());ImageIO.write(out,"png",p.toFile());var area=root.lookup("#contentHost").getLayoutBounds();System.out.println("OVERVIEW_CAPTURE "+name+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+img.getWidth()+"x"+img.getHeight()+" Content="+area.getWidth()+"x"+area.getHeight());return null;});}
 static void geometry(){
  Node metrics=root.lookup("#overview-metrics"),panels=root.lookup("#overview-panels");
  if(metrics!=null&&metrics.isVisible()){
   for(var card:root.lookupAll(".ov-kpi")){var value=card.lookup(".ss-kpi-value");check(value!=null&&value.getBoundsInParent().getMaxY()<=card.getLayoutBounds().getHeight()+1,"KPI value must remain inside card surface");}
   if(panels!=null&&panels.isManaged()){double gap=panels.getBoundsInParent().getMinY()-metrics.getBoundsInParent().getMaxY();check(gap>=14&&gap<=18,"KPI/panel gap must remain16 after reflow, actual="+gap);}
  }
 }
 static <T>T fx(Callable<T> a)throws Exception{FutureTask<T> t=new FutureTask<>(a);Platform.runLater(t);return t.get(8,TimeUnit.SECONDS);}
 static void await(BooleanSupplier a,String title)throws Exception{for(int i=0;i<300;i++){if(fx(a::getAsBoolean))return;Thread.sleep(25);}throw new AssertionError(title);}
 static void check(boolean c,String title){if(!c)throw new AssertionError(title);}
 static <T extends Node>List<T> nodes(Node n,Class<T> type){List<T> out=new ArrayList<>();if(type.isInstance(n))out.add(type.cast(n));if(n instanceof Parent p)for(var c:p.getChildrenUnmodifiable())out.addAll(nodes(c,type));return out;}
}
