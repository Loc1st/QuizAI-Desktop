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
    @javafx.fxml.FXML private HBox footer;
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
    private UUID filter;
    private String search = "";
    private int step = 1;
    private boolean composing, dirty, editingDirty, manualMode, uncertain;
    private Quiz saved;
    private UUID editingQuizId;
    private List<CatalogItem> subjects=List.of(), topics=List.of();
    private UUID subjectId, topicId;
    private Bank preferredBank;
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

    public void configure(QuizApiClient api, Runnable expired, Consumer<UUID> assign) {
        configureApi(api, ()->{
            if(confirmLeave())expired.run();
            else feedback.setText("Phiên đăng nhập đã hết hạn. Nội dung vẫn được giữ tại đây. Chọn Đăng xuất để xác nhận rời trang và đăng nhập lại.");
        }); v2 = api.v2(); authoring=new TeacherAuthoringApiClient(api);this.assign = assign;
        footer.disableProperty().bind(workspace.disableProperty());
        title.setId("quiz-title"); title.setMaxWidth(Double.MAX_VALUE);
        title.textProperty().addListener((p,o,n)->dirty=true);
        list();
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
    private void list() {
        footer.getChildren().clear();
        workspace.getChildren().setAll(label("Bộ đề của tôi", "page-title"), button("Thử tải lại", this::list));
        run(v2::quizzes, values -> {
            workspace.getChildren().setAll(label("Bộ đề của tôi", "page-title"), primary("+ Tạo bộ đề", this::start), button("Làm mới", this::list));
            if(values.isEmpty())workspace.getChildren().add(label("Chưa có bộ đề. Tạo bộ đề đầu tiên của bạn.","muted"));
            for(Quiz q:values)workspace.getChildren().add(card(label(q.title(),"section-title"), label(q.questionVersionIds().size()+" câu hỏi · Đã lưu","caption"),new FlowPane(10,8,button("Chỉnh sửa bộ đề",()->edit(q)),button("Giao cho lớp",()->assign.accept(q.id())))));
        });
    }
    private void start() {
        resetDraft();render(); loadBanks();
    }
    private void resetDraft() {
        composing=true; saved=null; selected.clear(); replacements.clear(); title.setText(""); dirty=false; editingDirty=false;
        editingQuizId=null;uncertain=false; step=1; manual=null; editorHost.getChildren().clear(); manualMode=false; filter=null; search="";
        sourceMode="CHOOSE";subjectId=null;topicId=null;topics=List.of();preferredBank=null;
        pendingItems.clear();previewOrder.clear();savedPreviewOrder.clear();sourceDocumentId=null;editingPending=null;previewOrigin="MANUAL";
        sourceDirty=false;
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
        count.setText("Đã thêm "+selected.size()+" câu hỏi · Chờ duyệt: "+selected.stream().filter(q->!approved(q)).count());
        Label titleLabel=label("Tên bộ đề *","small-heading");titleLabel.setLabelFor(title);
        workspace.getChildren().setAll(label(editingQuizId==null?"Tạo bộ đề":"Chỉnh sửa bộ đề", "page-title"),
            label((step==1?"● ":"✓ ")+"1. Tạo bộ đề     /     "+(step==2?"● ":"○ ")+"2. Kiểm tra & lưu","quiz-steps"), titleLabel,title,titleError,count);
        if(step==1){
            if(!selected.isEmpty()){VBox added=new VBox(6);for(int i=0;i<selected.size();i++)added.getChildren().add(label((i+1)+". "+shortStem(selected.get(i))+" · "+status(selected.get(i)),"caption"));TitledPane addedPane=new TitledPane("Câu đã thêm vào bộ đề ("+selected.size()+")",added);addedPane.setExpanded(selected.size()<=3);workspace.getChildren().add(addedPane);}
            workspace.getChildren().addAll(label("Chọn cách tạo bộ đề","section-title"),new FlowPane(12,8,
                button("Tạo thủ công",()->chooseSource("MANUAL")),
                button("Nhập từ PDF",()->chooseSource("PDF")),
                button("Tạo bằng AI",()->chooseSource("AI"))),source);
            footer.getChildren().setAll(button("Hủy",()->{if(confirmLeave()){composing=false;list();}}),primary("Tiếp tục",()->{if(validate(false)){step=2;render();}}));
        } else {
            renderReview();
            Button save=primary(editingQuizId==null?"Lưu bộ đề":"Lưu thay đổi",this::save);
            save.setDisable(selected.isEmpty()||!pendingItems.isEmpty()||selected.stream().anyMatch(q->!approved(q))||uncertain||editingDirty);
            if(save.isDisabled())save.setTooltip(new Tooltip(uncertain?"Tải lại danh sách để kiểm tra kết quả lần lưu trước.":"Cần ít nhất một câu đã duyệt; lưu hoặc hủy nội dung đang sửa và duyệt mọi bản nháp."));
            workspace.getChildren().addAll(review,editorHost);
            footer.getChildren().setAll(button("Quay lại",()->{step=1;render();sourceView();}),save);
            if(uncertain)workspace.getChildren().addAll(label("Chưa xác định máy chủ đã lưu hay chưa. Kiểm tra danh sách trước khi tạo lại để tránh trùng.","feedback"),button("Kiểm tra danh sách bộ đề",this::reconcile));
        }
    }
    private void chooseSource(String mode){
        if(mode.equals(sourceMode)){if("MANUAL".equals(mode)){manualMode=true;sourceView();}return;}
        if((sourceDirty||editingDirty||!pendingItems.isEmpty())&&!discardEditor())return;
        manual=null;editorHost.getChildren().clear();pendingItems.clear();editingPending=null;editingDirty=false;sourceDirty=false;
        sourceDocumentId=null;previewOrigin="MANUAL";sourceMode=mode;manualMode="MANUAL".equals(mode);sourceView();
    }
    private boolean validate(boolean saving) {
        titleError.setText(title.getText().trim().isEmpty()||title.getText().trim().length()>200?"Nhập tên bộ đề từ 1 đến 200 ký tự.":"");
        if(!titleError.getText().isEmpty()){title.requestFocus();return false;}
        if((selected.isEmpty()&&pendingItems.isEmpty())||selected.size()+pendingItems.size()>200){feedback.setText("Thêm từ 1 đến 200 câu hỏi.");return false;}
        if(saving&&(editingDirty||selected.stream().anyMatch(q->!approved(q)))){feedback.setText("Lưu nội dung đang sửa và duyệt các câu hỏi nháp trước.");return false;}
        return true;
    }
    private void sourceView() {
        if("CHOOSE".equals(sourceMode)){source.getChildren().setAll(label("Tự soạn câu hỏi, nhập một đề PDF có sẵn hoặc tạo câu hỏi bằng AI. Mỗi cách mở một vùng làm việc riêng.","muted"));return;}
        if("PDF".equals(sourceMode)){pdfSource();return;}
        if("AI".equals(sourceMode)){aiSource();return;}
        if(manualMode){
            if(!editorHost.getChildren().isEmpty())source.getChildren().setAll(button("Từ ngân hàng",()->{manualMode=false;sourceView();}),editorHost);
            else {if(manual==null)manual=questionEditor(null);source.getChildren().setAll(button("Từ ngân hàng",()->{manualMode=false;sourceView();}),manual);}
            return;
        }
        ComboBox<Bank> bank=bankCombo();bank.setPromptText("Tất cả ngân hàng");
        banks.stream().filter(b->b.id().equals(filter)).findFirst().ifPresent(bank::setValue);
        TextField find=field("Tìm câu hỏi");find.setText(search);
        VBox rows=new VBox(10); rows.setId("quiz-bank-questions");
        Runnable display=()->{rows.getChildren().clear();for(Question q:questions)if(q.stem().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))rows.getChildren().add(bankQuestion(q));if(rows.getChildren().isEmpty())rows.getChildren().add(label("Chưa có câu hỏi phù hợp.","muted"));};
        find.textProperty().addListener((p,o,n)->{search=n;display.run();});
        bank.setOnAction(e->{filter=bank.getValue()==null?null:bank.getValue().id();run(()->v2.questions(filter),v->{questions=v;display.run();});});
        source.getChildren().setAll(button("Tự soạn",()->{manualMode=true;sourceView();}),button("Chọn theo môn / chương",()->source.getChildren().setAll(new com.quizai.admin.ui.components.QuestionPicker(v2,onExpired,values->{values.forEach(this::add);render();sourceView();}))),bank,find,button("Tất cả ngân hàng",()->{filter=null;sourceView();}),button("Thử tải lại câu hỏi",this::sourceView),rows);
        run(()->v2.questions(filter),v->{questions=v;display.run();});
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
        if(!pendingItems.isEmpty())review.getChildren().add(previewList());
        for(int i=0;i<selected.size();i++){
            Question q=selected.get(i);int index=i;
            VBox details=new VBox(8);
            Button up=button("Lên",()->move(index,-1)),down=button("Xuống",()->move(index,1));up.setDisable(i==0||!pendingItems.isEmpty());down.setDisable(i==selected.size()-1||!pendingItems.isEmpty());
            FlowPane actions=new FlowPane(10,8,button("Xem",()->showDetails(details,q)),button("Sửa",()->{
                if(editingDirty&&!discardEditor())return;
                manual=null;editingDirty=false;
                editorHost.getChildren().setAll(questionEditor(q));
                editingDirty=false;
            }),button("Bỏ",()->{selected.remove(q);replacements.remove(q.versionId());dirty=true;render();}),up,down);
            if(!approved(q))actions.getChildren().add(button("Kiểm tra & duyệt",()->{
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
            review.getChildren().add(card(label((i+1)+". "+shortStem(q),"section-title"),label(status(q)+" · "+BankBrowseModel.difficulty(q.difficulty())+" · "+topics.stream().filter(t->t.id().equals(q.topicId())).map(CatalogItem::name).findFirst().orElse("Chưa phân loại"),"caption"),actions,details));
        }
    }
    private void move(int index,int delta){Collections.swap(selected,index,index+delta);dirty=true;render();}
    private void showDetails(VBox host,Question q){host.getChildren().setAll(label(q.stem(),"small-heading"));for(QuestionOption o:q.options())host.getChildren().add(label(o.position()+". "+o.text()+(o.correct()?" — Đáp án đúng":""),"muted"));}
    private boolean discardEditor(){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Bỏ nội dung câu hỏi đang nhập chưa lưu?",ButtonType.CANCEL,ButtonType.OK);a.getDialogPane().getStyleClass().add("theme-light");return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    private VBox questionEditor(Question previous) { return questionEditor(previous,null); }
    private VBox questionEditor(Question previous,TeacherAuthoringApiClient.Item seed) {
        final UUID seedDocument=sourceDocumentId;final String seedOrigin=previewOrigin;
        ComboBox<Bank> bank=bankCombo();bank.setPromptText("Ngân hàng lưu câu *");
        if(previous==null&&preferredBank!=null)bank.setValue(preferredBank);
        if(previous!=null){banks.stream().filter(b->b.id().equals(previous.bankId())).findFirst().ifPresent(bank::setValue);bank.setDisable(true);}
        TextField bankName=field("Tên ngân hàng mới");
        VBox createBank=card(label("Chọn ngân hàng để lưu câu hỏi. Nếu chưa có, tạo ngân hàng tại đây.","muted"),bankName,button("Tạo ngân hàng",()->{
            if(bankName.getText().isBlank()){feedback.setText("Nhập tên ngân hàng.");return;}
            run(()->v2.createBank(bankName.getText().trim()),b->{banks=new ArrayList<>(banks);banks.add(b);bank.getItems().setAll(banks);bank.setValue(b);bankName.clear();feedback.setText("Đã tạo ngân hàng: "+b.name());});
        }));
        TitledPane newBank=new TitledPane("Tạo ngân hàng",createBank);newBank.setExpanded(banks.isEmpty());
        TextArea stem=new TextArea(seed!=null?seed.stem():previous==null?"":previous.stem());stem.setPromptText("Nội dung câu hỏi *");stem.setWrapText(true);stem.setPrefRowCount(3);
        stem.textProperty().addListener((p,o,n)->{editingDirty=true;dirty=true;});
        ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("EASY","MEDIUM","HARD");difficulty.setValue(seed!=null?seed.difficulty():previous==null?"MEDIUM":previous.difficulty());
        difficulty.setConverter(new StringConverter<>(){public String toString(String d){return d==null?"":BankBrowseModel.difficulty(d);}public String fromString(String s){return null;}});
        CatalogSelection catalog=catalog(seed!=null?seed.subjectId():previous==null?subjectId:previous.subjectId(),seed!=null?seed.topicId():previous==null?topicId:previous.topicId());
        difficulty.setOnAction(e->{editingDirty=true;dirty=true;});bank.setOnAction(e->{preferredBank=bank.getValue();editingDirty=true;dirty=true;});
        VBox options=new VBox(8);ToggleGroup correct=new ToggleGroup();List<TextField> texts=new ArrayList<>();List<RadioButton> radios=new ArrayList<>();List<Button> removes=new ArrayList<>();
        Button more=button("Thêm lựa chọn",()->{});
        Runnable bounds=()->{more.setDisable(texts.size()>=10);removes.forEach(b->b.setDisable(texts.size()<=2));};
        Runnable addOption=()->{
            TextField text=field("Nội dung lựa chọn");RadioButton radio=new RadioButton("Đáp án đúng");radio.setToggleGroup(correct);
            HBox line=row(text,radio);HBox.setHgrow(text,Priority.ALWAYS);text.setMinWidth(70);
            Button remove=button("Xóa lựa chọn",()->{if(texts.size()<=2)return;radio.setToggleGroup(null);texts.remove(text);radios.remove(radio);options.getChildren().remove(line);removes.remove(line.getChildren().getLast());bounds.run();editingDirty=true;dirty=true;});
            line.getChildren().add(remove);texts.add(text);radios.add(radio);removes.add(remove);options.getChildren().add(line);bounds.run();
            text.textProperty().addListener((p,o,n)->{editingDirty=true;dirty=true;});radio.setOnAction(e->{editingDirty=true;dirty=true;});
        };
        int size=seed!=null?Math.max(4,seed.options().size()):previous==null?4:previous.options().size();for(int i=0;i<size;i++){addOption.run();if(seed!=null&&i<seed.options().size()){texts.get(i).setText(seed.options().get(i).text());radios.get(i).setSelected(seed.options().get(i).correct());}else if(previous!=null){texts.get(i).setText(previous.options().get(i).text());radios.get(i).setSelected(previous.options().get(i).correct());}}
        more.setOnAction(e->{if(texts.size()<10){addOption.run();editingDirty=true;dirty=true;}});more.setTooltip(new Tooltip("Từ 2 đến 10 lựa chọn."));
        VBox reconciliation=new VBox(8);
        Button submit=new Button("Lưu câu hỏi (chờ duyệt)");submit.setOnAction(event->{
            if(catalog.subject.getValue()==null||catalog.topic.getValue()==null){feedback.setText("Chọn môn học và chương cho câu hỏi trước khi lưu.");return;}
            if((previous==null&&bank.getValue()==null)||catalog.subject.getValue()==null||catalog.topic.getValue()==null||texts.size()<2||texts.size()>10||stem.getText().isBlank()||stem.getText().trim().length()>20000||correct.getSelectedToggle()==null||texts.stream().anyMatch(t->t.getText().isBlank()||t.getText().trim().length()>10000)){
                feedback.setText("Chọn ngân hàng, nhập câu hỏi (tối đa 20.000 ký tự), 2–10 lựa chọn (tối đa 10.000 ký tự) và đúng một đáp án.");return;
            }
            if(previous==null&&selected.size()>=200){feedback.setText("Mỗi bộ đề tối đa 200 câu. Bỏ một câu trước khi thêm.");return;}
            Map<String,Object> body=new LinkedHashMap<>();body.put("stem",stem.getText().trim());body.put("difficulty",difficulty.getValue());
            if(previous==null)body.put("bankId",bank.getValue().id());
            if(seed!=null){body.put("sourceDocumentId",seedDocument);body.put("origin",seedOrigin);}
            body.put("subjectId",catalog.subject.getValue().id());body.put("topicId",catalog.topic.getValue().id());
            subjectId=catalog.subject.getValue().id();topicId=catalog.topic.getValue().id();
            List<Map<String,Object>> opts=new ArrayList<>();for(int i=0;i<texts.size();i++)opts.add(Map.of("text",texts.get(i).getText().trim(),"correct",radios.get(i).isSelected()));body.put("options",opts);
            run(()->previous==null?v2.createQuestion(body):v2.createVersion(previous.questionId(),body),q->questionSaved(q,previous,seed),error->{
                boolean unknown=!(error instanceof com.quizai.common.api.ApiException a&&a.status()>=400&&a.status()<500);
                feedback.setText(unknown?"Chưa xác định câu đã lưu hay chưa. Đối chiếu máy chủ trước khi gửi lại; nội dung được giữ.":"Máy chủ từ chối câu hỏi. Kiểm tra thông tin rồi thử lại; nội dung được giữ.");
                submit.setDisable(unknown);
                if(unknown)reconciliation.getChildren().setAll(button("Đối chiếu câu hỏi đã lưu",()->run(()->previous==null?v2.questions(bank.getValue().id()):v2.versions(previous.questionId()),values->{
                    reconciliation.getChildren().clear();
                    for(Question q:values)if(matchesRequest(q,body))reconciliation.getChildren().add(button("Dùng phiên bản máy chủ "+q.versionNo()+": "+shortStem(q),()->questionSaved(q,previous,seed)));
                    reconciliation.getChildren().add(button("Đã đối chiếu, chưa có câu — cho phép gửi lại",()->{submit.setDisable(false);reconciliation.getChildren().clear();}));
                })));
            });
        });
        Label stemLabel=label("Nội dung câu hỏi *","small-heading");stemLabel.setLabelFor(stem);
        return card(label(previous==null?"Tự soạn":"Sửa thành phiên bản mới — giữ phiên bản cũ đến khi duyệt","section-title"),catalog,bank,newBank,stemLabel,stem,options,more,new TitledPane("Độ khó",difficulty),submit,reconciliation,button("Hủy nội dung câu hỏi",()->{if(!editingDirty||discardEditor()){editingDirty=false;manual=null;editorHost.getChildren().clear();if(step==1)sourceView();else render();}}));
    }
    private void questionSaved(Question q,Question previous,TeacherAuthoringApiClient.Item seed){
        if(previous==null&&seed!=null){int order=previewOrder.getOrDefault(seed,pendingItems.indexOf(seed));long before=selected.stream().filter(item->savedPreviewOrder.getOrDefault(item.versionId(),Integer.MAX_VALUE)<order).count();
            if(!contains(q.versionId()))selected.add(Math.min(previewBase+(int)before,selected.size()),q);savedPreviewOrder.put(q.versionId(),order);dirty=true;
        }else if(previous==null)add(q);
        else {if(!contains(q.versionId()))selected.add(q);replacements.put(q.versionId(),previous.versionId());}
        if(seed!=null){pendingItems.remove(seed);editingPending=null;}
        editingDirty=false;manual=null;editorHost.getChildren().clear();render();if(step==1)sourceView();feedback.setText("Đã lưu câu hỏi trên máy chủ — Chờ duyệt ở bước 2.");
    }
    private static boolean matchesRequest(Question q,Map<String,Object> body){
        if(!q.stem().equals(body.get("stem"))||!Objects.equals(q.subjectId(),body.get("subjectId"))||!Objects.equals(q.topicId(),body.get("topicId"))||!Objects.equals(q.difficulty(),body.get("difficulty")))return false;
        if(!(body.get("options") instanceof List<?> expected)||expected.size()!=q.options().size())return false;
        for(int i=0;i<expected.size();i++)if(!(expected.get(i) instanceof Map<?,?> option)||!Objects.equals(q.options().get(i).text(),option.get("text"))||!Objects.equals(q.options().get(i).correct(),option.get("correct")))return false;
        return true;
    }
    private CatalogSelection catalog(UUID initialSubject,UUID initialTopic) {
        CatalogSelection selection=new CatalogSelection(subjects);
        subjects.stream().filter(s->s.id().equals(initialSubject)).findFirst().ifPresent(selection.subject::setValue);
        topics.stream().filter(t->Objects.equals(t.subjectId(),initialSubject)).forEach(selection.topic.getItems()::add);
        selection.topic.getItems().stream().filter(t->t.id().equals(initialTopic)).findFirst().ifPresent(selection.topic::setValue);
        selection.subject.valueProperty().addListener((p,oldValue,newValue)->{
            selection.topic.getItems().clear();editingDirty=true;dirty=true;
            if(newValue!=null)run(()->v2.topics(newValue.id()),values->{topics=values;selection.topic.getItems().setAll(values);});
        });
        selection.topic.setOnAction(e->{editingDirty=true;dirty=true;});
        selection.getChildren().add(new FlowPane(10,8,button("+ Môn học",()->catalogDialog(selection,false)),button("+ Chương",()->catalogDialog(selection,true))));
        if(initialSubject!=null&&selection.topic.getItems().isEmpty()) javafx.application.Platform.runLater(()->{
            if(active&&!isBusy())run(()->v2.topics(initialSubject),values->{topics=values;selection.topic.getItems().setAll(values);values.stream().filter(t->t.id().equals(initialTopic)).findFirst().ifPresent(selection.topic::setValue);});
        });
        return selection;
    }
    private void catalogDialog(CatalogSelection selection,boolean chapter) {
        if(chapter&&selection.subject.getValue()==null){feedback.setText("Chọn môn trước khi tạo chương.");return;}
        TextInputDialog dialog=new TextInputDialog();dialog.setTitle(chapter?"Tạo chương":"Tạo môn học");dialog.setHeaderText("Danh mục dùng chung — tái sử dụng tên đã có.");dialog.setContentText("Tên:");
        dialog.showAndWait().filter(n->!n.isBlank()).ifPresent(name->{
            List<CatalogItem> items=chapter?selection.topic.getItems():subjects;
            Optional<CatalogItem> existing=items.stream().filter(c->c.name().equalsIgnoreCase(name.trim())).findFirst();
            if(existing.isPresent()){if(chapter)selection.topic.setValue(existing.get());else selection.subject.setValue(existing.get());return;}
            String code=CatalogSelection.code(name);
            run(()->chapter?v2.createTopic(selection.subject.getValue().id(),code,name.trim()):v2.createSubject(code,name.trim()),created->{
                if(chapter){topics=new ArrayList<>(topics);topics.add(created);selection.topic.getItems().setAll(topics);selection.topic.setValue(created);}
                else {subjects=new ArrayList<>(subjects);subjects.add(created);selection.subject.getItems().setAll(subjects);selection.subject.setValue(created);}
            },error->feedback.setText("Không tạo được danh mục. Mã có thể đã tồn tại; chọn mục hiện có hoặc đổi tên. Nội dung câu hỏi được giữ."));
        });
    }
    private void pdfSource(){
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
        source.getChildren().setAll(previewList(),editorHost);feedback.setText(String.join("\n",preview.warnings()));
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
        for(TeacherAuthoringApiClient.Item item:List.copyOf(pendingItems))list.getChildren().add(card(label("Câu nguồn "+item.sourceIndex()+". "+item.stem(),"small-heading"),label(String.join("\n",item.warnings()),"feedback"),
            button("Kiểm tra / sửa câu nguồn "+item.sourceIndex(),()->{if(!editorHost.getChildren().isEmpty()&&editingDirty&&!discardEditor())return;editingPending=item;editorHost.getChildren().setAll(questionEditor(null,item));editingDirty=false;}),
            button("Bỏ câu nguồn "+item.sourceIndex(),()->{pendingItems.remove(item);if(editingPending==item){editingPending=null;editingDirty=false;editorHost.getChildren().clear();}dirty=true;render();if(step==1)sourceView();})));
        return list;
    }
    private void aiSource(){
        if("AI".equals(previewOrigin)&&(!pendingItems.isEmpty()||editingPending!=null)){source.getChildren().setAll(previewList(),editorHost);return;}
        ComboBox<CatalogItem> subject=new ComboBox<>();subject.getItems().setAll(subjects);subject.setPromptText("Chọn môn học trước");subject.setConverter(new StringConverter<>(){public String toString(CatalogItem c){return c==null?"":c.name();}public CatalogItem fromString(String s){return null;}});
        RadioButton whole=new RadioButton("Toàn bộ môn"),byChapter=new RadioButton("Theo chương");ToggleGroup scope=new ToggleGroup();whole.setToggleGroup(scope);byChapter.setToggleGroup(scope);byChapter.setSelected(true);
        TextArea prompt=new TextArea();prompt.setPromptText("Yêu cầu chung cho AI");prompt.setPrefRowCount(3);prompt.setWrapText(true);
        TextArea material=new TextArea();material.setPromptText("Học liệu tham khảo (tùy chọn; không bảo đảm độ chính xác tuyệt đối)");material.setPrefRowCount(3);material.setWrapText(true);
        prompt.textProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});material.textProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});
        Spinner<Integer> total=new Spinner<>(1,200,10);ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("Trung bình","Dễ","Khó");difficulty.getSelectionModel().selectFirst();
        VBox chapterRows=new VBox(8);Map<CatalogItem,CheckBox> checks=new LinkedHashMap<>();Map<UUID,TextArea> prompts=new LinkedHashMap<>();Label allocation=label("Chọn chương để xem phân bổ.","caption"),availability=label("Đang kiểm tra khả dụng Gemini…","muted");
        Runnable plan=()->{List<CatalogItem> selectedChapters=checks.entrySet().stream().filter(e->whole.isSelected()||e.getValue().isSelected()).map(Map.Entry::getKey).toList();int n=selectedChapters.size();allocation.setText(n==0?"Chưa chọn chương.":java.util.stream.IntStream.range(0,n).mapToObj(i->selectedChapters.get(i).name()+": "+(total.getValue()/n+(i<total.getValue()%n?1:0))+" câu").reduce("Phân bổ: ",(a,b)->a+"\n"+b));};
        subject.valueProperty().addListener((p,oldValue,newValue)->{chapterRows.getChildren().clear();checks.clear();prompts.clear();if(newValue==null)return;sourceDirty=true;dirty=true;subjectId=newValue.id();run(()->v2.topics(subjectId),values->{topics=values;for(CatalogItem chapter:values){CheckBox check=new CheckBox(chapter.name());check.setDisable(whole.isSelected());TextArea specific=new TextArea();specific.setPromptText("Prompt riêng cho "+chapter.name());specific.setPrefRowCount(2);specific.setWrapText(true);specific.textProperty().addListener((property,oldText,newText)->{sourceDirty=true;dirty=true;});checks.put(chapter,check);prompts.put(chapter.id(),specific);check.setOnAction(event->{sourceDirty=true;dirty=true;plan.run();});TitledPane pane=new TitledPane("Yêu cầu riêng của chương",specific);pane.setExpanded(false);chapterRows.getChildren().add(new VBox(6,check,pane));}plan.run();});});
        scope.selectedToggleProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;checks.values().forEach(c->c.setDisable(whole.isSelected()));plan.run();});total.valueProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;plan.run();});difficulty.valueProperty().addListener((p,o,n)->{sourceDirty=true;dirty=true;});
        Button generate=button("Tạo câu hỏi xem trước",()->{
            List<CatalogItem> chapters=checks.entrySet().stream().filter(e->whole.isSelected()||e.getValue().isSelected()).map(Map.Entry::getKey).toList();
            if(subject.getValue()==null||chapters.isEmpty()||chapters.size()>total.getValue()){feedback.setText("Chọn môn, ít nhất một chương và số câu không nhỏ hơn số chương.");return;}
            Map<String,Object> request=new LinkedHashMap<>();request.put("subjectId",subject.getValue().id());request.put("prompt",prompt.getText());request.put("difficulty",List.of("MEDIUM","EASY","HARD").get(difficulty.getSelectionModel().getSelectedIndex()));
            List<Map<String,Object>> distribution=new ArrayList<>();for(int i=0;i<chapters.size();i++){CatalogItem c=chapters.get(i);distribution.add(Map.of("topicId",c.id(),"count",total.getValue()/chapters.size()+(i<total.getValue()%chapters.size()?1:0),"prompt",prompts.get(c.id()).getText()));}request.put("chapters",distribution);
            run(()->material.getText().isBlank()?authoring.generate(request):api.study().paste(title.getText().isBlank()?"Học liệu tạo đề":title.getText(),material.getText()).thenCompose(document->{request.put("documentId",document.id());return authoring.generate(request);}),preview->acceptPreview(preview,"AI"));
        });generate.setDisable(true);
        source.getChildren().setAll(label("Gemini tạo câu mới theo danh mục chương thật. Kết quả phải được giảng viên kiểm tra và duyệt trước khi lưu bộ đề.","muted"),subject,row(whole,byChapter),chapterRows,new TitledPane("Yêu cầu chung",prompt),new TitledPane("Học liệu dán thêm (tùy chọn)",material),row(label("Tổng số câu","caption"),total,difficulty),allocation,availability,generate);
        run(authoring::availability,state->{availability.setText(state.available()?"Backend đã bật Gemini sau nghiệm thu.":"AI chưa khả dụng: "+state.reason());generate.setDisable(!state.available());});
    }
    private void save() {
        if(uncertain||!validate(true))return;
        String name=title.getText().trim();List<UUID> ids=selected.stream().map(Question::versionId).toList();
        run(()->editingQuizId==null?v2.createQuiz(name,ids):v2.updateQuiz(editingQuizId,name,ids),this::complete,error->{
            uncertain=!(error instanceof com.quizai.common.api.ApiException a && a.status()>=400&&a.status()<500);
            render();feedback.setText(uncertain?"Chưa xác định kết quả lưu. Kiểm tra danh sách bộ đề trước khi thử lại.":"Không lưu được bộ đề. Nội dung vẫn được giữ; kiểm tra rồi thử lại.");
        });
    }
    private void reconcile() {
        run(v2::quizzes,values->{
            VBox matches=new VBox(8,label("Đối chiếu danh sách máy chủ; chọn bộ đề nếu lần lưu trước đã thành công.","muted"));
            for(Quiz q:values)matches.getChildren().add(card(label(q.title()+" · "+q.questionVersionIds().size()+" câu hỏi","caption"),button("Mở bộ đề này",()->complete(q))));
            matches.getChildren().add(button("Đã kiểm tra, chưa có bộ đề — cho phép thử lại",()->{uncertain=false;render();}));workspace.getChildren().add(matches);
        });
    }
    private void complete(Quiz q) {
        com.quizai.admin.ui.components.Toast.show(workspace,"Đã lưu bộ đề.",com.quizai.admin.ui.components.Toast.Kind.SUCCESS);
        footer.getChildren().clear();
        saved=q;dirty=false;editingDirty=false;
        workspace.getChildren().setAll(label("Đã lưu bộ đề thành công","page-title"),label(q.title(),"section-title"),label(q.questionVersionIds().size()+" câu hỏi","caption"),row(button("Về danh sách bộ đề",()->{composing=false;list();}),primary("Giao cho lớp",()->assign.accept(q.id()))));
    }
    private ComboBox<Bank> bankCombo(){ComboBox<Bank> c=new ComboBox<>();c.getItems().setAll(banks);c.setConverter(new StringConverter<>(){public String toString(Bank b){return b==null?"":b.name();}public Bank fromString(String s){return null;}});return c;}
    private boolean contains(UUID id){return selected.stream().anyMatch(q->q.versionId().equals(id));}
    private static boolean approved(Question q){return "APPROVED".equals(q.approvalStatus());}
    private static String status(Question q){return (approved(q)?"Đã duyệt":"Chờ duyệt")+" · Phiên bản "+q.versionNo();}
    private static String shortStem(Question q){return q.stem().length()>180?q.stem().substring(0,180)+"…":q.stem();}
    private static Button primary(String text,Runnable action){Button b=button(text,action);b.getStyleClass().add("primary");return b;}
}
