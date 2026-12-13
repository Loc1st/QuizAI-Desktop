package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.PublicationDialog;
import com.quizai.common.api.ApiException;
import com.quizai.common.api.ApiModels.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Native fixture only. No PostgreSQL, DEV writes, credentials or provider access. */
public final class PublicationBehavior {
    static Stage stage;static PublicationDialog dialog;
    static final Instant CLOSE=Instant.parse("2026-12-12T03:30:00Z");
    static final Assignment A=new Assignment(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"Kiểm tra chương 3 · Cơ sở dữ liệu",CLOSE.minusSeconds(3600),CLOSE,30,2,"PUBLISHED",null,null,"AFTER_ASSIGNMENT_CLOSE",new ReleaseStatus(CLOSE.plusSeconds(1),"HIDDEN","HIDDEN",false,false,true,true));
    static final AtomicInteger writes=new AtomicInteger(),acks=new AtomicInteger();
    static Map<String,Object> body;
    public static void main(String[] args)throws Exception {
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){
                fx(()->{stage=new Stage();VBox root=new VBox(18,new Label("Tạo và giao bài"),new Label(A.title()),new Label("Lớp CNTT K24 · 30 phút · 2 lượt"),new Label(PublicationDialog.summary(A)),new Button("Xem kết quả"),new Button("Cài đặt công bố"));root.setStyle("-fx-padding:32;-fx-font-family:'Segoe UI';-fx-font-size:16;-fx-background-color:#F7F7FC;");stage.setScene(new Scene(root,size[0],size[1]));stage.show();return null;});
                CompletableFuture<Assignment> pending=new CompletableFuture<>();
                int before=writes.get();
                fx(()->{dialog=editor(pending);dialog.show();snapshot(dialog.getDialogPane().getScene(),"settings",size);((Button)dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).fire();check(writes.get()==before,"Cancel never writes");return null;});
                fx(()->{dialog=editor(pending);dialog.show();choice("score",3);((DatePicker)dialog.getDialogPane().lookup("#results-release-score-date")).setValue(null);save().fire();check(writes.get()==before,"Missing date rejected locally");
                    ((DatePicker)dialog.getDialogPane().lookup("#results-release-score-date")).setValue(LocalDate.of(2098,4,5));
                    spinner("score","hour",11);spinner("score","minute",30);
                    snapshot(dialog.getDialogPane().getScene(),"schedule",size);save().fire();save().fire();
                    check(writes.get()==before+1&&save().isDisabled(),"One pending write, no double submit");
                    check(Objects.equals(body.get("answerReleaseAt"),null),"Independent answers unchanged");
                    check(body.get("scoreReleaseAt").equals(LocalDateTime.of(2098,4,5,11,30).atZone(ZoneId.systemDefault()).toInstant().toString()),"Local schedule converted to Instant");
                    snapshot(dialog.getDialogPane().getScene(),"loading",size);return null;});
                pending.completeExceptionally(new ApiException(409,"Không thể thu hồi nội dung đã công bố."));
                await(()->!save().isDisabled());
                fx(()->{check(((Spinner<?>)dialog.getDialogPane().lookup("#results-release-score-minute")).getValue().equals(30),"Rejected form retained");snapshot(dialog.getDialogPane().getScene(),"conflict",size);((Button)dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).fire();stage.close();return null;});
            }
            fx(()->{stage=new Stage();stage.setScene(new Scene(new StackPane(),1024,720));stage.show();dialog=editor(CompletableFuture.completedFuture(A));dialog.show();choice("score",4);choice("answer",4);Platform.runLater(()->save().fire());return null;});
            await(()->confirm()!=null);int before=writes.get();
            fx(()->{snapshot(confirm().getScene(),"confirm",new int[]{1024,720});((Button)confirm().lookupButton(ButtonType.CANCEL)).fire();return null;});
            check(writes.get()==before,"Cancel confirmation never writes");
            fx(()->{Platform.runLater(()->save().fire());return null;});await(()->confirm()!=null);
            fx(()->{((Button)confirm().lookupButton(ButtonType.OK)).fire();return null;});await(()->!dialog.isShowing());
            check(writes.get()==before+1&&acks.get()==1,"Immediate publish waits for writer ACK");
            check(Boolean.TRUE.equals(body.get("publishScoreNow"))&&Boolean.TRUE.equals(body.get("publishAnswersNow")),"Actual server-clock flags; no fake timestamp");
            AtomicReference<PublicationDialog.Schedule> draft=new AtomicReference<>();
            fx(()->{dialog=PublicationDialog.draft(stage,"Bài mới",CLOSE,new PublicationDialog.Schedule(null,null,"AFTER_ASSIGNMENT_CLOSE"),draft::set);dialog.show();choiceLabel("score","Khi bài kiểm tra kết thúc an toàn");choiceLabel("answer","Khi bài kiểm tra kết thúc an toàn");save().fire();return null;});await(()->draft.get()!=null);
            check(draft.get().score().equals(CLOSE)&&draft.get().answers().equals(CLOSE),"Draft close shortcut uses exact real close time");check(writes.get()==before+1,"Draft settings do not write server");
            draft.set(null);
            fx(()->{dialog=PublicationDialog.draft(stage,"Bài mặc định TASK015",CLOSE.minusSeconds(3600),CLOSE,new PublicationDialog.Schedule(null,null,"AFTER_ASSIGNMENT_CLOSE"),draft::set);dialog.show();
                check(dialog.scoreTiming().equals("OPEN")&&dialog.answerTiming().equals("CLOSE"),"New draft defaults to score after submit, answers at close");
                choiceLabel("score","Giảng viên công bố thủ công");choiceLabel("answer","Giảng viên công bố thủ công");
                var defaults=dialog.getDialogPane().getButtonTypes().stream().filter(b->b.getButtonData()==ButtonBar.ButtonData.LEFT).findFirst().orElseThrow();((Button)dialog.getDialogPane().lookupButton(defaults)).fire();
                check(draft.get()==null&&dialog.scoreTiming().equals("OPEN")&&dialog.answerTiming().equals("CLOSE"),"Reset changes draft only, never writes");save().fire();return null;});await(()->draft.get()!=null);
            check(draft.get().score().equals(CLOSE.minusSeconds(3600))&&draft.get().answers().equals(CLOSE),"Default maps to actual opening and closing instants");
            check(writes.get()==before+1,"New default does not write assignment before confirmation");
            System.out.println("TASK012_NATIVE_PUBLICATION_PASS: 3 sizes; cancel; validation; scheduled UTC; pending/double-submit; 409 retains draft; confirmation cancel/ACK; immediate server-clock flags; draft-only close shortcut. FIXTURE ONLY.");
        }finally{fx(()->{if(dialog!=null)dialog.dispose();if(stage!=null)stage.close();return null;});Platform.exit();}
    }
    static PublicationDialog editor(CompletableFuture<Assignment> pending){return new PublicationDialog(stage,A,"CNTT K24",value->{writes.incrementAndGet();body=value;return pending;},value->acks.incrementAndGet(),()->{throw new AssertionError("unexpected expiry");},v->{},()->{});}
    static void choice(String key,int index){((ComboBox<?>)dialog.getDialogPane().lookup("#results-release-"+key+"-choice")).getSelectionModel().select(index);}
    static void choiceLabel(String key,String label){ComboBox<?> control=(ComboBox<?>)dialog.getDialogPane().lookup("#results-release-"+key+"-choice");for(int index=0;index<control.getItems().size();index++)if(control.getItems().get(index).toString().equals(label)){control.getSelectionModel().select(index);return;}throw new AssertionError("Missing choice "+label);}
    @SuppressWarnings("unchecked") static void spinner(String key,String unit,int value){((Spinner<Integer>)dialog.getDialogPane().lookup("#results-release-"+key+"-"+unit)).getValueFactory().setValue(value);}
    static Button save(){return (Button)dialog.getDialogPane().lookup("#publication-save");}
    static DialogPane confirm(){return Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).filter(p->p!=dialog.getDialogPane()).findFirst().orElse(null);}
    static void snapshot(Scene scene,String state,int[] size)throws Exception {scene.getRoot().applyCss();scene.getRoot().layout();var image=scene.snapshot(null);BufferedImage b=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)b.setRGB(x,y,image.getPixelReader().getArgb(x,y));Path p=Path.of("build/task015/publication/"+state+"-"+size[0]+"x"+size[1]+".png");Files.createDirectories(p.getParent());ImageIO.write(b,"png",p.toFile());}
    static <T>T fx(Callable<T> action)throws Exception {FutureTask<T> f=new FutureTask<>(action);Platform.runLater(f);return f.get(15,TimeUnit.SECONDS);}
    static void await(BooleanSupplier condition)throws Exception {long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);while(System.nanoTime()<end){if(fx(condition::getAsBoolean))return;Thread.sleep(25);}throw new AssertionError("Native wait timed out");}
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
