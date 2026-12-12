package com.quizai.client.ui;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
public final class AccountVisual {
 public static void main(String[] args)throws Exception{CountDownLatch done=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();Platform.startup(()->{Platform.setImplicitExit(false);try{for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){FXMLLoader l=new FXMLLoader(AccountVisual.class.getResource("/fxml/shell.fxml"));Parent r=l.load();Stage stage=new Stage();Scene s=new Scene(r,size[0],size[1]);s.getStylesheets().add(AccountVisual.class.getResource("/css/theme.css").toExternalForm());stage.setScene(s);stage.show();r.applyCss();r.layout();capture(s,"login",size);if("after".equals(System.getProperty("account.phase"))){((Button)r.lookup("#auth-submit")).fire();capture(s,"validation-error",size);}CheckBox c=(CheckBox)r.lookup(".check-box");if(c!=null)c.setSelected(true);else {Button b=(Button)r.lookup("#auth-mode");b.fire();}r.applyCss();r.layout();capture(s,"register",size);stage.close();}System.out.println("ACCOUNT_NATIVE_VISUAL_PASS");}catch(Throwable t){error.set(t);}finally{done.countDown();Platform.exit();}});if(!done.await(40,TimeUnit.SECONDS))throw new AssertionError("timeout");if(error.get()!=null)throw new AssertionError(error.get());System.exit(0);}
 static void capture(Scene s,String state,int[] size)throws Exception{var im=s.snapshot(null);BufferedImage b=new BufferedImage((int)im.getWidth(),(int)im.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)b.setRGB(x,y,im.getPixelReader().getArgb(x,y));Path p=Path.of("docs/v2/task011-account-identity/"+System.getProperty("account.phase","before")+"/client-"+state+"-"+size[0]+"x"+size[1]+".png");Files.createDirectories(p.getParent());ImageIO.write(b,"png",p.toFile());}
}