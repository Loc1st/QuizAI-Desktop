package com.quizai.client.ui.components;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import com.quizai.client.ui.controllers.StudentStudyModel;
import java.util.*;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
public final class StudentOverviewComponents {
 private StudentOverviewComponents(){}
 public static Canvas illustration(){Canvas c=new Canvas(310,156);var g=c.getGraphicsContext2D();g.setFill(Color.web("#DED3FF"));g.fillOval(18,8,270,140);
  g.setFill(Color.web("#5536AA"));g.fillRoundRect(76,13,178,118,12,12);g.setFill(Color.WHITE);g.fillRoundRect(85,23,160,96,6,6);
  g.setFill(Color.web("#7047EB"));g.fillRoundRect(98,34,24,22,6,6);g.setFill(Color.WHITE);g.setFont(javafx.scene.text.Font.font("Segoe UI",javafx.scene.text.FontWeight.BOLD,17));g.fillText("Q",103,51);
  g.setFill(Color.web("#D6DAE6"));g.fillRoundRect(134,39,80,6,3,3);g.fillRoundRect(134,50,60,4,2,2);
  for(int i=0;i<3;i++){g.setFill(Color.web(i==2?"#EDE7FF":"#E6F5E8"));g.fillRoundRect(99,66+i*15,13,11,3,3);g.setStroke(Color.web(i==2?PURPLE:GREEN));g.setLineWidth(1.7);g.strokePolyline(new double[]{102,105,109},new double[]{71+i*15,74+i*15,68+i*15},3);g.setFill(Color.web("#E2E0EB"));g.fillRoundRect(120,69+i*15,88-i*13,4,2,2);}
  g.setFill(Color.web("#9474ED"));g.fillPolygon(new double[]{66,266,288,47},new double[]{131,131,143,143},4);g.setFill(Color.web("#7047EB"));g.fillRoundRect(126,132,77,4,2,2);
  g.setFill(Color.web("#E9AA49"));g.fillRoundRect(9,119,65,17,4,4);g.setFill(Color.web("#FFF6E6"));g.fillRect(16,123,53,8);g.setFill(Color.web("#568FE9"));g.fillRoundRect(15,101,57,16,4,4);g.setFill(Color.web("#E4EEFF"));g.fillRect(22,105,45,7);
  g.setFill(Color.web("#32B9C5"));g.fillOval(267,74,21,21);g.setStroke(Color.web("#7047EB"));g.setLineWidth(3);g.strokeLine(44,31,44,49);g.strokeLine(35,40,53,40);g.setFill(Color.web("#E9AA49"));g.fillOval(269,26,12,12);return c;}
 public static VBox activity(List<StudentStudyModel.Day> days){CategoryAxis x=new CategoryAxis();NumberAxis y=new NumberAxis();long max=days.stream().mapToLong(StudentStudyModel.Day::count).max().orElse(0);y.setAutoRanging(false);y.setLowerBound(0);y.setUpperBound(Math.max(1,max+1));y.setTickUnit(Math.max(1,Math.ceil(max/4.0)));y.setMinorTickVisible(false);y.setLabel("Lượt hoàn thành đã tải");BarChart<String,Number> chart=new BarChart<>(x,y);chart.setId("overview-activity-chart");chart.setAnimated(false);chart.setLegendVisible(false);chart.setPrefHeight(215);chart.setMinHeight(215);chart.setMaxHeight(215);chart.setCategoryGap(30);XYChart.Series<String,Number> series=new XYChart.Series<>();for(var day:days){var d=new XYChart.Data<String,Number>(day.date().getDayOfMonth()+"/"+day.date().getMonthValue(),day.count());d.nodeProperty().addListener((p,o,n)->{if(n!=null){n.setStyle("-fx-bar-fill:"+PURPLE+";");Tooltip.install(n,new Tooltip(day.date()+": "+day.count()+" lượt hoàn thành đã tải"));}});series.getData().add(d);}chart.getData().add(series);chart.setAccessibleText(days.stream().map(d->d.date()+": "+d.count()).reduce("Lượt hoàn thành trong lịch sử đã tải",(a,b)->a+"; "+b));return new VBox(8,chart,text("Theo ngày hoàn thành · "+java.time.ZoneId.systemDefault()+". Giới hạn 50 lượt; ngày không có cột không chứng minh không học.","ss-note"));}
 /** Reparents existing panels only; width changes cause neither reads nor writes. */
 public static final class Panels extends GridPane {
  private final Region[] panels;private Boolean wide;
  public Panels(Region... p){panels=p;setHgap(16);setVgap(16);setMinWidth(0);for(var n:p){n.setMinWidth(0);n.setMaxWidth(Double.MAX_VALUE);}widthProperty().addListener((v,o,n)->arrange());arrange();}
  private void arrange(){boolean next=getWidth()>=900;if(Objects.equals(next,wide))return;wide=next;getChildren().clear();getColumnConstraints().clear();if(next){for(double width:new double[]{61,39}){ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(width);c.setMinWidth(0);getColumnConstraints().add(c);}for(int i=0;i<panels.length;i++)add(panels[i],i%2,i/2);}else{ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(100);c.setMinWidth(0);getColumnConstraints().add(c);for(int i=0;i<panels.length;i++)add(panels[i],0,i);}javafx.application.Platform.runLater(()->{if(getParent()!=null)getParent().requestLayout();});}
 }
}
