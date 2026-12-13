package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.TeacherAuthoringApiClient;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;

/** Local review only. Approval is an explicit teacher gesture; persistence needs server ACK. */
final class AiReviewWorkspace extends VBox {
    static final class Draft {
        TeacherAuthoringApiClient.Item item; boolean confirmed,chosen,edited,expanded=true; Question persisted;
        Draft(TeacherAuthoringApiClient.Item item){this.item=item;}
    }
    final List<Draft> drafts=new ArrayList<>();
    final Label summary=new Label(),reason=new Label();
    private final VBox rows=new VBox(8);
    private final ProgressBar progress=new ProgressBar(0);
    private final Map<UUID,String> catalog=new HashMap<>();
    private final Runnable changed;
    private boolean expanded=true;
    private final boolean ai;
    AiReviewWorkspace(List<TeacherAuthoringApiClient.Item> items,boolean ai,Runnable changed){
        this.ai=ai;
        setSpacing(12);this.changed=changed;items.forEach(i->drafts.add(new Draft(i)));
        FlowPane tools=new FlowPane(8,8,
            action("Duyệt tất cả câu hỏi hợp lệ",()->{drafts.forEach(d->d.confirmed=valid(d));refresh();}),
            action("Bỏ duyệt tất cả",()->{drafts.forEach(d->{if(!persistedApproval(d))d.confirmed=false;});refresh();}),
            action("Chọn tất cả",()->{drafts.forEach(d->d.chosen=true);refresh();}),
            action("Xóa câu hỏi đã chọn",()->{long count=drafts.stream().filter(d->d.chosen).count();if(count==0)return;Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Bỏ "+count+" câu đã chọn khỏi bộ đề đang tạo? Các câu đã lưu trên máy chủ vẫn được giữ.",ButtonType.CANCEL,ButtonType.OK);confirm.initOwner(getScene().getWindow());confirm.getDialogPane().getStyleClass().addAll("qa-design","quiz-catalog-dialog");confirm.getDialogPane().getStylesheets().add(getClass().getResource("/css/quizai-design.css").toExternalForm());if(confirm.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){drafts.removeIf(d->d.chosen);refresh();}}),
            action("Mở rộng / thu gọn",()->{expanded=!expanded;drafts.forEach(d->d.expanded=expanded);refresh();}));
        tools.getStyleClass().add("ai-review-toolbar");
        Label notice=new Label("Xác nhận duyệt sau khi kiểm tra nội dung và đáp án.");notice.setWrapText(true);notice.getStyleClass().add("muted");
        progress.setMaxWidth(Double.MAX_VALUE);progress.setPrefHeight(5);progress.setAccessibleText("Tiến độ duyệt câu hỏi");getChildren().setAll(summary,progress,notice,tools,rows);refresh();
    }
    void catalog(List<CatalogItem> subjects,List<CatalogItem> topics){subjects.forEach(c->catalog.put(c.id(),c.name()));topics.forEach(c->catalog.put(c.id(),c.name()));refresh();}
    boolean valid(Draft d){
        var i=d.item;
        if(i.stem()==null||i.stem().isBlank()||i.stem().length()>(ai?4000:20000)||i.subjectId()==null||i.topicId()==null||(ai?i.options().size()!=4:i.options().size()<2||i.options().size()>10))return false;
        if(i.options().stream().filter(TeacherAuthoringApiClient.Option::correct).count()!=1)return false;
        Set<String> options=new HashSet<>();
        for(var o:i.options())if(o.text()==null||o.text().isBlank()||o.text().length()>(ai?1000:10000)||!options.add(normalize(o.text())))return false;
        return drafts.stream().filter(other->normalize(other.item.stem()).equals(normalize(i.stem()))).count()==1;
    }
    private static String normalize(String text){return text==null?"":text.strip().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
    private static boolean persistedApproval(Draft d){return !d.edited&&d.persisted!=null&&"APPROVED".equals(d.persisted.approvalStatus());}
    String blockingReason(){
        if(drafts.isEmpty())return "Cần ít nhất một câu hỏi.";
        if(drafts.stream().anyMatch(d->!valid(d)))return "Sửa hoặc xóa các câu hỏi không hợp lệ trước khi lưu.";
        if(drafts.stream().anyMatch(d->!d.confirmed))return "Duyệt các câu hỏi còn chờ duyệt trước khi lưu.";
        return "";
    }
    void refresh(){
        long approved=drafts.stream().filter(d->d.confirmed&&valid(d)).count(),invalid=drafts.stream().filter(d->!valid(d)).count();
        progress.setProgress(drafts.isEmpty()?0:(double)approved/drafts.size());
        summary.setText("Tổng: "+drafts.size()+"  ·  Đã duyệt: "+approved+"  ·  Chờ duyệt: "+(drafts.size()-approved)+"  ·  Không hợp lệ: "+invalid);summary.getStyleClass().setAll("small-heading");
        rows.getChildren().clear();int index=0;
        for(Draft d:drafts){int number=++index;CheckBox choose=new CheckBox();choose.setAccessibleText("Chọn câu "+number);choose.setSelected(d.chosen);choose.setOnAction(e->d.chosen=choose.isSelected());
            Label stem=new Label("Câu "+number+". "+d.item.stem());stem.setWrapText(true);stem.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(stem,Priority.ALWAYS);stem.getStyleClass().add("small-heading");
            CheckBox approve=new CheckBox("Duyệt câu này");approve.setSelected(d.confirmed&&valid(d));approve.setDisable(!valid(d)||persistedApproval(d));approve.setOnAction(e->{d.confirmed=approve.isSelected();refresh();});
            approve.setAccessibleText("Xác nhận đã kiểm tra câu "+number);
            Label state=new Label(d.confirmed&&valid(d)?"Đã duyệt":"Chờ duyệt");state.getStyleClass().add("muted");
            FlowPane actions=new FlowPane(8,6,state,approve,action("Chỉnh sửa",()->edit(d)),action("Xóa",()->{drafts.remove(d);refresh();}),action(d.expanded?"Thu gọn":"Mở rộng",()->{d.expanded=!d.expanded;refresh();}));
            Label classification=new Label(catalog.getOrDefault(d.item.subjectId(),"Chưa phân loại")+" · "+catalog.getOrDefault(d.item.topicId(),"Chưa phân loại")+" · "+BankBrowseModel.difficulty(d.item.difficulty()));classification.setWrapText(true);classification.getStyleClass().add("muted");
            VBox content=new VBox(6,new HBox(8,choose,stem),classification,actions);content.getStyleClass().add("ai-review-question");content.setId("ai-review-question-"+number);
            if(d.expanded){int n=0;for(var option:d.item.options()){Label text=new Label((char)('A'+n++)+". "+option.text()+(option.correct()?"  · Đáp án đúng":""));text.setWrapText(true);text.setMaxWidth(Double.MAX_VALUE);text.getStyleClass().add(option.correct()?"ai-review-correct":"ai-review-option");content.getChildren().add(content.getChildren().size()-1,text);}}
            if(!valid(d)){Label error=new Label("Câu hỏi chưa hợp lệ: kiểm tra nội dung, "+(ai?"bốn":"2–10")+" lựa chọn khác nhau, một đáp án đúng và môn/chương.");error.setWrapText(true);error.getStyleClass().add("feedback");content.getChildren().add(error);}
            rows.getChildren().add(content);
        }
        changed.run();
    }
    private void edit(Draft d){
        Dialog<ButtonType> dialog=new Dialog<>();dialog.setTitle("Chỉnh sửa câu hỏi");dialog.initOwner(getScene().getWindow());
        dialog.getDialogPane().getStyleClass().addAll("qa-design","quiz-catalog-dialog");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/quizai-design.css").toExternalForm());
        TextArea stem=new TextArea(d.item.stem());stem.setWrapText(true);stem.setPrefRowCount(3);
        VBox form=new VBox(10,new Label("Nội dung câu hỏi"),stem);ToggleGroup correct=new ToggleGroup();List<TextArea> fields=new ArrayList<>();List<RadioButton> radios=new ArrayList<>();
        for(int n=0;n<(d.item.options().size()<2?4:d.item.options().size());n++){var option=n<d.item.options().size()?d.item.options().get(n):new TeacherAuthoringApiClient.Option("",false);TextArea text=new TextArea(option.text());text.setWrapText(true);text.setPrefRowCount(2);RadioButton radio=new RadioButton(""+(char)('A'+n));radio.setToggleGroup(correct);radio.setSelected(option.correct());fields.add(text);radios.add(radio);form.getChildren().add(new VBox(4,radio,text));}
        Label error=new Label();error.setWrapText(true);error.getStyleClass().add("feedback");form.getChildren().add(error);
        ScrollPane scroll=new ScrollPane(form);scroll.setFitToWidth(true);scroll.setPrefViewportHeight(440);dialog.getDialogPane().setContent(scroll);dialog.getDialogPane().setPrefWidth(560);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL,ButtonType.OK);
        ((Button)dialog.getDialogPane().lookupButton(ButtonType.OK)).setText("Lưu chỉnh sửa");
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            List<TeacherAuthoringApiClient.Option> options=new ArrayList<>();for(int n=0;n<fields.size();n++)options.add(new TeacherAuthoringApiClient.Option(fields.get(n).getText().strip(),radios.get(n).isSelected()));
            var old=d.item;d.item=new TeacherAuthoringApiClient.Item(old.sourceIndex(),stem.getText().strip(),options,old.subjectId(),old.topicId(),old.difficulty(),old.warnings());
            if(!valid(d)){d.item=old;e.consume();error.setText("Nhập nội dung, bốn lựa chọn khác nhau và chọn một đáp án đúng.");}
            else{d.confirmed=false;d.edited=true;refresh();}
        });dialog.showAndWait();
    }
    private static Button action(String text,Runnable run){Button b=new Button(text);b.getStyleClass().add("qa-button");b.setOnAction(e->run.run());return b;}
}
