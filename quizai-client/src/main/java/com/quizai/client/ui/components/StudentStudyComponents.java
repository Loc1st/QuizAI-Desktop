package com.quizai.client.ui.components;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import java.util.*;

public final class StudentStudyComponents {
    private StudentStudyComponents(){}
    public static final String PURPLE="#7047EB",BLUE="#568FE9",GREEN="#36B78B",AMBER="#E9AA49",ROSE="#E76B81",CYAN="#32B9C5",NEUTRAL="#D6DAE6";
    public static Label text(String value,String css) {
        Label l=new Label(value);
        l.setWrapText(true);
        l.setMinWidth(0);
        l.getStyleClass().add(css);
        return l;
    }

    public static LineIcon icon(String kind) {
        LineIcon i=new LineIcon();
        i.setKind(kind);
        return i;
    }

    public static Button button(String title,Runnable action) {
        Button b=new Button(title);
        b.getStyleClass().add("ss-button");
        b.setOnAction(e->action.run());
        return b;
    }

    public static Button primary(String title,Runnable action) {
        Button b=button(title,action);
        b.getStyleClass().add("ss-primary");
        return b;
    }

    public static VBox panel(String title,Node... content) {
        VBox b=new VBox(12,text(title,"ss-section"));
        b.getChildren().addAll(content);
        b.setMinWidth(0);
        b.getStyleClass().add("ss-panel");
        return b;
    }

    public static VBox empty(String title,String description,Runnable action,String cta) {
        Label glyph=text("","ss-icon-tile");
        glyph.setGraphic(icon("book"));
        VBox b=new VBox(12,glyph,text(title,"ss-section"),text(description,"ss-muted"),primary(cta,action));
        b.setAlignment(Pos.CENTER);
        b.getStyleClass().add("ss-empty");
        return b;
    }

    public static HBox loading(String title) {
        ProgressIndicator p=new ProgressIndicator();
        p.setMaxSize(22,22);
        HBox box=new HBox(10,p,text(title,"ss-muted"));
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    public static VBox kpi(String title,String value,String note,String color,String kind,String id) {
        Label n=text(value,"ss-kpi-value");
        n.setId(id);
        if(value.startsWith("Chưa"))n.getStyleClass().add("ss-kpi-empty");
        Label glyph=text("","ss-icon-tile");
        glyph.setGraphic(icon(kind));
        glyph.setStyle("-fx-background-color:"+color+"18;");
        Label caption=text(title,"ss-muted");
        caption.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caption,Priority.ALWAYS);
        HBox head=new HBox(8,caption,glyph);
        head.setAlignment(Pos.CENTER_LEFT);
        VBox b=new VBox(6,head,n,text(note,"ss-note"));
        b.getStyleClass().addAll("ss-panel","ss-kpi");
        b.setMinWidth(0);
        return b;
    }

    public static GridPane kpis(Node... cards) {
        GridPane g=new GridPane();
        g.setHgap(16);
        g.setVgap(12);
        int[] count= {
            0
        };
        Runnable layout=()-> {
            int n=g.getWidth()>=850?cards.length:Math.min(2,cards.length);
            if(n==count[0])return;
            count[0]=n;
            g.getChildren().clear();
            g.getColumnConstraints().clear();
            for(int i=0;i<n;i++) {
                ColumnConstraints col=new ColumnConstraints();
                col.setPercentWidth(100.0/n);
                col.setMinWidth(0);
                g.getColumnConstraints().add(col);
            }
            for(int i=0;i<cards.length;i++)g.add(cards[i],i%n,i/n);
        };
        g.widthProperty().addListener((p,o,n)->layout.run());
        layout.run();
        return g;
    }

    public record Slice(String label,long count,String color){}
    public static VBox donut(String title,List<Slice> slices,String center) {
        long total=slices.stream().mapToLong(Slice::count).sum();
        if(total==0)return panel(title,text("Chưa có dữ liệu","ss-muted"));
        StackPane ring=new StackPane();
        ring.setMinSize(174,174);
        ring.setPrefSize(174,174);
        ring.setMaxSize(174,174);
        Pane shapes=new Pane();
        shapes.setMinSize(174,174);
        shapes.setMaxSize(174,174);
        Circle track=new Circle(87,87,63,Color.TRANSPARENT);
        track.setStroke(Color.web(NEUTRAL));
        track.setStrokeWidth(20);
        shapes.getChildren().add(track);
        double start=90;
        VBox keys=new VBox(10);
        for(Slice s:slices) {
            if(s.count()>0) {
                Arc arc=new Arc(87,87,63,63,start,-360.0*s.count()/total);
                arc.setFill(Color.TRANSPARENT);
                arc.setStroke(Color.web(s.color()));
                arc.setStrokeWidth(20);
                arc.setStrokeLineCap(StrokeLineCap.BUTT);
                Tooltip.install(arc,new Tooltip(s.label()+": "+s.count()));
                shapes.getChildren().add(arc);
                start-=360.0*s.count()/total;
            }
            Label key=text(s.label()+"  "+s.count(),"ss-body");
            key.setGraphic(new Circle(5,Color.web(s.color())));
            keys.getChildren().add(key);
        }
        ring.getChildren().addAll(shapes,text(center,"ss-ring-value"));
        return panel(title,new Pair(ring,keys,420,.48));
    }

    public static HBox miniResult(long correct,long total,String center) {
        StackPane ring=new StackPane();
        ring.setMinSize(112,112);
        ring.setMaxSize(112,112);
        Pane shapes=new Pane();
        shapes.setMinSize(112,112);
        shapes.setMaxSize(112,112);
        double angle=total==0?0:360.0*correct/total;
        Circle track=new Circle(56,56,42,Color.TRANSPARENT);
        track.setStroke(Color.web(ROSE));
        track.setStrokeWidth(14);
        shapes.getChildren().add(track);
        if(total>0&&correct>0) {
            Arc a=new Arc(56,56,42,42,90,-angle);
            a.setFill(Color.TRANSPARENT);
            a.setStroke(Color.web(GREEN));
            a.setStrokeWidth(14);
            shapes.getChildren().add(a);
        }
        Label n=text(center,"ss-section");
        ring.getChildren().setAll(shapes,n);
        VBox legend=new VBox(8,text("Đúng: "+correct,"ss-body"),text("Còn lại: "+(total-correct),"ss-body"));
        HBox box=new HBox(14,ring,legend);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setMinWidth(0);
        return box;
    }

    public static VBox hero(String title,String description,String cta,Runnable action) {
        VBox copy=new VBox(10,text(title,"ss-hero-title"),text(description,"ss-hero-copy"),primary(cta,action));
        copy.setMinWidth(0);
        HBox.setHgrow(copy,Priority.ALWAYS);
        Canvas art=new Canvas(240,126);
        var g=art.getGraphicsContext2D();
        g.setFill(Color.web("#DBD1FC"));
        g.fillOval(5,4,225,120);
        g.setFill(Color.web(PURPLE));
        g.fillRoundRect(40,8,144,107,12,12);
        g.setFill(Color.WHITE);
        g.fillRoundRect(49,17,126,89,7,7);
        g.setFill(Color.web(CYAN));
        g.fillRoundRect(18,91,78,25,7,7);
        g.setFill(Color.web(AMBER));
        g.fillRoundRect(11,113,98,10,4,4);
        for(int i=0;i<3;i++) {
            g.setFill(Color.web(i==2?"#EDE7FF":"#E6F5E8"));
            g.fillRoundRect(62,31+i*23,16,16,4,4);
            g.setStroke(Color.web(i==2?PURPLE:GREEN));
            g.setLineWidth(2);
            g.strokePolyline(new double[] {
                66,69,75
            },new double[] {
                39+i*23,42+i*23,34+i*23
            },3);
            g.setFill(Color.web("#D6DAE6"));
            g.fillRoundRect(88,34+i*23,65-i*8,5,3,3);
        }
        g.setFill(Color.web(AMBER));
        g.fillOval(197,17,14,14);
        g.setFill(Color.web(CYAN));
        g.fillOval(198,72,22,22);
        HBox row=new HBox(20,copy,art);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox h=new VBox(row);
        h.getStyleClass().add("ss-hero");
        h.widthProperty().addListener((p,o,n)-> {
            art.setVisible(n.doubleValue()>800);
            art.setManaged(n.doubleValue()>800);
        });
        return h;
    }
    public static final class Pair extends VBox {
        final Region a,b;
        final HBox row=new HBox(16);
        final double cut,share;
        Boolean wide;
        public Pair(Region a,Region b,double cut,double share) {
            super(16);
            this.a=a;
            this.b=b;
            this.cut=cut;
            this.share=share;
            setMinWidth(0);
            a.setMinWidth(0);
            b.setMinWidth(0);
            row.setFillHeight(false);
            widthProperty().addListener((p,o,n)->arrange());
            arrange();
        }
        void arrange() {
            boolean next=getWidth()>=cut;
            if(Objects.equals(wide,next))return;
            wide=next;
            getChildren().clear();
            row.getChildren().clear();
            a.prefWidthProperty().unbind();
            b.prefWidthProperty().unbind();
            a.setMaxWidth(Double.MAX_VALUE);
            b.setMaxWidth(Double.MAX_VALUE);
            if(next) {
                a.prefWidthProperty().bind(widthProperty().subtract(16).multiply(share));
                b.prefWidthProperty().bind(widthProperty().subtract(16).multiply(1-share));
                row.getChildren().setAll(a,b);
                getChildren().add(row);
            }
            else {
                a.setPrefWidth(USE_COMPUTED_SIZE);
                b.setPrefWidth(USE_COMPUTED_SIZE);
                getChildren().setAll(a,b);
            }
        }
    }
}
