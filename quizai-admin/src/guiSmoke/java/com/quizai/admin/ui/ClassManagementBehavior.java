package com.quizai.admin.ui;

import com.quizai.common.api.QuizApiClient;
import com.sun.net.httpserver.*;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.input.*;
import javafx.stage.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Native JavaFX + actual HTTP fixtures. No backend, database or Gemini access. */
public final class ClassManagementBehavior {
    private static final String ID="00000000-0000-0000-0000-000000000002", OWNER="00000000-0000-0000-0000-000000000001";
    private static final String FIRST="0123456789ABCDEF0123456789ABCDEF", NEXT="F".repeat(32);
    private static volatile boolean exists, enabled=true, rejectCreate=true, valid=true;
    private static volatile String name="Fixture class", code=FIRST;
    private static final AtomicInteger creates=new AtomicInteger(),rotations=new AtomicInteger(),verifies=new AtomicInteger();
    private static final AtomicReference<Throwable> fixtureFailure=new AtomicReference<>();
    private static Parent view;
    private static Stage stage;
    private static AutoCloseable controller;

    public static void main(String[] args) throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",ClassManagementBehavior::respond);server.start();
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            QuizApiClient api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");
            api.login("teacher@fixture.invalid","fixture").get(5,TimeUnit.SECONDS);
            open(api);
            await(()->!busy()&&labels(view).contains("Chưa có lớp"),"empty class screen");
            click("+ Tạo lớp");
            fx(()->{dialogField().setText("Cancelled");dialogButton("Hủy").fire();return null;});
            check(creates.get()==0,"Cancel must not create a class");
            click("+ Tạo lớp");
            fx(()->{dialogButton("Tạo lớp").fire();return null;});
            check(creates.get()==0,"Blank input must not send a request");
            fx(()->{dialogField().setText("Fixture class");dialogButton("Tạo lớp").fire();return null;});
            await(()->!busy()&&dialog()!=null&&!dialogButton("Tạo lớp").isDisabled(),"create rejected");
            check(fx(()->dialogField().getText().equals("Fixture class")),"Rejected form must retain input");
            rejectCreate=false;
            fx(()->{dialogButton("Tạo lớp").fire();dialogButton("Tạo lớp").fire();return null;});
            await(()->!busy()&&dialog()==null&&labels(view).contains("Fixture class"),"create ACK");
            check(creates.get()==2,"Double click must send one successful POST after the rejected request");
            fx(()->{setClipboard("sentinel");return null;});
            click("Sao chép mã");
            await(()->!busy()&&FIRST.equals(Clipboard.getSystemClipboard().getString()),"real clipboard after code verification");
            check(verifies.get()==1&&rotations.get()==0,"Copy must verify without rotating");
            click("Đổi tên");
            fx(()->{dialogField().setText("Renamed class");dialogButton("Lưu tên").fire();return null;});
            await(()->!busy()&&dialog()==null&&labels(view).contains("Renamed class"),"rename ACK");
            click("Làm mới");await(()->!busy()&&labels(view).contains("Renamed class"),"persisted rename");
            click("Thành viên");
            await(()->!busy()&&dialog()!=null&&labels(dialog()).contains("student@fixture.invalid"),"members dialog");
            fx(()->{dialogButton("Đóng").fire();return null;});
            fx(()->{((CheckBox)view.lookup("#class-join-toggle")).fire();return null;});
            await(()->!busy()&&labels(view).contains("Đã tắt mã"),"disable ACK");
            check(fx(()->button("Sao chép mã").isDisabled()),"Disabled class code must not be copyable");
            fx(()->{((CheckBox)view.lookup("#class-join-toggle")).fire();return null;});
            await(()->!busy()&&labels(view).contains("Đã bật mã"),"enable ACK");
            click("Sao chép mã");await(()->!busy()&&NEXT.equals(Clipboard.getSystemClipboard().getString()),"new enabled code clipboard");
            click("Tạo mã mới");fx(()->{dialogButton("Hủy").fire();return null;});
            check(rotations.get()==0,"Cancelled rotation must not write");
            click("Tạo mã mới");fx(()->{dialogButton("Tạo mã mới").fire();return null;});
            await(()->!busy()&&dialog()==null&&rotations.get()==1,"explicit rotation ACK");
            valid=false;fx(()->{setClipboard("sentinel");return null;});
            click("Sao chép mã");await(()->!busy()&&dialog()!=null,"stale code confirmation");
            check(fx(()->"sentinel".equals(Clipboard.getSystemClipboard().getString())),"Stale code must never enter clipboard");
            check(rotations.get()==1,"Stale copy must wait for explicit rotation consent");
            fx(()->{dialogButton("Hủy").fire();return null;});
            api.logout().join();api.login("teacher@fixture.invalid","fixture").join();open(api);
            await(()->!busy()&&labels(view).contains("Renamed class"),"new session");
            int before=verifies.get();click("Sao chép mã");await(()->dialog()!=null,"no-code confirmation");
            check(verifies.get()==before&&rotations.get()==1,"New session has no plaintext and must not rotate silently");
            fx(()->{dialogButton("Hủy").fire();return null;});
            for(int[] size:new int[][]{{1024,720},{1280,800}})fx(()->{stage.setWidth(size[0]);stage.setHeight(size[1]);view.applyCss();view.layout();snapshot(size[0],size[1]);return null;});
            check(fixtureFailure.get()==null,"Unexpected fixture request: "+fixtureFailure.get());
            System.out.println("CLASS_MANAGEMENT_NATIVE_FIXTURE_PASS (cancel/validation/error retention/double-click/ACK/rename/members/toggle/clipboard/stale-code/session/1024x720/1280x800)");
        } finally {
            fx(()->{if(controller!=null)controller.close();if(stage!=null)stage.close();return null;});
            server.stop(0);Platform.exit();
        }
    }
    private static void open(QuizApiClient api) throws Exception {
        fx(()->{
            if(controller!=null)controller.close();if(stage!=null)stage.close();
            FXMLLoader loader=new FXMLLoader(ClassManagementBehavior.class.getResource("/fxml/class-management.fxml"));view=loader.load();
            view.getStyleClass().add("theme-light");
            controller=(AutoCloseable)loader.getController();stage=new Stage();Scene scene=new Scene(view,1024,720);
            scene.getStylesheets().add(ClassManagementBehavior.class.getResource("/css/theme.css").toExternalForm());
            stage.setScene(scene);stage.setTitle("TASK-008 class management fixture");stage.show();
            controller.getClass().getMethod("configure",QuizApiClient.class,Runnable.class).invoke(controller,api,(Runnable)()->{throw new AssertionError("Unexpected expiry");});return null;
        });
    }
    private static boolean busy(){Node progress=view.lookup("#progress");return progress!=null&&progress.isVisible();}
    private static Button button(String text){return nodes(view,Button.class).stream().filter(b->b.getText().equals(text)).findFirst().orElseThrow();}
    private static void click(String text) throws Exception {fx(()->{button(text).fire();return null;});}
    private static DialogPane dialog(){return Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElse(null);}
    private static TextField dialogField(){return nodes(dialog(),TextField.class).getFirst();}
    private static Button dialogButton(String text){DialogPane pane=dialog();return pane.getButtonTypes().stream().map(pane::lookupButton).filter(Button.class::isInstance).map(Button.class::cast).filter(b->b.getText().equals(text)).findFirst().orElseThrow();}
    private static String labels(Parent root){return nodes(root,Label.class).stream().map(Label::getText).reduce("",(a,b)->a+" "+b);}
    private static <T extends Node> List<T> nodes(Parent root,Class<T> type){List<T> list=new ArrayList<>();if(type.isInstance(root))list.add(type.cast(root));for(Node n:root.getChildrenUnmodifiable()){if(type.isInstance(n))list.add(type.cast(n));if(n instanceof Parent p)list.addAll(nodes(p,type));}return list;}
    private static void setClipboard(String value){ClipboardContent content=new ClipboardContent();content.putString(value);Clipboard.getSystemClipboard().setContent(content);}
    private static <T> T fx(Callable<T> action) throws Exception {FutureTask<T> task=new FutureTask<>(action);Platform.runLater(task);return task.get(10,TimeUnit.SECONDS);}
    private static void await(BooleanSupplier condition,String name) throws Exception {CompletableFuture<Void> ready=new CompletableFuture<>();fx(()->{long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);new AnimationTimer(){public void handle(long now){try{if(condition.getAsBoolean()){stop();ready.complete(null);}else if(System.nanoTime()>deadline){stop();ready.completeExceptionally(new AssertionError("Timed out: "+name));}}catch(Throwable error){stop();ready.completeExceptionally(error);}}}.start();return null;});ready.get(10,TimeUnit.SECONDS);}
    private static void check(boolean result,String message){if(!result)throw new AssertionError(message);}
    private static void snapshot(int width,int height) throws Exception {WritableImage image=view.snapshot(null,null);BufferedImage output=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<output.getHeight();y++)for(int x=0;x<output.getWidth();x++)output.setRGB(x,y,image.getPixelReader().getArgb(x,y));Path file=Path.of(".gradle/task008/classes-"+width+"x"+height+".png");Files.createDirectories(file.getParent());ImageIO.write(output,"png",file.toFile());}
    private static void respond(HttpExchange e) throws java.io.IOException {
        String path=e.getRequestURI().getPath(),method=e.getRequestMethod(),input=new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8),body="{}";int status=200;
        try {
            if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))body="{\"token\":\"fixture-token\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"user\":{\"id\":\""+OWNER+"\",\"email\":\"teacher@fixture.invalid\",\"role\":\"TEACHER\"}}";
            else if((path.equals("/api/auth/logout")||path.equals("/api/v2/auth/logout")))status=204;
            else if(path.equals("/api/classes")&&method.equals("GET"))body=exists?"["+group(false)+"]":"[]";
            else if(path.equals("/api/classes")&&method.equals("POST")){creates.incrementAndGet();if(rejectCreate)status=422;else{exists=true;body=group(true);}}
            else if(path.equals("/api/classes/"+ID)&&method.equals("PATCH")){check(input.contains("Renamed class"),"Rename payload");name="Renamed class";body=group(false);}
            else if(path.endsWith("/members"))body="[{\"membershipId\":\""+ID+"\",\"studentId\":\""+ID+"\",\"email\":\"student@fixture.invalid\",\"joinedAt\":\"2026-11-18T00:00:00Z\"}]";
            else if(path.endsWith("/join-code/verify")){verifies.incrementAndGet();check(input.contains(code),"Verification must send current code");body="{\"valid\":"+valid+"}";}
            else if(path.endsWith("/join-code/rotate")){rotations.incrementAndGet();code="E".repeat(32);body=group(true);}
            else if(path.endsWith("/join-code")&&method.equals("PUT")){enabled=input.contains("true");code=NEXT;body=group(enabled);}
            else throw new AssertionError(method+" "+path);
        }catch(Throwable error){fixtureFailure.compareAndSet(null,error);status=500;}
        byte[] bytes=body.getBytes(StandardCharsets.UTF_8);e.getResponseHeaders().set("Content-Type","application/json");e.sendResponseHeaders(status,status==204?-1:bytes.length);if(status!=204)e.getResponseBody().write(bytes);e.close();
    }
    private static String group(boolean includeCode){return "{\"id\":\""+ID+"\",\"teacherId\":\""+OWNER+"\",\"name\":\""+name+"\",\"status\":\"ACTIVE\",\"joinEnabled\":"+enabled+",\"joinCode\":"+(includeCode?"\""+code+"\"":"null")+"}";}
}
