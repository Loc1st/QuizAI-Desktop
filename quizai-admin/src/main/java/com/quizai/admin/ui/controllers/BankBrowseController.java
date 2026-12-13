package com.quizai.admin.ui.controllers;

import com.quizai.common.api.*;
import com.quizai.common.api.ApiModels.*;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Read-only owner-scoped browse snapshot. Writes belong to the quiz builder. */
public final class BankBrowseController extends AsyncController {
    @FXML private StackPane bankRoot,detailOverlay;
    private V2ApiClient v2;
    private Consumer<Question> compose;
    private BankBrowseModel model=new BankBrowseModel(List.of());
    private List<CatalogItem> subjects=List.of(),topics=List.of();
    private UUID subject,topic;
    private boolean unclassified;
    private String difficulty="";
    private Question opened;
    private int detailGeneration;
    private final TextField search=new TextField();
    private final ListView<Question> questions=new ListView<>();
    private final FlowPane subjectButtons=new FlowPane(8,8),chapterButtons=new FlowPane(8,8),chips=new FlowPane(8,8);
    private final Label scope=label("","qa-secondary"),count=label("","qa-section-title");
    private final StackPane body=new StackPane();
    private final VBox detail=new VBox(12);
    private final BorderPane content=new BorderPane();
    private final Map<String,ToggleButton> levels=new HashMap<>();
    private List<CatalogItem> catalog(){List<CatalogItem> all=new ArrayList<>(subjects);all.addAll(topics);return all;}
    @FXML private void initialize(){
        subjectButtons.setId("bank-subjects");
        detail.setMinHeight(0);detailOverlay.disableProperty().bind(workspace.disableProperty());
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());feedback.visibleProperty().bind(feedback.managedProperty());
        Runnable statusState=()->feedback.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("error"),!progress.isVisible()&&!feedback.getText().isEmpty());
        progress.visibleProperty().addListener((p,o,n)->statusState.run());feedback.textProperty().addListener((p,o,n)->statusState.run());
        search.getStyleClass().addAll("qa-input","qa-search");
        search.setId("bank-search");search.setPromptText("Tìm môn, chương hoặc nội dung câu hỏi");search.setAccessibleText("Tìm trong phạm vi đang chọn");search.setPrefColumnCount(23);search.setMinWidth(150);
        search.textProperty().addListener((p,o,n)->display());
        questions.setId("bank-browse-results");questions.setMinWidth(0);questions.setMinHeight(100);
        questions.setCellFactory(list->new ListCell<>(){
            @Override protected void updateItem(Question q,boolean empty){
                super.updateItem(q,empty);setText(null);setGraphic(null);if(empty||q==null)return;
                Label stem=label(q.stem().length()>220?q.stem().substring(0,220)+"…":q.stem(),"qa-body");stem.setMinWidth(0);stem.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(stem,Priority.ALWAYS);
                Label badge=badge(q);badge.setMinWidth(Region.USE_PREF_SIZE);
                Label metadata=label(name(q.subjectId(),subjects,"Chưa phân loại")+" · "+name(q.topicId(),topics,"Chưa phân loại")+" · "+("APPROVED".equals(q.approvalStatus())?"Đã duyệt":"Chờ duyệt")+" · "+("AI".equals(q.origin())?"AI":"Thủ công"),"qa-secondary");
                VBox info=new VBox(6,stem,metadata);info.setMinWidth(0);HBox.setHgrow(info,Priority.ALWAYS);
                HBox row=new HBox(16,info,badge);row.setAlignment(Pos.CENTER_LEFT);row.prefWidthProperty().bind(questions.widthProperty().subtract(48));setGraphic(row);setAccessibleText(q.stem()+", "+BankBrowseModel.difficulty(q.difficulty()));
            }
        });
        questions.setOnMouseClicked(e->{Question q=questions.getSelectionModel().getSelectedItem();if(q!=null)details(q);});
        questions.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER){Question q=questions.getSelectionModel().getSelectedItem();if(q!=null)details(q);e.consume();}});
        bankRoot.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,e->{if(e.getCode()==KeyCode.ESCAPE&&opened!=null){hideDetails();e.consume();}});
    }
    public void configure(QuizApiClient api,Runnable expired,Runnable compose){configure(api,expired,q->compose.run());}
    public void configure(QuizApiClient api,Runnable expired,Consumer<Question> compose){configureApi(api,expired);v2=api.v2();this.compose=compose;build();load();}
    private record Snapshot(List<CatalogItem> subjects,List<CatalogItem> topics,List<Question> questions){}
    private void load(){
        run(()->v2.subjects().thenCompose(s->{
            List<CompletableFuture<List<CatalogItem>>> requests=s.stream().map(c->v2.topics(c.id())).toList();
            return CompletableFuture.allOf(requests.toArray(CompletableFuture[]::new)).thenCompose(ignored->v2.questions(null).thenApply(q->new Snapshot(s,requests.stream().flatMap(f->f.join().stream()).toList(),q)));
        }),loaded->{
            subjects=List.copyOf(loaded.subjects());topics=List.copyOf(loaded.topics());model=new BankBrowseModel(loaded.questions());
            if(subject!=null&&subjects.stream().noneMatch(c->c.id().equals(subject))){subject=null;topic=null;}
            if(topic!=null&&topics.stream().noneMatch(c->c.id().equals(topic)&&Objects.equals(c.subjectId(),subject)))topic=null;
            hideDetails();classify();display();
        },error->feedback.setText("Không tải được ngân hàng câu hỏi. Dữ liệu đang xem chưa được cập nhật. Chọn Làm mới để thử lại."));
    }
    private void build(){
        Button clear=action("Xóa từ khóa",search::clear);clear.disableProperty().bind(search.textProperty().isEmpty());
        HBox find=new HBox(8,search,clear,action("Làm mới",this::load));find.setAlignment(Pos.CENTER_RIGHT);HBox.setHgrow(search,Priority.ALWAYS);
        Label title=label("Ngân hàng câu hỏi","qa-page-title");
        BorderPane header=new BorderPane();
        Runnable arrangeHeader=()->{header.setLeft(null);header.setRight(null);header.setTop(null);header.setBottom(null);
            if(workspace.getWidth()<900){header.setTop(title);header.setBottom(find);BorderPane.setMargin(find,new javafx.geometry.Insets(12,0,0,0));}
            else{header.setLeft(title);header.setRight(find);BorderPane.setAlignment(title,Pos.CENTER_LEFT);}};
        workspace.widthProperty().addListener((p,o,n)->arrangeHeader.run());arrangeHeader.run();
        HBox panels=new HBox(12);panels.setMinHeight(208);panels.setPrefHeight(208);
        FlowPane levelButtons=new FlowPane(8,8);ToggleGroup group=new ToggleGroup();
        String[] values={"","EASY","MEDIUM","HARD"},names={"Tất cả","Dễ","Trung bình","Khó"};
        for(int i=0;i<values.length;i++){String value=values[i];ToggleButton b=toggle(names[i],group,value.isEmpty(),()->{difficulty=value;display();});b.setId("bank-difficulty-"+(value.isEmpty()?"ALL":value));levels.put(value,b);levelButtons.getChildren().add(b);}
        for(VBox panel:List.of(panel("Môn học",subjectButtons),panel("Chương / Chuyên đề",chapterButtons),panel("Thẻ phân loại",new VBox(12,label("Độ khó","qa-secondary"),levelButtons)))){
            panel.setMinWidth(0);panel.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(panel,Priority.ALWAYS);panel.prefWidthProperty().bind(panels.widthProperty().subtract(24).divide(3));panels.getChildren().add(panel);
        }
        Button edit=action("+ Thêm câu hỏi",()->compose.accept(null));edit.getStyleClass().add("qa-primary");
        HBox context=new HBox(16,new VBox(8,scope,chips),edit);HBox.setHgrow(context.getChildren().getFirst(),Priority.ALWAYS);context.setAlignment(Pos.CENTER_LEFT);
        VBox listing=new VBox(12,count,questions);VBox.setVgrow(questions,Priority.ALWAYS);content.setCenter(listing);body.getChildren().add(content);VBox.setVgrow(body,Priority.ALWAYS);body.widthProperty().addListener((p,o,n)->placeDetail());
        workspace.getChildren().setAll(header,label("Quản lý và tái sử dụng câu hỏi theo môn học và chương.","qa-secondary"),panels,context,body);classify();display();
    }
    private VBox panel(String title,Node child){
        ScrollPane scroll=new ScrollPane(child);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);scroll.setMinHeight(0);VBox.setVgrow(scroll,Priority.ALWAYS);
        if(child instanceof Region region)region.setMinWidth(0);
        if(child instanceof FlowPane flow){flow.prefWrapLengthProperty().bind(scroll.widthProperty().subtract(16));flow.prefWidthProperty().bind(scroll.widthProperty().subtract(16));flow.maxWidthProperty().bind(scroll.widthProperty().subtract(16));}
        VBox box=new VBox(12,label(title,"qa-panel-title"),scroll);box.getStyleClass().add("qa-panel");return box;
    }
    private ToggleButton toggle(String text,ToggleGroup group,boolean selected,Runnable action){ToggleButton b=new ToggleButton(text);b.setWrapText(true);b.maxWidthProperty().bind(javafx.beans.binding.Bindings.max(80,subjectButtons.widthProperty().subtract(12)));b.getStyleClass().add("qa-select");b.setToggleGroup(group);b.setSelected(selected);b.setOnAction(e->{b.setSelected(true);action.run();});return b;}
    private void classify(){
        subjectButtons.getChildren().clear();chapterButtons.getChildren().clear();ToggleGroup sg=new ToggleGroup(),tg=new ToggleGroup();
        subjectButtons.getChildren().add(toggle("Tất cả môn",sg,subject==null&&!unclassified,()->{subject=null;topic=null;unclassified=false;classify();display();}));
        for(CatalogItem s:subjects)subjectButtons.getChildren().add(toggle(s.name(),sg,s.id().equals(subject),()->{subject=s.id();topic=null;unclassified=false;classify();display();}));
        subjectButtons.getChildren().add(toggle("Chưa phân loại",sg,unclassified,()->{subject=null;topic=null;unclassified=true;classify();display();}));
        if(subject==null){Label hint=label("Chọn môn để xem chương / chuyên đề.","qa-secondary");hint.prefWidthProperty().bind(chapterButtons.widthProperty().subtract(12));chapterButtons.getChildren().add(hint);return;}
        chapterButtons.getChildren().add(toggle("Tất cả chương",tg,topic==null,()->{topic=null;display();classify();}));
        for(CatalogItem t:topics)if(subject.equals(t.subjectId()))chapterButtons.getChildren().add(toggle(t.name(),tg,t.id().equals(topic),()->{topic=t.id();display();classify();}));
    }
    private String name(UUID id,List<CatalogItem> values,String fallback){return values.stream().filter(c->c.id().equals(id)).map(CatalogItem::name).findFirst().orElse(fallback);}
    private void display(){
        if(!active)return;List<Question> values=model.filtered(subject,topic,unclassified,difficulty,search.getText(),catalog());questions.setItems(FXCollections.observableArrayList(values));count.setText(values.size()+" câu hỏi");
        questions.setPlaceholder(label(model.all().isEmpty()?"Chưa có câu hỏi. Soạn câu hỏi trong Tạo bộ đề.":"Không tìm thấy kết quả. Xóa từ khóa hoặc bỏ bớt bộ lọc.","qa-secondary"));
        scope.setText("Phạm vi tìm kiếm: "+(unclassified?"Chưa phân loại":subject==null?"Tất cả câu hỏi của bạn":name(subject,subjects,"Chưa phân loại")+(topic==null?" · Tất cả chương":" / "+name(topic,topics,"Chưa phân loại"))));
        chips.getChildren().clear();
        if(subject!=null)chip(name(subject,subjects,"Môn học"),()->{subject=null;topic=null;classify();display();});
        if(topic!=null)chip(name(topic,topics,"Chương"),()->{topic=null;classify();display();});
        if(unclassified)chip("Chưa phân loại",()->{unclassified=false;classify();display();});
        if(!difficulty.isEmpty())chip(BankBrowseModel.difficulty(difficulty),()->{difficulty="";levels.get("").setSelected(true);display();});
        if(!search.getText().isBlank())chip("Từ khóa: "+search.getText(),search::clear);
        if(opened!=null&&values.stream().noneMatch(q->q.versionId().equals(opened.versionId())))hideDetails();
    }
    private void chip(String title,Runnable remove){Button b=action(title+" ×",remove);b.setAccessibleText("Bỏ bộ lọc "+title);b.setMaxWidth(260);b.getStyleClass().add("qa-chip");chips.getChildren().add(b);}
    private Button action(String title,Runnable action){Button b=button(title,action);b.setWrapText(true);b.getStyleClass().add("qa-button");return b;}
    private Label badge(Question q){Label b=label(BankBrowseModel.difficulty(q.difficulty()),"qa-badge");b.getStyleClass().add("qa-"+q.difficulty().toLowerCase(Locale.ROOT));return b;}
    private void details(Question q){
        opened=q;int generation=++detailGeneration;detail.getChildren().clear();detail.getStyleClass().setAll("qa-panel","qa-detail");detail.setId("bank-detail");
        Button close=action("Đóng",this::hideDetails);close.setId("bank-close-detail");
        detail.getChildren().addAll(row(label("Chi tiết câu hỏi","qa-section-title"),close),label("Môn học: "+name(q.subjectId(),subjects,"Chưa phân loại"),"qa-secondary"),label("Chương / Chuyên đề: "+name(q.topicId(),topics,"Chưa phân loại"),"qa-secondary"),badge(q));
        VBox full=new VBox(12);show(full,q);VBox history=new VBox(12);
        Button versions=action("Lịch sử phiên bản",()->run(()->v2.versions(q.questionId()),values->{if(opened==null||generation!=detailGeneration)return;history.getChildren().clear();for(Question version:values)show(history,version);}));
        VBox text=new VBox(16,full,versions,history);ScrollPane scroll=new ScrollPane(text);scroll.setFitToWidth(true);scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);scroll.setMinHeight(0);VBox.setVgrow(scroll,Priority.ALWAYS);
        Button edit=action("Soạn / sửa trong Tạo bộ đề",()->compose.accept(q));edit.getStyleClass().add("qa-primary");detail.getChildren().addAll(scroll,edit);placeDetail();close.requestFocus();
    }
    private void show(VBox host,Question q){
        host.getChildren().addAll(label("Phiên bản "+q.versionNo()+" · "+("APPROVED".equals(q.approvalStatus())?"Đã duyệt":"Chờ duyệt"),"qa-secondary"),label(q.stem(),"qa-body"));
        for(QuestionOption o:q.options()){Label option=label((char)('A'+o.position()-1)+". "+o.text()+(o.correct()?" — Đáp án đúng":""),o.correct()?"qa-correct":"qa-option");option.setMaxWidth(Double.MAX_VALUE);host.getChildren().add(option);}
    }
    private void placeDetail(){
        content.setRight(null);detailOverlay.getChildren().remove(detail);if(opened==null)return;
        if(body.getWidth()>=900){detail.setPrefWidth(420);detail.setMaxWidth(420);content.setRight(detail);BorderPane.setMargin(detail,new javafx.geometry.Insets(0,0,0,16));}
        else{detail.setPrefWidth(Math.min(460,bankRoot.getWidth()-48));detail.setMaxWidth(Math.min(460,bankRoot.getWidth()-48));StackPane.setAlignment(detail,Pos.CENTER_RIGHT);StackPane.setMargin(detail,new javafx.geometry.Insets(16,24,24,24));detailOverlay.getChildren().add(detail);}
    }
    private void hideDetails(){opened=null;++detailGeneration;content.setRight(null);detailOverlay.getChildren().remove(detail);questions.requestFocus();}
}
