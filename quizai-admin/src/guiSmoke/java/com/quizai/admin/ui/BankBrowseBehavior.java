package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.*;
import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;

import com.sun.net.httpserver.HttpServer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

/** Native JavaFX + loopback HTTP only. Synthetic data never enters DEV. */
public final class BankBrowseBehavior {
    static final String S=id(1),T=id(2),S2=id(3),T2=id(4),BANK=id(5);
    static Stage stage;static Parent root;static AutoCloseable controller;
    static volatile boolean reject,empty,bulk;static final AtomicInteger reads=new AtomicInteger(),writes=new AtomicInteger();
    static final AtomicReference<Question> routed=new AtomicReference<>();
    static String id(int n){return String.format("00000000-0000-0000-0000-%012d",n);}
    static Map<String,Object> obj(Object... a){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<a.length;i+=2)m.put((String)a[i],a[i+1]);return m;}
    static Object question(int n,String s,String t,String d,int options){
        List<Object> choices=new ArrayList<>();for(int i=1;i<=options;i++)choices.add(obj("id",id(1000+i),"position",i,"text","Phương án "+i,"correct",i==2));
        return obj("questionId",id(100+n),"versionId",id(200+n),"bankId",BANK,"versionNo",2,"stem",n==1?"Giới hạn và đạo hàm: chọn khẳng định đúng. "+"Nội dung dài hỗ trợ tiếng Việt. ".repeat(15):"Câu hỏi "+n,"subjectId",s,"topicId",t,"difficulty",d,"approvalStatus","APPROVED","origin","MANUAL","options",choices);
    }
    public static void main(String[] args)throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",e->{try{
            String p=e.getRequestURI().getPath();Object out;int status=200;
            if((p.equals("/api/auth/login")||p.equals("/api/v2/auth/login")))out=obj("token","bank-fixture","expiresAt","2099-01-01T00:00:00Z","user",obj("id",id(999),"email","fixture@invalid.test","role","TEACHER"));
            else if(!e.getRequestMethod().equals("GET")){writes.incrementAndGet();status=405;out=obj("message","Read only");}
            else if(p.equals("/api/catalog/subjects")){List<Object> subjects=new ArrayList<>(List.of(obj("id",S,"code","M","name","Toán học"),obj("id",S2,"code","P","name","Vật lý")));if(bulk)for(int i=0;i<60;i++)subjects.add(obj("id",id(500+i),"code","X"+i,"name","Môn học có tên dài để kiểm tra tự xuống dòng "+i));out=subjects;}
            else if(p.endsWith("/topics")){String s=p.contains(S2)?S2:S;out=List.of(obj("id",s.equals(S)?T:T2,"subjectId",s,"code","C","name",s.equals(S)?"Đạo hàm":"Cơ học"));}
            else if(p.endsWith("/banks"))out=List.of(obj("id",BANK,"name","Fixture bank"));
            else if(p.endsWith("/versions"))out=List.of(question(1,S,T,"MEDIUM",10));
            else if(p.endsWith("/questions")){reads.incrementAndGet();if(reject){status=503;out=obj("message","Fixture offline");}else {List<Object> data=new ArrayList<>(List.of(question(1,S,T,"MEDIUM",10),question(2,S,T,"HARD",2),question(3,S2,T2,"EASY",4),question(4,null,null,"EASY",2)));if(bulk)for(int i=10;i<1010;i++)data.add(question(i,S,T,"EASY",2));out=empty?List.of():data;}}
            else{status=404;out=obj("message",p);}
            byte[] data=encode(out).getBytes(java.nio.charset.StandardCharsets.UTF_8);e.getResponseHeaders().set("Content-Type","application/json");e.sendResponseHeaders(status,data.length);e.getResponseBody().write(data);
        }catch(Exception x){x.printStackTrace();}finally{e.close();}});server.start();
        Platform.startup(()->Platform.setImplicitExit(false));
        try{
            QuizApiClient api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");api.login("fixture@invalid.test","fixture").get(5,TimeUnit.SECONDS);
            fx(()->{FXMLLoader loader=new FXMLLoader(BankBrowseBehavior.class.getResource("/fxml/bank-browse.fxml"));Parent view=loader.load();BankBrowseController bank=loader.getController();controller=bank;
                FXMLLoader shellLoader=new FXMLLoader(BankBrowseBehavior.class.getResource("/fxml/shell.fxml"));root=shellLoader.load();for(String chromeId:java.util.List.of("sidebar","businessTopbar")){javafx.scene.Node chrome=(javafx.scene.Node)shellLoader.getNamespace().get(chromeId);chrome.setVisible(true);chrome.setManaged(true);}
                ((StackPane)shellLoader.getNamespace().get("contentHost")).getChildren().setAll(view);
                ((Label)shellLoader.getNamespace().get("pageTitle")).setText("Giảng dạy");
                ((Label)shellLoader.getNamespace().get("sessionLabel")).setText("HTTP fixture · dữ liệu kiểm thử");
                SidebarController sidebar=(SidebarController)shellLoader.getNamespace().get("sidebarController");sidebar.setSignedIn(true);sidebar.select(com.quizai.admin.ui.navigation.Screen.BANK);
                stage=new Stage();Scene scene=new Scene(root,1280,800);scene.getStylesheets().add(BankBrowseBehavior.class.getResource("/css/theme.css").toExternalForm());stage.setTitle("TASK009A — HTTP FIXTURE ONLY");stage.setScene(scene);stage.show();bank.configure(api,()->{throw new AssertionError("Expired");},(Consumer<Question>)routed::set);return null;});
            await(()->!busy()&&list().getItems().size()==4);
            fx(()->{search().requestFocus();search().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.TAB,false,false,false,false));return null;});
            check(fx(()->stage.getScene().getFocusOwner()!=search()),"native Tab focus traversal");
            capture("all");
            fire("Toán học");fire("Đạo hàm");check(fx(()->list().getItems().size()==2),"subject/chapter");
            for(String d:List.of("EASY","MEDIUM","HARD")){fx(()->{((ToggleButton)root.lookup("#bank-difficulty-"+d)).fire();return null;});check(fx(()->list().getItems().stream().allMatch(q->d.equals(q.difficulty()))),"difficulty intersection "+d);}
            fx(()->{((ToggleButton)root.lookup("#bank-difficulty-MEDIUM")).fire();search().setText("Đạo");return null;});check(fx(()->list().getItems().size()==1),"catalog search + difficulty");
            fire("Làm mới");await(()->!busy());check(fx(()->search().getText().equals("Đạo")&&list().getItems().size()==1),"refresh keeps scope/search/difficulty");
            fire("Xóa từ khóa");check(fx(()->search().getText().isEmpty()&&list().getItems().size()==1),"clear keyword preserves filters");
            fx(()->{list().getSelectionModel().selectFirst();list().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ENTER,false,false,false,false));return null;});
            check(fx(()->root.lookup("#bank-detail")!=null),"Enter detail");capture("detail");
            check(fx(()->nodes(Label.class).stream().anyMatch(l->l.getText().contains("J. Phương án 10"))),"all ten options");fire("Lịch sử phiên bản");await(()->!busy());
            fx(()->{root.lookup("#bank-close-detail").fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ESCAPE,false,false,false,false));return null;});check(fx(()->root.lookup("#bank-detail")==null&&list().getItems().size()==1),"Escape preserves filtered list");
            fire("Toán học ×");check(fx(()->nodes(ToggleButton.class).stream().noneMatch(b->b.getText().equals("Đạo hàm"))),"subject chip clears chapter");
            fire("Trung bình ×");fire("Chưa phân loại");check(fx(()->list().getItems().size()==1),"unclassified");fire("Tất cả môn");
            fx(()->{search().setText("không tồn tại");return null;});check(fx(()->list().getItems().isEmpty()),"no matches");capture("no-results");fire("Xóa từ khóa");
            reject=true;fire("Làm mới");check(fx(()->busy()),"loading");await(()->!busy());check(fx(()->list().getItems().size()==4&&nodes(Label.class).stream().anyMatch(l->l.getText().contains("Không tải được"))),"network error preserves snapshot");capture("error");
            reject=false;empty=true;fire("Làm mới");await(()->!busy());check(fx(()->list().getItems().isEmpty()),"empty server");empty=false;fire("Làm mới");await(()->!busy()&&list().getItems().size()==4);
            fx(()->{list().getSelectionModel().selectFirst();list().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.ENTER,false,false,false,false));return null;});fire("Soạn / sửa trong Tạo bộ đề");check(routed.get()!=null&&routed.get().versionId().toString().equals(id(201)),"exact question/version route");
            bulk=true;fire("Làm mới");await(()->!busy()&&list().getItems().size()==1004);
            fx(()->{list().scrollTo(1003);return null;});Thread.sleep(200);
            check(fx(()->nodes(ListCell.class).size()<100),"virtualized large list");
            capture("large-data");bulk=false;fire("Làm mới");await(()->!busy()&&list().getItems().size()==4);
            Question entry=routed.get();fx(()->{controller.close();FXMLLoader l=new FXMLLoader(BankBrowseBehavior.class.getResource("/fxml/quiz-builder.fxml"));root=l.load();root.getStyleClass().add("theme-light");stage.getScene().setRoot(root);QuizBuilderController b=l.getController();controller=b;b.configure(api,()->{},id->{},entry);return null;});await(()->!busy()&&nodes(TextArea.class).stream().anyMatch(a->a.getText().equals(entry.stem())));check(writes.get()==0,"browse and navigation do not write");
            System.out.println("BANK_BROWSE_NATIVE_HTTP_FIXTURE_PASS: scopes, difficulties, catalog/content search, chips, unclassified, 10 options, history, Escape, refresh/loading/empty/error, exact authoring route, 3 sizes. NO DEV/POSTGRES CLAIM.");
        }finally{fx(()->{if(controller!=null)controller.close();if(stage!=null)stage.close();return null;});server.stop(0);Platform.exit();}
    }
    static <T>T fx(Callable<T> c)throws Exception{FutureTask<T> f=new FutureTask<>(c);Platform.runLater(f);return f.get(10,TimeUnit.SECONDS);}
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void await(BooleanSupplier test)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);while(!fx(test::getAsBoolean)){if(System.nanoTime()>end)throw new AssertionError("Timeout");Thread.sleep(30);}}
    static boolean busy(){return nodes(ProgressIndicator.class).stream().anyMatch(Node::isVisible);}
    @SuppressWarnings("unchecked") static ListView<Question> list(){return (ListView<Question>)root.lookup("#bank-browse-results");}
    static TextField search(){return (TextField)root.lookup("#bank-search");}
    static <T extends Node>List<T> nodes(Class<T> type){List<T> all=new ArrayList<>();visit(root,type,all);return all;}
    static <T extends Node>void visit(Node n,Class<T> type,List<T> all){if(type.isInstance(n))all.add(type.cast(n));if(n instanceof Parent p)for(Node c:p.getChildrenUnmodifiable())visit(c,type,all);}
    static void fire(String text)throws Exception{fx(()->{nodes(ButtonBase.class).stream().filter(b->b.getText().equals(text)).reduce((a,b)->b).orElseThrow(()->new AssertionError("Missing button "+text)).fire();return null;});}
    static void capture(String state)throws Exception{
        for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){
            fx(()->{stage.setWidth(size[0]);stage.setHeight(size[1]);return null;});Thread.sleep(160);
            fx(()->{root.applyCss();root.layout();check(stage.isShowing(),"visible native stage");if(state.equals("large-data")&&size[0]==1024)check(((FlowPane)root.lookup("#bank-subjects")).getWidth()<240,"long subject buttons fit panel width");var shot=stage.getScene().snapshot(null);BufferedImage image=new BufferedImage((int)shot.getWidth(),(int)shot.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setRGB(x,y,shot.getPixelReader().getArgb(x,y));Path folder=Path.of("docs/v2/task009a-question-bank/screenshots");Files.createDirectories(folder);ImageIO.write(image,"png",folder.resolve("fixture-"+state+"-"+size[0]+"x"+size[1]+".png").toFile());return null;});
        }
    }
        static String encode(Object value){if(value==null)return "null";if(value instanceof Map<?,?> map){List<String> fields=new ArrayList<>();map.forEach((k,v)->fields.add(encode(k.toString())+":"+encode(v)));return "{"+String.join(",",fields)+"}";}if(value instanceof Iterable<?> values){List<String> list=new ArrayList<>();values.forEach(v->list.add(encode(v)));return "["+String.join(",",list)+"]";}if(value instanceof Number||value instanceof Boolean)return value.toString();return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
}
