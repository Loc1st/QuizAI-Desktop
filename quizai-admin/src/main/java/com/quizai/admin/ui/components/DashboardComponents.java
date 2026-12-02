package com.quizai.admin.ui.components;
import com.quizai.admin.ui.navigation.Screen;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import java.util.function.Consumer;
import static com.quizai.admin.ui.components.AnalyticsComponents.*;

/** Overview vocabulary, native vector artwork and keyboard-operable actions. */
public final class DashboardComponents {
 private DashboardComponents(){}
 public static VBox section(String title,String icon,Node... children){
  HBox heading=new HBox(10,icon(icon),label(title,"qa-section-title"));heading.setAlignment(Pos.CENTER_LEFT);
  VBox panel=new VBox(12,heading);panel.getChildren().addAll(children);panel.setMinWidth(0);panel.getStyleClass().add("analytics-panel");return panel;
 }
 public static HBox task(String title,String note,String count,String kind,String color,Runnable action){
  VBox text=new VBox(3,label(title,"dashboard-row-title"),label(note,"qa-secondary"));text.setMinWidth(0);text.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(text,Priority.ALWAYS);
  Label value=label(count,"dashboard-task-count");value.setMinWidth(28);value.setStyle("-fx-text-fill:"+color+";");
  Button go=button("Xem",action);go.setGraphic(icon("arrow"));go.setAccessibleText("Xem "+title);go.setMinWidth(80);
  HBox row=new HBox(12,icon(kind),text,value,go);row.setAlignment(Pos.CENTER_LEFT);row.getStyleClass().add("dashboard-task-row");return row;
 }
 public static VBox hero(Consumer<Screen> navigate){
  Label heading=label("Xin chào, giảng viên!","dashboard-hero-title");
  Label body=label("Một không gian để chuẩn bị bài giảng, kết nối lớp học và theo dõi tiến bộ của sinh viên.","dashboard-hero-copy");body.setMaxWidth(610);
  Button quiz=primary("Tạo bộ đề",()->navigate.accept(Screen.QUIZZES));quiz.setGraphic(icon("layers"));
  Button assign=button("Giao bài",()->navigate.accept(Screen.ASSIGN));assign.setGraphic(icon("arrow"));
  Button classes=button("Quản lý lớp",()->navigate.accept(Screen.CLASSES));classes.setGraphic(icon("users"));
  FlowPane actions=new FlowPane(10,8,quiz,assign,classes);VBox text=new VBox(10,heading,body,actions);text.setMinWidth(0);HBox.setHgrow(text,Priority.ALWAYS);
  Artwork art=new Artwork();HBox row=new HBox(12,text,art);row.setAlignment(Pos.CENTER_LEFT);
  row.setMinHeight(Region.USE_PREF_SIZE);row.setMaxHeight(Region.USE_PREF_SIZE);VBox hero=new VBox(row);hero.setMinHeight(Region.USE_PREF_SIZE);hero.getStyleClass().add("dashboard-hero");hero.widthProperty().addListener((p,o,n)->{boolean show=n.doubleValue()>840;art.setVisible(show);art.setManaged(show);hero.setPrefHeight(show?204:154);hero.setMinHeight(show?204:154);});return hero;
 }
 public static Button shortcut(String title,String description,String kind,Runnable action){
  VBox text=new VBox(4,label(title,"dashboard-row-title"),label(description,"qa-secondary"));text.setMinWidth(0);
  HBox graphic=new HBox(12,icon(kind),text);graphic.setAlignment(Pos.CENTER_LEFT);Button b=button("",action);b.setGraphic(graphic);b.getStyleClass().add("dashboard-shortcut");b.setMaxWidth(Double.MAX_VALUE);b.setMinWidth(0);b.setAccessibleText(title+". "+description);return b;
 }
 public static final class KpiRow extends GridPane {
  private Node[] cards=new Node[0];private int columns;
  public KpiRow(){setHgap(16);setVgap(12);setMinHeight(USE_PREF_SIZE);widthProperty().addListener((p,o,n)->arrange());}
  public void setCards(Node... values){cards=values;columns=0;arrange();}
  private void arrange(){int next=getWidth()>=850?4:2;if(columns==next)return;columns=next;setPrefHeight(next==4?126:264);getChildren().clear();getColumnConstraints().clear();
   for(int i=0;i<columns;i++){ColumnConstraints col=new ColumnConstraints();col.setPercentWidth(100.0/columns);col.setMinWidth(0);col.setHgrow(Priority.ALWAYS);getColumnConstraints().add(col);}
   for(int i=0;i<cards.length;i++)add(cards[i],i%columns,i/columns);
  }
 }
 /** Authored flat vector illustration. No downloaded artwork or external asset rights. */
 private static final class Artwork extends Region {
  final Canvas canvas=new Canvas(300,164);
  Artwork(){getChildren().add(canvas);setMinSize(240,164);setPrefSize(300,164);setMaxSize(300,164);setMouseTransparent(true);}
  @Override protected void layoutChildren(){
   var g=canvas.getGraphicsContext2D();g.clearRect(0,0,300,164);
   g.setFill(Color.web("#DFD5FF"));g.fillOval(35,8,245,152);
   g.setFill(Color.web("#E9AA49"));g.fillRoundRect(4,127,105,24,8,8);g.setFill(Color.web("#FFF5DF"));g.fillRoundRect(12,132,95,12,4,4);
   g.setFill(Color.web("#9474ED"));g.fillRoundRect(15,104,96,23,8,8);g.setFill(Color.web("#F7F3FF"));g.fillRoundRect(22,110,84,10,4,4);
   g.setFill(Color.web("#5930C9"));g.fillRoundRect(83,14,177,132,14,14);g.setFill(Color.web("#FFFFFF"));g.fillRoundRect(92,23,159,112,8,8);
   g.setFill(Color.web("#7047EB"));g.fillRoundRect(105,34,21,21,6,6);g.setFill(Color.WHITE);g.setFont(javafx.scene.text.Font.font("Segoe UI",javafx.scene.text.FontWeight.BOLD,16));g.fillText("Q",109,50);
   g.setFill(Color.web("#19162D"));g.setFont(javafx.scene.text.Font.font("Segoe UI",javafx.scene.text.FontWeight.BOLD,15));g.fillText("QuizAI",133,50);
   for(int i=0;i<3;i++){double y=67+i*19;g.setFill(Color.web(i==2?"#EDE7FF":"#E6F5E8"));g.fillRoundRect(105,y,16,15,4,4);g.setStroke(Color.web(i==2?"#7047EB":"#237A35"));g.setLineWidth(2);g.strokePolyline(new double[]{109,112,117},new double[]{y+7,y+10,y+4},3);g.setFill(Color.web("#E2E0EB"));g.fillRoundRect(130,y+2,96-i*13,5,3,3);g.setFill(Color.web("#F2EFFB"));g.fillRoundRect(130,y+10,70-i*9,4,3,3);}
   g.setFill(Color.web("#9474ED"));g.fillPolygon(new double[]{70,268,284,55},new double[]{144,144,156,156},4);g.setFill(Color.web("#7047EB"));g.fillRoundRect(143,146,55,4,3,3);
   g.setStroke(Color.web("#36B78B"));g.setLineWidth(3);g.strokeLine(280,132,280,57);
   g.setFill(Color.web("#36B78B"));g.fillOval(281,61,13,29);g.fillOval(265,75,14,30);g.setFill(Color.web("#79D3B4"));g.fillOval(281,91,14,25);
   g.setFill(Color.web("#B8A4F0"));g.fillRoundRect(267,124,29,30,6,6);
  }
 }
}
