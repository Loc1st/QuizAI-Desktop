package com.quizai.client.ui;
import com.quizai.client.ui.controllers.*;
import com.quizai.client.ui.navigation.Screen;
import com.quizai.common.api.StudyModels.Practice;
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

public final class PrivateStudyBehavior {
    static Parent root;
    static Stage stage;
    static ShellController shell;
    static Fixture fixture=new Fixture();
    static final boolean BEFORE=Boolean.getBoolean("quizai.study.before");
    public static void main(String[] args)throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        ExecutorService pool=Executors.newCachedThreadPool();
        server.setExecutor(pool);
        server.createContext("/",fixture::respond);
        server.start();
        System.setProperty("quizai.api.base-url","http://127.0.0.1:"+server.getAddress().getPort());
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            fx(()-> {
                FXMLLoader loader=new FXMLLoader(PrivateStudyBehavior.class.getResource("/fxml/shell.fxml"));
                root=loader.load();
                shell=loader.getController();
                Scene scene=new Scene(root,1280,800);
                scene.getStylesheets().add(PrivateStudyBehavior.class.getResource("/css/theme.css").toExternalForm());
                stage=new Stage();
                stage.setScene(scene);
                stage.setTitle("TASK010 — NATIVE HTTP FIXTURE");
                stage.show();
                ((TextField)root.lookup("#auth-email")).setText("student@fixture.invalid");
                ((PasswordField)root.lookup("#auth-password")).setText("fixture");
                ((Button)root.lookup("#auth-submit")).fire();
                return null;
            });
            await(()->root.lookup("#auth-submit")==null,"login");
            go(Screen.QUIZZES);
            await(()->BEFORE?button("Bắt đầu luyện tập")!=null:root.lookup("#personal-quiz-library")!=null&&!((Button)root.lookup("#study-refresh")).isDisabled(),"legacy/library");
            if(BEFORE) {
                capture("library",false);
                go(Screen.PRACTICE);
                await(()->button("Bắt đầu luyện tập")!=null,"legacy practice");
                capture("dashboard",false);
                click("Bắt đầu luyện tập");
                await(()->!nodes(root,RadioButton.class).isEmpty(),"legacy player");
                capture("player",false);
            }
            else scenarios();
            check(fixture.failure==null,"fixture "+fixture.failure);
        }
        finally {
            fixture.hold=false;
            fx(()-> {
                stage.close();
                return null;
            });
            server.stop(0);
            pool.shutdownNow();
            Platform.exit();
        }
    }
    static void scenarios()throws Exception {
        check(fixture.starts==0,"No start from browsing library");
        capture("library",false);
        toggle("Dạng danh sách");
        capture("library-list",false);
        toggle("Dạng lưới");
        fx(()-> {
            ((TextField)root.lookup("#study-search")).setText("___missing___");
            return null;
        });
        check(fx(()->nodes(root,Label.class).stream().anyMatch(l->l.getText().equals("Không tìm thấy bộ đề"))),"Real library search");
        click("Xóa tìm kiếm");
        fixture.sameQuizOngoing=true;
        click("Làm mới");
        ready();
        fx(()-> {
            ((ComboBox<String>)root.lookup("#study-filter")).setValue("Có lượt đang làm");
            return null;
        });
        fx(()-> {
            Platform.runLater(()-> {
                DialogPane p=dialog();
                check(p!=null&&nodes(p,Button.class).stream().filter(b->b.getText().startsWith("Tiếp tục ·")).count()==2,"Choose exact ongoing session by time");
                nodes(p,Button.class).stream().filter(b->b.getText().equals("Đóng")).findFirst().orElseThrow().fire();
            });
            button("Tiếp tục luyện tập").fire();
            return null;
        });
        check(fixture.starts==0,"Choosing existing sessions never starts a new one");
        fixture.sameQuizOngoing=false;
        go(Screen.PRACTICE);
        ready();
        check(fx(()->root.lookup("#practice-history")!=null&&root.lookup("#personal-quiz-library")==null),"Practice and quizzes are distinct destinations");
        check(fx(()->label("practice-kpi-completed").equals("7")&&label("practice-kpi-accuracy").equals("55.7%")),"Weighted34/61 from completed aggregates");
        fx(()->{((ComboBox<String>)root.lookup("#study-order")).setValue("Cũ nhất");return null;});
        check(fx(()->((Practice)((TableView<?>)root.lookup("#practice-history")).getItems().getFirst()).id().equals(UUID.fromString(id(108)))),"History ordering uses timestamps, not formatted date strings");
        fx(()->{((ComboBox<String>)root.lookup("#study-order")).setValue("Mới nhất");return null;});
        capture("dashboard",false);
        capture("dashboard-history",true);
        int startsBefore=fixture.starts;
        click("Tiếp tục");
        await(()->root.lookup("#practice-player")!=null,"resume exact session");
        check(fixture.starts==startsBefore&&fixture.lastRead.equals(id(100)),"Continue GET exact session, no POST start");
        check(fx(()->nodes(root,Label.class).stream().noneMatch(l->l.getText().contains("Đáp án đúng"))&&nodes(root,RadioButton.class).size()==6),"No correctness before completion,6 options snapshot");
        capture("player",false);
        fx(()-> {
            nodes(root,RadioButton.class).get(0).requestFocus();
            nodes(root,RadioButton.class).get(0).fire();
            return null;
        });
        await(()->!busy()&&nodes(root,RadioButton.class).get(0).isSelected(),"save ACK");
        await(()->stage.getScene().getFocusOwner()==nodes(root,RadioButton.class).get(0),"Answer ACK restores keyboard focus on the confirmed option");
        fixture.holdSave=true;
        fixture.failSave=true;
        fx(()-> {
            nodes(root,RadioButton.class).get(1).fire();
            return null;
        });
        await(()->fixture.saves>=2,"held save sent");
        check(fx(()->((Button)root.lookup("#practice-complete")).isDisabled()&&nodes(root,RadioButton.class).get(0).isSelected()),"Pending save shows ACK selection, locks complete");
        fixture.holdSave=false;
        await(()->!busy(),"unknown save result");
        check(fx(()->((Button)root.lookup("#practice-complete")).isDisabled()&&nodes(root,RadioButton.class).get(0).isSelected()),"Unknown save keeps confirmed choice and locks completion");
        capture("player-save-unknown",false);
        fixture.failSave=false;
        click("Đọc lại trạng thái");
        await(()->nodes(root,RadioButton.class).get(1).isSelected(),"GET reconciles persisted unknown save");
        click("Câu tiếp theo");
        click("Câu trước");
        check(fx(()->nodes(root,RadioButton.class).get(1).isSelected()),"Navigation retains ACK answer");
        fixture.wrongAck=true;
        fx(()-> {
            nodes(root,RadioButton.class).get(0).fire();
            return null;
        });
        await(()->!busy(),"mismatched ACK");
        check(fx(()->((Button)root.lookup("#practice-complete")).isDisabled()),"Wrong session ACK cannot confirm");
        fixture.wrongAck=false;
        click("Đọc lại trạng thái");
        await(()->nodes(root,RadioButton.class).get(0).isSelected(),"reconcile correct session");
        fixture.failComplete=true;
        confirm("Hoàn thành luyện tập","Hoàn thành",true);
        await(()->fixture.completed&&!busy(),"complete unknown");
        check(fx(()->root.lookup("#practice-result-score")==null&&((Button)root.lookup("#practice-complete")).isDisabled()),"No results before COMPLETED ACK");
        fixture.failComplete=false;
        click("Đọc lại trạng thái");
        await(()->root.lookup("#practice-result-score")!=null,"COMPLETED GET ACK");
        check(fx(()->label("practice-result-score").contains("1 / 8")&&nodes(root,RadioButton.class).stream().allMatch(Node::isDisabled)),"Canonical score and immutable result");
        capture("results",false);
        check(fixture.ai==0,"No automatic AI");
        fixture.holdAi=true;
        click("Hỏi AI giải thích câu này");
        click("Câu tiếp theo");
        fixture.holdAi=false;
        await(()->!busy()&&button("Đọc lại hội thoại")!=null,"AI error from prior question remains reconcilable");
        click("Câu tiếp theo");
        check(fx(()->button("Đọc lại hội thoại")!=null&&button("Hỏi AI giải thích câu này").isDisabled()),"AI recovery survives question navigation");
        click("Câu trước");
        click("Câu trước");
        capture("ai-unavailable",true);
        click("Đọc lại hội thoại");
        await(()->!busy(),"AI reconcile read");
        fixture.aiUnavailable=false;
        click("Hỏi AI giải thích câu này");
        await(()->nodes(root,Label.class).stream().anyMatch(l->l.getText().contains("Giải thích HTTP fixture")),"explicit AI fixture");
        check(fixture.aiBody.contains(id(200))&&fixture.conversationBody.contains("PRACTICE_SESSION")&&fixture.conversationBody.contains(id(100)),"AI exact session/question context");
        click("Về Dashboard");
        ready();
        check(fx(()->root.lookup("#practice-dashboard")!=null),"Results back to actual Dashboard");
        fx(()-> {
            TableView<Practice> table=(TableView<Practice>)root.lookup("#practice-history");
            table.getSelectionModel().selectFirst();
            table.requestFocus();
            javafx.event.Event.fireEvent(table,new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",javafx.scene.input.KeyCode.ENTER,false,false,false,false));
            return null;
        });
        await(()->root.lookup("#practice-player")!=null,"Enter opens selected history row");
        check(fixture.starts==startsBefore,"Keyboard continuation uses GET");
        click("Về danh sách");
        ready();
        go(Screen.QUIZZES);
        ready();
        fixture.holdStart=true;
        confirm("Luyện tập ngay","Bắt đầu luyện tập",false);
        await(()->fixture.starts==startsBefore+1,"held start request");
        fx(()-> {
            Button again=button("Luyện tập ngay");
            check(again!=null&&again.isDisabled(),"Start disabled while request is pending");
            again.fire();
            return null;
        });
        fixture.holdStart=false;
        await(()->root.lookup("#practice-player")!=null,"explicit new start ACK");
        check(fixture.starts==startsBefore+1,"Single explicit start");
        click("Về danh sách");
        ready();
        fixture.startUnknown=true;
        confirm("Luyện tập ngay","Bắt đầu luyện tập",false);
        await(()->!busy()&&button("Đọc lại lịch sử")!=null,"start unknown guard");
        int writes=fixture.starts;
        click("Đọc lại lịch sử");
        ready();
        check(fixture.starts==writes,"History reconciliation never retries start");
        fixture.startUnknown=false;
        click("Đã kiểm tra lịch sử, cho phép bắt đầu lượt mới");
        fixture.failRead=true;
        click("Làm mới");
        await(()->button("Thử tải lại")!=null,"HTTP error");
        capture("library-error",false);
        fixture.failRead=false;
        click("Thử tải lại");
        ready();
        fixture.hold=true;
        click("Làm mới");
        capture("library-loading",false);
        fixture.hold=false;
        ready();
        fixture.large=true;
        click("Làm mới");
        ready();
        check(fx(()->label("library-kpi-quizzes").equals("100")),"100 quiz cap represented");
        capture("library-large",false);
        Node stableCard=fx(()->root.lookup(".ss-quiz-card"));
        fx(()->{stage.setWidth(1860);return null;});
        Thread.sleep(180);
        check(fx(()->root.lookup(".ss-quiz-card")==stableCard),"Same-column resize retains100 quiz cards instead of rebuilding on every pixel");
        go(Screen.PRACTICE);
        ready();
        check(fx(()->((TableView<?>)root.lookup("#practice-history")).getItems().size()==50),"50 history cap, virtualized table");
        fixture.empty=true;
        fixture.large=false;
        click("Làm mới");
        ready();
        capture("dashboard-empty",false);
        go(Screen.QUIZZES);
        ready();
        capture("library-empty",false);
        check(fx(()->label("library-kpi-quizzes").equals("0")),"Empty distinct from errors");
        click("Tạo bộ đề đầu tiên");
        await(()->root.lookup("#personal-quiz-library")==null,"Create navigates documents");
        go(Screen.QUIZZES);
        ready();
        click("Đăng xuất");
        await(()->root.lookup("#auth-submit")!=null,"logout");
        check(fx(()->root.lookup("#practice-player")==null&&root.lookup("#personal-quiz-library")==null),"Session UI cleanup");
        fixture.assignmentActive=true;
        login();
        await(()->root.lookup("#overview-exam-"+id(800)) instanceof Button b&&b.getText().equals("Tiếp tục"),"known active assigned attempt");
        int beforeAi=fixture.ai,beforeStarts=fixture.starts;
        for(Screen target:List.of(Screen.QUIZZES,Screen.PRACTICE,Screen.DOCUMENTS,Screen.TUTOR)) {
            fx(()-> {
                Platform.runLater(()-> {
                    DialogPane p=dialog();
                    check(p!=null,"Exam navigation guard dialog");
                    nodes(p,Button.class).getFirst().fire();
                });
                ((ToggleButton)root.lookup("#nav-"+target.name().toLowerCase(Locale.ROOT))).fire();
                return null;
            });
            check(fx(()->((ToggleButton)root.lookup("#nav-overview")).isSelected()&&root.lookup("#personal-quiz-library")==null&&root.lookup("#practice-dashboard")==null),"Denied navigation restores selected destination");
        }
        check(fixture.ai==beforeAi&&fixture.starts==beforeStarts,"Assigned exam guard blocks new study/AI paths");
        click("Đăng xuất");
        await(()->root.lookup("#auth-submit")!=null,"guard logout");
        fixture.assignmentActive=false;
        fixture.empty=false;
        login();
        await(()->root.lookup("#student-overview")!=null&&root.lookup("#overview-refresh")!=null,"new session landing");
        fixture.hold=true;
        go(Screen.QUIZZES);
        go(Screen.DOCUMENTS);
        fixture.hold=false;
        await(()->!busy(),"stale library response after navigation");
        check(fx(()->root.lookup("#personal-quiz-library")==null&&root.lookup("#practice-dashboard")==null),"Stale response cannot remount departed workspace");
        click("Đăng xuất");
        await(()->root.lookup("#auth-submit")!=null,"final cleanup");
        System.out.println("PRIVATE_STUDY_NATIVE_HTTP_FIXTURE_PASS: distinct screens,100/50 scopes, resume exact GET, serialized ACK/unknown/wrong ACK/reconcile, completion guard/ACK, immutable review,6 options, weighted data, explicit AI context, create navigation, empty/error/loading and logout. NO REAL DEV/DB/GEMINI.");
    }
    static void login()throws Exception {
        fx(()-> {
            ((TextField)root.lookup("#auth-email")).setText("student@fixture.invalid");
            ((PasswordField)root.lookup("#auth-password")).setText("fixture");
            ((Button)root.lookup("#auth-submit")).fire();
            return null;
        });
        await(()->root.lookup("#auth-submit")==null,"fixture login");
    }
    static String label(String id) {
        return ((Label)root.lookup("#"+id)).getText();
    }
    static boolean busy() {
        return nodes(root,ProgressIndicator.class).stream().filter(n->!(n instanceof ProgressBar)).anyMatch(Node::isVisible);
    }
    static void ready()throws Exception {
        await(()->root.lookup("#study-refresh")!=null&&!((Button)root.lookup("#study-refresh")).isDisabled(),"workspace read");
    }
    static DialogPane dialog() {
        return javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElse(null);
    }
    static void confirm(String main,String label,boolean screenshot)throws Exception {
        fx(()-> {
            Platform.runLater(()-> {
                DialogPane p=dialog();
                check(p!=null,"Confirmation opened");
                if(screenshot)try {
                    snapshotDialog(p);
                }
                catch(Exception e) {
                    throw new RuntimeException(e);
                }
                nodes(p,Button.class).stream().filter(b->b.getText().equals(label)).findFirst().orElseThrow().fire();
            });
            button(main).fire();
            return null;
        });
    }
    static void snapshotDialog(DialogPane pane)throws Exception {
        var snap=pane.getScene().snapshot(null);
        BufferedImage png=new BufferedImage((int)snap.getWidth(),(int)snap.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snap.getPixelReader().getArgb(x,y));
        ImageIO.write(png,"png",Path.of("docs/v2/task010a-student-practice/after/completion-confirmation.png").toFile());
    }
    static void go(Screen screen)throws Exception {
        fx(()-> {
            shell.navigate(screen);
            return null;
        });
    }
    static void toggle(String title)throws Exception {
        fx(()-> {
            nodes(root,ToggleButton.class).stream().filter(b->b.getText().equals(title)).findFirst().orElseThrow().fire();
            return null;
        });
    }
    static Button button(String title) {
        return nodes(root,Button.class).stream().filter(n->title.equals(n.getText())).findFirst().orElse(null);
    }
    static void click(String title)throws Exception {
        fx(()-> {
            Button b=button(title);
            check(b!=null&&!b.isDisabled(),"Enabled "+title);
            b.fire();
            return null;
        });
    }
    static <T extends Node>List<T>nodes(Node n,Class<T> type) {
        List<T>list=new ArrayList<>();
        walk(n,type,list,Collections.newSetFromMap(new IdentityHashMap<>()));
        return list;
    }
    static <T extends Node>void walk(Node n,Class<T>type,List<T>list,Set<Node>seen) {
        if(n==null||!seen.add(n))return;
        if(type.isInstance(n))list.add(type.cast(n));
        if(n instanceof Parent p)for(Node child:p.getChildrenUnmodifiable())walk(child,type,list,seen);
        if(n instanceof ScrollPane s)walk(s.getContent(),type,list,seen);
    }
    static <T>T fx(Callable<T> action)throws Exception {
        FutureTask<T> t=new FutureTask<>(action);
        Platform.runLater(t);
        return t.get(15,TimeUnit.SECONDS);
    }
    static void await(BooleanSupplier p,String label)throws Exception {
        long until=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
        while(System.nanoTime()<until) {
            if(fx(p::getAsBoolean))return;
            if(fixture.failure!=null)throw new AssertionError(fixture.failure);
            Thread.sleep(25);
        }
        throw new AssertionError("Timeout "+label);
    }
    static void check(boolean b,String label) {
        if(!b)throw new AssertionError(label);
    }
    static String id(int n) {
        return new UUID(0,n).toString();
    }
    static Map<String,Object>m(Object... args) {
        Map<String,Object> out=new LinkedHashMap<>();
        for(int i=0;i<args.length;i+=2)out.put((String)args[i],args[i+1]);
        return out;
    }
    static ScrollPane captureScroll() {
        return (ScrollPane)(root.lookup("#practice-question-scroll")!=null?root.lookup("#practice-question-scroll"):root.lookup("#study-scroll"));
    }
    static void capture(String name,boolean bottom)throws Exception {
        for(int[] size:new int[][] {
            {
                1024,720
            }, {
                1280,800
            }, {
                1920,1080
            }
        }) {
            fx(()-> {
                stage.setWidth(size[0]);
                stage.setHeight(size[1]);
                return null;
            });
            Thread.sleep(220);
            fx(()-> {
                root.applyCss();
                root.layout();
                if(bottom&&captureScroll()!=null)captureScroll().setVvalue(1);
                return null;
            });
            Thread.sleep(100);
            fx(()-> {
                root.applyCss();
                root.layout();
                var snap=stage.getScene().snapshot(null);
                BufferedImage png=new BufferedImage((int)snap.getWidth(),(int)snap.getHeight(),BufferedImage.TYPE_INT_ARGB);
                for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snap.getPixelReader().getArgb(x,y));
                Path folder=Path.of("docs/v2",name.startsWith("library")?"task010b-personal-quizzes":"task010a-student-practice",BEFORE?"before":"after");
                Files.createDirectories(folder);
                ImageIO.write(png,"png",folder.resolve(name+"-"+size[0]+"x"+size[1]+".png").toFile());
                System.out.println("STUDY_CAPTURE "+name+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+snap.getWidth()+"x"+snap.getHeight()+" Workspace="+(root.lookup("#contentHost")==null?"see shell content":root.lookup("#contentHost").getBoundsInParent()));
                if(bottom&&captureScroll()!=null)captureScroll().setVvalue(0);
                return null;
            });
        }
    }
    static final class Fixture {
        volatile Throwable failure;
        volatile boolean holdStart,holdAi,sameQuizOngoing,assignmentActive,empty,hold,failRead,holdSave,failSave,wrongAck,failComplete,large,startUnknown,aiUnavailable=true;
        String lastRead="",aiBody="",conversationBody="";
        int starts,saves,completes,ai;
        boolean completed;
        UUID selected;
        String detailQuiz=id(10);
        void respond(HttpExchange x)throws java.io.IOException {
            String path=x.getRequestURI().getPath(),method=x.getRequestMethod();
            String body=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            Object out;
            int status=200;
            try {
                while(hold)Thread.sleep(15);
                while(holdAi&&path.contains("/ai/"))Thread.sleep(15);
                if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))out=m("token","fixture","expiresAt","2099-01-01T00:00:00Z","user",m("id",id(1),"email","student@fixture.invalid","role","STUDENT"));
                else if((path.equals("/api/auth/logout")||path.equals("/api/v2/auth/logout")))out=List.of();
                else if(path.equals("/api/v2/student/assignments"))out=assignmentActive?List.of(m("id",id(800),"recipientId",id(801),"classId",id(802),"title","Bài kiểm tra HTTP fixture","opensAt","2020-01-01T00:00:00Z","closesAt","2099-01-01T00:00:00Z","durationMinutes",20,"maxAttempts",2,"attemptsUsed",1,"activeAttemptId",id(803),"canStart",false,"scoreAvailable",false,"answerAvailable",false)):List.of();
                else if(path.equals("/api/classes/joined")&&method.equals("GET"))out=List.of();
                else if(path.equals("/api/v2/practice/quizzes")) {
                    if(failRead) {
                        status=503;
                        out=Map.of();
                    }
                    else {
                        List<Object> list=new ArrayList<>();
                        if(!empty)for(int i=0;i<(large?100:12);i++)list.add(m("id",id(10+i),"title",new String[] {
                            "Lập trình hướng đối tượng","Cấu trúc dữ liệu và giải thuật","Cơ sở dữ liệu","Toán rời rạc"
                        }
                        [i%4]+" · "+(i+1),"status","READY","questionCount",8+i));
                        out=list;
                    }
                }
                else if(path.equals("/api/v2/practice")) {
                    List<Object> list=new ArrayList<>();
                    if(!empty)for(int i=0;i<(large?50:9);i++)list.add(summary(100+i,i<2?"IN_PROGRESS":"COMPLETED",(sameQuizOngoing&&i==1)?10:i%4+10,i==2?1:10,i==2?1:i%9));
                    out=list;
                }
                else if(path.contains("/practice/")) {
                    if(path.endsWith("/start")) {
                        starts++;
                        while(holdStart)Thread.sleep(10);
                        var quizMatcher=java.util.regex.Pattern.compile("[0-9a-f]{8}-[0-9a-f-]{27,}").matcher(path);
                        quizMatcher.find();
                        detailQuiz=quizMatcher.group();
                        completed=false;
                        selected=null;
                    }
                    if(method.equals("PUT")) {
                        saves++;
                        while(holdSave)Thread.sleep(10);
                        var match=java.util.regex.Pattern.compile("[0-9a-f]{8}-[0-9a-f-]{27,}").matcher(body);
                        if(match.find())selected=UUID.fromString(match.group());
                    }
                    if(path.endsWith("/complete")) {
                        completes++;
                        completed=true;
                    }
                    out=detail();
                    if(method.equals("GET"))lastRead=path.substring(path.lastIndexOf('/')+1);
                    if((method.equals("PUT")&&failSave)||(path.endsWith("/complete")&&failComplete)||(path.endsWith("/start")&&startUnknown)) {
                        status=503;
                        out=Map.of();
                    }
                    else if(wrongAck&&method.equals("PUT")) {
                        ((Map<String,Object>)out).put("id",id(999));
                    }
                }
                else if(path.equals("/api/v2/ai/conversations")&&method.equals("GET"))out=List.of();
                else if(path.contains("/ai/")&&method.equals("GET"))out=List.of();
                else if(path.endsWith("/conversations")) {
                    ai++;
                    conversationBody=body;
                    if(aiUnavailable) {
                        status=503;
                        out=Map.of();
                    }
                    else out=m("id",id(700),"type","PRACTICE_SESSION","practiceSessionId",id(100),"createdAt",Instant.now().toString());
                }
                else if(path.endsWith("/messages")) {
                    ai++;
                    aiBody=body;
                    out=m("id",id(701),"role","ASSISTANT","content","Giải thích HTTP fixture — không phải Gemini thật.","createdAt",Instant.now().toString(),"practiceQuestionId",id(200));
                }
                else if(path.equals("/api/v2/documents"))out=List.of();
                else throw new AssertionError("Unexpected "+method+" "+path);
            }
            catch(Throwable e) {
                failure=e;
                status=500;
                out=Map.of();
            }
            byte[] bytes=json(out).getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type","application/json");
            x.sendResponseHeaders(status,bytes.length);
            x.getResponseBody().write(bytes);
            x.close();
        }
        Map<String,Object> summary(int n,String state,int quiz,int total,Integer correct) {
            return m("id",id(n),"quizId",id(quiz),"status",state,"startedAt",Instant.now().minusSeconds(n*100).toString(),"finishedAt",state.equals("COMPLETED")?Instant.now().minusSeconds((n-100)*86400).toString():null,"correctCount",state.equals("COMPLETED")?correct:null,"totalQuestions",state.equals("COMPLETED")?total:null,"questions",List.of());
        }
        Map<String,Object> detail() {
            List<Object> qs=new ArrayList<>();
            for(int i=0;i<8;i++) {
                List<Object> opts=new ArrayList<>();
                for(int j=0;j<(i==0?6:4);j++)opts.add(m("id",id(300+i*10+j),"position",j+1,"text",new String[] {
                    "Đóng gói dữ liệu và hành vi trong cùng một đối tượng","Sao chép toàn bộ dữ liệu sang đối tượng khác","Loại bỏ mọi phương thức khỏi chương trình","Chỉ sử dụng biến toàn cục","Tăng số lượng lớp mà không thay đổi hành vi","Phụ thuộc hoàn toàn vào thứ tự thực thi"
                }
                [j],"correct",completed?j==0:null));
                qs.add(m("id",id(200+i),"position",i+1,"stem",i==0?"Trong lập trình hướng đối tượng, nguyên lý đóng gói giúp ích như thế nào cho việc tổ chức và bảo vệ dữ liệu?":"Câu hỏi luyện tập số "+(i+1)+": lựa chọn phương án phù hợp với khái niệm đã học.","options",opts,"selectedOptionId",i==0&&selected!=null?selected.toString():null));
            }
            return m("id",id(100),"quizId",detailQuiz,"status",completed?"COMPLETED":"IN_PROGRESS","startedAt",Instant.now().minusSeconds(500).toString(),"finishedAt",completed?Instant.now().toString():null,"correctCount",completed?(selected!=null&&selected.toString().equals(id(300))?1:0):null,"totalQuestions",8,"questions",qs);
        }
    }

    private static String json(Object value) {
        if(value==null)return "null";
        if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> map) {
            List<String> parts=new ArrayList<>();
            map.forEach((k,v)->parts.add(json(k.toString())+":"+json(v)));
            return "{"+String.join(",",parts)+"}";
        }
        if(value instanceof Iterable<?> list) {
            List<String> parts=new ArrayList<>();
            list.forEach(v->parts.add(json(v)));
            return "["+String.join(",",parts)+"]";
        }
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n")+"\"";
    }
}
