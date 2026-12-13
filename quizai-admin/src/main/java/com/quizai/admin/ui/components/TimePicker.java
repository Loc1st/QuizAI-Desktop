package com.quizai.admin.ui.components;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import java.time.LocalTime;
import java.util.function.Consumer;

/** One native 24-hour clock editor. Opening/canceling never changes the caller's draft. */
public final class TimePicker {
    private TimePicker(){}
    public static Button button(java.util.function.Supplier<LocalTime> current,Consumer<LocalTime> accepted){
        Button button=new Button();LineIcon icon=new LineIcon();icon.setKind("clock");button.setGraphic(icon);button.setAccessibleText("Chọn giờ và phút");
        Runnable refresh=()->button.setText(current.get().toString());refresh.run();
        button.setOnAction(e->{Dialog<ButtonType> dialog=new Dialog<>();dialog.initOwner(button.getScene().getWindow());dialog.setTitle("Chọn thời gian");
            var pane=dialog.getDialogPane();pane.getStyleClass().addAll("qa-design","quiz-catalog-dialog");pane.getStylesheets().add(TimePicker.class.getResource("/css/quizai-design.css").toExternalForm());
            LocalTime value=current.get();Spinner<Integer> hour=new Spinner<>(0,23,value.getHour()),minute=new Spinner<>(0,59,value.getMinute());hour.setAccessibleText("Giờ từ 00 đến 23");minute.setAccessibleText("Phút từ 00 đến 59");
            Label preview=new Label();preview.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
            Pane clock=new Pane();clock.setPrefSize(220,220);clock.setMinSize(220,220);clock.setMaxSize(220,220);Circle face=new Circle(110,110,96);face.setFill(javafx.scene.paint.Color.web("#EDE7FF"));clock.getChildren().add(face);
            Line hand=new Line(110,110,110,55);hand.setStroke(javafx.scene.paint.Color.web("#7047EB"));hand.setStrokeWidth(2);Circle hub=new Circle(110,110,4,javafx.scene.paint.Color.web("#7047EB"));clock.getChildren().addAll(hand,hub);
            for(int n=0;n<12;n++){int h=n*2;double angle=Math.toRadians(h*15-90);Button mark=new Button(String.format("%02d",h));mark.setStyle("-fx-background-color:transparent;-fx-text-fill:#5930C9;-fx-min-height:32;-fx-max-height:32;-fx-min-width:32;-fx-max-width:32;-fx-padding:0;-fx-background-radius:16;");mark.setAccessibleText("Chọn giờ "+h);mark.relocate(94+76*Math.cos(angle),94+76*Math.sin(angle));mark.setOnAction(a->hour.getValueFactory().setValue(h));clock.getChildren().add(mark);}
            Runnable update=()->{preview.setText(String.format("%02d:%02d",hour.getValue(),minute.getValue()));double angle=Math.toRadians(hour.getValue()*15-90);hand.setEndX(110+54*Math.cos(angle));hand.setEndY(110+54*Math.sin(angle));};hour.valueProperty().addListener((p,o,n)->update.run());minute.valueProperty().addListener((p,o,n)->update.run());update.run();
            FlowPane quick=new FlowPane(8,8);for(int m:new int[]{0,15,30,45}){Button pick=new Button(String.format(":%02d",m));pick.setOnAction(a->minute.getValueFactory().setValue(m));quick.getChildren().add(pick);}
            VBox fields=new VBox(12,preview,clock,new HBox(12,new VBox(4,new Label("Giờ"),hour),new VBox(4,new Label("Phút"),minute)),quick);fields.setAlignment(javafx.geometry.Pos.CENTER);pane.setContent(fields);pane.getButtonTypes().setAll(ButtonType.CANCEL,ButtonType.OK);((Button)pane.lookupButton(ButtonType.OK)).setText("Xác nhận");((Button)pane.lookupButton(ButtonType.CANCEL)).setText("Hủy");dialog.setOnShown(a->hour.requestFocus());
            if(dialog.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){LocalTime chosen=LocalTime.of(hour.getValue(),minute.getValue());accepted.accept(chosen);button.setText(chosen.toString());}
        });return button;
    }
}
