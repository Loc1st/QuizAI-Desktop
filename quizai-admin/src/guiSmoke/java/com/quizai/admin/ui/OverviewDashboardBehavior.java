package com.quizai.admin.ui;
import com.quizai.admin.ui.controllers.*;
import com.quizai.admin.ui.navigation.Screen;
import com.sun.net.httpserver.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Full native shell, isolated HTTP aggregates, no DB/provider. */
public final class OverviewDashboardBehavior {
 static final Fixture fixture=new Fixture();static Parent root;static Stage stage;static ShellController shell;
 static final boolean BEFORE=Boolean.getBoolean("quizai.overview.before");
 public static void main(String[] args)throws Exception{
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);ExecutorService pool=Executors.newCachedThreadPool();server.setExecutor(pool);server.createContext("/",fixture::respond);server.start();
  System.setProperty("quizai.api.base-url","http://127.0.0.1:"+server.getAddress().getPort());Platform.startup(()->Platform.setImplicitExit(false));
  try{fx(()->{FXMLLoader loader=new FXMLLoader(OverviewDashboardBehavior.class.getResource("/fxml/shell.fxml"));root=loader.load();shell=loader.getController();Scene scene=new Scene(root,1280,800);scene.getStylesheets().add(OverviewDashboardBehavior.class.getResource("/css/theme.css").toExternalForm());stage=new Stage();stage.setScene(scene);stage.setTitle("TASK009F — NATIVE HTTP FIXTURE");stage.show();login();return null;});
   await(()->root.lookup("#auth-submit")==null,"authenticated overview");
   if(BEFORE){capture("overview",false);System.out.println("OVERVIEW_BEFORE_NATIVE_PASS");}else scenarios();
   check(fixture.failure==null,"HTTP contract: "+fixture.failure);
  }finally{fixture.hold=false;fixture.holdResults=false;fixture.holdPractice=false;fx(()->{stage.close();return null;});server.stop(0);pool.shutdownNow();Platform.exit();}
 }
 static void login(){((TextField)root.lookup("#auth-email")).setText("teacher@fixture.invalid");((PasswordField)root.lookup("#auth-password")).setText("fixture");((Button)root.lookup("#auth-submit")).fire();}
 static void scenarios()throws Exception{
  await(()->root.lookup("#overview-assignment-chart")!=null&&root.lookup("#overview-difficulty-chart")!=null&&!refresh().isDisabled(),"four independent catalogs");
  check(fixture.reads.get()==4,"Four fixed reads; no results/study-summary fanout");
  fx(()->{check(value("overview-kpi-classes").equals("2")&&value("overview-kpi-quizzes").equals("1"),"REST class and saved quiz KPI");check(value("overview-kpi-open").equals("2")&&value("overview-kpi-pending").equals("9"),"Published/time open and latest-version pending");return null;});
  capture("overview",false);
  choose("overview-result-choice",0);choose("overview-practice-choice",0);
  await(()->root.lookup("#overview-result-metrics")!=null&&root.lookup("#overview-practice-accuracy")!=null,"selected aggregate reads");
  fx(()->{check(value("overview-result-metrics").contains("Trung bình: 4 / 10")&&value("overview-result-metrics").contains("Đã có điểm: 2"),"Null excluded, score0 retained, normalized once");check(value("overview-practice-accuracy").endsWith("10%"),"Weighted1/10, not mean50%");return null;});
  check(fixture.reads.get()==6,"Only one result and one summary read");capture("overview-selected",false);capture("overview-selected-lower",true);
  fixture.failCatalog=true;click("Xem kết quả chi tiết");await(()->nodes(root,Label.class).stream().anyMatch(l->l.getText().equals("Không tải được dữ liệu")),"detail initial catalog error");fixture.failCatalog=false;click("Thử lại");await(()->root.lookup("#results-table")!=null,"correct result destination after retry");
  check(fx(()->((com.quizai.common.api.ApiModels.Assignment)((ComboBox<?>)root.lookup("#results-assignment")).getValue()).id().toString().equals(id(10))),"Assignment ID handed to results");
  fx(()->{shell.navigate(Screen.OVERVIEW);return null;});ready();choose("overview-practice-choice",0);await(()->root.lookup("#overview-practice-accuracy")!=null,"practice selection");click("Xem thống kê chi tiết");await(()->root.lookup("#learning-table")!=null,"correct summary destination");check(fx(()->((com.quizai.common.api.ApiModels.ClassView)((ComboBox<?>)root.lookup("#teacher-summary-class")).getValue()).id().toString().equals(id(2))),"Class ID handed to analytics");
  fx(()->{shell.navigate(Screen.OVERVIEW);return null;});ready();
  int previousResults=fixture.delayedResults;fixture.holdResults=true;choose("overview-result-choice",0);await(()->fixture.delayedResults>previousResults,"held results request");choose("overview-result-choice",1);await(()->root.lookup("#overview-result-metrics")!=null,"new result scope");fixture.holdResults=false;Thread.sleep(100);check(fx(()->value("overview-result-metrics").contains("Người nhận: 0")),"Stale result ignored");
  int previousPractice=fixture.delayedPractice;fixture.holdPractice=true;choose("overview-practice-choice",0);await(()->fixture.delayedPractice>previousPractice,"held practice request");choose("overview-practice-choice",1);await(()->root.lookup("#overview-practice-accuracy")!=null,"new practice scope");fixture.holdPractice=false;Thread.sleep(100);check(fx(()->value("overview-practice-accuracy").contains("Chưa có dữ liệu")),"Stale practice ignored, null not zero");
  click("Làm mới");ready();check(fx(()->((ComboBox<?>)root.lookup("#overview-result-choice")).getSelectionModel().getSelectedIndex()==1&&((ComboBox<?>)root.lookup("#overview-practice-choice")).getSelectionModel().getSelectedIndex()==1),"Refresh preserves selected scopes");
  fixture.failQuestions=true;click("Làm mới");ready();check(fx(()->value("overview-kpi-pending").equals("—")&&value("overview-kpi-quizzes").equals("1")),"Partial error never substitutes fake0 or hides other sections");capture("overview-error",false);fixture.failQuestions=false;click("Thử lại");await(()->root.lookup("#overview-difficulty-chart")!=null,"isolated retry");
  fixture.hold=true;click("Làm mới");check(fx(()->refresh().isDisabled()),"Double refresh disabled");capture("overview-loading",false);fixture.hold=false;ready();
  for(Screen destination:new Screen[]{Screen.CLASSES,Screen.BANK,Screen.QUIZZES,Screen.ASSIGN,Screen.RESULTS,Screen.SUMMARY}){
   fx(()->{((Button)root.lookup("#overview-quick-"+destination.name().toLowerCase(Locale.ROOT))).fire();return null;});await(()->root.lookup("#overview-dashboard")==null,"shortcut "+destination);await(()->nodes(root,ProgressIndicator.class).stream().filter(n->!(n instanceof ProgressBar)).noneMatch(Node::isVisible),"destination read completed "+destination);fx(()->{shell.navigate(Screen.OVERVIEW);return null;});ready();
  }
  fx(()->{Node number=root.lookup("#overview-kpi-pending");for(Node node=number;node!=null;node=node.getParent())if(node instanceof Button b){b.requestFocus();b.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED," "," ",javafx.scene.input.KeyCode.SPACE,false,false,false,false));b.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_RELEASED," "," ",javafx.scene.input.KeyCode.SPACE,false,false,false,false));break;}return null;});await(()->root.lookup("#overview-dashboard")==null,"KPI navigation");fx(()->{shell.navigate(Screen.OVERVIEW);return null;});ready();
  fixture.empty=true;click("Làm mới");ready();check(fx(()->value("overview-kpi-classes").equals("0")&&value("overview-kpi-quizzes").equals("0")&&value("overview-kpi-pending").equals("0")),"Honest empty account");capture("overview-empty",false);
  fixture.empty=false;fixture.shortWindow=true;click("Làm mới");ready();check(fx(()->value("overview-kpi-open").equals("2")),"Short window initially open");int beforeBoundary=fixture.reads.get();await(()->value("overview-kpi-open").equals("1"),"idle boundary recomputes open KPI");check(fixture.reads.get()==beforeBoundary,"Time boundary never fans out REST");fixture.shortWindow=false;
  fixture.empty=false;fixture.noQuizzes=true;click("Làm mới");ready();check(fx(()->value("overview-kpi-classes").equals("2")&&value("overview-kpi-quizzes").equals("0")),"Classes without quizzes");fixture.noQuizzes=false;
  fixture.hold=true;click("Làm mới");click("Đăng xuất");await(()->root.lookup("#auth-submit")!=null,"logout during dashboard loading");fixture.hold=false;Thread.sleep(150);check(fx(()->root.lookup("#overview-dashboard")==null),"Late responses cannot resurrect signed-out data");
  fixture.empty=true;fx(()->{login();return null;});ready();check(fx(()->value("overview-kpi-pending").equals("0")),"New session has no cached account aggregates");
  check(fixture.failure==null,"No write/private endpoint");System.out.println("OVERVIEW_NATIVE_HTTP_FIXTURE_PASS: request budget, KPI/time/latest version, weighted/null0, exact navigation, refresh, partial error/retry, stale selection, logout/session cleanup and3 native sizes. NO REAL DEV/DB/GEMINI.");
 }
 static Button refresh(){return (Button)root.lookup("#overview-refresh");}
 static void ready()throws Exception{await(()->root.lookup("#overview-refresh")!=null&&!refresh().isDisabled(),"catalogs complete");}
 static String value(String id){return ((Label)root.lookup("#"+id)).getText();}
 static void choose(String id,int index)throws Exception{fx(()->{((ComboBox<?>)root.lookup("#"+id)).getSelectionModel().select(index);return null;});}
 static void click(String title)throws Exception{fx(()->{Button b=nodes(root,Button.class).stream().filter(n->title.equals(n.getText())).findFirst().orElseThrow();check(!b.isDisabled(),"Enabled "+title);b.fire();return null;});}
 static <T extends Node>List<T> nodes(Node node,Class<T> type){List<T> result=new ArrayList<>();if(node==null)return result;if(type.isInstance(node))result.add(type.cast(node));if(node instanceof Parent p)for(Node child:p.getChildrenUnmodifiable())result.addAll(nodes(child,type));if(node instanceof ScrollPane sp&&sp.getContent()!=null&&!((Parent)node).getChildrenUnmodifiable().contains(sp.getContent()))result.addAll(nodes(sp.getContent(),type));return result;}

 static void capture(String name,boolean bottom)throws Exception{
  for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){fx(()->{stage.setWidth(size[0]);stage.setHeight(size[1]);return null;});Thread.sleep(180);
   fx(()->{root.applyCss();root.layout();root.layout();return null;});Thread.sleep(120);
   fx(()->{root.applyCss();root.layout();root.layout();if(!BEFORE){ScrollPane scroll=(ScrollPane)root.lookup("#overview-scroll");scroll.setVvalue(bottom?1:0);root.layout();}
    if(!BEFORE){VBoxLog();}
    var snap=stage.getScene().snapshot(null);BufferedImage png=new BufferedImage((int)snap.getWidth(),(int)snap.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snap.getPixelReader().getArgb(x,y));
    Path folder=Path.of("docs/v2/task009f-overview-dashboard",BEFORE?"before":"after");Files.createDirectories(folder);ImageIO.write(png,"png",folder.resolve(name+"-"+size[0]+"x"+size[1]+".png").toFile());
    check(stage.isShowing(),"native Stage showing");System.out.println("OVERVIEW_CAPTURE "+name+" Content="+(root.lookup("#overview-dashboard")==null?"legacy":root.lookup("#overview-dashboard").getLayoutBounds())+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+snap.getWidth()+"x"+snap.getHeight());return null;});
  }
 }
 static void VBoxLog(){javafx.scene.layout.VBox body=(javafx.scene.layout.VBox)root.lookup(".dashboard-body");if(body==null)return;Node hero=body.getChildren().get(0),kpi=body.getChildren().get(1),charts=body.getChildren().get(2);check(kpi.getBoundsInParent().getMinY()-hero.getBoundsInParent().getMaxY()>=14,"Hero never overlaps KPI after resize");check(Math.abs(charts.getBoundsInParent().getMinY()-kpi.getBoundsInParent().getMaxY()-16)<=2,"No phantom KPI whitespace after resize");}
 static <T>T fx(Callable<T> action)throws Exception{FutureTask<T> task=new FutureTask<>(action);Platform.runLater(task);return task.get(15,TimeUnit.SECONDS);}
 static void await(BooleanSupplier predicate,String name)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);while(System.nanoTime()<end){if(fx(predicate::getAsBoolean))return;if(fixture.failure!=null)throw new AssertionError(fixture.failure);Thread.sleep(30);}throw new AssertionError("Timeout "+name+"\n"+fx(()->nodes(root,Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b)));}
 static void check(boolean value,String name){if(!value)throw new AssertionError(name);}
 static String id(int n){return new UUID(0,n).toString();}
 static Map<String,Object> map(Object... pairs){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)m.put((String)pairs[i],pairs[i+1]);return m;}
 static final class Fixture{
  volatile Throwable failure;volatile boolean empty,hold,failQuestions,holdResults,holdPractice,noQuizzes,shortWindow,failCatalog;volatile int delayedResults,delayedPractice;final java.util.concurrent.atomic.AtomicInteger reads=new java.util.concurrent.atomic.AtomicInteger();
  void respond(HttpExchange x)throws java.io.IOException{String path=x.getRequestURI().getPath();Object out;int status=200;
   try{
    if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))out=map("token","overview-fixture","expiresAt","2099-01-01T00:00:00Z","user",map("id",id(1),"email","teacher@fixture.invalid","role","TEACHER"));
    else if((path.equals("/api/auth/logout")||path.equals("/api/v2/auth/logout")))out=Map.of();
    else{check("GET".equals(x.getRequestMethod()),"Dashboard must be read only");reads.incrementAndGet();while(hold)Thread.sleep(15);
     if(path.equals("/api/classes")&&failCatalog){status=503;out=Map.of();}
     else if(path.equals("/api/classes"))out=empty?List.of():List.of(map("id",id(2),"teacherId",id(1),"name","Lập trình Java — K23","status","ACTIVE","joinEnabled",true),map("id",id(3),"teacherId",id(1),"name","Cơ sở dữ liệu — K24","status","ACTIVE","joinEnabled",true));
     else if(path.equals("/api/v2/teacher/quizzes"))out=empty||noQuizzes?List.of():List.of(map("id",id(4),"title","Ôn tập lập trình hướng đối tượng","status","READY","questionVersionIds",List.of(id(5),id(6))));
     else if(path.equals("/api/v2/teacher/assignments")){List<Object> list=new ArrayList<>();if(!empty)for(int i=0;i<8;i++)list.add(map("id",id(10+i),"classId",id(i%2+2),"quizId",id(4),"title",new String[]{"Kiểm tra lập trình hướng đối tượng","Ôn tập cấu trúc dữ liệu","Bài tập truy vấn SQL","Kiểm tra giữa kỳ"}[i%4],"status",i==7?"DRAFT":"PUBLISHED","opensAt",Instant.now().plusSeconds(i<2?-3600:i<5?3600:-7200).toString(),"closesAt",Instant.now().plusSeconds(shortWindow&&i==0?3:i<2?3600:i<5?7200:-3600).toString(),"durationMinutes",30,"maxAttempts",3,"answerReleaseMode","AFTER_ASSIGNMENT_CLOSE"));out=list;}
     else if(path.equals("/api/v2/teacher/questions")){if(failQuestions){status=503;out=Map.of();}else{List<Object> list=new ArrayList<>();if(!empty)for(int i=0;i<36;i++)list.add(map("questionId",id(100+i),"versionId",id(200+i),"bankId",id(7),"versionNo",2,"stem","Câu hỏi lập trình "+i,"subjectId",i%8==0?null:id(8),"topicId",i%5==0?null:id(9),"difficulty",new String[]{"EASY","MEDIUM","HARD"}[i%3],"approvalStatus",i<9?"DRAFT":"APPROVED","origin","MANUAL","options",List.of()));out=list;}}
     else if(path.endsWith("/results")){if(path.contains(id(10))){delayedResults++;while(holdResults)Thread.sleep(15);}out=empty||!path.contains(id(10))?List.of():List.of(map("studentId",id(40),"email","sinhvien01@fixture.invalid","attemptsUsed",2,"bestScore",.8,"attempts",List.of()),map("studentId",id(41),"email","sinhvien02@fixture.invalid","attemptsUsed",1,"bestScore",0,"attempts",List.of()),map("studentId",id(42),"email","sinhvien03@fixture.invalid","attemptsUsed",0,"bestScore",null,"attempts",List.of()));}
     else if(path.endsWith("/study-summary")){if(path.contains(id(2))){delayedPractice++;while(holdPractice)Thread.sleep(15);}out=empty||!path.contains(id(2))?List.of():List.of(map("studentId",id(40),"email","sinhvien01@fixture.invalid","completedSessions",1,"totalQuestions",1,"correctAnswers",1,"accuracy",1),map("studentId",id(41),"email","sinhvien02@fixture.invalid","completedSessions",3,"totalQuestions",9,"correctAnswers",0,"accuracy",0));}
     else if(path.endsWith("/versions")||path.equals("/api/catalog/subjects")||path.equals("/api/v2/teacher/banks"))out=List.of();
     else throw new AssertionError("Unsupported endpoint "+path);
    }
   }catch(Throwable e){failure=e;status=500;out=Map.of();}
   byte[] bytes=json(out).getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json");x.sendResponseHeaders(status,bytes.length);x.getResponseBody().write(bytes);x.close();
  }
 }
    private static String json(Object value){
        if(value==null)return "null";if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> map){List<String> parts=new ArrayList<>();map.forEach((k,v)->parts.add(json(k.toString())+":"+json(v)));return "{"+String.join(",",parts)+"}";}
        if(value instanceof Iterable<?> list){List<String> parts=new ArrayList<>();list.forEach(v->parts.add(json(v)));return "["+String.join(",",parts)+"]";}
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n")+"\"";
    }
}
