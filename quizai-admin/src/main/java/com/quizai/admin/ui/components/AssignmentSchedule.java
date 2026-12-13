package com.quizai.admin.ui.components;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.*;
import java.util.*;
/** Session-local scheduling intent; timestamps are finalized by the server for immediate opening. */
public final class AssignmentSchedule extends VBox {
    public final CheckBox immediate=new CheckBox("Mở ngay khi giao bài"),relative=new CheckBox("Tự động đóng sau khoảng thời gian mở bài");
    public final Spinner<Integer> interval=new Spinner<>(1,525600,60);
    public AssignmentSchedule(javafx.scene.Node opening,javafx.scene.Node closing,TextField open,TextField close,Spinner<Integer> duration,Spinner<Integer> attempts){
        super(12);immediate.setSelected(true);relative.setSelected(true);opening.visibleProperty().bind(immediate.selectedProperty().not());opening.managedProperty().bind(opening.visibleProperty());closing.visibleProperty().bind(relative.selectedProperty().not());closing.managedProperty().bind(closing.visibleProperty());
        Label help=new Label("Mở bài: sinh viên bắt đầu được vào thi. Hạn đóng: kết thúc quyền làm bài của tất cả sinh viên. Thời lượng mỗi lượt tính từ lúc sinh viên bắt đầu và không vượt hạn đóng.");help.setWrapText(true);
        help.setMinHeight(Region.USE_PREF_SIZE);help.setMaxWidth(Double.MAX_VALUE);
        FlowPane closingPresets=new FlowPane(8,8);for(int n:new int[]{30,60,120,1440}){Button b=new Button(n==1440?"24 giờ":n==60?"1 giờ":n==120?"2 giờ":"30 phút");b.setOnAction(e->{relative.setSelected(true);interval.getValueFactory().setValue(n);});selection(b,interval,n);closingPresets.getChildren().add(b);}
        Runnable update=()->{if(relative.isSelected())try{close.setText(LocalDateTime.parse(open.getText().replace(' ','T')).plusMinutes(interval.getValue()).toString().replace('T',' '));}catch(RuntimeException ignored){}};
        open.textProperty().addListener((p,o,n)->update.run());interval.valueProperty().addListener((p,o,n)->update.run());relative.selectedProperty().addListener((p,o,n)->update.run());update.run();
        getChildren().setAll(help,immediate,opening,relative,closingPresets,custom("Tùy chỉnh khoảng mở bài (phút)",interval),closing,new Label("Thời lượng làm bài mỗi lượt"),presets(duration,new int[]{15,20,30,45,60,90}," phút"),custom("Thời lượng khác (phút)",duration),new Label("Thời gian tối đa kể từ lúc bắt đầu. Vào thi muộn có thể còn ít thời gian hơn."),new Label("Số lượt làm bài tối đa"),presets(attempts,new int[]{1,2,3,5}," lượt"),custom("Số lượt khác",attempts));
    }
    private static TitledPane custom(String title,javafx.scene.Node control){TitledPane pane=new TitledPane(title,control);pane.setExpanded(false);return pane;}
    private static void selection(Button button,Spinner<Integer> value,int option){Runnable update=()->{boolean selected=value.getValue()==option;button.setStyle(selected?"-fx-background-color:#EDE7FF;-fx-text-fill:#5930C9;-fx-border-color:#7047EB;":"");button.setAccessibleText(button.getText()+(selected?" · Đang chọn":""));};value.valueProperty().addListener((p,o,n)->update.run());update.run();}
    private static FlowPane presets(Spinner<Integer> value,int[] options,String suffix){FlowPane row=new FlowPane(8,8);for(int n:options){Button b=new Button(n+suffix);b.setOnAction(e->value.getValueFactory().setValue(n));selection(b,value,n);row.getChildren().add(b);}return row;}
    public void apply(Map<String,Object> request){request.put("openImmediately",immediate.isSelected());if(relative.isSelected())request.put("closesAfterMinutes",interval.getValue());}
}
