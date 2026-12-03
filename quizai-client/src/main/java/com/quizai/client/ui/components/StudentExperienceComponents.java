package com.quizai.client.ui.components;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
public final class StudentExperienceComponents {
 private StudentExperienceComponents(){}
 public static void style(Parent p){p.getStyleClass().addAll("qa-study","student-experience");p.getStylesheets().addAll(StudentExperienceComponents.class.getResource("/css/student-study.css").toExternalForm(),StudentExperienceComponents.class.getResource("/css/student-experience.css").toExternalForm());}
 public static ScrollPane scroll(Node n){ScrollPane s=new ScrollPane(n);s.setFitToWidth(true);s.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);return s;}
 public static HBox row(Node... n){HBox r=new HBox(12,n);r.setAlignment(javafx.geometry.Pos.CENTER_LEFT);return r;}
 public static Region space(){Region s=new Region();HBox.setHgrow(s,Priority.ALWAYS);return s;}
 public static Label badge(String t,String kind){Label l=text(t,"se-badge");l.getStyleClass().add(kind);l.setWrapText(false);l.setMinWidth(Region.USE_PREF_SIZE);return l;}
 public static Dialog<ButtonType> dialog(Node owner,String title,Node content,String cta){Dialog<ButtonType>d=new Dialog<>();d.initOwner(owner.getScene().getWindow());d.setTitle(title);d.setHeaderText(title);d.getDialogPane().getStyleClass().add("theme-light");style(d.getDialogPane());d.getDialogPane().setContent(content);d.getDialogPane().setPrefWidth(Math.min(580,owner.getScene().getWidth()-60));ButtonType yes=new ButtonType(cta,ButtonBar.ButtonData.OK_DONE);d.getDialogPane().getButtonTypes().setAll(new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE),yes);d.getDialogPane().lookupButton(yes).getStyleClass().add("ss-primary");return d;}
 public static boolean confirm(Node owner,String title,String copy,String cta){var d=dialog(owner,title,text(copy,"ss-body"),cta);return d.showAndWait().map(t->t.getButtonData()==ButtonBar.ButtonData.OK_DONE).orElse(false);}
 public static VBox compactHero(String title,String description,String action,Runnable run){VBox box=hero(title,description,action,run);box.widthProperty().addListener((p,o,n)->{boolean narrow=n.doubleValue()<850;box.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("narrow"),narrow);for(Node child:((VBox)((HBox)box.getChildren().getFirst()).getChildren().getFirst()).getChildren())if(child instanceof Button){child.setVisible(!narrow);child.setManaged(!narrow);}});return box;}
 public static GridPane compactKpis(Node... cards){GridPane g=new GridPane();g.setHgap(12);g.setVgap(12);int[] prev={0};Runnable layout=()->{int cols=g.getWidth()>=650?cards.length:2;if(prev[0]==cols)return;prev[0]=cols;g.getChildren().clear();g.getColumnConstraints().clear();for(int i=0;i<cols;i++){ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(100.0/cols);c.setMinWidth(0);g.getColumnConstraints().add(c);}for(int i=0;i<cards.length;i++)g.add(cards[i],i%cols,i/cols);};g.widthProperty().addListener((p,o,n)->layout.run());layout.run();return g;}
 public static GridPane grid(List<? extends Node> cards){GridPane g=new GridPane();g.setHgap(16);g.setVgap(16);int[] prev={0};Runnable arrange=()->{int cols=g.getWidth()>1400?3:g.getWidth()>660?2:1;if(cols==prev[0])return;prev[0]=cols;g.getChildren().clear();g.getColumnConstraints().clear();for(int i=0;i<cols;i++){ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(100.0/cols);c.setMinWidth(0);g.getColumnConstraints().add(c);}for(int i=0;i<cards.size();i++)g.add(cards.get(i),i%cols,i/cols);};g.widthProperty().addListener((p,o,n)->arrange.run());arrange.run();return g;}
}
