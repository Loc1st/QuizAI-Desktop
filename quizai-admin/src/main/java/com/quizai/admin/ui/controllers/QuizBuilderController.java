package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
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

    public void configure(QuizApiClient api, Runnable expired, Consumer<UUID> assign) {
        configureApi(api, ()->{
            if(confirmLeave())expired.run();
            else feedback.setText("Phiên đăng nhập đã hết hạn. Nội dung vẫn được giữ tại đây. Chọn Đăng xuất để xác nhận rời trang và đăng nhập lại.");
        }); v2 = api.v2(); this.assign = assign;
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
        })),loaded->{resetDraft();editingQuizId=quiz.id();title.setText(quiz.title());dirty=false;banks=loaded.banks();selected.addAll(loaded.versions());render();sourceView();},
            error->feedback.setText("Không tải được đầy đủ phiên bản đã duyệt. Bộ đề chưa thay đổi; tải lại danh sách và thử lại."));
    }
    private void loadBanks() {
        source.getChildren().setAll(button("Thử tải lại ngân hàng",this::loadBanks));
        run(v2::banks, values->{banks=values; sourceView();});
    }
    private void render() {
        count.setText("Đã thêm "+selected.size()+" câu hỏi · Chờ duyệt: "+selected.stream().filter(q->!approved(q)).count());
        Label titleLabel=label("Tên bộ đề *","small-heading");titleLabel.setLabelFor(title);
        workspace.getChildren().setAll(label(editingQuizId==null?"Tạo bộ đề":"Chỉnh sửa bộ đề", "page-title"),
            label((step==1?"● ":"✓ ")+"1. Tạo bộ đề     /     "+(step==2?"● ":"○ ")+"2. Kiểm tra & lưu","quiz-steps"), titleLabel,title,titleError,count);
        if(step==1){
            Button ai=button("Tạo bằng AI — Sắp có",()->{}); ai.setDisable(true);ai.setTooltip(new Tooltip("Chưa sẵn sàng; dùng Từ ngân hàng hoặc Tự soạn"));
            workspace.getChildren().addAll(label("Thêm câu hỏi","section-title"),new FlowPane(12,8,button("Từ ngân hàng",()->{manualMode=false;sourceView();}),button("Tự soạn",()->{manualMode=true;sourceView();}),ai),
                label("AI chưa sẵn sàng; dùng Từ ngân hàng hoặc Tự soạn.","caption"),source);
            footer.getChildren().setAll(button("Hủy",()->{if(confirmLeave()){composing=false;list();}}),primary("Tiếp tục",()->{if(validate(false)){step=2;render();}}));
        } else {
            renderReview();
            Button save=primary(editingQuizId==null?"Lưu bộ đề":"Lưu thay đổi",this::save);
            save.setDisable(selected.isEmpty()||selected.stream().anyMatch(q->!approved(q))||uncertain||editingDirty);
            if(save.isDisabled())save.setTooltip(new Tooltip(uncertain?"Tải lại danh sách để kiểm tra kết quả lần lưu trước.":"Cần ít nhất một câu đã duyệt; lưu hoặc hủy nội dung đang sửa và duyệt mọi bản nháp."));
            workspace.getChildren().addAll(review,editorHost);
            footer.getChildren().setAll(button("Quay lại",()->{step=1;render();sourceView();}),save);
            if(uncertain)workspace.getChildren().addAll(label("Chưa xác định máy chủ đã lưu hay chưa. Kiểm tra danh sách trước khi tạo lại để tránh trùng.","feedback"),button("Kiểm tra danh sách bộ đề",this::reconcile));
        }
    }
    private boolean validate(boolean saving) {
        titleError.setText(title.getText().trim().isEmpty()||title.getText().trim().length()>200?"Nhập tên bộ đề từ 1 đến 200 ký tự.":"");
        if(!titleError.getText().isEmpty()){title.requestFocus();return false;}
        if(selected.isEmpty()||selected.size()>200){feedback.setText("Thêm từ 1 đến 200 câu hỏi.");return false;}
        if(saving&&(editingDirty||selected.stream().anyMatch(q->!approved(q)))){feedback.setText("Lưu nội dung đang sửa và duyệt các câu hỏi nháp trước.");return false;}
        return true;
    }
    private void sourceView() {
        if(manualMode){
            if(!editorHost.getChildren().isEmpty())source.getChildren().setAll(editorHost);
            else {if(manual==null)manual=questionEditor(null);source.getChildren().setAll(manual);}
            return;
        }
        ComboBox<Bank> bank=bankCombo();bank.setPromptText("Tất cả ngân hàng");
        banks.stream().filter(b->b.id().equals(filter)).findFirst().ifPresent(bank::setValue);
        TextField find=field("Tìm câu hỏi");find.setText(search);
        VBox rows=new VBox(10); rows.setId("quiz-bank-questions");
        Runnable display=()->{rows.getChildren().clear();for(Question q:questions)if(q.stem().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))rows.getChildren().add(bankQuestion(q));if(rows.getChildren().isEmpty())rows.getChildren().add(label("Chưa có câu hỏi phù hợp.","muted"));};
        find.textProperty().addListener((p,o,n)->{search=n;display.run();});
        bank.setOnAction(e->{filter=bank.getValue()==null?null:bank.getValue().id();run(()->v2.questions(filter),v->{questions=v;display.run();});});
        source.getChildren().setAll(bank,find,button("Tất cả ngân hàng",()->{filter=null;sourceView();}),button("Thử tải lại câu hỏi",this::sourceView),rows);
        run(()->v2.questions(filter),v->{questions=v;display.run();});
    }
    private VBox bankQuestion(Question q) {
        VBox history=new VBox(8);
        Button toggle=button(contains(q.versionId())?"Bỏ":"Thêm",()->{if(contains(q.versionId()))selected.removeIf(v->v.versionId().equals(q.versionId()));else add(q);dirty=true;render();sourceView();});
        toggle.setId("quiz-add-"+q.versionId());toggle.setDisable(!approved(q));
        if(!approved(q))toggle.setTooltip(new Tooltip("Chỉ chọn phiên bản đã duyệt. Xem lịch sử để chọn phiên bản đã duyệt trước đó."));
        return card(label(shortStem(q),"small-heading"),label(status(q),"caption"),row(toggle,button("Lịch sử phiên bản",()->run(()->v2.versions(q.questionId()),values->{history.getChildren().clear();for(Question v:values)history.getChildren().add(bankQuestionWithoutHistory(v));}))),history);
    }
    private VBox bankQuestionWithoutHistory(Question q) {
        Button add=button(contains(q.versionId())?"Đã thêm":"Thêm phiên bản "+q.versionNo(),()->{add(q);render();sourceView();});
        add.setId("quiz-add-"+q.versionId());add.setDisable(!approved(q)||contains(q.versionId()));
        return card(label(shortStem(q)+" · "+status(q),"caption"),add);
    }
    private void add(Question q) {if(!contains(q.versionId())&&selected.size()<200){selected.add(q);dirty=true;}else if(selected.size()>=200)feedback.setText("Mỗi bộ đề tối đa 200 câu.");}
    private void renderReview() {
        review.getChildren().clear();
        for(int i=0;i<selected.size();i++){
            Question q=selected.get(i);int index=i;
            VBox details=new VBox(8);
            Button up=button("Lên",()->move(index,-1)),down=button("Xuống",()->move(index,1));up.setDisable(i==0);down.setDisable(i==selected.size()-1);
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
            review.getChildren().add(card(label((i+1)+". "+shortStem(q),"section-title"),label(status(q),"caption"),actions,details));
        }
    }
    private void move(int index,int delta){Collections.swap(selected,index,index+delta);dirty=true;render();}
    private void showDetails(VBox host,Question q){host.getChildren().setAll(label(q.stem(),"small-heading"));for(QuestionOption o:q.options())host.getChildren().add(label(o.position()+". "+o.text()+(o.correct()?" — Đáp án đúng":""),"muted"));}
    private boolean discardEditor(){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Bỏ nội dung câu hỏi đang nhập chưa lưu?",ButtonType.CANCEL,ButtonType.OK);a.getDialogPane().getStyleClass().add("theme-light");return a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;}
    private VBox questionEditor(Question previous) {
        ComboBox<Bank> bank=bankCombo();bank.setPromptText("Ngân hàng lưu câu *");
        if(previous!=null){banks.stream().filter(b->b.id().equals(previous.bankId())).findFirst().ifPresent(bank::setValue);bank.setDisable(true);}
        TextField bankName=field("Tên ngân hàng mới");
        VBox createBank=card(label("Chọn ngân hàng để lưu câu hỏi. Nếu chưa có, tạo ngân hàng tại đây.","muted"),bankName,button("Tạo ngân hàng",()->{
            if(bankName.getText().isBlank()){feedback.setText("Nhập tên ngân hàng.");return;}
            run(()->v2.createBank(bankName.getText().trim()),b->{banks=new ArrayList<>(banks);banks.add(b);bank.getItems().setAll(banks);bank.setValue(b);bankName.clear();feedback.setText("Đã tạo ngân hàng: "+b.name());});
        }));
        TitledPane newBank=new TitledPane("Tạo ngân hàng",createBank);newBank.setExpanded(banks.isEmpty());
        TextArea stem=new TextArea(previous==null?"":previous.stem());stem.setPromptText("Nội dung câu hỏi *");stem.setWrapText(true);stem.setPrefRowCount(3);
        stem.textProperty().addListener((p,o,n)->{editingDirty=true;dirty=true;});
        ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("EASY","MEDIUM","HARD");difficulty.setValue(previous==null?"MEDIUM":previous.difficulty());
        difficulty.setOnAction(e->{editingDirty=true;dirty=true;});bank.setOnAction(e->{editingDirty=true;dirty=true;});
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
        int size=previous==null?4:previous.options().size();for(int i=0;i<size;i++){addOption.run();if(previous!=null){texts.get(i).setText(previous.options().get(i).text());radios.get(i).setSelected(previous.options().get(i).correct());}}
        more.setOnAction(e->{if(texts.size()<10){addOption.run();editingDirty=true;dirty=true;}});more.setTooltip(new Tooltip("Từ 2 đến 10 lựa chọn."));
        Button submit=button("Lưu câu hỏi (chờ duyệt)",()->{
            if((previous==null&&bank.getValue()==null)||stem.getText().isBlank()||stem.getText().trim().length()>20000||correct.getSelectedToggle()==null||texts.stream().anyMatch(t->t.getText().isBlank()||t.getText().trim().length()>10000)){
                feedback.setText("Chọn ngân hàng, nhập câu hỏi (tối đa 20.000 ký tự), 2–10 lựa chọn (tối đa 10.000 ký tự) và đúng một đáp án.");return;
            }
            if(previous==null&&selected.size()>=200){feedback.setText("Mỗi bộ đề tối đa 200 câu. Bỏ một câu trước khi thêm.");return;}
            Map<String,Object> body=new LinkedHashMap<>();body.put("stem",stem.getText().trim());body.put("difficulty",difficulty.getValue());
            if(previous==null)body.put("bankId",bank.getValue().id());
            else {if(previous.subjectId()!=null)body.put("subjectId",previous.subjectId());if(previous.topicId()!=null)body.put("topicId",previous.topicId());}
            List<Map<String,Object>> opts=new ArrayList<>();for(int i=0;i<texts.size();i++)opts.add(Map.of("text",texts.get(i).getText().trim(),"correct",radios.get(i).isSelected()));body.put("options",opts);
            run(()->previous==null?v2.createQuestion(body):v2.createVersion(previous.questionId(),body),q->{
                if(previous==null)add(q);
                else {if(!contains(q.versionId()))selected.add(q);replacements.put(q.versionId(),previous.versionId());}
                editingDirty=false;manual=null;editorHost.getChildren().clear();render();if(step==1)sourceView();feedback.setText("Đã lưu câu hỏi trên máy chủ — Chờ duyệt ở bước 2.");
            });
        });
        Label stemLabel=label("Nội dung câu hỏi *","small-heading");stemLabel.setLabelFor(stem);
        return card(label(previous==null?"Tự soạn":"Sửa thành phiên bản mới — giữ phiên bản cũ đến khi duyệt","section-title"),bank,newBank,stemLabel,stem,options,more,new TitledPane("Độ khó",difficulty),submit,button("Hủy nội dung câu hỏi",()->{if(!editingDirty||discardEditor()){editingDirty=false;manual=null;editorHost.getChildren().clear();if(step==1)sourceView();else render();}}));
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
            for(Quiz q:values)matches.getChildren().add(card(label(q.title()+" · "+q.id(),"caption"),button("Mở bộ đề này",()->complete(q))));
            matches.getChildren().add(button("Đã kiểm tra, chưa có bộ đề — cho phép thử lại",()->{uncertain=false;render();}));workspace.getChildren().add(matches);
        });
    }
    private void complete(Quiz q) {
        footer.getChildren().clear();
        saved=q;dirty=false;editingDirty=false;
        workspace.getChildren().setAll(label("Đã lưu bộ đề thành công","page-title"),label(q.title(),"section-title"),label(q.id()+" · "+q.questionVersionIds().size()+" câu hỏi","caption"),row(button("Về danh sách bộ đề",()->{composing=false;list();}),primary("Giao cho lớp",()->assign.accept(q.id()))));
    }
    private ComboBox<Bank> bankCombo(){ComboBox<Bank> c=new ComboBox<>();c.getItems().setAll(banks);c.setConverter(new StringConverter<>(){public String toString(Bank b){return b==null?"":b.name();}public Bank fromString(String s){return null;}});return c;}
    private boolean contains(UUID id){return selected.stream().anyMatch(q->q.versionId().equals(id));}
    private static boolean approved(Question q){return "APPROVED".equals(q.approvalStatus());}
    private static String status(Question q){return (approved(q)?"Đã duyệt (APPROVED)":"Chờ duyệt (DRAFT)")+" · Phiên bản "+q.versionNo();}
    private static String shortStem(Question q){return q.stem().length()>180?q.stem().substring(0,180)+"…":q.stem();}
    private static Button primary(String text,Runnable action){Button b=button(text,action);b.getStyleClass().add("primary");return b;}
}
