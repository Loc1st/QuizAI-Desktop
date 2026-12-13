package com.quizai.admin.ui;
import com.quizai.admin.ui.components.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.time.*;
import java.util.concurrent.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/** Native scheduling controls only; no backend, database or Gemini acceptance claim. */
public final class SchedulingBehavior {
    static <T>T fx(Callable<T> run)throws Exception{FutureTask<T> task=new FutureTask<>(run);Platform.runLater(task);return task.get(15,TimeUnit.SECONDS);}
    static void check(boolean value){if(!value)throw new AssertionError("Scheduling native assertion");}
    static void shot(Scene scene,String name)throws Exception{var im=scene.snapshot(null);BufferedImage out=new BufferedImage((int)im.getWidth(),(int)im.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<out.getHeight();y++)for(int x=0;x<out.getWidth();x++)out.setRGB(x,y,im.getPixelReader().getArgb(x,y));Path path=Path.of("build/task015/controls",name+".png");Files.createDirectories(path.getParent());ImageIO.write(out,"png",path.toFile());}
    public static void main(String[] args)throws Exception{Platform.startup(()->Platform.setImplicitExit(false));try{fx(()->{
        Stage stage=new Stage();TextField open=new TextField("2030-01-01 08:00"),close=new TextField();Spinner<Integer> duration=new Spinner<>(1,1440,20),attempts=new Spinner<>(1,100,1);
        var schedule=new AssignmentSchedule(new Label("Ngày giờ mở tùy chỉnh"),new Label("Ngày giờ đóng cố định"),open,close,duration,attempts);check(close.getText().contains("09:00"));schedule.interval.getValueFactory().setValue(120);check(close.getText().contains("10:00"));schedule.relative.setSelected(false);open.setText("2030-01-01 09:00");check(close.getText().contains("10:00"));
        java.util.concurrent.atomic.AtomicReference<LocalTime> selected=new java.util.concurrent.atomic.AtomicReference<>(LocalTime.of(8,0));Button clock=TimePicker.button(selected::get,selected::set);VBox root=new VBox(16,new Label("Thiết lập bài giao · NATIVE FIXTURE"),schedule,clock);root.setStyle("-fx-padding:24;");root.getStyleClass().add("qa-design");root.getStylesheets().add(SchedulingBehavior.class.getResource("/css/quizai-design.css").toExternalForm());stage.setScene(new Scene(root));stage.show();
        for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){stage.setWidth(size[0]);stage.setHeight(size[1]);root.applyCss();root.layout();shot(stage.getScene(),"schedule-"+size[0]+"x"+size[1]);}
        Platform.runLater(()->{try{DialogPane pane=(DialogPane)Window.getWindows().stream().filter(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane).findFirst().orElseThrow().getScene().getRoot();shot(pane.getScene(),"clock-popup");((Button)pane.lookupButton(ButtonType.CANCEL)).fire();}catch(Exception e){throw new RuntimeException(e);}});clock.fire();check(selected.get().equals(LocalTime.of(8,0)));
        Platform.runLater(()->{try{DialogPane pane=(DialogPane)Window.getWindows().stream().filter(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane).findFirst().orElseThrow().getScene().getRoot();pane.applyCss();for(Node node:pane.lookupAll(".spinner")){@SuppressWarnings("unchecked") Spinner<Integer> value=(Spinner<Integer>)node;value.getValueFactory().setValue(value.getAccessibleText().startsWith("Giờ")?13:37);}shot(pane.getScene(),"clock-exact-minute");((Button)pane.lookupButton(ButtonType.OK)).fire();}catch(Exception e){throw new RuntimeException(e);}});clock.fire();check(selected.get().equals(LocalTime.of(13,37)));
        stage.setWidth(1024);stage.setHeight(720);stage.setX(0);stage.setY(0);Toast.show(root,"Không thể giao bài. Lớp học chưa có sinh viên.",Toast.Kind.ERROR);PopupWindow popup=(PopupWindow)Window.getWindows().stream().filter(w->w.isShowing()&&w instanceof PopupWindow).findFirst().orElseThrow();check(Math.abs(popup.getX()+popup.getWidth()+24-stage.getX()-stage.getWidth())<3);shot(popup.getScene(),"error-toast");popup.hide();Toast.show(root,"Bài kiểm tra đã được giao. NATIVE COMPONENT FIXTURE.",Toast.Kind.SUCCESS);PopupWindow success=(PopupWindow)Window.getWindows().stream().filter(w->w.isShowing()&&w instanceof PopupWindow).findFirst().orElseThrow();shot(success.getScene(),"success-toast");success.hide();DatePicker calendar=new DatePicker(LocalDate.of(2030,1,1));calendar.setEditable(false);root.getChildren().add(calendar);root.applyCss();root.layout();calendar.show();PopupWindow dates=(PopupWindow)Window.getWindows().stream().filter(w->w.isShowing()&&w instanceof PopupWindow).findFirst().orElseThrow();dates.getScene().getRoot().applyCss();dates.getScene().getRoot().layout();shot(dates.getScene(),"calendar-popup");calendar.hide();stage.close();return null;
    });System.out.println("TASK015_NATIVE_CONTROLS_PASS: relative/fixed schedule, presets, cancel clock, top-right toast; three sizes; no database claim");}finally{Platform.exit();}}
}
