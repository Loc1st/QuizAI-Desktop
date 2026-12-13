package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import com.quizai.common.api.TeacherAuthoringApiClient;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import com.quizai.admin.ui.components.CatalogSelection;
import java.util.*;
import java.util.function.Consumer;

/** Session-local two-step composition. Persistence and approval are confirmed by REST. */
public final class QuizBuilderController extends AsyncController {
    @javafx.fxml.FXML private FlowPane footer;
    private V2ApiClient v2;
    private Consumer<UUID> assign;
    private final TextField title = field("Tên bộ đề");
    private final Label titleError = label("", "feedback"), count = label("", "muted");
    private final VBox source = new VBox(12), review = new VBox(12), editorHost = new VBox(12);
    private final List<Question> selected = new ArrayList<>();
    private final Map<UUID, UUID> replacements = new HashMap<>();
    private List<Bank> banks = List.of();
    private List<Question> questions = List.of();
    private VBox manual;
    private Button activeSubmit;
    private HBox activeClassification;
    private UUID filter;
    private String search = "";
    private int step = 1;
    private boolean composing, dirty, editingDirty, manualMode, uncertain;
    private Quiz saved;
    private UUID editingQuizId;
    private List<CatalogItem> subjects=List.of(), topics=List.of();
    private UUID subjectId, topicId;
    private String sourceMode="CHOOSE";
    private TeacherAuthoringApiClient authoring;
    private final List<TeacherAuthoringApiClient.Item> pendingItems=new ArrayList<>();
    private UUID sourceDocumentId;
    private String previewOrigin="MANUAL";
    private TeacherAuthoringApiClient.Item editingPending;
    private final IdentityHashMap<TeacherAuthoringApiClient.Item,Integer> previewOrder=new IdentityHashMap<>();
    private final Map<UUID,Integer> savedPreviewOrder=new HashMap<>();
    private int previewBase;
    private boolean sourceDirty;
    private AiReviewWorkspace aiReview;
    private VBox aiSetup;
    private Button aiGenerate;
    private Button reviewSave;
    private Label saveReason;
    private final Set<UUID> selectedForRemoval=new HashSet<>();

    private Question bankEntry;
    private boolean newBankQuestion;
    public void configure(QuizApiClient api,Runnable expired,Consumer<UUID> assign,Question entry,boolean createQuestion){newBankQuestion=createQuestion;configure(api,expired,assign,entry);}
    public void configure(QuizApiClient api,Runnable expired,Consumer<UUID> assign,Question entry) {
        bankEntry=entry;configure(api,expired,assign);
    }
    public void configure(QuizApiClient api, Runnable expired, Consumer<UUID> assign) {
        configureApi(api, ()->{
            if(confirmLeave())expired.run();
            else feedback.setText("Phiên đăng nhập đã hết hạn. Nội dung vẫn được giữ tại đây. Chọn Đăng xuất để xác nhận rời trang và đăng nhập lại.");
        }); v2 = api.v2(); authoring=new TeacherAuthoringApiClient(api);this.assign = assign;
        footer.disableProperty().bind(workspace.disableProperty());
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());feedback.visibleProperty().bind(feedback.managedProperty());
        titleError.managedProperty().bind(titleError.textProperty().isNotEmpty());titleError.visibleProperty().bind(titleError.managedProperty());
        title.setId("quiz-title"); title.setMaxWidth(Double.MAX_VALUE);
        title.textProperty().addListener((p,o,n)->{dirty=true;updateAiSave();});
        feedback.textProperty().addListener((p,o,n)->updateAiSave());
        if(bankEntry==null&&newBankQuestion){resetDraft();sourceMode="MANUAL";manualMode=true;render();loadBanks();}
        else if(bankEntry==null)list();
        else {
            Question entry=bankEntry;
            run(()->v2.banks().thenCompose(b->{banks=b;return v2.subjects();})
                .thenCompose(s->{subjects=s;return v2.versions(entry.questionId());}),versions->{
                Question exact=versions.stream().filter(q->q.versionId().equals(entry.versionId())).findFirst().orElse(null);
                if(exact==null){feedback.setText("Không tải được phiên bản câu hỏi đã chọn. Trở lại Ngân hàng và thử lại.");return;}
                resetDraft();sourceMode="MANUAL";manualMode=true;editorHost.getChildren().setAll(questionEditor(exact));editingDirty=false;render();sourceView();
            });
        }
    }
    public boolean hasUnsavedChanges() { return composing && saved == null && (dirty || editingDirty); }
    public boolean confirmLeave() {
        if (isBusy()) { feedback.setText("Chờ yêu cầu hoàn tất trước khi rời trang."); return false; }
        if (!hasUnsavedChanges()) return true;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Bộ đề hoặc nội dung đang nhập chưa được lưu. Rời trang sẽ mất nội dung này. Câu đã lưu nháp trên máy chủ vẫn được giữ.", ButtonType.CANCEL, ButtonType.OK);
        alert.setTitle("Rời trang tạo bộ đề?");
        alert.getDialogPane().getStyleClass().add("theme-light");
        if(workspace.getScene()!=null)alert.initOwner(workspace.getScene().getWindow());
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    private Map<UUID,String> listMetadata=Map.of();
    private java.util.concurrent.CompletableFuture<List<Quiz>> loadList(){
        return v2.quizzes().thenCompose(quizzes->{
            if(quizzes.isEmpty())return java.util.concurrent.CompletableFuture.completedFuture(quizzes);
            return v2.subjects().thenCompose(catalog->{
                List<java.util.concurrent.CompletableFuture<List<CatalogItem>>> topicReads=catalog.stream().map(c->v2.topics(c.id())).toList();
                return java.util.concurrent.CompletableFuture.allOf(topicReads.toArray(java.util.concurrent.CompletableFuture[]::new)).thenCompose(ignored->v2.questions(null)).thenCompose(latest->{
                    List<java.util.concurrent.CompletableFuture<List<Question>>> histories=latest.stream().map(q->v2.versions(q.questionId())).toList();
                    return java.util.concurrent.CompletableFuture.allOf(histories.toArray(java.util.concurrent.CompletableFuture[]::new)).thenApply(done->{
                        Map<UUID,String> names=new HashMap<>();catalog.forEach(c->names.put(c.id(),c.name()));topicReads.forEach(f->f.join().forEach(c->names.put(c.id(),c.name())));
                        Map<UUID,Question> versions=new HashMap<>();histories.forEach(f->f.join().forEach(q->versions.put(q.versionId(),q)));
                        Map<UUID,String> metadata=new HashMap<>();
                        for(Quiz quiz:quizzes){Set<String> labels=new LinkedHashSet<>();for(UUID id:quiz.questionVersionIds()){Question q=versions.get(id);if(q!=null){if(names.containsKey(q.subjectId()))labels.add(names.get(q.subjectId()));if(names.containsKey(q.topicId()))labels.add(names.get(q.topicId()));}}metadata.put(quiz.id(),String.join(" · ",labels));}
                        listMetadata=Map.copyOf(metadata);return quizzes;
                    });
                });
            });
        });
    }
    private void list() {
        footer.getChildren().clear();
        workspace.getChildren().setAll(label("Bộ đề của tôi", "page-title"), button("Thử tải lại", this::list));
        run(this::loadList, values -> {
            TextField find=field("Tìm tên bộ đề, môn hoặc chương");find.setId("quiz-list-search");
            VBox rows=new VBox(12);rows.setId("quiz-list-rows");Label total=label("","section-title");
            ComboBox<String> sort=new ComboBox<>();sort.getItems().setAll("Tên A–Z","Tên Z–A");sort.getSelectionModel().selectFirst();
            Runnable display=()->{rows.getChildren().clear();
                var ordered=values.stream().filter(q->(q.title()+" "+listMetadata.getOrDefault(q.id(),"")).toLowerCase(Locale.ROOT).contains(find.getText().strip().toLowerCase(Locale.ROOT))).sorted(sort.getSelectionModel().getSelectedIndex()==0?Comparator.comparing(Quiz::title,String.CASE_INSENSITIVE_ORDER):Comparator.comparing(Quiz::title,String.CASE_INSENSITIVE_ORDER).reversed()).toList();
                total.setText("Danh sách bộ đề ("+ordered.size()+")");
                for(Quiz q:ordered){
                    Label state=label("READY".equals(q.status())?"Sẵn sàng giao":"Đã lưu","qa-badge");state.getStyleClass().add("qa-easy");
                    VBox info=new VBox(8,label(q.title(),"section-title"),label("Số câu hỏi: "+q.questionVersionIds().size(),"muted"),label(listMetadata.getOrDefault(q.id(),""),"muted"));info.setMinWidth(0);HBox.setHgrow(info,Priority.ALWAYS);
                    FlowPane actions=new FlowPane(8,8,button("Chỉnh sửa bộ đề",()->edit(q)),primary("Giao cho lớp",()->assign.accept(q.id())));
                    state.setWrapText(false);state.setMinWidth(125);actions.setMinWidth(270);
                    GridPane row=new GridPane();row.setHgap(16);row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    ColumnConstraints picture=new ColumnConstraints(48),text=new ColumnConstraints();text.setHgrow(Priority.ALWAYS);text.setMinWidth(80);ColumnConstraints statusColumn=new ColumnConstraints(130),actionColumn=new ColumnConstraints(270);
                    row.getColumnConstraints().setAll(picture,text,statusColumn,actionColumn);row.add(iconTile("file",48),0,0);row.add(info,1,0);row.add(state,2,0);row.add(actions,3,0);row.getStyleClass().addAll("qa-panel","quiz-list-row");rows.getChildren().add(row);
                }
                if(ordered.isEmpty())rows.getChildren().add(label(values.isEmpty()?"Chưa có bộ đề. Tạo bộ đề đầu tiên của bạn.":"Không tìm thấy bộ đề. Xóa từ khóa để thử lại.","muted"));
            };
            find.textProperty().addListener((p,o,n)->display.run());sort.setOnAction(e->display.run());
            find.setPrefWidth(360);find.setMinWidth(210);HBox toolbar=row(find,primary("+ Tạo bộ đề mới",this::start));
            BorderPane header=new BorderPane();header.setLeft(label("Bộ đề của tôi","page-title"));header.setRight(toolbar);
            BorderPane listHeading=new BorderPane();listHeading.setLeft(total);listHeading.setRight(row(label("Sắp xếp:","muted"),sort));
            Button refresh=button("Làm mới",this::list);refresh.setGraphic(icon("clock"));
            workspace.getChildren().setAll(header,label("Quản lý, chỉnh sửa và giao các bộ đề kiểm tra cho lớp học.","muted"),refresh,listHeading,rows);display.run();
        });
    }

    private void start() {
        resetDraft();render(); loadBanks();
    }
    private void resetDraft() {
        composing=true; saved=null; selected.clear(); replacements.clear(); title.setText(""); dirty=false; editingDirty=false;
        editingQuizId=null;uncertain=false; step=1; manual=null; editorHost.getChildren().clear(); manualMode=false; filter=null; search="";
        sourceMode="CHOOSE";subjectId=null;topicId=null;topics=List.of();
        pendingItems.clear();previewOrder.clear();savedPreviewOrder.clear();sourceDocumentId=null;editingPending=null;previewOrigin="MANUAL";
        sourceDirty=false;aiReview=null;aiSetup=null;selectedForRemoval.clear();reviewSave=null;saveReason=null;aiGenerate=null;
    }
    private record ExistingQuiz(List<Bank> banks,List<Question> versions){}
    private void edit(Quiz quiz) {
        // The list contains latest questions, so resolve historical versions before editing.
        run(()->v2.banks().thenCompose(bankValues->v2.questions(null).thenCompose(latest->{
            Map<UUID,Question> byVersion=new java.util.concurrent.ConcurrentHashMap<>();
            return java.util.concurrent.CompletableFuture.allOf(latest.stream().map(q->v2.versions(q.questionId()).thenAccept(history->history.forEach(v->byVersion.put(v.versionId(),v)))).toArray(java.util.concurrent.CompletableFuture[]::new))
                .thenApply(ignored->{
                    List<Question> ordered=new ArrayList<>();
                    for(UUID id:quiz.questionVersionIds()){
                        Question q=byVersion.get(id);
                        if(q==null||!approved(q))throw new IllegalStateException("Không tải được phiên bản đã duyệt của bộ đề.");
                        ordered.add(q);
                    }
                    return new ExistingQuiz(bankValues,ordered);
                });
        })),loaded->{resetDraft();sourceMode="MANUAL";editingQuizId=quiz.id();title.setText(quiz.title());dirty=false;banks=loaded.banks();selected.addAll(loaded.versions());render();run(v2::subjects,s->{subjects=s;sourceView();});},
            error->feedback.setText("Không tải được đầy đủ phiên bản đã duyệt. Bộ đề chưa thay đổi; tải lại danh sách và thử lại."));
    }
    private void loadBanks() {
        source.getChildren().setAll(button("Thử tải lại ngân hàng",this::loadBanks));
        run(()->v2.banks().thenCompose(values->{banks=values;return v2.subjects();}), values->{subjects=values; sourceView();});
    }
    private void render() {
        if(step==1&&"CHOOSE".equals(sourceMode)){methodChoice();return;}
        count.setText("Đã thêm "+selected.size()+" câu hỏi · Đã duyệt: "+selected.stream().filter(QuizBuilderController::approved).count()+" · Chờ duyệt: "+selected.stream().filter(q->!approved(q)).count()+" · Không hợp lệ: "+selected.stream().filter(q->!validExisting(q)).count());
        Label titleLabel=label("Tên bộ đề *","small-heading");titleLabel.setLabelFor(title);
        workspace.getChildren().setAll(label(step==2?"Kiểm tra & lưu":editingQuizId==null?(manualMode?"Tạo bộ đề – Tạo thủ công":"Tạo bộ đề"):"Chỉnh sửa bộ đề", "page-title"),
            stepper(step), titleLabel,title,titleError,count);
        if(step==1&&manualMode&&"MANUAL".equals(sourceMode))workspace.getChildren().removeAll(titleLabel,title,titleError);
        if(step==1&&"AI".equals(sourceMode)&&selected.isEmpty())workspace.getChildren().remove(count);
        if(step==1){
            if(!selected.isEmpty()){VBox added=new VBox(6);for(int i=0;i<selected.size();i++){Question q=selected.get(i);added.getChildren().add(new FlowPane(8,8,label((i+1)+". "+shortStem(q)+" · "+status(q),"caption"),button("Sửa câu "+(i+1),()->{if(editingDirty&&!discardEditor())return;manualMode=true;editorHost.getChildren().setAll(questionEditor(q));editingDirty=false;sourceView();}),button("Bỏ khỏi bộ đề "+(i+1),()->{selected.remove(q);dirty=true;render();sourceView();})));}TitledPane addedPane=new TitledPane("Câu đã thêm vào bộ đề ("+selected.size()+")",added);addedPane.setExpanded(false);workspace.getChildren().add(addedPane);}
            Button back=button("Quay lại phương thức",()->{if((editingDirty||sourceDirty||!pendingItems.isEmpty())&&!discardEditor())return;manual=null;editorHost.getChildren().clear();editingDirty=false;sourceDirty=false;pendingItems.clear();aiReview=null;aiSetup=null;sourceMode="CHOOSE";render();});
            workspace.getChildren().addFirst(back);workspace.getChildren().add(source);
            Label nextHint=label("AI".equals(sourceMode)?"Tạo câu hỏi xem trước, kiểm tra nội dung rồi tiếp tục.":"Thêm câu hỏi vào bộ đề trước khi tiếp tục.","caption");
            nextHint.setMaxWidth(420);
            footer.getChildren().setAll(button("Hủy",()->{if(confirmLeave()){composing=false;list();}}),nextHint,primary("Tiếp tục",this::continueDraft));
            if(manualMode&&"MANUAL".equals(sourceMode)){Node backNode=workspace.getChildren().removeFirst(),titleNode=workspace.getChildren().removeFirst(),stepNode=workspace.getChildren().removeFirst();Region space=new Region();HBox.setHgrow(space,Priority.ALWAYS);workspace.getChildren().addFirst(titleNode);workspace.getChildren().addFirst(row(backNode,space,stepNode));}

        } else {
            if(aiReview!=null){workspace.getChildren().removeAll(count,titleLabel,title);TitledPane info=collapsed("Tên bộ đề: "+title.getText(),new VBox(6,titleLabel,title));workspace.getChildren().add(info);}
            renderReview();
            Button save=primary(editingQuizId==null?"Lưu bộ đề":"Lưu thay đổi",this::save);
            reviewSave=save;saveReason=label("","feedback");saveReason.setMaxWidth(460);
            save.setDisable(selected.isEmpty()||!pendingItems.isEmpty()||selected.stream().anyMatch(q->!approved(q))||uncertain||editingDirty);
            if(save.isDisabled())save.setTooltip(new Tooltip(uncertain?"Tải lại danh sách để kiểm tra kết quả lần lưu trước.":"Cần ít nhất một câu đã duyệt; lưu hoặc hủy nội dung đang sửa và duyệt mọi bản nháp."));
            workspace.getChildren().addAll(review,editorHost);
            footer.getChildren().setAll(button("Quay lại",()->{step=1;render();sourceView();}),saveReason,save);
            updateAiSave();
            if(uncertain)workspace.getChildren().addAll(label("Chưa xác định máy chủ đã lưu hay chưa. Kiểm tra danh sách trước khi tạo lại để tránh trùng.","feedback"),button("Kiểm tra danh sách bộ đề",this::reconcile));
        }
    }
    private static com.quizai.admin.ui.components.LineIcon icon(String kind){var icon=new com.quizai.admin.ui.components.LineIcon();icon.setKind(kind);return icon;}
    private StackPane iconTile(String kind,int size){
        var glyph=icon(kind);glyph.setScaleX(size>=64?2.4:1.3);glyph.setScaleY(size>=64?2.4:1.3);
        StackPane tile=new StackPane(new javafx.scene.Group(glyph));tile.setMinSize(size,size);tile.setPrefSize(size,size);tile.setMaxSize(size,size);tile.getStyleClass().add("quiz-icon-tile");return tile;
    }
    private HBox stepper(int current){
        HBox steps=new HBox(12);steps.setFillHeight(false);steps.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        for(int i=1;i<=2;i++){Label circle=label(String.valueOf(i),i==current?"quiz-step-active":"quiz-step-circle");Label text=label(i==1?"Thiết lập":"Kiểm tra & lưu",i==current?"small-heading":"muted");steps.getChildren().add(row(circle,text));if(i==1){Region line=new Region();line.getStyleClass().add("quiz-step-line");line.setPrefSize(100,2);steps.getChildren().add(line);}}
        return steps;
    }
    private void methodChoice(){
        GridPane methods=new GridPane();methods.setHgap(16);methods.setVgap(12);methods.setId("quiz-methods");
        String[] names={"Tạo bằng AI","Tạo thủ công","Từ ngân hàng câu hỏi","Nhập từ PDF"},modes={"AI","MANUAL","BANK","PDF"},icons={"spark","clipboard","layers","file"};
        String[] descriptions={"Tạo câu hỏi theo môn, chương và yêu cầu của bạn. Kiểm tra nội dung trước khi duyệt.","Tự soạn nội dung, phương án và đáp án theo môn học.","Tái sử dụng câu hỏi đã lưu. Không tạo bản sao câu hỏi.","Nhập PDF có lớp văn bản, phân loại và kiểm tra các câu trích xuất."};
        for(int i=0;i<4;i++){
            if(i<2){ColumnConstraints column=new ColumnConstraints();column.setPercentWidth(50);column.setHgrow(Priority.ALWAYS);methods.getColumnConstraints().add(column);}
            String mode=modes[i];Label heading=label(names[i],"quiz-method-title"),description=label(descriptions[i],"muted");description.setMaxWidth(300);description.setMinHeight(64);description.setAlignment(javafx.geometry.Pos.TOP_CENTER);description.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            Button cta=primary(names[i],()->chooseSource(mode));cta.setMaxWidth(Double.MAX_VALUE);cta.setMinWidth(0);
            VBox card=new VBox(10,iconTile(icons[i],48),heading,description,cta);card.setAlignment(javafx.geometry.Pos.CENTER);card.setMinWidth(0);card.getStyleClass().addAll("card","qa-method-card");methods.add(card,i%2,i/2);
        }
        Label question=label("Bạn muốn tạo bộ đề theo cách nào?","quiz-choice-title");question.setMaxWidth(Double.MAX_VALUE);question.setAlignment(javafx.geometry.Pos.CENTER);
        VBox panel=new VBox(16,question,methods);panel.getStyleClass().add("quiz-choice-panel");
        workspace.getChildren().setAll(button("Quay lại",()->{if(confirmLeave()){composing=false;list();}}),label("Tạo bộ đề","page-title"),panel);footer.getChildren().clear();
    }
    private void chooseSource(String mode){
        if(mode.equals(sourceMode)){if("MANUAL".equals(mode)){manualMode=true;sourceView();}return;}
        if((sourceDirty||editingDirty||!pendingItems.isEmpty())&&!discardEditor())return;
        manual=null;editorHost.getChildren().clear();pendingItems.clear();editingPending=null;editingDirty=false;sourceDirty=false;aiReview=null;aiSetup=null;
        sourceDocumentId=null;previewOrigin="MANUAL";sourceMode=mode;manualMode="MANUAL".equals(mode);render();sourceView();
    }
    private void continueDraft() {
        if(isBusy()){feedback.setText("Đang chờ máy chủ xác nhận. Vui lòng đợi kết quả hiện tại.");return;}
        if(validate(false)){step=2;render();return;}
        String message=titleError.getText().isEmpty()?feedback.getText():titleError.getText();
        com.quizai.admin.ui.components.Toast.show(workspace,message,com.quizai.admin.ui.components.Toast.Kind.ERROR);
    }
    private boolean validate(boolean saving) {
        titleError.setText(title.getText().trim().isEmpty()||title.getText().trim().length()>200?"Nhập tên bộ đề từ 1 đến 200 ký tự.":"");
        if(!titleError.getText().isEmpty()){title.requestFocus();return false;}
        if((selected.isEmpty()&&pendingItems.isEmpty())||selected.size()+pendingItems.size()>200){feedback.setText("Thêm từ 1 đến 200 câu hỏi.");return false;}
        if(saving&&(editingDirty||selected.stream().anyMatch(q->!approved(q)||!validExisting(q)))){feedback.setText("Lưu nội dung đang sửa, kiểm tra câu không hợp lệ và duyệt các câu hỏi nháp trước.");return false;}
        return true;
    }
    private void sourceView() {
        if("CHOOSE".equals(sourceMode)){source.getChildren().setAll(label("Tự soạn câu hỏi, nhập một đề PDF có sẵn hoặc tạo câu hỏi bằng AI. Mỗi cách mở một vùng làm việc riêng.","muted"));return;}
        if("PDF".equals(sourceMode)){pdfSource();return;}
        if("AI".equals(sourceMode)){aiSource();return;}
        if(manualMode){
            if(!editorHost.getChildren().isEmpty())source.getChildren().setAll(editorHost);
            else {if(manual==null)manual=questionEditor(null);source.getChildren().setAll(manual);}
            if(activeClassification!=null&&!footer.getChildren().contains(activeClassification))footer.getChildren().addFirst(activeClassification);
            if(activeSubmit!=null){footer.getChildren().removeIf(n->n instanceof Button b&&b.getText().equals("Lưu câu hỏi (chờ duyệt)"));footer.getChildren().addFirst(activeSubmit);if(footer.getChildren().stream().noneMatch(n->n instanceof Button b&&b.getText().equals("Từ ngân hàng")))footer.getChildren().addFirst(button("Từ ngân hàng",()->{manualMode=false;sourceView();}));}
            if(activeClassification!=null){footer.getChildren().remove(activeClassification);footer.getChildren().addFirst(activeClassification);}
            return;
        }
        TextField find=field("Tìm câu hỏi");find.setText(search);
        VBox rows=new VBox(10); rows.setId("quiz-bank-questions");
        Runnable display=()->{rows.getChildren().clear();for(Question q:questions)if(q.stem().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))rows.getChildren().add(bankQuestion(q));if(rows.getChildren().isEmpty())rows.getChildren().add(label("Chưa có câu hỏi phù hợp.","muted"));};
        find.textProperty().addListener((p,o,n)->{search=n;display.run();});
        source.getChildren().setAll(label("Tên bộ đề *","small-heading"),title,titleError,button("Tự soạn",()->{manualMode=true;sourceView();}),button("Chọn theo môn / chương",()->source.getChildren().setAll(new com.quizai.admin.ui.components.QuestionPicker(v2,onExpired,values->{values.forEach(this::add);render();sourceView();}))),find,button("Thử tải lại câu hỏi",this::sourceView),rows);
        run(()->v2.questions(null),v->{questions=v;display.run();});
    }
    private VBox bankQuestion(Question q) {
        VBox history=new VBox(8);
        Button toggle=button(contains(q.versionId())?"Bỏ":"Thêm",()->{if(contains(q.versionId()))selected.removeIf(v->v.versionId().equals(q.versionId()));else add(q);dirty=true;render();sourceView();});
        toggle.setId("quiz-add-"+q.versionId());toggle.setDisable(!approved(q));
        if(!approved(q))toggle.setTooltip(new Tooltip("Chỉ chọn phiên bản đã duyệt. Xem lịch sử để chọn phiên bản đã duyệt trước đó."));
        FlowPane actions=new FlowPane(10,8,toggle,button("Lịch sử phiên bản",()->run(()->v2.versions(q.questionId()),values->{history.getChildren().clear();for(Question v:values)history.getChildren().add(bankQuestionWithoutHistory(v));})),
            button("Sửa / phân loại trong bộ đề",()->{if(editingDirty&&!discardEditor())return;manualMode=true;editorHost.getChildren().setAll(questionEditor(q));editingDirty=false;sourceView();}));
        if(!approved(q))actions.getChildren().add(button("Đưa vào bước kiểm tra",()->{add(q);render();sourceView();}));
        return card(label(shortStem(q),"small-heading"),label(status(q),"caption"),actions,history);
    }
    private VBox bankQuestionWithoutHistory(Question q) {
        Button add=button(contains(q.versionId())?"Đã thêm":"Thêm phiên bản "+q.versionNo(),()->{add(q);render();sourceView();});
        add.setId("quiz-add-"+q.versionId());add.setDisable(!approved(q)||contains(q.versionId()));
        return card(label(shortStem(q)+" · "+status(q),"caption"),add);
    }
    private void add(Question q) {if(!contains(q.versionId())&&selected.size()<200){selected.add(q);dirty=true;}else if(selected.size()>=200)feedback.setText("Mỗi bộ đề tối đa 200 câu.");}
    private void renderReview() {
        review.getChildren().clear();
        if(aiReview==null&&!selected.isEmpty()){
            FlowPane actions=new FlowPane(8,8,button("Duyệt tất cả câu hỏi hợp lệ",this::approveSelected),button("Chọn tất cả",()->{selected.forEach(q->selectedForRemoval.add(q.versionId()));render();}),button("Xóa câu hỏi đã chọn",()->{
                long n=selected.stream().filter(q->selectedForRemoval.contains(q.versionId())).count();if(n==0)return;
                Alert confirm=new Alert(Alert.AlertType.CONFIRMATION,"Bỏ "+n+" câu khỏi bộ đề đang tạo? Câu hỏi trong ngân hàng vẫn được giữ.",ButtonType.CANCEL,ButtonType.OK);confirm.initOwner(workspace.getScene().getWindow());
                confirm.getDialogPane().getStyleClass().addAll("qa-design","quiz-catalog-dialog");confirm.getDialogPane().getStylesheets().add(getClass().getResource("/css/quizai-design.css").toExternalForm());
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){selected.removeIf(q->selectedForRemoval.contains(q.versionId()));selectedForRemoval.clear();dirty=true;render();}
            }),button("Mở rộng tất cả",()->review.getChildren().stream().filter(TitledPane.class::isInstance).map(TitledPane.class::cast).forEach(p->p.setExpanded(true))),button("Thu gọn tất cả",()->review.getChildren().stream().filter(TitledPane.class::isInstance).map(TitledPane.class::cast).forEach(p->p.setExpanded(false))));
            actions.getStyleClass().add("ai-review-toolbar");review.getChildren().add(actions);
        }
        if(aiReview!=null){
            if("PDF".equals(sourceMode)){
                CatalogSelection classification=catalog(subjectId,topicId,false);
                review.getChildren().add(collapsed("Môn / chương cho các câu nhập từ PDF",classification));
                review.getChildren().add(button("Áp dụng phân loại cho câu chưa lưu",()->{if(classification.subject.getValue()==null||classification.topic.getValue()==null){feedback.setText("Chọn môn và chương để phân loại câu hỏi.");return;}if(editingDirty&&!editorHost.getChildren().isEmpty()&&!discardEditor())return;editorHost.getChildren().clear();editingDirty=false;subjectId=classification.subject.getValue().id();topicId=classification.topic.getValue().id();for(var draft:aiReview.drafts)if(draft.persisted==null){var i=draft.item;draft.item=new TeacherAuthoringApiClient.Item(i.sourceIndex(),i.stem(),i.options(),subjectId,topicId,i.difficulty(),i.warnings());draft.confirmed=false;}aiReview.catalog(subjects,topics);}));
            }
            review.getChildren().add(aiReview);
        }
        if(aiReview==null&&!pendingItems.isEmpty())review.getChildren().add(previewList());
        for(int i=0;i<selected.size();i++){
            Question q=selected.get(i);int index=i;
            VBox details=new VBox(8);showDetails(details,q);
            Button up=button("Lên",()->move(index,-1)),down=button("Xuống",()->move(index,1));up.setDisable(i==0||!pendingItems.isEmpty());down.setDisable(i==selected.size()-1||!pendingItems.isEmpty());
            FlowPane actions=new FlowPane(10,8,button("Xem",()->showDetails(details,q)),button("Sửa",()->{
                if(editingDirty&&!discardEditor())return;
                manual=null;editingDirty=false;
                editorHost.getChildren().setAll(questionEditor(q));
                editingDirty=false;
            }),button("Bỏ",()->{selected.remove(q);replacements.remove(q.versionId());dirty=true;render();}),up,down);
            if(!approved(q))actions.getChildren().add(primary("Kiểm tra & duyệt",()->{
                showDetails(details,q);
                Button approve=button("Xác nhận duyệt phiên bản "+q.versionNo(),()->run(()->v2.approve(q),v->{
                    if(!approved(v)||!v.questionId().equals(q.questionId())||!v.versionId().equals(q.versionId())){feedback.setText("Máy chủ chưa xác nhận phiên bản đã duyệt.");return;}
                    UUID old=replacements.remove(q.versionId());
                    int insertion=index;
                    if(old!=null)for(int j=0;j<selected.size();j++)if(selected.get(j).versionId().equals(old)){insertion=j;break;}
                    selected.removeIf(item->item.versionId().equals(q.versionId())||(old!=null&&item.versionId().equals(old))||item.versionId().equals(v.versionId()));
                    selected.add(Math.min(insertion,selected.size()),v);dirty=true;render();
                }));details.getChildren().add(approve);
            }));
            Label approval=label(approved(q)?"Đã duyệt":"Chờ duyệt","qa-badge");approval.getStyleClass().add(approved(q)?"qa-easy":"qa-medium");approval.setWrapText(false);approval.setMinWidth(100);
            CheckBox choose=new CheckBox("Chọn câu "+(i+1));choose.setSelected(selectedForRemoval.contains(q.versionId()));choose.setOnAction(e->{if(choose.isSelected())selectedForRemoval.add(q.versionId());else selectedForRemoval.remove(q.versionId());});
            VBox reviewRow=card(row(choose,approval),label(status(q)+" · "+BankBrowseModel.difficulty(q.difficulty())+" · "+topics.stream().filter(t->t.id().equals(q.topicId())).map(CatalogItem::name).findFirst().orElse("Chưa phân loại"),"caption"),details,actions);reviewRow.getStyleClass().add("quiz-review-row");TitledPane question=new TitledPane("Câu "+(i+1)+". "+shortStem(q),reviewRow);question.setExpanded(true);review.getChildren().add(question);
        }
    }
    private void approveSelected(){
        if(isBusy())return;Map<UUID,Question> acknowledgements=new LinkedHashMap<>();List<Question> pending=selected.stream().filter(q->!approved(q)&&validExisting(q)).toList();if(pending.isEmpty())return;
        Runnable apply=()->{for(Question q:acknowledgements.values()){int at=0;for(int i=0;i<selected.size();i++)if(selected.get(i).versionId().equals(q.versionId())){at=i;break;}UUID old=replacements.remove(q.versionId());if(old!=null)for(int i=0;i<selected.size();i++)if(selected.get(i).versionId().equals(old)){at=i;break;}selected.removeIf(v->v.versionId().equals(q.versionId())||Objects.equals(v.versionId(),old));selected.add(Math.min(at,selected.size()),q);}dirty=true;render();};
        run(()->{java.util.concurrent.CompletableFuture<Void> chain=java.util.concurrent.CompletableFuture.completedFuture(null);for(Question q:pending)chain=chain.thenCompose(ignore->v2.approve(q).thenAccept(ack->{if(!approved(ack)||!ack.questionId().equals(q.questionId())||!ack.versionId().equals(q.versionId()))throw new IllegalStateException("Approval ACK mismatch");acknowledgements.put(q.versionId(),ack);}));return chain;},ignored->apply.run(),failure->{apply.run();feedback.setText("Chưa duyệt được toàn bộ. Các xác nhận máy chủ đã nhận vẫn được giữ; kiểm tra lại từng câu.");});
    }
    private void move(int index,int delta){Collections.swap(selected,index,index+delta);dirty=true;render();}
    private void showDetails(VBox host,Question q){host.getChildren().setAll(label(q.stem(),"small-heading"));for(QuestionOption o:q.options())host.getChildren().add(label(o.position()+". "+o.text()+(o.correct()?" — Đáp án đúng":""),"muted"));}
    private boolean discardEditor(){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Bỏ nội dung câu hỏi đang nhập chưa lưu?",ButtonType.CANCEL,ButtonType.OK);a.getDialogPane().getStyleClass().add("theme-light");return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    private VBox questionEditor(Question previous) { return questionEditor(previous,null); }
    private VBox questionEditor(Question previous,TeacherAuthoringApiClient.Item seed) {
        final UUID seedDocument=sourceDocumentId;final String seedOrigin=previewOrigin;
        TextArea stem=new TextArea(seed!=null?seed.stem():previous==null?"":previous.stem());stem.setPromptText("Nội dung câu hỏi *");stem.setWrapText(true);stem.setPrefRowCount(3);
        stem.textProperty().addListener((p,o,n)->{editingDirty=true;dirty=true;});
        ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("EASY","MEDIUM","HARD");difficulty.setValue(seed!=null?seed.difficulty():previous==null?"MEDIUM":previous.difficulty());
        difficulty.setConverter(new StringConverter<>(){public String toString(String d){return d==null?"":BankBrowseModel.difficulty(d);}public String fromString(String s){return null;}});
        CatalogSelection catalog=catalog(seed!=null?seed.subjectId():previous==null?subjectId:previous.subjectId(),seed!=null?seed.topicId():previous==null?topicId:previous.topicId());
        difficulty.setOnAction(e->{editingDirty=true;dirty=true;});
        VBox options=new VBox(8);ToggleGroup correct=new ToggleGroup();List<TextField> texts=new ArrayList<>();List<RadioButton> radios=new ArrayList<>();List<Button> removes=new ArrayList<>();
        Button more=button("Thêm lựa chọn",()->{});
        Runnable bounds=()->{more.setDisable(texts.size()>=10);removes.forEach(b->b.setDisable(texts.size()<=2));};
        Runnable addOption=()->{
            TextField text=field("Nội dung lựa chọn");RadioButton radio=new RadioButton();radio.setToggleGroup(correct);
            radio.setAccessibleText("Chọn đáp án đúng");radio.setTooltip(new Tooltip("Chọn phương án này làm đáp án đúng"));
            Label letter=label(String.valueOf((char)('A'+texts.size()))+".","quiz-option-letter");
            HBox line=row(radio,letter,text);HBox.setHgrow(text,Priority.ALWAYS);text.setMinWidth(70);
            Button remove=button("",()->{if(texts.size()<=2)return;radio.setToggleGroup(null);texts.remove(text);radios.remove(radio);options.getChildren().remove(line);removes.remove(line.getChildren().getLast());for(int index=0;index<options.getChildren().size();index++)((Label)((HBox)options.getChildren().get(index)).getChildren().get(1)).setText(String.valueOf((char)('A'+index))+".");bounds.run();editingDirty=true;dirty=true;});
            remove.setId("quiz-remove-option");javafx.scene.shape.SVGPath trash=new javafx.scene.shape.SVGPath();trash.setContent("M3 5 L17 5 M6 5 L6 2 L14 2 L14 5 M5 5 L6 19 L14 19 L15 5 M9 8 L9 16 M12 8 L12 16");trash.getStyleClass().add("icon-stroke");remove.setGraphic(trash);remove.setAccessibleText("Xóa lựa chọn");remove.setTooltip(new Tooltip("Xóa lựa chọn"));remove.getStyleClass().add("quiz-icon-button");
            line.getChildren().add(remove);texts.add(text);radios.add(radio);removes.add(remove);options.getChildren().add(line);bounds.run();
            text.textProperty().addListener((p,o,n)->{editingDirty=true;dirty=true;});radio.setOnAction(e->{editingDirty=true;dirty=true;});
        };
        int size=seed!=null?Math.max(4,seed.options().size()):previous==null?4:previous.options().size();for(int i=0;i<size;i++){addOption.run();if(seed!=null&&i<seed.options().size()){texts.get(i).setText(seed.options().get(i).text());radios.get(i).setSelected(seed.options().get(i).correct());}else if(previous!=null){texts.get(i).setText(previous.options().get(i).text());radios.get(i).setSelected(previous.options().get(i).correct());}}
        more.setOnAction(e->{if(texts.size()<10){addOption.run();editingDirty=true;dirty=true;}});more.setTooltip(new Tooltip("Từ 2 đến 10 lựa chọn."));
        VBox reconciliation=new VBox(8);
        Button submit=new Button("Lưu câu hỏi (chờ duyệt)");submit.setOnAction(event->{
            if(catalog.subject.getValue()==null||catalog.topic.getValue()==null){feedback.setText("Chọn môn học và chương cho câu hỏi trước khi lưu.");return;}
            if(catalog.subject.getValue()==null||catalog.topic.getValue()==null||texts.size()<2||texts.size()>10||stem.getText().isBlank()||stem.getText().trim().length()>20000||correct.getSelectedToggle()==null||texts.stream().anyMatch(t->t.getText().isBlank()||t.getText().trim().length()>10000)){
                feedback.setText("Nhập câu hỏi (tối đa 20.000 ký tự), 2–10 lựa chọn (tối đa 10.000 ký tự) và đúng một đáp án.");return;
            }
            if(previous==null&&selected.size()>=200){feedback.setText("Mỗi bộ đề tối đa 200 câu. Bỏ một câu trước khi thêm.");return;}
            Map<String,Object> body=new LinkedHashMap<>();body.put("stem",stem.getText().trim());body.put("difficulty",difficulty.getValue());
            if(seed!=null){body.put("sourceDocumentId",seedDocument);body.put("origin",seedOrigin);}
            body.put("subjectId",catalog.subject.getValue().id());body.put("topicId",catalog.topic.getValue().id());
            subjectId=catalog.subject.getValue().id();topicId=catalog.topic.getValue().id();
            List<Map<String,Object>> opts=new ArrayList<>();for(int i=0;i<texts.size();i++)opts.add(Map.of("text",texts.get(i).getText().trim(),"correct",radios.get(i).isSelected()));body.put("options",opts);
            run(()->previous==null?v2.createQuestion(body):v2.createVersion(previous.questionId(),body),q->questionSaved(q,previous,seed),error->{
                boolean unknown=!(error instanceof com.quizai.common.api.ApiException a&&a.status()>=400&&a.status()<500);
                feedback.setText(unknown?"Chưa xác định câu đã lưu hay chưa. Đối chiếu máy chủ trước khi gửi lại; nội dung được giữ.":"Máy chủ từ chối câu hỏi. Kiểm tra thông tin rồi thử lại; nội dung được giữ.");
                submit.setDisable(unknown);
                if(unknown)reconciliation.getChildren().setAll(button("Đối chiếu câu hỏi đã lưu",()->run(()->previous==null?v2.questions(null):v2.versions(previous.questionId()),values->{
                    reconciliation.getChildren().clear();
                    for(Question q:values)if(matchesRequest(q,body))reconciliation.getChildren().add(button("Dùng phiên bản máy chủ "+q.versionNo()+": "+shortStem(q),()->questionSaved(q,previous,seed)));
                    reconciliation.getChildren().add(button("Đã đối chiếu, chưa có câu — cho phép gửi lại",()->{submit.setDisable(false);reconciliation.getChildren().clear();}));
                })));
            });
        });
        Label stemLabel=label("Nội dung câu hỏi *","small-heading");stemLabel.setLabelFor(stem);
        Button cancel=button("Hủy nội dung câu hỏi",()->{if(!editingDirty||discardEditor()){editingDirty=false;manual=null;editorHost.getChildren().clear();if(step==1)sourceView();else render();}});
        if(seed!=null)return card(catalog,stemLabel,stem,options,more,new TitledPane("Độ khó",difficulty),submit,reconciliation,cancel);
        ToggleGroup catalogMode=new ToggleGroup();ToggleButton existing=new ToggleButton("Chọn sẵn"),create=new ToggleButton("Tạo mới");existing.setToggleGroup(catalogMode);create.setToggleGroup(catalogMode);existing.setSelected(true);
        existing.getStyleClass().add("qa-select");create.getStyleClass().add("qa-select");
        create.setOnAction(e->{catalogDialog(catalog,catalog.subject.getValue()!=null);existing.setSelected(true);});existing.setOnAction(e->existing.setSelected(true));
        VBox catalogBox=new VBox(10,row(icon("layers"),label("Chọn hoặc tạo môn / chương","section-title")),row(existing,create),catalog);catalogBox.getStyleClass().add("quiz-catalog-box");
        VBox left=card(row(icon("book"),label("Thông tin bộ đề","section-title")),label("Tên bộ đề *","small-heading"),title,titleError,catalogBox);
        VBox right=card(row(icon("clipboard"),label(previous==null?"2. Soạn câu hỏi":"2. Sửa thành phiên bản mới","section-title")),stemLabel,stem,label("Các phương án trả lời * — Chọn một đáp án đúng","muted"),options,more);
        GridPane grid=new GridPane();grid.setHgap(16);grid.setVgap(16);grid.setId("quiz-manual-grid");
        left.setMinWidth(0);right.setMinWidth(0);GridPane.setHgrow(left,Priority.ALWAYS);GridPane.setHgrow(right,Priority.ALWAYS);
        Runnable arrange=()->{grid.getChildren().clear();grid.getColumnConstraints().clear();boolean wide=workspace.getWidth()>=820;ColumnConstraints c=new ColumnConstraints();c.setPercentWidth(wide?46:100);grid.getColumnConstraints().add(c);if(wide){ColumnConstraints d=new ColumnConstraints();d.setPercentWidth(54);grid.getColumnConstraints().add(d);}grid.add(left,0,0);grid.add(right,wide?1:0,wide?0:1);};workspace.widthProperty().addListener((p,o,n)->arrange.run());arrange.run();
        ToggleGroup difficulties=new ToggleGroup();FlowPane segmented=new FlowPane(8,8);
        for(String value:List.of("EASY","MEDIUM","HARD")){ToggleButton t=new ToggleButton(BankBrowseModel.difficulty(value));t.getStyleClass().add("qa-select");t.setToggleGroup(difficulties);t.setSelected(value.equals(difficulty.getValue()));t.setOnAction(e->{t.setSelected(true);difficulty.setValue(value);});segmented.getChildren().add(t);}
        difficulty.setVisible(false);difficulty.setManaged(false);
        activeClassification=row(label("Phân loại & lưu","small-heading"),segmented);activeClassification.setId("quiz-classification");footer.getChildren().removeIf(n->"quiz-classification".equals(n.getId()));footer.getChildren().addFirst(activeClassification);
        activeSubmit=submit;footer.getChildren().removeIf(n->n instanceof Button b&&b.getText().equals("Lưu câu hỏi (chờ duyệt)"));footer.getChildren().addFirst(submit);
        return new VBox(12,grid,difficulty,cancel,reconciliation);
    }
    private void questionSaved(Question q,Question previous,TeacherAuthoringApiClient.Item seed){
        if(previous==null&&seed!=null){int order=previewOrder.getOrDefault(seed,pendingItems.indexOf(seed));long before=selected.stream().filter(item->savedPreviewOrder.getOrDefault(item.versionId(),Integer.MAX_VALUE)<order).count();
            if(!contains(q.versionId()))selected.add(Math.min(previewBase+(int)before,selected.size()),q);savedPreviewOrder.put(q.versionId(),order);dirty=true;
        }else if(previous==null)add(q);
        else {if(!contains(q.versionId()))selected.add(q);replacements.put(q.versionId(),previous.versionId());}
        if(seed!=null){pendingItems.remove(seed);editingPending=null;}
        editingDirty=false;manual=null;editorHost.getChildren().clear();render();if(step==1)sourceView();com.quizai.admin.ui.components.Toast.show(workspace,"Đã lưu câu hỏi — chờ duyệt",com.quizai.admin.ui.components.Toast.Kind.SUCCESS);feedback.setText("Đã lưu câu hỏi trên máy chủ — Chờ duyệt ở bước 2.");
    }
    private static boolean matchesRequest(Question q,Map<String,Object> body){
        if(!q.stem().equals(body.get("stem"))||!Objects.equals(q.subjectId(),body.get("subjectId"))||!Objects.equals(q.topicId(),body.get("topicId"))||!Objects.equals(q.difficulty(),body.get("difficulty")))return false;
        if(!(body.get("options") instanceof List<?> expected)||expected.size()!=q.options().size())return false;
        for(int i=0;i<expected.size();i++)if(!(expected.get(i) instanceof Map<?,?> option)||!Objects.equals(q.options().get(i).text(),option.get("text"))||!Objects.equals(q.options().get(i).correct(),option.get("correct")))return false;
        return true;
    }
    private CatalogSelection catalog(UUID initialSubject,UUID initialTopic) {
        return catalog(initialSubject,initialTopic,true);
    }
    private CatalogSelection catalog(UUID initialSubject,UUID initialTopic,boolean editorContext) {
        CatalogSelection selection=new CatalogSelection(subjects);
        subjects.stream().filter(s->s.id().equals(initialSubject)).findFirst().ifPresent(selection.subject::setValue);
        topics.stream().filter(t->Objects.equals(t.subjectId(),initialSubject)).forEach(selection.topic.getItems()::add);
        selection.topic.getItems().stream().filter(t->t.id().equals(initialTopic)).findFirst().ifPresent(selection.topic::setValue);
        selection.subject.valueProperty().addListener((p,oldValue,newValue)->{
            if(Boolean.TRUE.equals(selection.getProperties().get("refreshing")))return;
            selection.topic.getItems().clear();if(editorContext)editingDirty=true;dirty=true;
            if(newValue!=null)run(()->v2.topics(newValue.id()),values->{if(!Objects.equals(selection.subject.getValue(),newValue))return;UUID selectedTopic=selection.topic.getValue()==null?null:selection.topic.getValue().id();topics=values;selection.topic.getItems().setAll(values);values.stream().filter(t->t.id().equals(selectedTopic)).findFirst().ifPresent(selection.topic::setValue);});
        });
        selection.topic.setOnAction(e->{if(editorContext)editingDirty=true;dirty=true;});
        selection.getChildren().add(new FlowPane(10,8,button("+ Môn mới",()->catalogDialog(selection,false)),button("+ Thêm chương",()->catalogDialog(selection,true))));
        if(initialSubject!=null&&selection.topic.getItems().isEmpty()) javafx.application.Platform.runLater(()->{
            if(active&&!isBusy())run(()->v2.topics(initialSubject),values->{topics=values;selection.topic.getItems().setAll(values);values.stream().filter(t->t.id().equals(initialTopic)).findFirst().ifPresent(selection.topic::setValue);});
        });
        return selection;
    }
    private void catalogDialog(CatalogSelection selection,boolean chapter) {
        if(chapter&&selection.subject.getValue()==null){feedback.setText("Chọn môn trước khi tạo chương.");return;}
        com.quizai.admin.ui.components.CatalogDialogs.show(workspace.getScene().getWindow(),v2,chapter?selection.subject.getValue():null,onExpired,(parent,createdTopic)->{
            if(!active)return;
            List<CatalogItem> updated=new ArrayList<>(subjects);updated.removeIf(s->s.id().equals(parent.id()));updated.add(parent);subjects=List.copyOf(updated);
            UUID keepTopic=createdTopic!=null?createdTopic.id():selection.topic.getValue()==null?null:selection.topic.getValue().id();
            selection.getProperties().put("refreshing",true);selection.subject.getItems().setAll(subjects);selection.subject.setValue(parent);selection.getProperties().put("refreshing",false);
            // Topic ACK remains selected while the catalog read updates the remainder.
            if(createdTopic!=null){selection.topic.getItems().removeIf(t->t.id().equals(createdTopic.id()));selection.topic.getItems().add(createdTopic);selection.topic.setValue(createdTopic);}
            subjectId=parent.id();if(createdTopic!=null)topicId=createdTopic.id();
            run(()->v2.topics(parent.id()),values->{topics=values;selection.topic.getItems().setAll(values);values.stream().filter(t->t.id().equals(keepTopic)).findFirst().ifPresent(selection.topic::setValue);});
        });
    }
    private void pdfSource(){
        if(aiReview!=null){source.getChildren().setAll(label("Các câu đã nhập và chỉnh sửa được giữ nguyên. Trở lại bước kiểm tra để tiếp tục.","muted"),button("Trở lại câu hỏi",()->{step=2;render();}));return;}
        if(!pendingItems.isEmpty()||editingPending!=null){source.getChildren().setAll(previewList(),editorHost);return;}
        CatalogSelection catalog=catalog(subjectId,topicId);
        Button upload=button("Chọn và tải PDF đề có sẵn",()->{
            if(catalog.subject.getValue()==null||title.getText().isBlank()){feedback.setText("Nhập tên bộ đề và chọn môn trước khi tải PDF.");return;}
            javafx.stage.FileChooser chooser=new javafx.stage.FileChooser();chooser.setTitle("Nhập đề trắc nghiệm PDF có lớp văn bản");chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF","*.pdf"));
            java.io.File file=chooser.showOpenDialog(workspace.getScene().getWindow());if(file==null)return;
            importPdf(file.toPath(),catalog.subject.getValue().id());
        });
        source.getChildren().setAll(label("Nhập đúng đề từ PDF có lớp văn bản, tối đa 5 MiB / 200 trang. Không OCR; bố cục phức tạp và công thức cần kiểm tra thủ công. Tải tệp sẽ lưu tài liệu riêng, chưa tạo câu hỏi hay bộ đề.","muted"),catalog,upload);
    }
    public void importPdf(java.nio.file.Path path,UUID subject){
        if(!composing||subject==null||isBusy())return;subjectId=subject;sourceMode="PDF";
        run(()->api.study().upload(path).thenCompose(document->authoring.pdf(document.id(),subject)),preview->acceptPreview(preview,"MANUAL"));
    }
    private void acceptPreview(TeacherAuthoringApiClient.Preview preview,String origin){
        editorHost.getChildren().clear();editingPending=null;editingDirty=false;sourceDirty=false;
        pendingItems.clear();pendingItems.addAll(preview.questions());previewOrder.clear();savedPreviewOrder.clear();previewBase=selected.size();for(int i=0;i<pendingItems.size();i++)previewOrder.put(pendingItems.get(i),i);sourceDocumentId=preview.sourceDocumentId();previewOrigin=origin;dirty=true;
        if(pendingItems.isEmpty()){feedback.setText("Không nhận diện được câu hỏi. Nhập thủ công hoặc chọn PDF có định dạng Câu 1 / A. B. C. D.");return;}
        aiReview=new AiReviewWorkspace(preview.questions(),"AI".equals(origin),()->{dirty=true;updateAiSave();});aiReview.catalog(subjects,topics);step=2;render();feedback.setText("Đã nhận "+preview.questions().size()+" câu hỏi. Kiểm tra nội dung, phân loại và xác nhận duyệt trước khi lưu. "+String.join("\n",preview.warnings()));
    }
    private VBox previewList(){
        VBox list=new VBox(10,label("Câu xem trước — chưa lưu: "+pendingItems.size(),"section-title"));
        CatalogSelection bulk=catalog(subjectId,topicId);ComboBox<String> bulkDifficulty=new ComboBox<>();bulkDifficulty.getItems().setAll("Trung bình","Dễ","Khó");bulkDifficulty.getSelectionModel().selectFirst();
        TitledPane batch=new TitledPane("Phân loại hàng loạt",new VBox(8,bulk,bulkDifficulty,button("Áp dụng cho các câu chưa lưu",()->{
            if(bulk.subject.getValue()==null||bulk.topic.getValue()==null){feedback.setText("Chọn môn và chương trước.");return;}
            if(!editorHost.getChildren().isEmpty()&&editingDirty&&!discardEditor())return;editorHost.getChildren().clear();editingPending=null;editingDirty=false;
            subjectId=bulk.subject.getValue().id();topicId=bulk.topic.getValue().id();String d=List.of("MEDIUM","EASY","HARD").get(bulkDifficulty.getSelectionModel().getSelectedIndex());
            pendingItems.replaceAll(item->{TeacherAuthoringApiClient.Item changed=new TeacherAuthoringApiClient.Item(item.sourceIndex(),item.stem(),item.options(),subjectId,topicId,d,item.warnings());previewOrder.put(changed,previewOrder.getOrDefault(item,0));return changed;});dirty=true;render();if(step==1)sourceView();
        })));batch.setExpanded(false);list.getChildren().add(batch);
        for(TeacherAuthoringApiClient.Item item:List.copyOf(pendingItems))list.getChildren().add(card(label("Câu "+item.sourceIndex()+". "+item.stem(),"small-heading"),label(String.join("\n",item.warnings()),"feedback"),
            button("Chỉnh sửa câu "+item.sourceIndex(),()->{if(!editorHost.getChildren().isEmpty()&&editingDirty&&!discardEditor())return;editingPending=item;editorHost.getChildren().setAll(questionEditor(null,item));editingDirty=false;}),
            button("Xóa câu "+item.sourceIndex(),()->{pendingItems.remove(item);if(editingPending==item){editingPending=null;editingDirty=false;editorHost.getChildren().clear();}dirty=true;render();if(step==1)sourceView();})));
        return list;
    }
    private void aiSource(){
        if(aiSetup!=null){source.getChildren().setAll(aiSetup);aiSetupFooter();return;}
        ComboBox<CatalogItem> subject=new ComboBox<>();subject.getItems().setAll(subjects);subject.setPromptText("Chọn môn học trước");subject.setConverter(new StringConverter<>(){public String toString(CatalogItem c){return c==null?"":c.name();}public CatalogItem fromString(String s){return null;}});
        RadioButton whole=new RadioButton("Toàn bộ môn"),byChapter=new RadioButton("Theo chương");ToggleGroup scope=new ToggleGroup();whole.setToggleGroup(scope);byChapter.setToggleGroup(scope);whole.setSelected(true);
        TextArea prompt=new TextArea();prompt.setPromptText("Yêu cầu chung cho AI");prompt.setPrefRowCount(3);prompt.setWrapText(true);
        TextArea material=new TextArea();material.setPromptText("Học liệu tham khảo (tùy chọn; không bảo đảm độ chính xác tuyệt đối)");material.setPrefRowCount(3);material.setWrapText(true);
        prompt.textProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});material.textProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});
        Spinner<Integer> total=new Spinner<>(1,200,10);ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("Trung bình","Dễ","Khó");difficulty.getSelectionModel().selectFirst();
        VBox chapterRows=new VBox(8);Map<CatalogItem,CheckBox> checks=new LinkedHashMap<>();Map<UUID,TextArea> prompts=new LinkedHashMap<>();Label allocation=label("Chọn chương để xem phân bổ.","caption"),availability=label("Đang kiểm tra khả dụng Gemini…","muted");
        Runnable plan=()->{List<CatalogItem> selectedChapters=checks.entrySet().stream().filter(e->whole.isSelected()||e.getValue().isSelected()).map(Map.Entry::getKey).toList();int n=selectedChapters.size();allocation.setText(n==0?"Chưa chọn chương.":java.util.stream.IntStream.range(0,n).mapToObj(i->selectedChapters.get(i).name()+": "+(total.getValue()/n+(i<total.getValue()%n?1:0))+" câu").reduce("Phân bổ: ",(a,b)->a+"\n"+b));};
        Runnable loadChapters=()->{CatalogItem selectedSubject=subject.getValue();if(selectedSubject==null)return;
            Map<UUID,String> previousPrompts=new HashMap<>();prompts.forEach((id,text)->previousPrompts.put(id,text.getText()));Set<UUID> previousChecks=new HashSet<>();checks.forEach((c,b)->{if(b.isSelected())previousChecks.add(c.id());});
            sourceDirty=true;dirty=true;subjectId=selectedSubject.id();run(()->v2.topics(selectedSubject.id()),values->{
                if(!Objects.equals(subject.getValue(),selectedSubject))return;topics=values;chapterRows.getChildren().clear();checks.clear();prompts.clear();
                if(values.isEmpty())chapterRows.getChildren().add(label("Môn chưa có chương. Thêm chương hoặc tạo chương Kiến thức chung để bắt đầu.","muted"));
                for(CatalogItem chapter:values){CheckBox check=new CheckBox(chapter.name());check.setDisable(whole.isSelected());check.setSelected(previousChecks.contains(chapter.id())||Objects.equals(topicId,chapter.id()));TextArea specific=new TextArea(previousPrompts.getOrDefault(chapter.id(),""));specific.setPromptText("Yêu cầu riêng cho "+chapter.name());specific.setPrefRowCount(2);specific.setWrapText(true);specific.textProperty().addListener((property,oldText,newText)->{sourceDirty=true;dirty=true;});checks.put(chapter,check);prompts.put(chapter.id(),specific);check.setOnAction(event->{sourceDirty=true;dirty=true;plan.run();});TitledPane pane=new TitledPane("Yêu cầu riêng của chương",specific);pane.setExpanded(false);chapterRows.getChildren().add(new VBox(6,check,pane));}plan.run();});};
        boolean[] refreshingCatalog={false};
        subject.valueProperty().addListener((p,oldValue,newValue)->{if(refreshingCatalog[0])return;chapterRows.getChildren().clear();checks.clear();prompts.clear();if(newValue!=null)loadChapters.run();});
        java.util.function.Consumer<Boolean> createCatalog=chapter->{if(chapter&&subject.getValue()==null){feedback.setText("Chọn môn trước khi thêm chương.");return;}
            com.quizai.admin.ui.components.CatalogDialogs.show(workspace.getScene().getWindow(),v2,chapter?subject.getValue():null,onExpired,(parent,createdTopic)->{
                if(!active)return;boolean same=Objects.equals(subject.getValue(),parent);List<CatalogItem> updated=new ArrayList<>(subjects);updated.removeIf(s->s.id().equals(parent.id()));updated.add(parent);subjects=List.copyOf(updated);
                if(!same){checks.clear();prompts.clear();}if(createdTopic!=null)topicId=createdTopic.id();refreshingCatalog[0]=true;subject.getItems().setAll(subjects);subject.setValue(parent);refreshingCatalog[0]=false;loadChapters.run();
            });};
        FlowPane catalogActions=new FlowPane(8,8,button("+ Môn mới",()->createCatalog.accept(false)),button("+ Thêm chương",()->createCatalog.accept(true)));
        FlowPane presets=new FlowPane(8,8);for(int value:new int[]{5,10,20,30,50})presets.getChildren().add(button(value+" câu",()->total.getValueFactory().setValue(value)));
        scope.selectedToggleProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;checks.values().forEach(c->c.setDisable(whole.isSelected()));plan.run();});total.valueProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;plan.run();});difficulty.valueProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});
        Button generate=primary("Tạo câu hỏi bằng AI",()->{
            if(isBusy())return;
            if(title.getText().isBlank()||title.getText().strip().length()>200){feedback.setText("Nhập tên bộ đề từ 1 đến 200 ký tự.");title.requestFocus();return;}
            List<CatalogItem> chapters=checks.entrySet().stream().filter(e->whole.isSelected()||e.getValue().isSelected()).map(Map.Entry::getKey).toList();
            if(subject.getValue()==null||chapters.isEmpty()||chapters.size()>total.getValue()){feedback.setText("Chọn môn, ít nhất một chương và số câu không nhỏ hơn số chương.");return;}
            Map<String,Object> request=new LinkedHashMap<>();request.put("subjectId",subject.getValue().id());request.put("prompt",prompt.getText());request.put("difficulty",List.of("MEDIUM","EASY","HARD").get(difficulty.getSelectionModel().getSelectedIndex()));
            List<Map<String,Object>> distribution=new ArrayList<>();for(int i=0;i<chapters.size();i++){CatalogItem c=chapters.get(i);distribution.add(Map.of("topicId",c.id(),"count",total.getValue()/chapters.size()+(i<total.getValue()%chapters.size()?1:0),"prompt",prompts.get(c.id()).getText()));}request.put("chapters",distribution);
            run(()->material.getText().isBlank()?authoring.generate(request):api.study().paste(title.getText().isBlank()?"Học liệu tạo đề":title.getText(),material.getText()).thenCompose(document->{request.put("documentId",document.id());return authoring.generate(request);}),preview->acceptPreview(preview,"AI"));
        });generate.setDisable(true);
        subject.setMaxWidth(Double.MAX_VALUE);subject.setId("builder-ai-subject");
        source.getChildren().setAll(label("Chọn môn học và phạm vi. Câu hỏi AI luôn cần được bạn kiểm tra trước khi sử dụng.","muted"),label("Môn học *","small-heading"),subject,catalogActions,label("Phạm vi kiến thức","small-heading"),row(whole,byChapter),chapterRows,label("Số câu hỏi và độ khó","small-heading"),row(total,difficulty),presets,allocation,collapsed("Yêu cầu chung",prompt),collapsed("Học liệu dán thêm (tùy chọn)",material),availability,generate);
        aiGenerate=generate;source.getChildren().remove(generate);
        for(Node node:source.getChildren())if(node instanceof TitledPane pane&&pane.getText().contains("tùy chọn"))pane.setExpanded(false);
        aiSetup=new VBox(12);aiSetup.getChildren().setAll(new ArrayList<>(source.getChildren()));source.getChildren().setAll(aiSetup);aiSetupFooter();
        run(authoring::availability,state->{availability.setText((state.available()?"":"AI chưa khả dụng: ")+state.reason());generate.setDisable(!state.available());});
    }
    private void save() {
        if(isBusy())return;
        if(aiReview!=null){saveAi();return;}
        if(uncertain||!validate(true))return;
        String name=title.getText().trim();List<UUID> ids=selected.stream().map(Question::versionId).toList();
        run(()->editingQuizId==null?v2.createQuiz(name,ids):v2.updateQuiz(editingQuizId,name,ids),this::complete,error->{
            uncertain=!(error instanceof com.quizai.common.api.ApiException a && a.status()>=400&&a.status()<500);
            render();feedback.setText(uncertain?"Chưa xác định kết quả lưu. Kiểm tra danh sách bộ đề trước khi thử lại.":"Không lưu được bộ đề. Nội dung vẫn được giữ; kiểm tra rồi thử lại.");
        });
    }
    private static TitledPane collapsed(String title,Node node){TitledPane p=new TitledPane(title,node);p.setExpanded(false);return p;}
    private void aiSetupFooter(){Label inline=label("","feedback");inline.setMaxWidth(440);inline.textProperty().bind(feedback.textProperty());footer.getChildren().setAll(button("Hủy",()->{if(confirmLeave()){composing=false;list();}}),inline,aiGenerate);if(aiReview!=null)footer.getChildren().add(button("Trở lại câu hỏi",()->{step=2;render();}));}
    private void updateAiSave(){
        if(reviewSave==null||saveReason==null)return;
        String why=selected.size()+(aiReview==null?0:aiReview.drafts.size())>200?"Bộ đề tối đa 200 câu hỏi.":selected.stream().anyMatch(q->!validExisting(q))?"Kiểm tra câu hỏi không hợp lệ trước khi lưu.":selected.stream().anyMatch(q->!approved(q))?"Duyệt các câu hỏi đã thêm trước đó.":uncertain?"Chưa rõ kết quả ghi trước. Đối chiếu máy chủ trước khi thử lại.":editingDirty?"Lưu hoặc hủy nội dung câu hỏi đang sửa.":title.getText().isBlank()||title.getText().strip().length()>200?"Nhập tên bộ đề từ 1 đến 200 ký tự.":aiReview!=null?aiReview.blockingReason():selected.isEmpty()?"Cần ít nhất một câu hỏi đã duyệt.":!pendingItems.isEmpty()?"Kiểm tra các câu chưa lưu trước.":"";
        saveReason.setText(why.isEmpty()?"Sẵn sàng lưu bộ đề.":why);reviewSave.setDisable(!why.isEmpty());
    }
    private void saveAi(){
        updateAiSave();if(reviewSave.isDisabled())return;
        var current=aiReview;var drafts=List.copyOf(current.drafts);var existingVersions=selected.stream().map(Question::versionId).toList();
        String quizTitle=title.getText().trim();UUID document=sourceDocumentId;
        Map<AiReviewWorkspace.Draft,Question> acknowledgements=new LinkedHashMap<>();
        run(()->{
            java.util.concurrent.CompletableFuture<Void> chain=java.util.concurrent.CompletableFuture.completedFuture(null);
            for(var draft:drafts)chain=chain.thenCompose(ignore->{
                var i=draft.item;Map<String,Object> body=new LinkedHashMap<>();body.put("stem",i.stem());body.put("subjectId",i.subjectId());body.put("topicId",i.topicId());body.put("difficulty",i.difficulty());
                if(draft.persisted==null){body.put("origin",previewOrigin);body.put("sourceDocumentId",document);}
                else{body.put("bankId",draft.persisted.bankId());body.put("origin",draft.persisted.origin());}
                body.put("options",i.options().stream().map(o->Map.of("text",o.text(),"correct",o.correct())).toList());
                var creation=draft.persisted==null?v2.createQuestion(body):matchesRequest(draft.persisted,body)?java.util.concurrent.CompletableFuture.completedFuture(draft.persisted):v2.createVersion(draft.persisted.questionId(),body);
                return creation.thenCompose(q->{acknowledgements.put(draft,q);return approved(q)?java.util.concurrent.CompletableFuture.completedFuture(q):v2.approve(q).thenApply(ack->{if(!q.questionId().equals(ack.questionId())||!q.versionId().equals(ack.versionId()))throw new IllegalStateException("Approval ACK mismatch");return ack;});}).thenAccept(q->{if(!approved(q))throw new IllegalStateException("Approval ACK missing");acknowledgements.put(draft,q);});
            });
            return chain.thenCompose(ignore->{var ids=java.util.stream.Stream.concat(existingVersions.stream(),drafts.stream().map(d->acknowledgements.get(d).versionId())).distinct().toList();return editingQuizId==null?v2.createQuiz(quizTitle,ids):v2.updateQuiz(editingQuizId,quizTitle,ids);});
        },quiz->{acknowledgements.forEach((d,q)->{d.persisted=q;d.edited=false;});complete(quiz);},error->{
            acknowledgements.forEach((d,q)->{d.persisted=q;d.edited=false;});current.refresh();
            uncertain=!(error instanceof com.quizai.common.api.ApiException a&&a.status()>=400&&a.status()<500);
            updateAiSave();feedback.setText(AuthController.friendly(error)+(uncertain?" Chưa tự thử lại; đối chiếu danh sách để tránh tạo trùng.":" Các ACK đã nhận được giữ lại."));
            saveReason.setText(feedback.getText());
            if(uncertain)workspace.getChildren().add(button("Kiểm tra danh sách bộ đề",this::reconcile));
        });
    }
    private void reconcile() {
        run(v2::quizzes,values->{
            VBox matches=new VBox(8,label("Đối chiếu danh sách máy chủ; chọn bộ đề nếu lần lưu trước đã thành công.","muted"));
            for(Quiz q:values)matches.getChildren().add(card(label(q.title()+" · "+q.questionVersionIds().size()+" câu hỏi","caption"),button("Mở bộ đề này",()->complete(q))));
            if(aiReview==null)matches.getChildren().add(button("Đã kiểm tra, chưa có bộ đề — cho phép thử lại",()->{uncertain=false;render();}));
            else matches.getChildren().add(label("Nếu chưa có bộ đề, kiểm tra các câu đã lưu trong Ngân hàng trước khi tạo lại. Không tự gửi lại thao tác ghi chưa rõ kết quả.","feedback"));workspace.getChildren().add(matches);
        });
    }
    private void complete(Quiz q) {
        com.quizai.admin.ui.components.Toast.show(workspace,"Đã lưu bộ đề.",com.quizai.admin.ui.components.Toast.Kind.SUCCESS);
        footer.getChildren().clear();
        saved=q;dirty=false;editingDirty=false;
        workspace.getChildren().setAll(label("Đã lưu bộ đề thành công","page-title"),label(q.title(),"section-title"),label(q.questionVersionIds().size()+" câu hỏi","caption"),new FlowPane(10,8,button("Xem bộ đề vừa tạo",()->edit(q)),primary("Giao cho lớp",()->assign.accept(q.id())),button("Tạo bộ đề mới",()->{resetDraft();render();}),button("Về danh sách bộ đề",()->{composing=false;list();})));
    }
    private boolean contains(UUID id){return selected.stream().anyMatch(q->q.versionId().equals(id));}
    private static boolean approved(Question q){return "APPROVED".equals(q.approvalStatus());}
    private static boolean validExisting(Question q){return q.stem()!=null&&!q.stem().isBlank()&&q.options()!=null&&q.options().size()>=2&&q.options().stream().filter(QuestionOption::correct).count()==1&&q.options().stream().allMatch(o->o.text()!=null&&!o.text().isBlank());}
    private static String status(Question q){return (approved(q)?"Đã duyệt":"Chờ duyệt")+" · Phiên bản "+q.versionNo();}
    private static String shortStem(Question q){return q.stem().length()>180?q.stem().substring(0,180)+"…":q.stem();}
    protected static Button button(String text,Runnable action){Button b=AsyncController.button(text,action);b.getStyleClass().add("qa-button");return b;}
    private static Button primary(String text,Runnable action){Button b=button(text,action);b.getStyleClass().addAll("primary","qa-primary");return b;}
}
