package com.quizai.client.ui;
import com.quizai.client.ui.controllers.ShellController;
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
import java.util.function.BooleanSupplier;
public final class AiStudioBehavior {
    static Parent root;
    static Stage stage;
    static ShellController shell;
    static final Fixture f=new Fixture();
    static final boolean BEFORE=Boolean.getBoolean("quizai.studio.before");
    public static void main(String[] args)throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var pool=Executors.newCachedThreadPool();
        server.setExecutor(pool);
        server.createContext("/",f::respond);
        server.start();
        System.setProperty("quizai.api.base-url","http://127.0.0.1:"+server.getAddress().getPort());
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            fx(()-> {
                FXMLLoader loader=new FXMLLoader(AiStudioBehavior.class.getResource("/fxml/shell.fxml"));
                root=loader.load();
                shell=loader.getController();
                Scene scene=new Scene(root,1280,800);
                scene.getStylesheets().add(AiStudioBehavior.class.getResource("/css/theme.css").toExternalForm());
                stage=new Stage();
                stage.setScene(scene);
                stage.setTitle("TASK010C/D — NATIVE HTTP FIXTURE ONLY");
                stage.show();
                ((TextField)root.lookup("#auth-email")).setText("student@fixture.invalid");
                ((PasswordField)root.lookup("#auth-password")).setText("fixture");
                ((Button)root.lookup("#auth-submit")).fire();
                return null;
            });
            await(()->root.lookup("#auth-submit")==null,"login");
            go(Screen.DOCUMENTS);
            await(()->button(BEFORE?"Tạo câu hỏi":"Dán văn bản")!=null,"documents");
            capture("documents");
            if(BEFORE) {
                go(Screen.TUTOR);
                await(()->button("Mở hội thoại PDF")!=null,"old tutor");
                capture("tutor-empty");
            }
            else scenarios();
            check(f.failure==null,"fixture "+f.failure);
        }
        finally {
            f.hold=false;
            f.holdWrite=false;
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
        readyDocuments();
        check(f.generates==0&&f.creates==0,"No AI write on document load");
        fx(()-> {
            ((TextField)root.lookup("#documents-search")).setText("___missing___");
            return null;
        });
        check(fx(()->((ListView<?>)root.lookup("#document-list")).getItems().isEmpty()),"Document search");
        fx(()-> {
            ((TextField)root.lookup("#documents-search")).clear();
            ((ComboBox<String>)root.lookup("#documents-type")).setValue("PDF");
            return null;
        });
        check(fx(()->((ListView<?>)root.lookup("#document-list")).getItems().size()==1),"File type filter");
        fx(()-> {
            ((ComboBox<String>)root.lookup("#documents-type")).setValue("Tất cả");
            ((ComboBox<String>)root.lookup("#documents-sort")).setValue("Tên A–Z");
            ((ListView<?>)root.lookup("#document-list")).getSelectionModel().selectFirst();
            return null;
        });
        click("Dán văn bản",p-> {
            check(!buttonIn(p,"Lưu tài liệu").isDisabled(),"Paste action available");
            buttonIn(p,"Lưu tài liệu").fire();
            check(f.paste==0,"Empty paste validation prevents POST");
            ((TextField)p.lookup("#paste-title")).setText("Kiến thức ôn tập");
            ((TextArea)p.lookup("#paste-content")).setText("Nội dung học tập từ HTTP fixture.");
            snapshotUnchecked(p.getScene(),"paste-dialog");
            buttonIn(p,"Lưu tài liệu").fire();
        });
        await(()->dialog()==null,"paste ACK");
        readyDocuments();
        check(f.paste==1,"Single paste POST");
        capture("documents-generator");
        for(String ext:List.of("pdf","docx","txt")) {
            Path file=Path.of("build","studio-fixture."+ext);
            fixtureDocument(file,ext);
            fx(()-> {
                Platform.runLater(()-> {
                    DialogPane p=dialog();
                    snapshotUnchecked(p.getScene(),"upload-dialog-"+ext);
                    buttonIn(p,"Nhập tài liệu").fire();
                });
                ((com.quizai.client.ui.controllers.DocumentWorkspace)root.lookup("#document-studio")).importFile(file);
                return null;
            });
            await(()->dialog()==null,"upload ACK");
            readyDocuments();
        }
        check(f.uploads==3,"PDF DOCX TXT use multipart upload");
        fx(()-> {
            ((TextField)root.lookup("#generator-title")).setText("Ôn tập hiệu quả");
            ((Spinner<Integer>)root.lookup("#generator-count")).getValueFactory().setValue(1);
            return null;
        });
        f.holdWrite=true;
        click("Tạo bộ đề AI");
        check(fx(()->((Button)root.lookup("#generate-quiz")).isDisabled()),"Pending generate locks duplicate");
        capture("documents-generate-pending");
        f.holdWrite=false;
        await(()->button("Xem bộ đề cá nhân")!=null,"generate ACK");
        check(f.lastBody.contains("\"count\":1")&&f.lastBody.contains("MEDIUM")&&!f.lastBody.contains("bankId"),"Student generation contract");
        capture("documents-generate-success");
        fx(()-> {
            ((Spinner<Integer>)root.lookup("#generator-count")).getValueFactory().setValue(20);
            nodes(root,ToggleButton.class).stream().filter(b->b.getText().equals("Khó")).findFirst().orElseThrow().fire();
            return null;
        });
        click("Tạo bộ đề AI");
        await(()->button("Xem bộ đề cá nhân")!=null,"20 question ACK");
        check(f.lastBody.contains("\"count\":20")&&f.lastBody.contains("HARD"),"20 questions and difficulty mapping");
        check(f.generatedCount==20,"ACK includes20 actual question versions");
        click("Xem bộ đề cá nhân");
        await(()->root.lookup("#personal-quiz-library")!=null&&button("Xem tất cả bộ đề")!=null,"Exact generated quiz route");
        go(Screen.DOCUMENTS);
        readyDocuments();
        fx(()-> {
            ((ListView<?>)root.lookup("#document-list")).getSelectionModel().selectFirst();
            ((TextField)root.lookup("#generator-title")).setText("Unknown fixture");
            return null;
        });
        f.failWrite=true;
        click("Tạo bộ đề AI");
        await(()->button("Đối chiếu bộ đề")!=null,"Unknown generation");
        int writes=f.generates;
        capture("documents-generate-unknown");
        f.failWrite=false;
        click("Đối chiếu bộ đề");
        await(()->button("Cho phép tạo yêu cầu mới")!=null,"Quiz reconciliation GET");
        check(f.generates==writes,"No blind generate retry");
        leave(Screen.TUTOR);
        await(()->root.lookup("#ai-tutor-workspace")!=null&&!((Button)root.lookup("#tutor-refresh")).isDisabled(),"Tutor load");
        check(f.creates==0&&f.sends==0,"No AI call from page open");
        check(fx(()->((ComboBox<?>)root.lookup("#tutor-pdf")).getItems().stream().allMatch(d->((com.quizai.common.api.StudyModels.Document)d).inputType().equals("PDF"))),"PDF-only sources");
        capture("tutor-empty");
        fx(()-> {
            ((ComboBox<?>)root.lookup("#tutor-pdf")).getSelectionModel().selectFirst();
            return null;
        });
        click("Hội thoại mới",p->buttonIn(p,"Tiếp tục").fire());
        await(()->!((Button)root.lookup("#tutor-send")).isDisabled()||nodes(root,Label.class).stream().anyMatch(l->l.getText().startsWith("Hội thoại đã sẵn sàng")),"New conversation read");
        check(f.creates==1&&f.lastBody.contains("PDF_TUTOR")&&f.lastBody.contains(id(10)),"Exact PDF conversation");
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).setText("x".repeat(4001));
            return null;
        });
        check(fx(()->((Button)root.lookup("#tutor-send")).isDisabled()),"4000 character bound");
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).setText("Tóm tắt nội dung tài liệu");
            return null;
        });
        f.holdWrite=true;
        fx(()->{TextArea input=(TextArea)root.lookup("#tutor-composer");input.requestFocus();javafx.event.Event.fireEvent(input,new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED,"","",javafx.scene.input.KeyCode.ENTER,false,false,false,false));return null;});
        check(fx(()->((Button)root.lookup("#tutor-send")).isDisabled()),"Pending send locks duplicate");
        capture("tutor-pending");
        f.holdWrite=false;
        await(()->button("Sao chép")!=null,"Message ACK and GET");
        check(f.lastSend.contains("\"practiceQuestionId\":null"),"PDF sends null question context");
        capture("tutor-conversation");
        fx(()-> {
            ((ScrollPane)root.lookup("#tutor-messages-scroll")).setVvalue(0);
            return null;
        });
        capture("tutor-conversation-top");
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).setText("Tin nhắn chưa rõ kết quả");
            return null;
        });
        f.failWrite=true;
        click("Gửi");
        await(()->!busy()&&((Button)root.lookup("#tutor-send")).isDisabled(),"Unknown message");
        int sent=f.sends;
        capture("tutor-unknown");
        f.failWrite=false;
        click("Đọc lại hội thoại");
        await(()->!busy()&&!((Button)root.lookup("#tutor-send")).isDisabled(),"Read before resend");
        check(f.sends==sent,"No blind message retry");
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).setText("Late response fixture");
            return null;
        });
        f.holdWrite=true;
        click("Gửi");
        fx(()-> {
            ((ListView<?>)root.lookup("#conversation-list")).getSelectionModel().select(1);
            return null;
        });
        await(()->!busy(),"Other conversation read while old send pending");
        f.holdWrite=false;
        await(()->f.sends==sent+1,"Late send acknowledged");
        Thread.sleep(150);
        check(fx(()->button("Sao chép")==null),"Late response never appends into a different conversation");
        fx(()-> {
            ((TextField)root.lookup("#conversation-search")).setText("___missing___");
            return null;
        });
        check(fx(()->((ListView<?>)root.lookup("#conversation-list")).getItems().isEmpty()),"Conversation source search");
        fx(()-> {
            ((TextField)root.lookup("#conversation-search")).clear();
            return null;
        });
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).clear();
            ((ListView<?>)root.lookup("#conversation-list")).getSelectionModel().selectLast();
            return null;
        });
        await(()->root.lookup("#practice-question-context").isManaged()&&((ComboBox<?>)root.lookup("#practice-question-context")).getItems().size()==1,"Completed practice context");
        fx(()-> {
            ((ComboBox<?>)root.lookup("#practice-question-context")).getSelectionModel().selectFirst();
            ((TextArea)root.lookup("#tutor-composer")).setText("Giải thích câu này");
            return null;
        });
        click("Gửi");
        await(()->button("Sao chép")!=null,"Practice conversation message");
        check(f.lastSend.contains(id(101)),"Practice exact question ID");
        capture("tutor-practice");
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).setText("Kiểm tra guard");
            return null;
        });
        f.exam=true;
        click("Gửi");
        await(()->!busy()&&nodes(root,Label.class).stream().anyMatch(l->l.getText().startsWith("Ngữ cảnh đã thay đổi")),"Server guard rejection localized without assuming all409 mean exam");
        capture("tutor-exam-rejection");
        f.exam=false;
        fx(()-> {
            ((TextArea)root.lookup("#tutor-composer")).clear();
            return null;
        });
        go(Screen.DOCUMENTS);
        readyDocuments();
        f.hold=true;
        click("Làm mới");
        capture("documents-loading");
        f.hold=false;
        readyDocuments();
        f.failRead=true;
        click("Làm mới");
        await(()->button("Thử tải lại")!=null,"Document read error");
        capture("documents-error");
        f.failRead=false;
        click("Thử tải lại");
        readyDocuments();
        f.empty=true;
        click("Làm mới");
        readyDocuments();
        capture("documents-empty");
        go(Screen.TUTOR);
        await(()->!((Button)root.lookup("#tutor-refresh")).isDisabled(),"Empty tutor");
        capture("tutor-no-pdf");
        f.failRead=true;
        click("Làm mới");
        await(()->button("Thử tải lại")!=null,"Tutor load error");
        capture("tutor-error");
        f.failRead=false;
        click("Đăng xuất");
        await(()->root.lookup("#auth-submit")!=null,"Logout cleanup");
        fx(()-> {
            ((TextField)root.lookup("#auth-email")).setText("student@fixture.invalid");
            ((PasswordField)root.lookup("#auth-password")).setText("fixture");
            ((Button)root.lookup("#auth-submit")).fire();
            return null;
        });
        await(()->root.lookup("#auth-submit")==null,"Relogin");
        go(Screen.DOCUMENTS);
        readyDocuments();
        f.failWrite=true;
        click("Dán văn bản",p-> {
            ((TextField)p.lookup("#paste-title")).setText("Unknown import");
            ((TextArea)p.lookup("#paste-content")).setText("Unknown upload fixture");
            buttonIn(p,"Lưu tài liệu").fire();
        });
        await(()->dialog()!=null&&nodes(dialog(),Button.class).stream().anyMatch(b->b.getText().equals("Đọc lại thư viện")&&b.isVisible()),"Unknown import guard");
        fx(()-> {
            Platform.runLater(()->buttonIn(dialog(),"Tiếp tục").fire());
            buttonIn(dialog(),"Hủy").fire();
            return null;
        });
        await(()->dialog()==null&&button("Đọc lại thư viện tài liệu")!=null,"Unknown modal can exit while workspace blocks new import");
        f.failWrite=false;
        f.failRead=true;
        click("Đọc lại thư viện tài liệu");
        Thread.sleep(100);
        check(fx(()->dialog()==null),"Read failure never traps user in modal");
        f.failRead=false;
        click("Đọc lại thư viện tài liệu");
        await(()->button("Đã đối chiếu, cho phép nhập mới")!=null,"Import reconciliation read");
        click("Đã đối chiếu, cho phép nhập mới",p->buttonIn(p,"Tiếp tục").fire());
        f.reject=401;
        click("Dán văn bản",p-> {
            ((TextField)p.lookup("#paste-title")).setText("Expired session");
            ((TextArea)p.lookup("#paste-content")).setText("Private draft fixture");
            buttonIn(p,"Lưu tài liệu").fire();
        });
        await(()->root.lookup("#auth-submit")!=null&&dialog()==null,"401 closes pending modal and cleans private draft");
        f.reject=0;
        System.out.println("AI_STUDIO_NATIVE_HTTP_FIXTURE_PASS — NO REAL DEV/TEST DB/GEMINI");
    }
    static boolean busy() {
        return nodes(root,ProgressIndicator.class).stream().anyMatch(n->!(n instanceof ProgressBar)&&n.isVisible());
    }
    static void fixtureDocument(Path file,String extension)throws Exception {
        if(extension.equals("txt")){Files.writeString(file,"Native fixture study notes.");return;}
        if(extension.equals("docx")){
            try(var zip=new java.util.zip.ZipOutputStream(Files.newOutputStream(file))){
                Map<String,String> parts=Map.of(
                    "[Content_Types].xml","<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>",
                    "_rels/.rels","<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>",
                    "word/document.xml","<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>Native fixture study notes.</w:t></w:r></w:p></w:body></w:document>");
                for(var part:parts.entrySet()){zip.putNextEntry(new java.util.zip.ZipEntry(part.getKey()));zip.write(part.getValue().getBytes(StandardCharsets.UTF_8));zip.closeEntry();}
            }return;
        }
        String stream="BT /F1 12 Tf 40 740 Td (Native fixture study notes.) Tj ET";
        List<String> objects=List.of("<< /Type /Catalog /Pages 2 0 R >>","<< /Type /Pages /Kids [3 0 R] /Count 1 >>","<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>","<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>","<< /Length "+stream.length()+" >>\nstream\n"+stream+"\nendstream");
        StringBuilder pdf=new StringBuilder("%PDF-1.4\n");List<Integer> offsets=new ArrayList<>();
        for(int i=0;i<objects.size();i++){offsets.add(pdf.length());pdf.append(i+1).append(" 0 obj\n").append(objects.get(i)).append("\nendobj\n");}
        int start=pdf.length();pdf.append("xref\n0 6\n0000000000 65535 f \n");for(int offset:offsets)pdf.append(String.format(Locale.ROOT,"%010d 00000 n \n",offset));pdf.append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n").append(start).append("\n%%EOF\n");Files.writeString(file,pdf,StandardCharsets.US_ASCII);
    }
    static void readyDocuments()throws Exception {
        await(()->root.lookup("#documents-refresh")!=null&&!((Button)root.lookup("#documents-refresh")).isDisabled(),"Document library GET");
    }
    static DialogPane dialog() {
        return Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).reduce((a,b)->b).orElse(null);
    }
    static Button buttonIn(Node root,String value) {
        return nodes(root,Button.class).stream().filter(b->b.getText().equals(value)).findFirst().orElseThrow();
    }
    static void click(String title,java.util.function.Consumer<DialogPane> action)throws Exception {
        fx(()-> {
            Platform.runLater(()-> {
                Platform.runLater(()->action.accept(dialog()));
                button(title).fire();
            });
            return null;
        });
    }
    static void leave(Screen s)throws Exception {
        fx(()-> {
            Platform.runLater(()->buttonIn(dialog(),"Tiếp tục").fire());
            shell.navigate(s);
            return null;
        });
    }
    static void snapshotUnchecked(Scene scene,String name) {
        try {
            snapshot(scene,folder(name).resolve(name+".png"));
        }
        catch(Exception e) {
            throw new RuntimeException(e);
        }
    }
    static void go(Screen s)throws Exception {
        fx(()-> {
            shell.navigate(s);
            return null;
        });
    }
    static Button button(String text) {
        return nodes(root,Button.class).stream().filter(b->b.getText().equals(text)).findFirst().orElse(null);
    }
    static void click(String text)throws Exception {
        fx(()-> {
            var b=button(text);
            check(b!=null&&!b.isDisabled(),"Enabled "+text);
            b.fire();
            return null;
        });
    }
    static <T extends Node> List<T> nodes(Node n,Class<T> type) {
        List<T> out=new ArrayList<>();
        walk(n,type,out,Collections.newSetFromMap(new IdentityHashMap<>()));
        return out;
    }
    static <T extends Node>void walk(Node n,Class<T> type,List<T>out,Set<Node>seen) {
        if(n==null||!seen.add(n))return;
        if(type.isInstance(n))out.add(type.cast(n));
        if(n instanceof Parent p)for(Node c:p.getChildrenUnmodifiable())walk(c,type,out,seen);
        if(n instanceof ScrollPane s)walk(s.getContent(),type,out,seen);
    }
    static <T>T fx(Callable<T> c)throws Exception {
        var task=new FutureTask<T>(c);
        Platform.runLater(task);
        return task.get(15,TimeUnit.SECONDS);
    }
    static void await(BooleanSupplier p,String why)throws Exception {
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
        while(System.nanoTime()<end) {
            if(fx(p::getAsBoolean))return;
            if(f.failure!=null)throw new AssertionError(f.failure);
            Thread.sleep(25);
        }
        if(why.equals("Unknown import guard")) {
            fx(()-> {
                DialogPane d=dialog();
                if(d!=null) {
                    snapshotUnchecked(d.getScene(),"paste-unknown");
                    System.out.println("MODAL_DIAGNOSTIC buttons="+nodes(d,Button.class).stream().map(b->b.getText()+":"+b.isVisible()).toList()+" paste="+f.paste+" reject="+f.reject+" failWrite="+f.failWrite);
                }
                return null;
            });
        }
        throw new AssertionError("Timeout "+why);
    }
    static void check(boolean b,String why) {
        if(!b)throw new AssertionError(why);
    }
    static String id(int n) {
        return new UUID(0,n).toString();
    }
    static Map<String,Object>m(Object...args) {
        Map<String,Object>map=new LinkedHashMap<>();
        for(int i=0;i<args.length;i+=2)map.put((String)args[i],args[i+1]);
        return map;
    }
    static void capture(String name)throws Exception {
        for(int[] size:new int[][] {
            {
                1024,720
            }, {
                1280,800
            }, {
                1920,1080
            }
        }) {
            for(int attempt=0;attempt<5;attempt++) {
                fx(()-> {
                    var screen=ScreenBounds();
                    stage.setX(screen.getMinX());
                    stage.setY(screen.getMinY());
                    stage.setResizable(false);
                    stage.setMinWidth(0);
                    stage.setMinHeight(0);
                    stage.setMaxWidth(Double.MAX_VALUE);
                    stage.setMaxHeight(Double.MAX_VALUE);
                    stage.setWidth(size[0]);
                    stage.setHeight(size[1]);
                    stage.setMinWidth(size[0]);
                    stage.setMaxWidth(size[0]);
                    stage.setMinHeight(size[1]);
                    stage.setMaxHeight(size[1]);
                    return null;
                });
                Thread.sleep(450);
                if(fx(()->Math.abs(stage.getWidth()-size[0])<2&&Math.abs(stage.getHeight()-size[1])<2))break;
            }
            fx(()-> {
                root.applyCss();
                root.layout();
                if((name.contains("generate")||name.contains("generator"))&&root.lookup("#document-body-scroll") instanceof ScrollPane sc)sc.setVvalue(1);
                return null;
            });
            Thread.sleep(100);
            fx(()-> {
                check(Math.abs(stage.getWidth()-size[0])<2&&Math.abs(stage.getHeight()-size[1])<2,"Stage bounds must match screenshot label: "+stage.getWidth()+"x"+stage.getHeight());
                snapshot(stage.getScene(),folder(name).resolve(name+"-"+size[0]+"x"+size[1]+".png"));
                System.out.println((captureSelected(name)?"STUDIO_CAPTURE ":"STUDIO_RESIZE ")+name+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+stage.getScene().getWidth()+"x"+stage.getScene().getHeight());
                if(root.lookup("#document-body-scroll") instanceof ScrollPane sc)sc.setVvalue(0);
                return null;
            });
        }
    }
    static javafx.geometry.Rectangle2D ScreenBounds() {
        return javafx.stage.Screen.getPrimary().getVisualBounds();
    }
    static Path folder(String name)throws Exception {
        String evidence=System.getProperty("quizai.studio.evidence-root","docs/v2");
        Path p=Path.of(evidence,name.startsWith("tutor")?"task010d-ai-tutor":"task010c-learning-documents",BEFORE?"before":"after");
        Files.createDirectories(p);
        return p;
    }
    static void snapshot(Scene scene,Path p)throws Exception {
        if(!captureSelected(p.getFileName().toString()))return;
        var image=scene.snapshot(null);
        BufferedImage png=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        ImageIO.write(png,"png",p.toFile());
    }
    static boolean captureSelected(String name){String filter=System.getProperty("quizai.studio.capture","all");return BEFORE||filter.equals("all")||name.startsWith(filter);}
    static String json(Object value) {
        if(value==null)return "null";
        if(value instanceof Boolean||value instanceof Number)return value.toString();
        if(value instanceof Map<?,?> map) {
            List<String> parts=new ArrayList<>();
            map.forEach((k,v)->parts.add(json(k.toString())+":"+json(v)));
            return "{"+String.join(",",parts)+"}";
        }
        if(value instanceof Iterable<?> it) {
            List<String> parts=new ArrayList<>();
            it.forEach(x->parts.add(json(x)));
            return "["+String.join(",",parts)+"]";
        }
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
    static final class Fixture {
        volatile Throwable failure;
        volatile boolean empty,hold,holdWrite,failRead,failWrite,exam;
        volatile int reject;
        int paste,uploads,generates,creates,sends,generatedCount=2;
        String lastBody="",lastSend="";
        List<Object> extraDocs=new ArrayList<>();
        Map<String,List<Object>> chats=new ConcurrentHashMap<>();
        Object doc(int n,String type) {
            return m("id",id(n),"inputType",type,"fileName",switch(type) {
                case "PDF"->"Lập trình hướng đối tượng.pdf";
                case "DOCX"->"Cấu trúc dữ liệu.docx";
                case "TXT"->"Ghi chú ôn tập.txt";
                default->"Kiến thức trọng tâm";
            },"mimeType","text/plain","sizeBytes",20480+n,"extractionStatus","READY","createdAt","2026-12-02T03:00:00Z");
        }
        Object conversation(int n,String type) {
            return m("id",id(n),"type",type,"documentId",type.equals("PDF_TUTOR")?id(10):null,"practiceSessionId",type.equals("PRACTICE_SESSION")?id(100):null,"createdAt","2026-12-02T04:00:00Z");
        }
        void respond(HttpExchange x)throws java.io.IOException {
            String path=x.getRequestURI().getPath(),method=x.getRequestMethod();
            String body=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            Object out;
            int status=200;
            try {
                while(hold)Thread.sleep(10);
                if(method.equals("POST")&&!path.contains("auth"))while(holdWrite)Thread.sleep(10);
                if(reject>0&&method.equals("POST")&&!path.contains("auth")) {
                    status=reject;
                    out=m("message","fixture rejection");
                }
                else if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))out=m("token","fixture","expiresAt","2099-01-01T00:00:00Z","user",m("id",id(1),"email","student@fixture.invalid","role","STUDENT"));
                else if((path.equals("/api/auth/logout")||path.equals("/api/v2/auth/logout"))||path.equals("/api/v2/student/assignments"))out=List.of();
                else if(path.equals("/api/classes/joined")&&method.equals("GET"))out=List.of();
                else if(path.equals("/api/v2/documents")&&method.equals("GET")) {
                    List<Object> docs=new ArrayList<>();
                    if(!empty) {
                        docs.addAll(List.of(doc(10,"PDF"),doc(11,"DOCX"),doc(12,"TXT"),doc(13,"PASTED_TEXT")));
                        docs.addAll(extraDocs);
                    }
                    out=docs;
                }
                else if(path.endsWith("/documents/paste")) {
                    paste++;
                    lastBody=body;
                    out=doc(20+paste,"PASTED_TEXT");
                    extraDocs.add(out);
                }
                else if(path.endsWith("/documents/upload")) {
                    uploads++;
                    lastBody=body;
                    out=doc(30+uploads,body.contains(".pdf")?"PDF":body.contains(".docx")?"DOCX":"TXT");
                    extraDocs.add(out);
                }
                else if(path.endsWith("/ai/generate")) {
                    generates++;
                    lastBody=body;
                    var matcher=java.util.regex.Pattern.compile("count[^0-9]+([0-9]+)").matcher(body);
                    if(matcher.find())generatedCount=Integer.parseInt(matcher.group(1));
                    List<String> versions=new ArrayList<>();
                    for(int i=0;i<generatedCount;i++)versions.add(id(60+i));
                    out=m("quizId",id(50),"questionVersionIds",versions);
                }
                else if(path.equals("/api/v2/practice/quizzes"))out=List.of(m("id",id(50),"title","Bộ đề HTTP fixture","status","READY","questionCount",generatedCount));
                else if(path.equals("/api/v2/practice"))out=List.of();
                else if(path.equals("/api/v2/ai/conversations")) {
                    if(method.equals("POST")) {
                        creates++;
                        lastBody=body;
                        out=conversation(210+creates,"PDF_TUTOR");
                    }
                    else out=empty?List.of():List.of(conversation(200,"PDF_TUTOR"),conversation(201,"PRACTICE_SESSION"));
                }
                else if(path.endsWith("/messages")) {
                    List<Object> messages=chats.computeIfAbsent(path,k->new ArrayList<>());
                    if(method.equals("POST")) {
                        sends++;
                        lastSend=body;
                        messages.add(m("id",id(300+sends*2),"role","USER","content","Tóm tắt nội dung tài liệu","createdAt",Instant.now().toString(),"practiceQuestionId",null));
                        messages.add(m("id",id(301+sends*2),"role","ASSISTANT","content","Phản hồi HTTP fixture, không phải Gemini thật.\n\nĐóng gói kết hợp dữ liệu và hành vi.\n• Dùng phương thức để kiểm soát truy cập.\n• Tách rõ trách nhiệm.\n\npublic class Example { }\n".repeat(3),"createdAt",Instant.now().toString(),"practiceQuestionId",null));
                        out=messages.getLast();
                    }
                    else out=List.copyOf(messages);
                }
                else if(path.equals("/api/v2/practice/"+id(100)))out=m("id",id(100),"quizId",id(50),"status","COMPLETED","startedAt",Instant.now().toString(),"finishedAt",Instant.now().toString(),"correctCount",1,"totalQuestions",1,"questions",List.of(m("id",id(101),"position",1,"stem","Nguyên lý đóng gói?","selectedOptionId",id(102),"options",List.of(m("id",id(102),"position",1,"text","Đúng","correct",true)))));
                else throw new AssertionError("Unexpected "+method+" "+path);
                if(failRead&&method.equals("GET")) {
                    status=503;
                    out=m("message","fixture unavailable");
                }
                if(failWrite&&method.equals("POST")&&!path.contains("auth")) {
                    status=503;
                    out=m("message","fixture unknown write");
                }
                if(exam&&method.equals("POST")&&path.contains("/ai/")) {
                    status=409;
                    out=m("message","AI assistance is disabled while an assigned exam is in progress");
                }
            }
            catch(Throwable t) {
                failure=t;
                status=500;
                out=Map.of();
            }
            byte[] bytes=json(out).getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type","application/json");
            x.sendResponseHeaders(status,bytes.length);
            x.getResponseBody().write(bytes);
            x.close();
        }
    }
}
