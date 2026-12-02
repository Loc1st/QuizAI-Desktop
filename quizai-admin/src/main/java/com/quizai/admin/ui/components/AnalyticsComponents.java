package com.quizai.admin.ui.components;

import com.quizai.admin.ui.controllers.TeacherAnalyticsModel;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import java.math.BigDecimal;
import java.util.*;

/** Native, opt-in V1 data visualization components. Values are supplied by REST-derived models. */
public final class AnalyticsComponents {
    private AnalyticsComponents() {}
    public static final String PURPLE="#7047EB",BLUE="#568FE9",GREEN="#36B78B",AMBER="#E9AA49",
            ROSE="#E76B81",CYAN="#32B9C5",LIGHT_PURPLE="#9474ED",NEUTRAL="#D6DAE6",LIGHT_ROSE="#F19AA9";
    public static final List<String> COLORS=List.of(PURPLE,BLUE,GREEN,AMBER,ROSE,CYAN,LIGHT_PURPLE,LIGHT_ROSE);
    public record Slice(String name,long value,String color) {}

    public static Label label(String text,String style){
        Label label=new Label(text);label.setWrapText(true);label.setMinWidth(0);label.getStyleClass().add(style);return label;
    }
    public static Button button(String text,Runnable action){
        Button button=new Button(text);button.getStyleClass().add("qa-button");button.setOnAction(e->action.run());return button;
    }
    public static Button primary(String text,Runnable action){Button b=button(text,action);b.getStyleClass().add("qa-primary");return b;}
    public static LineIcon icon(String kind){LineIcon icon=new LineIcon();icon.setKind(kind);return icon;}
    public static VBox panel(String title,String description,Node content){
        VBox box=new VBox(8,label(title,"qa-section-title"));box.setMinWidth(0);
        if(description!=null&&!description.isBlank())box.getChildren().add(label(description,"qa-secondary"));
        box.getChildren().add(content);box.getStyleClass().add("analytics-panel");return box;
    }
    public static VBox empty(String title,String description){
        LineIcon icon=icon("chart");icon.setScaleX(1.8);icon.setScaleY(1.8);
        StackPane tile=new StackPane(new javafx.scene.Group(icon));tile.setMinSize(64,64);tile.setMaxSize(64,64);tile.getStyleClass().add("analytics-icon-tile");
        Label heading=label(title,"qa-section-title"),body=label(description,"qa-secondary");
        heading.setAlignment(Pos.CENTER);body.setAlignment(Pos.CENTER);body.setMaxWidth(520);
        VBox box=new VBox(12,tile,heading,body);box.setAlignment(Pos.CENTER);box.getStyleClass().add("analytics-empty");return box;
    }
    public static VBox kpi(String title,String value,String note,String color,String kind,String id){
        LineIcon glyph=icon(kind);glyph.getChildren().getFirst().setStyle("-fx-stroke:"+color+";");
        StackPane tile=new StackPane(glyph);tile.setMinSize(36,36);tile.setMaxSize(36,36);
        tile.setStyle("-fx-background-color:"+tint(color)+";-fx-background-radius:8;");
        Label caption=label(title,"qa-secondary");HBox.setHgrow(caption,Priority.ALWAYS);caption.setMaxWidth(Double.MAX_VALUE);
        HBox heading=new HBox(8,caption,tile);heading.setAlignment(Pos.CENTER_LEFT);
        Label number=label(value,"analytics-kpi-value");number.setId(id);if(value.startsWith("Chưa"))number.getStyleClass().add("analytics-kpi-empty");number.setTooltip(new Tooltip(value));
        VBox box=new VBox(5,heading,number,label(note,"analytics-kpi-note"));box.getStyleClass().add("analytics-kpi");
        box.setMinWidth(0);box.setMaxWidth(Double.MAX_VALUE);box.setAccessibleText(title+": "+value+". "+note);return box;
    }
    public static TilePane kpis(Node... cards){
        TilePane pane=new TilePane(16,12,cards);pane.setMinWidth(0);pane.setPrefTileHeight(116);
        pane.widthProperty().addListener((p,o,n)->{int columns=n.doubleValue()>=850?4:2;pane.setPrefColumns(columns);pane.setPrefTileWidth(Math.max(180,Math.floor((n.doubleValue()-16*(columns-1))/columns)-1));});
        return pane;
    }
    public static HBox legend(String color,String name,String value){
        Circle swatch=new Circle(5,Color.web(color));Label text=label(name,"qa-secondary");HBox.setHgrow(text,Priority.ALWAYS);
        Label number=label(value,"analytics-legend-value");number.setWrapText(false);number.setMinWidth(Region.USE_PREF_SIZE);
        HBox row=new HBox(8,swatch,text,number);row.setAlignment(Pos.CENTER_LEFT);row.setAccessibleText(name+": "+value);return row;
    }
    public static VBox donut(String title,String description,List<Slice> slices,String center,String centerLabel){
        long total=slices.stream().mapToLong(Slice::value).sum();
        if(total==0)return panel(title,description,empty("Chưa có dữ liệu","Biểu đồ xuất hiện khi có dữ liệu phù hợp."));
        StackPane ring=new StackPane();ring.setMinSize(178,178);ring.setPrefSize(178,178);ring.setMaxSize(178,178);
        Pane geometry=new Pane();geometry.setMinSize(178,178);geometry.setPrefSize(178,178);geometry.setMaxSize(178,178);
        Circle track=new Circle(89,89,66);track.setFill(Color.TRANSPARENT);track.setStroke(Color.web(NEUTRAL));track.setStrokeWidth(22);geometry.getChildren().add(track);ring.getChildren().add(geometry);
        double start=90;VBox keys=new VBox(12);keys.setMinWidth(0);
        for(Slice slice:slices){
            BigDecimal ratio=BigDecimal.valueOf(slice.value()).divide(BigDecimal.valueOf(total),8,java.math.RoundingMode.HALF_UP);
            String value=slice.value()+" · "+TeacherAnalyticsModel.percent(ratio);
            keys.getChildren().add(legend(slice.color(),slice.name(),value));
            if(slice.value()>0){
                Arc arc=new Arc(89,89,66,66,start,-360*ratio.doubleValue());arc.setType(ArcType.OPEN);
                arc.setFill(Color.TRANSPARENT);arc.setStroke(Color.web(slice.color()));arc.setStrokeWidth(22);arc.setStrokeLineCap(StrokeLineCap.BUTT);
                arc.setAccessibleText(slice.name()+": "+value);Tooltip.install(arc,new Tooltip(slice.name()+": "+value));
                geometry.getChildren().add(arc);start-=360*ratio.doubleValue();
            }
        }
        Label number=label(center,"analytics-donut-value"),caption=label(centerLabel,"qa-secondary");
        number.setAlignment(Pos.CENTER);caption.setAlignment(Pos.CENTER);caption.setMaxWidth(118);
        VBox text=new VBox(3,number,caption);text.setAlignment(Pos.CENTER);text.setMouseTransparent(true);ring.getChildren().add(text);
        Panels layout=new Panels(ring,keys,430,.48);layout.getStyleClass().add("analytics-donut-layout");
        VBox panel=panel(title,description,layout);panel.setAccessibleText(title+". "+total+" mẫu.");return panel;
    }
    public static VBox distribution(List<Long> counts,int samples){
        String[] categories={"0 đến <5","5 đến <7","7 đến <9","9 đến 10"};
        List<String> colors=List.of(ROSE,AMBER,PURPLE,GREEN);
        if(samples==0)return panel("Phân bố điểm","Mỗi sinh viên được tính một lần theo điểm cao nhất.",empty("Chưa có điểm hợp lệ","Người chưa có điểm không nằm trong phân bố."));
        BarChart<String,Number> chart=bars(Arrays.asList(categories),counts,colors,"Số sinh viên",false);
        FlowPane keys=new FlowPane(16,8);
        for(int i=0;i<4;i++)keys.getChildren().add(legend(colors.get(i),categories[i],counts.get(i).toString()));
        VBox content=new VBox(8,chart,keys,label("Mẫu: "+samples+" sinh viên có điểm · Các khoảng điểm không phải ngưỡng đỗ/trượt.","qa-secondary"));
        return panel("Phân bố điểm","Thang điểm 10 · Điểm cao nhất của từng sinh viên.",content);
    }
    public static BarChart<String,Number> bars(List<String> categories,List<? extends Number> values,List<String> colors,String axisName,boolean scoreScale){
        CategoryAxis x=new CategoryAxis();x.setLabel(scoreScale?"Lượt làm":"Khoảng điểm");
        NumberAxis y=new NumberAxis();y.setLabel(axisName);y.setForceZeroInRange(true);y.setMinorTickVisible(false);
        double largest=values.stream().mapToDouble(Number::doubleValue).max().orElse(0);
        y.setAutoRanging(false);y.setLowerBound(0);y.setUpperBound(scoreScale?10:Math.max(1,Math.ceil(largest)+1));
        y.setTickUnit(scoreScale?2:Math.max(1,Math.ceil((largest+1)/4)));
        BarChart<String,Number> chart=new BarChart<>(x,y);chart.setAnimated(false);chart.setLegendVisible(false);
        chart.setHorizontalGridLinesVisible(true);chart.setVerticalGridLinesVisible(false);chart.setAlternativeRowFillVisible(false);
        chart.setMinWidth(0);chart.setPrefHeight(scoreScale?190:214);chart.setMinHeight(scoreScale?190:214);
        chart.widthProperty().addListener((p,o,n)->chart.setCategoryGap(Math.max(20,(n.doubleValue()-90)/Math.max(1,categories.size())-64)));
        XYChart.Series<String,Number> series=new XYChart.Series<>();
        for(int i=0;i<categories.size();i++){
            String color=colors.get(i%colors.size()),category=categories.get(i);Number value=values.get(i);
            XYChart.Data<String,Number> data=new XYChart.Data<>(category,value);
            StackPane bar=new StackPane();bar.getStyleClass().add("chart-bar");bar.setStyle("-fx-background-color:"+color+";-fx-background-radius:5 5 0 0;");
            Label count=label(value instanceof BigDecimal d?d.stripTrailingZeros().toPlainString():value.toString(),"analytics-bar-value");
            StackPane.setAlignment(count,Pos.TOP_CENTER);count.setTranslateY(-20);count.setMouseTransparent(true);bar.getChildren().add(count);
            String description=category+": "+count.getText();bar.setAccessibleText(description);Tooltip.install(bar,new Tooltip(description));
            data.setNode(bar);series.getData().add(data);
        }
        chart.getData().add(series);return chart;
    }
    public static ProgressBar progress(double value,String color,String accessible){
        ProgressBar bar=new ProgressBar(value);bar.setMaxWidth(Double.MAX_VALUE);bar.setPrefWidth(180);bar.getStyleClass().add("analytics-progress");
        bar.setStyle("-fx-accent:"+color+";");bar.setAccessibleText(accessible);Tooltip.install(bar,new Tooltip(accessible));return bar;
    }
    private static String tint(String hex){Color c=Color.web(hex);int r=(int)(c.getRed()*25+230),g=(int)(c.getGreen()*25+230),b=(int)(c.getBlue()*25+230);return String.format(Locale.ROOT,"#%02X%02X%02X",r,g,b);}

    /** Actual width drives a two-panel or stacked layout; no fixed grid row heights to retain. */
    public static final class Panels extends VBox {
        private final Region first,second;private final HBox row=new HBox(16);private final double threshold,share;private Boolean wide;
        public Panels(Region first,Region second,double threshold,double share){
            super(16);this.first=first;this.second=second;this.threshold=threshold;this.share=share;
            setMinWidth(0);first.setMinWidth(0);second.setMinWidth(0);row.setFillHeight(false);
            widthProperty().addListener((p,o,n)->arrange());arrange();
        }
        private void arrange(){
            boolean next=getWidth()>=threshold;if(Objects.equals(wide,next))return;wide=next;
            getChildren().clear();row.getChildren().clear();first.prefWidthProperty().unbind();second.prefWidthProperty().unbind();
            first.setMaxWidth(Double.MAX_VALUE);second.setMaxWidth(Double.MAX_VALUE);
            if(next){
                first.prefWidthProperty().bind(widthProperty().subtract(16).multiply(share));second.prefWidthProperty().bind(widthProperty().subtract(16).multiply(1-share));
                row.getChildren().setAll(first,second);getChildren().add(row);
            }else{first.setPrefWidth(USE_COMPUTED_SIZE);second.setPrefWidth(USE_COMPUTED_SIZE);getChildren().setAll(first,second);}
        }
    }
}
