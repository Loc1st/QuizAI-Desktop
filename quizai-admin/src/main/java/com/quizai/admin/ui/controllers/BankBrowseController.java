package com.quizai.admin.ui.controllers;

import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;

/** Read-only subject → chapter → questions. Editing has one destination: the quiz builder. */
public final class BankBrowseController extends AsyncController {
    private V2ApiClient v2;
    private Runnable compose;
    private BankBrowseModel model=new BankBrowseModel(List.of());
    private List<CatalogItem> subjects=List.of(),topics=List.of();
    private CatalogItem subject,topic;
    private int level;
    private final Set<Dialog<?>> dialogs=new HashSet<>();
    private String search="",difficulty="";
    public void configure(QuizApiClient api,Runnable expired,Runnable compose) {
        configureApi(api,expired);v2=api.v2();this.compose=compose;load();
    }
    private void load() {
        workspace.getChildren().setAll(label("Ngân hàng câu hỏi","page-title"),button("Thử tải lại",this::load));
        run(()->v2.subjects().thenCompose(s->{subjects=s;return v2.questions(null);}),q->{model=new BankBrowseModel(q);render();});
    }
    private void reset() { search="";difficulty=""; }
    private void render() {
        HBox crumbs=row(button("Môn học",()->{level=0;subject=null;topic=null;reset();render();}));
        if(level>0)crumbs.getChildren().add(button(name(subject),()->{level=1;topic=null;reset();render();}));
        if(level>1)crumbs.getChildren().add(label(name(topic),"small-heading"));
        TextField find=field(level==0?"Tìm môn học":level==1?"Tìm chương":"Tìm câu hỏi");find.setText(search);
        VBox results=new VBox(12);results.setId("bank-browse-results");
        find.textProperty().addListener((p,o,n)->{search=n;display(results);});
        workspace.getChildren().setAll(label("Ngân hàng câu hỏi","page-title"),label("Chỉ xem câu hỏi của bạn, từ tất cả nơi lưu. Môn và chương là danh mục dùng chung.","muted"),crumbs,find);
        if(level==2){
            FlowPane chips=new FlowPane(8,8);ToggleGroup group=new ToggleGroup();
            List<String> names=List.of("Tất cả độ khó","Dễ","Trung bình","Khó"),values=List.of("","EASY","MEDIUM","HARD");
            for(int i=0;i<names.size();i++){String value=values.get(i);ToggleButton chip=new ToggleButton(names.get(i));chip.getStyleClass().add("filter-chip");chip.setToggleGroup(group);chip.setSelected(value.equals(difficulty));chip.setOnAction(e->{chip.setSelected(true);difficulty=value;display(results);});chips.getChildren().add(chip);}workspace.getChildren().add(chips);
        }
        workspace.getChildren().addAll(button("Soạn / sửa / phân loại trong Tạo bộ đề",compose),button("Làm mới",this::load),results);display(results);
    }
    private void display(VBox host) {
        host.getChildren().clear();String query=search.toLowerCase(Locale.ROOT);
        if(level==0){
            for(CatalogItem s:subjects)if(s.name().toLowerCase(Locale.ROOT).contains(query))host.getChildren().add(button(s.name()+" · "+model.subjectCount(s.id())+" câu",()->chooseSubject(s)));
            if("chưa phân loại".contains(query))host.getChildren().add(button("Chưa phân loại · "+model.subjectCount(null)+" câu",()->chooseSubject(null)));
        }else if(level==1){
            List<CatalogItem> groups=new ArrayList<>(topics);groups.add(null);
            for(CatalogItem t:groups)if(name(t).toLowerCase(Locale.ROOT).contains(query)){
                long count=model.questions(subject==null?null:subject.id(),t==null?null:t.id(),"","").size();
                host.getChildren().add(button(name(t)+" · "+count+" câu",()->{topic=t;level=2;reset();render();}));
            }
        }else for(Question q:model.questions(subject==null?null:subject.id(),topic==null?null:topic.id(),difficulty,search)) {
            host.getChildren().add(card(label(q.stem().length()>180?q.stem().substring(0,180)+"…":q.stem(),"small-heading"),
                label(BankBrowseModel.difficulty(q.difficulty())+" · "+("APPROVED".equals(q.approvalStatus())?"Đã duyệt":"Chờ duyệt"),"caption"),button("Xem chi tiết",()->details(q))));
        }
        if(host.getChildren().isEmpty())host.getChildren().add(label("Chưa có kết quả phù hợp.","muted"));
    }
    private void chooseSubject(CatalogItem selected) {
        subject=selected;topic=null;reset();
        if(selected==null){topics=List.of();level=1;render();}
        else run(()->v2.topics(selected.id()),values->{topics=values;level=1;render();});
    }
    private void details(Question q) {
        Dialog<Void> dialog=new Dialog<>();dialog.setTitle("Chi tiết câu hỏi");dialog.initOwner(workspace.getScene().getWindow());
        dialog.setResizable(true);dialog.getDialogPane().getStyleClass().add("theme-light");dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/theme.css").toExternalForm());
        dialogs.add(dialog);dialog.setOnHidden(e->dialogs.remove(dialog));
        VBox content=new VBox(10);show(content,q);
        content.getChildren().add(button("Lịch sử phiên bản",()->run(()->v2.versions(q.questionId()),versions->{content.getChildren().clear();for(Question version:versions)show(content,version);})));
        ScrollPane scroll=new ScrollPane(content);scroll.setFitToWidth(true);scroll.setPrefViewportWidth(620);scroll.setPrefViewportHeight(420);
        dialog.getDialogPane().setContent(scroll);dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);dialog.show();
    }
    private void show(VBox host,Question q) {
        host.getChildren().addAll(label("Phiên bản "+q.versionNo()+" · "+("APPROVED".equals(q.approvalStatus())?"Đã duyệt":"Chờ duyệt"),"caption"),label(q.stem(),"small-heading"));
        for(QuestionOption o:q.options())host.getChildren().add(label((char)('A'+o.position()-1)+". "+o.text()+(o.correct()?" ✓":""),"muted"));
    }
    private static String name(CatalogItem c) { return c==null?"Chưa phân loại":c.name(); }
    @Override public void close(){super.close();for(Dialog<?> d:List.copyOf(dialogs))d.close();dialogs.clear();}
}
