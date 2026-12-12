package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.*;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import com.sun.net.httpserver.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.chart.*;
import javafx.scene.input.*;
import javafx.stage.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

/** Native dashboards against isolated HTTP aggregates. No DB, provider or private-data request. */
public final class AnalyticsDashboardBehavior {
    private static final String CLASS=id(1), OTHER=id(2), ASSIGN=id(3), SECOND=id(4);
    private static final Fixture fixture=new Fixture();
    private static Parent root;
    private static Stage stage;
    private static TeacherWorkspaceController controller;
    private static QuizApiClient api;
    private static boolean captureBottom;
    private static final boolean BEFORE=Boolean.getBoolean("quizai.analytics.before");

    public static void main(String[] args)throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        ExecutorService workers=Executors.newCachedThreadPool();server.setExecutor(workers);
        server.createContext("/",fixture::respond);server.start();
        Platform.startup(()->Platform.setImplicitExit(false));
        try{
            api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");
            api.login("teacher@fixture.invalid","fixture").get(5,TimeUnit.SECONDS);
            if(BEFORE){
                open(Screen.RESULTS);await(()->!busy()&&buttonOrNull("Xem kết quả")!=null,"legacy results");
                click("Xem kết quả");await(()->!busy(),"legacy rows");capture("task009d-results","results");
                open(Screen.SUMMARY);await(()->!busy()&&root.lookup("#teacher-summary-class")!=null,"legacy summary");
                fx(()->{((ComboBox<?>)root.lookup("#teacher-summary-class")).getSelectionModel().selectFirst();return null;});
                await(()->!busy(),"legacy summary read");capture("task009e-learning-analytics","learning");
                System.out.println("ANALYTICS_BEFORE_NATIVE_CAPTURE_PASS");
            }else runDashboards();
            check(fixture.failure==null,"Fixture rejected request: "+fixture.failure);
        }finally{
            fixture.holdResults=false;fixture.holdSummary=false;fixture.holdRelease=false;
            fx(()->{if(controller!=null)controller.close();if(stage!=null)stage.close();return null;});
            server.stop(0);workers.shutdownNow();Platform.exit();
        }
    }

    private static void runDashboards()throws Exception{
        open(Screen.RESULTS);await(()->!busy()&&root.lookup("#results-assignment")!=null,"results catalog");
        choose("results-assignment",ASSIGN);await(()->!busy()&&root.lookup("#results-table")!=null,"results data");
        fx(()->{
            check(text("results-kpi-recipients").equals("10")&&text("results-kpi-graded").equals("9"),"Recipients / graded counts, null excluded");
            check(text("results-kpi-average").equals("6.83")&&text("results-kpi-highest").equals("10"),"Normalized scores converted once");
            BarChart<?,?> plot=nodes(root.lookup("#results-distribution"),BarChart.class).getFirst();
            List<Integer> bins=plot.getData().getFirst().getData().stream().map(d->((Number)d.getYValue()).intValue()).toList();
            check(bins.equals(List.of(2,2,2,3)),"Non-overlapping bins include 0 /5 /7 /9 /10 once per best score");
            check(resultTable().getItems().stream().anyMatch(r->r.bestScore()==null)&&resultTable().getItems().stream().anyMatch(r->r.bestScore()!=null&&r.bestScore().signum()==0),"Null and zero retained in native table");
            check(nodes(root,Label.class).stream().noneMatch(l->l.getText().contains("AFTER_ASSIGNMENT_CLOSE")),"No raw release enum");return null;
        });capture("task009d-results","results-overview");
        fx(()->{field("analytics-student-search").setText("sinhvien09");check(resultTable().getItems().size()==1,"Grade search filters actual rows");check(text("results-kpi-recipients").equals("10"),"Student search does not change aggregate scope");resultTable().getSelectionModel().selectFirst();resultTable().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ENTER,false,false,false,false));return null;});
        check(fx(()->root.lookup("#results-detail")!=null&&labels().contains("9.5 / 10")&&labels().contains("Đang làm")),"Drawer shows best score and all three attempts");capture("task009d-results","results-detail");
        fx(()->{root.lookup("#results-dashboard").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ESCAPE,false,false,false,false));check(root.lookup("#results-detail")==null,"Escape closes detail");check(field("analytics-student-search").getText().equals("sinhvien09"),"Closing detail keeps search");field("analytics-student-search").clear();return null;});
        fx(()->{TableColumn<StudentResult,?> score=resultTable().getColumns().get(3);score.setSortType(TableColumn.SortType.DESCENDING);resultTable().getSortOrder().setAll(score);return null;});check(fx(()->resultTable().getItems().getFirst().bestScore().compareTo(java.math.BigDecimal.ONE)==0),"Numeric score sort");
        captureTable("task009d-results","results-table");publication();publicationFailures();
        fixture.holdResults=true;choose("results-assignment",SECOND);await(()->!busy(),"second assignment read");choose("results-assignment",ASSIGN);
        await(()->busy(),"delayed first assignment");check(fx(()->root.lookup("#results-table")==null),"Old result rows hidden before ACK");
        choose("results-class",OTHER);choose("results-assignment",SECOND);await(()->!busy()&&root.lookup("#results-table")!=null,"new class result");
        fixture.holdResults=false;Thread.sleep(150);check(fx(()->resultTable().getItems().size()==1&&resultTable().getItems().getFirst().email().equals("class-two@fixture.invalid")),"Late response cannot overwrite selected class/assignment");
        choose("results-class",CLASS);choose("results-assignment",ASSIGN);await(()->!busy()&&root.lookup("#results-table")!=null,"restore results");
        fixture.nullScores=true;click("Làm mới");await(()->!busy()&&root.lookup("#results-table")!=null,"null scores");check(fx(()->text("results-kpi-graded").equals("0")&&text("results-kpi-average").equals("Chưa có điểm")),"No grade remains null");capture("task009d-results","results-ungraded");
        fixture.nullScores=false;fixture.noRecipients=true;click("Làm mới");await(()->!busy()&&root.lookup("#results-table")!=null,"no recipients");check(fx(()->text("results-kpi-recipients").equals("0")&&nodes(root.lookup("#results-donut"),javafx.scene.shape.Arc.class).isEmpty()),"Zero recipients donut empty");capture("task009d-results","results-empty");fixture.noRecipients=false;
        fixture.failRead=true;click("Làm mới");await(()->!busy()&&labels().contains("Không tải được dữ liệu"),"results503");capture("task009d-results","results-error");fixture.failRead=false;click("Thử lại");await(()->!busy()&&root.lookup("#results-table")!=null,"results retry");
        fixture.noAssignments=true;click("Làm mới");await(()->!busy()&&labels().contains("Chưa có bài kiểm tra đã giao"),"no assignments");capture("task009d-results","results-no-assignments");fixture.noAssignments=false;

        open(Screen.SUMMARY);await(()->!busy()&&root.lookup("#teacher-summary-class")!=null,"learning catalog");choose("teacher-summary-class",CLASS);await(()->!busy()&&root.lookup("#learning-table")!=null,"learning aggregates");
        fx(()->{check(text("learning-kpi-participation").equals("20 / 24"),"Participants from response members");check(text("learning-kpi-sessions").equals("60")&&text("learning-kpi-questions").equals("624"),"Actual completed totals");check(text("learning-kpi-accuracy").equals("64.3%"),"401/624 weighted accuracy, not personal mean");check(learningTable().getItems().stream().anyMatch(r->r.accuracy()==null)&&learningTable().getItems().stream().anyMatch(r->r.accuracy()!=null&&r.accuracy().signum()==0),"Individual null vs zero accuracy");check(activity().getItems().size()==10,"Activity default limit10");return null;});capture("task009e-learning-analytics","learning-overview");captureTable("task009e-learning-analytics","learning-activity-table");
        fx(()->{((ComboBox<String>)root.lookup("#learning-metric")).setValue("Tỷ lệ đúng");((ComboBox<String>)root.lookup("#learning-order")).setValue("Tăng dần");((ComboBox<String>)root.lookup("#learning-limit")).setValue("Tất cả");check(activity().getItems().size()==24,"All activity rows available");field("analytics-student-search").setText("hocvien06");check(activity().getItems().size()==1&&learningTable().getItems().size()==1,"Learning search filters table and activity");check(text("learning-kpi-accuracy").equals("64.3%"),"Weighted KPI retains full cohort");check(activity().getItems().getFirst().accuracy().signum()==0,"Zero accuracy is a real value");field("analytics-student-search").setText("___no_match___");check(learningTable().getItems().isEmpty()&&activity().getItems().isEmpty(),"No-result search distinct from empty class");return null;});capture("task009e-learning-analytics","learning-no-result");
        fx(()->{
            field("analytics-student-search").clear();
            TableColumn<StudentStudySummary,?> accuracy=learningTable().getColumns().get(4);accuracy.setSortType(TableColumn.SortType.DESCENDING);learningTable().getSortOrder().setAll(accuracy);
            check(learningTable().getItems().getFirst().accuracy().compareTo(java.math.BigDecimal.ONE)==0&&learningTable().getItems().getLast().accuracy()==null,"Numeric accuracy sort keeps null last");
            var arcs=nodes(root.lookup("#learning-answer-donut"),javafx.scene.shape.Arc.class);
            check(arcs.size()==2&&arcs.get(0).getParent()==arcs.get(1).getParent()&&arcs.stream().allMatch(a->a.getCenterX()==89&&a.getCenterY()==89),"Donut slices share a fixed coordinate system");
            return null;
        });
        fixture.holdSummary=true;click("Làm mới thống kê");await(()->busy(),"learning loading");capture("task009e-learning-analytics","learning-loading");choose("teacher-summary-class",OTHER);await(()->!busy()&&root.lookup("#learning-empty-members")!=null,"other empty class");fixture.holdSummary=false;Thread.sleep(150);check(fx(()->text("learning-kpi-participation").equals("0 / 0")&&root.lookup("#learning-table")==null&&root.lookup("#learning-empty-members")!=null),"Stale summary cannot replace selected class");capture("task009e-learning-analytics","learning-no-members");
        fixture.zeroPractice=true;choose("teacher-summary-class",CLASS);await(()->!busy()&&root.lookup("#learning-table")!=null,"zero completed practice");check(fx(()->text("learning-kpi-accuracy").equals("Chưa có dữ liệu")&&text("learning-kpi-sessions").equals("0")),"No practice has no invented accuracy");capture("task009e-learning-analytics","learning-zero-practice");fixture.zeroPractice=false;
        fixture.failRead=true;click("Làm mới thống kê");await(()->!busy()&&labels().contains("Không tải được dữ liệu"),"summary503");capture("task009e-learning-analytics","learning-error");fixture.failRead=false;click("Thử lại");await(()->!busy()&&root.lookup("#learning-table")!=null,"summary retry");
        fixture.noClasses=true;open(Screen.SUMMARY);await(()->!busy()&&labels().contains("Chưa có lớp học"),"no classes");capture("task009e-learning-analytics","learning-no-classes");fixture.noClasses=false;
        check(fixture.releaseWrites==3,"Only three explicit release save attempts; filters, previews and navigation never write");
        System.out.println("ANALYTICS_NATIVE_HTTP_FIXTURE_PASS: results/boundaries/null/zero/best/drawer/independent release ACK; learning/weighted accuracy/metric/search/sort/limits; empty/error/retry/stale class and assignment; NO REAL DB/DEV/GEMINI");
    }
    @SuppressWarnings("unchecked") private static TableView<StudentResult> resultTable(){return (TableView<StudentResult>)root.lookup("#results-table");}
    @SuppressWarnings("unchecked") private static TableView<StudentStudySummary> learningTable(){return (TableView<StudentStudySummary>)root.lookup("#learning-table");}
    @SuppressWarnings("unchecked") private static ListView<StudentStudySummary> activity(){return (ListView<StudentStudySummary>)root.lookup("#learning-activity");}
    private static String text(String id){return ((Label)root.lookup("#"+id)).getText();}
    private static TextField field(String id){return (TextField)root.lookup("#"+id);}
    private static void choose(String id,String value)throws Exception{fx(()->{ComboBox<?> c=(ComboBox<?>)root.lookup("#"+id);Object match=c.getItems().stream().filter(v->(v instanceof ClassView g?g.id():((Assignment)v).id()).toString().equals(value)).findFirst().orElseThrow();((ComboBox<Object>)c).setValue(match);return null;});}
    private static void captureTable(String directory,String name)throws Exception{captureBottom=true;try{capture(directory,name);}finally{captureBottom=false;fx(()->{((ScrollPane)root.lookup("#analytics-scroll")).setVvalue(0);return null;});}}
    private static DialogPane dialog(){return Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElse(null);}
    private static void publication()throws Exception{
        fx(()->{Platform.runLater(()->buttonOrNull("Cài đặt công bố").fire());return null;});await(()->dialog()!=null,"release dialog");
        fixture.holdRelease=true;
        fx(()->{DialogPane pane=dialog();((ComboBox<?>)pane.lookup("#results-release-score-choice")).getSelectionModel().select(3);((DatePicker)pane.lookup("#results-release-score-date")).setValue(LocalDate.of(2098,4,5));((Spinner<Integer>)pane.lookup("#results-release-score-hour")).getValueFactory().setValue(11);((Spinner<Integer>)pane.lookup("#results-release-score-minute")).getValueFactory().setValue(30);nodes(pane,Button.class).stream().filter(b->b.getText().equals("Lưu thiết lập")).findFirst().orElseThrow().fire();return null;});
        await(()->fixture.releaseWrites==1,"release PUT sent");check(fx(()->dialog()!=null&&nodes(dialog(),ProgressIndicator.class).stream().anyMatch(Node::isVisible)),"No success/close before ACK");
        fx(()->{snapshotDialog(dialog(),"publication-pending");return null;});fixture.holdRelease=false;await(()->dialog()==null&&labels().contains("Đã lưu thiết lập công bố"),"release ACK");
        check(jsonField(fixture.releaseBody,"scoreReleaseAt").equals("2098-04-05T04:30:00Z")&&jsonField(fixture.releaseBody,"answerReleaseAt")==null,"Score UTC conversion and independent private answers");
        check("AFTER_ASSIGNMENT_CLOSE".equals(jsonField(fixture.releaseBody,"answerReleaseMode")),"Release mode preserved through translated UI");
    }
    private static void snapshotDialog(DialogPane pane,String name)throws Exception{
        pane.applyCss();pane.layout();var snap=pane.getScene().snapshot(null);BufferedImage png=new BufferedImage((int)snap.getWidth(),(int)snap.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snap.getPixelReader().getArgb(x,y));
        ImageIO.write(png,"png",Path.of("build/task012/"+name+".png").toFile());
    }
    private static Button releaseSave(){return nodes(dialog(),Button.class).stream().filter(b->b.getText().equals("Lưu thiết lập")).findFirst().orElseThrow();}
    private static void publicationFailures()throws Exception{
        fixture.releaseStatus=409;
        fx(()->{Platform.runLater(()->buttonOrNull("Cài đặt công bố").fire());return null;});await(()->dialog()!=null,"release rejection dialog");
        fx(()->{
            ((ComboBox<?>)dialog().lookup("#results-release-score-choice")).getSelectionModel().select(3);((DatePicker)dialog().lookup("#results-release-score-date")).setValue(null);releaseSave().fire();
            check(fixture.releaseWrites==1&&nodes(dialog(),Label.class).stream().anyMatch(l->l.getText().contains("Chọn ngày công bố")),"Missing calendar date never writes; manual date entry is disabled");
            ((DatePicker)dialog().lookup("#results-release-score-date")).setValue(LocalDate.of(2098,4,5));((ComboBox<?>)dialog().lookup("#results-release-answer-choice")).getSelectionModel().select(3);
            ((DatePicker)dialog().lookup("#results-release-answer-date")).setValue(LocalDate.of(2098,4,6));
            ((Spinner<Integer>)dialog().lookup("#results-release-answer-hour")).getValueFactory().setValue(12);((Spinner<Integer>)dialog().lookup("#results-release-answer-minute")).getValueFactory().setValue(45);releaseSave().fire();return null;
        });
        await(()->fixture.releaseWrites==2&&dialog()!=null&&!releaseSave().isDisabled(),"backend non-retract rejection");
        fx(()->{
            check(((Spinner<Integer>)dialog().lookup("#results-release-answer-hour")).getValue()==12&&((Spinner<Integer>)dialog().lookup("#results-release-answer-minute")).getValue()==45,"Rejected release retains independent editor values");
            snapshotDialog(dialog(),"publication-rejected");((Button)dialog().lookupButton(ButtonType.CANCEL)).fire();return null;
        });
        fixture.releaseStatus=503;
        fx(()->{Platform.runLater(()->buttonOrNull("Cài đặt công bố").fire());return null;});await(()->dialog()!=null,"unknown release dialog");
        fx(()->{releaseSave().fire();return null;});
        await(()->fixture.releaseWrites==3&&dialog()!=null&&nodes(dialog(),Label.class).stream().anyMatch(l->l.getText().contains("Chưa rõ kết quả lưu")),"unknown release outcome");
        fx(()->{check(releaseSave().isDisabled(),"Unknown PUT cannot be blindly retried");snapshotDialog(dialog(),"publication-unknown");((Button)dialog().lookupButton(ButtonType.CANCEL)).fire();return null;});
        check(fx(()->buttonOrNull("Cài đặt công bố").isDisabled()),"Closing an uncertain release cannot reopen a stale editor");
        fixture.releaseStatus=0;click("Làm mới");await(()->!busy()&&root.lookup("#results-table")!=null,"reconcile through GET");
        check(fx(()->!buttonOrNull("Cài đặt công bố").isDisabled()),"Fresh assignment GET unlocks release editing");
    }

    private static void open(Screen screen)throws Exception{
        fx(()->{
            if(controller!=null)controller.close();if(stage!=null)stage.close();
            FXMLLoader surface=new FXMLLoader(AnalyticsDashboardBehavior.class.getResource("/fxml/workspace.fxml"));
            Parent content=surface.load();controller=surface.getController();
            FXMLLoader shell=new FXMLLoader(AnalyticsDashboardBehavior.class.getResource("/fxml/shell.fxml"));root=shell.load();for(String chromeId:java.util.List.of("sidebar","businessTopbar")){javafx.scene.Node chrome=(javafx.scene.Node)shell.getNamespace().get(chromeId);chrome.setVisible(true);chrome.setManaged(true);}
            ((javafx.scene.layout.StackPane)shell.getNamespace().get("contentHost")).getChildren().setAll(content);
            ((Label)shell.getNamespace().get("pageTitle")).setText("Giảng dạy");
            ((Label)shell.getNamespace().get("sessionLabel")).setText("HTTP fixture · kiểm thử");
            SidebarController sidebar=(SidebarController)shell.getNamespace().get("sidebarController");sidebar.setSignedIn(true);sidebar.select(screen);
            root.getStyleClass().add("theme-light");stage=new Stage();Scene scene=new Scene(root,1280,800);
            scene.getStylesheets().add(AnalyticsDashboardBehavior.class.getResource("/css/theme.css").toExternalForm());
            stage.setScene(scene);stage.setTitle("TASK009D/E — NATIVE HTTP FIXTURE");stage.show();
            controller.configure(api,()->{throw new AssertionError("Unexpected expiry");},screen,s->{});
            return null;
        });
    }
    private static void capture(String directory,String name)throws Exception{
        for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){
            fx(()->{stage.setWidth(size[0]);stage.setHeight(size[1]);return null;});Thread.sleep(180);
            fx(()->{root.applyCss();root.layout();root.layout();
                if(captureBottom){((ScrollPane)root.lookup("#analytics-scroll")).setVvalue(1);root.layout();}
                var snap=stage.getScene().snapshot(null);BufferedImage png=new BufferedImage((int)snap.getWidth(),(int)snap.getHeight(),BufferedImage.TYPE_INT_ARGB);
                for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snap.getPixelReader().getArgb(x,y));
                Path folder=Path.of("build","task012",directory,BEFORE?"before":"after");Files.createDirectories(folder);
                ImageIO.write(png,"png",folder.resolve(name+"-"+size[0]+"x"+size[1]+".png").toFile());
                check(stage.isShowing(),"Native Stage at capture");
                Node workspace=root.lookup("#analytics-content");
                System.out.println("ANALYTICS_CAPTURE "+name+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+snap.getWidth()+"x"+snap.getHeight()+" Content="+(workspace==null?"legacy":workspace.getLayoutBounds()));return null;
            });
        }
    }
    private static Button buttonOrNull(String text){return nodes(root,Button.class).stream().filter(b->text.equals(b.getText())).findFirst().orElse(null);}
    private static void click(String text)throws Exception{fx(()->{Button b=buttonOrNull(text);check(b!=null&&!b.isDisabled(),"Enabled button "+text);b.fire();return null;});}
    private static boolean busy(){return nodes(root,ProgressIndicator.class).stream().filter(p->!(p instanceof ProgressBar)).anyMatch(Node::isVisible);}
    private static String labels(){return nodes(root,Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);}
    private static <T extends Node> List<T> nodes(Node node,Class<T> type){List<T> out=new ArrayList<>();walk(node,type,out,Collections.newSetFromMap(new IdentityHashMap<>()));return out;}
    private static <T extends Node> void walk(Node node,Class<T> type,List<T> out,Set<Node> visited){
        if(node==null||!visited.add(node))return;if(type.isInstance(node))out.add(type.cast(node));
        if(node instanceof ScrollPane s)walk(s.getContent(),type,out,visited);
        if(node instanceof TitledPane t)walk(t.getContent(),type,out,visited);
        if(node instanceof Parent p)for(Node child:p.getChildrenUnmodifiable())walk(child,type,out,visited);
    }
    private static <T>T fx(Callable<T> run)throws Exception{FutureTask<T> task=new FutureTask<>(run);Platform.runLater(task);return task.get(15,TimeUnit.SECONDS);}
    private static void await(BooleanSupplier condition,String name)throws Exception{
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
        while(System.nanoTime()<end){if(fx(condition::getAsBoolean))return;if(fixture.failure!=null)throw new AssertionError(fixture.failure);Thread.sleep(30);}
        throw new AssertionError("Timeout "+name+"\n"+fx(AnalyticsDashboardBehavior::labels));
    }
    private static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);}
    private static String id(int n){return new UUID(0,n).toString();}
    private static Map<String,Object> map(Object... pairs){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)m.put((String)pairs[i],pairs[i+1]);return m;}

    private static final class Fixture{
        volatile Throwable failure;
        volatile boolean noClasses,noAssignments,noRecipients,nullScores,zeroPractice,failRead,holdResults,holdSummary,holdRelease;
        volatile int resultReads,summaryReads,releaseWrites;
        volatile int releaseStatus;
        volatile String releaseBody;
        final Map<String,Object> first=assignment(ASSIGN,CLASS,"Kiểm tra chương 3 — Lập trình Java");
        final Map<String,Object> second=assignment(SECOND,OTHER,"Bài kiểm tra lớp thứ hai");
        private static Map<String,Object> assignment(String id,String group,String title){return map("id",id,"classId",group,"quizId",id(20),"title",title,"status","PUBLISHED","opensAt","2026-11-01T02:00:00Z","closesAt","2026-11-01T03:00:00Z","durationMinutes",30,"maxAttempts",3,"scoreReleaseAt",null,"answerReleaseAt",null,"answerReleaseMode","AFTER_ASSIGNMENT_CLOSE");}
        void respond(HttpExchange x)throws java.io.IOException{
            String path=x.getRequestURI().getPath(),method=x.getRequestMethod();
            String body=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);Object out;int status=200;
            try{
                if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))out=map("token","analytics-fixture","expiresAt","2099-01-01T00:00:00Z","user",map("id",id(50),"email","teacher@fixture.invalid","role","TEACHER"));
                else{
                    check("Bearer analytics-fixture".equals(x.getRequestHeaders().getFirst("Authorization")),"Authenticated aggregate read");
                    if(path.equals("/api/classes"))out=noClasses?List.of():List.of(map("id",CLASS,"teacherId",id(50),"name","Lập trình Java — K23","status","ACTIVE","joinEnabled",true),map("id",OTHER,"teacherId",id(50),"name","Cơ sở dữ liệu — K24","status","ACTIVE","joinEnabled",true));
                    else if(path.equals("/api/v2/teacher/quizzes"))out=List.of();
                    else if(path.equals("/api/v2/teacher/assignments"))out=noAssignments?List.of():List.of(first,second);
                    else if(path.endsWith("/results")){
                        resultReads++;if(path.contains(ASSIGN))while(holdResults)Thread.sleep(20);
                        if(failRead){status=503;out=map("message","Fixture unavailable");}
                        else out=noRecipients?List.of():path.contains(SECOND)?List.of(result(30,"class-two@fixture.invalid",null)):results();
                    }else if(path.endsWith("/study-summary")){
                        summaryReads++;if(path.contains(CLASS))while(holdSummary)Thread.sleep(20);
                        if(failRead){status=503;out=map("message","Fixture unavailable");}
                        else out=path.contains(OTHER)?List.of():summaries();
                    }else if(path.endsWith("/releases")&&method.equals("PUT")){
                        releaseWrites++;releaseBody=body;while(holdRelease)Thread.sleep(20);
                        if(releaseStatus!=0){status=releaseStatus;out=map("message",releaseStatus==409?"Không thể thu hồi nội dung đã công bố.":"Fixture unavailable");}
                        else{first.put("scoreReleaseAt",jsonField(body,"scoreReleaseAt"));first.put("answerReleaseAt",jsonField(body,"answerReleaseAt"));
                        first.put("answerReleaseMode",jsonField(body,"answerReleaseMode"));out=first;}
                    }else throw new AssertionError("Unsupported or private endpoint "+method+" "+path);
                }
            }catch(Throwable e){failure=e;status=500;out=map("message","Fixture contract violation");}
            byte[] bytes=json(out).getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json");x.sendResponseHeaders(status,bytes.length);x.getResponseBody().write(bytes);x.close();
        }
        List<Object> results(){
            if(nullScores)return List.of(result(100,"chua-co-diem@fixture.invalid",null));
            List<Object> rows=new ArrayList<>();rows.add(result(100,"chua-co-diem@fixture.invalid",null));
            double[] scores={0,.4999,.5,.6999,.7,.8999,.9,1,.95};
            for(int i=0;i<scores.length;i++)rows.add(result(101+i,String.format(Locale.ROOT,"sinhvien%02d@fixture.invalid",i+1),scores[i]));
            return rows;
        }
        Map<String,Object> result(int n,String email,Double score){
            List<Object> attempts=score==null?List.of():score==.95?List.of(attempt(n,1,.5,"SUBMITTED"),attempt(n,2,.95,"SUBMITTED"),attempt(n,3,null,"IN_PROGRESS")):List.of(attempt(n,1,score,score==0?"TIMED_OUT":"SUBMITTED"));
            return map("studentId",id(n),"email",email,"attemptsUsed",attempts.size(),"bestScore",score,"attempts",attempts);
        }
        Map<String,Object> attempt(int n,int number,Double score,String state){return map("id",id(n*10+number),"attemptNo",number,"status",state,"startedAt","2026-11-01T02:00:00Z","deadlineAt","2026-11-01T02:30:00Z","submittedAt",score==null?null:"2026-11-01T02:20:00Z","earnedPoints",score==null?null:(int)(score*10),"possiblePoints",score==null?null:10,"normalizedScore",score);}
        List<Object> summaries(){
            List<Object> rows=new ArrayList<>();
            for(int i=0;i<24;i++){
                long sessions=zeroPractice||i%6==0?0:(i%5)+1,total=sessions*10+(sessions==0?0:i%3),correct=i==5?0:total*(i%4+1)/4;
                rows.add(map("studentId",id(200+i),"email",String.format(Locale.ROOT,"hocvien%02d@fixture.invalid",i+1),"completedSessions",sessions,"totalQuestions",total,"correctAnswers",correct,"accuracy",total==0?null:(double)correct/total));
            }
            return rows;
        }
    }
    private static String jsonField(String body,String field){var m=java.util.regex.Pattern.compile("\""+field+"\"\\s*:\\s*(null|\"([^\"]*)\")").matcher(body);if(!m.find())throw new AssertionError("Missing field "+field);return "null".equals(m.group(1))?null:m.group(2);}
    private static String json(Object value){
        if(value==null)return "null";if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> map){List<String> parts=new ArrayList<>();map.forEach((k,v)->parts.add(json(k.toString())+":"+json(v)));return "{"+String.join(",",parts)+"}";}
        if(value instanceof Iterable<?> list){List<String> parts=new ArrayList<>();list.forEach(v->parts.add(json(v)));return "["+String.join(",",parts)+"]";}
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n")+"\"";
    }
}
