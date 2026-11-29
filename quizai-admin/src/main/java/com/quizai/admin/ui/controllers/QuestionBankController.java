package com.quizai.admin.ui.controllers;

import com.quizai.common.api.ApiModels.*;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.V2ApiClient;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Bank management only. Editing/catalog controls are created on explicit navigation. */
public final class QuestionBankController extends AsyncController {
    private V2ApiClient v2;
    private List<Bank> banks=List.of();
    private List<Question> questions=List.of();
    private List<CatalogItem> subjects=List.of();
    private final Map<UUID,List<CatalogItem>> topics=new HashMap<>();
    private UUID selectedBankId, selectedSubjectId, selectedTopicId;
    private String selectedDifficulty;
    private String search="";
    private boolean dirty;
    private VBox listPage, questionRows;

    public void configure(QuizApiClient api,Runnable expired) {
        configureApi(api,()->{if(confirmLeave())expired.run();else feedback.setText("Phiên đăng nhập đã hết hạn. Nội dung đang nhập vẫn được giữ; xác nhận rời trang để đăng nhập lại.");});
        v2=api.v2();loadBank();
    }
    public boolean confirmLeave() {
        if(isBusy()){feedback.setText("Chờ yêu cầu hoàn tất trước khi rời trang.");return false;}
        if(!dirty)return true;
        Alert alert=new Alert(Alert.AlertType.CONFIRMATION,"Nội dung đang nhập chưa được lưu. Rời trang sẽ mất nội dung này.",ButtonType.CANCEL,ButtonType.OK);
        alert.setTitle("Rời trang câu hỏi?");alert.getDialogPane().getStyleClass().add("theme-light");
        if(workspace.getScene()!=null)alert.initOwner(workspace.getScene().getWindow());
        return alert.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK;
    }
    private void loadBank() {
        if(listPage==null)workspace.getChildren().setAll(label("Ngân hàng câu hỏi","page-title"),button("Thử tải lại",this::loadBank));
        run(v2::banks,values->{banks=values;loadQuestions();});
    }
    private void loadQuestions() {
        loadQuestions(null);
    }
    private void loadQuestions(String notice) {
        if(questionRows!=null)questionRows.getChildren().setAll(label("Đang tải câu hỏi…","muted"));
        run(()->v2.questions(selectedBankId),values->{questions=values;renderList();if(notice!=null)feedback.setText(notice);},error->{
            feedback.setText("Chưa tải được câu hỏi. Thử tải lại để xem đúng ngân hàng đã chọn.");
            if(questionRows!=null)questionRows.getChildren().setAll(button("Thử tải lại câu hỏi",this::loadQuestions));
        });
    }
    private void renderList() {
        dirty=false;
        TextField find=field("Tìm câu hỏi");find.setId("teacher-bank-search");find.setText(search);
        Label findLabel=label("Tìm kiếm câu hỏi","small-heading");findLabel.setLabelFor(find);
        ComboBox<Bank> bank=combo(banks,Bank::name);bank.setId("teacher-bank-filter");bank.setPromptText("Tất cả ngân hàng");
        // The all-banks choice belongs to the same selector, not a second filter button.
        bank.getItems().addFirst(new Bank(null,"Tất cả ngân hàng",null,null));
        bank.setValue(bank.getItems().stream().filter(b->Objects.equals(b.id(),selectedBankId)).findFirst().orElse(bank.getItems().getFirst()));
        bank.setOnAction(e->{selectedBankId=bank.getValue().id();loadQuestions();});
        Label bankLabel=label("Ngân hàng đang xem","small-heading");bankLabel.setLabelFor(bank);
        Button add=button("+ Thêm câu hỏi",()->openEditor(null));add.getStyleClass().add("primary");add.setId("teacher-add-question");
        MenuItem create=new MenuItem("Tạo ngân hàng");create.setOnAction(e->createBankPage());
        MenuItem catalog=new MenuItem("Môn học / chủ đề");catalog.setOnAction(e->loadCatalog(this::catalogPage));
        MenuButton manage=new MenuButton("Quản lý",null,create,catalog);manage.setId("teacher-bank-management");
        TitledPane advanced=new TitledPane("Bộ lọc nâng cao",new VBox());advanced.setExpanded(false);advanced.setId("teacher-bank-advanced");
        advanced.expandedProperty().addListener((p,o,n)->{if(n)loadCatalog(()->advanced.setContent(advancedFilters()));});
        questionRows=new VBox(12);questionRows.setId("teacher-bank-questions");
        find.textProperty().addListener((p,o,n)->{search=n;renderQuestions();});
        listPage=new VBox(16,label("Ngân hàng câu hỏi","page-title"),findLabel,find,bankLabel,bank,
                new FlowPane(10,8,add,manage,button("Làm mới",this::loadBank)),advanced,questionRows);
        workspace.getChildren().setAll(listPage);renderQuestions();
    }
    private void renderQuestions() {
        questionRows.getChildren().clear();int count=0;
        for(Question q:questions) {
            if(selectedBankId!=null&&!selectedBankId.equals(q.bankId()))continue;
            if(!q.stem().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
                ||selectedSubjectId!=null&&!selectedSubjectId.equals(q.subjectId())
                ||selectedTopicId!=null&&!selectedTopicId.equals(q.topicId())
                ||selectedDifficulty!=null&&!selectedDifficulty.equals(q.difficulty()))continue;
            Button open=button(q.stem().length()>180?q.stem().substring(0,180)+"…":q.stem(),()->showQuestion(q));
            open.setWrapText(true);open.setMaxWidth(Double.MAX_VALUE);open.getStyleClass().add("question-link");open.setId("teacher-open-question-"+q.questionId());
            questionRows.getChildren().add(card(open,label(status(q)+" · Phiên bản "+q.versionNo()+" · "+q.difficulty(),"caption")));count++;
        }
        questionRows.getChildren().addFirst(label(count+" câu hỏi"+(hasFilters()?" · Đang lọc":""),"muted"));
        if(count==0)questionRows.getChildren().add(label("Chưa có câu hỏi phù hợp. Thay đổi tìm kiếm hoặc thêm câu hỏi mới.","muted"));
    }
    private boolean hasFilters(){return !search.isBlank()||selectedSubjectId!=null||selectedTopicId!=null||selectedDifficulty!=null;}
    private VBox advancedFilters() {
        ComboBox<CatalogItem> subject=combo(subjects,CatalogItem::name);subject.setPromptText("Môn học");
        subjects.stream().filter(s->s.id().equals(selectedSubjectId)).findFirst().ifPresent(subject::setValue);
        ComboBox<CatalogItem> topic=combo(topics.getOrDefault(selectedSubjectId,List.of()),CatalogItem::name);topic.setPromptText("Chủ đề");
        topic.getItems().stream().filter(t->t.id().equals(selectedTopicId)).findFirst().ifPresent(topic::setValue);
        ComboBox<String> difficulty=combo(List.of("EASY","MEDIUM","HARD"),Function.identity());difficulty.setPromptText("Độ khó");difficulty.setValue(selectedDifficulty);
        subject.setOnAction(e->{selectedSubjectId=subject.getValue()==null?null:subject.getValue().id();selectedTopicId=null;topic.setValue(null);topic.getItems().setAll(topics.getOrDefault(selectedSubjectId,List.of()));renderQuestions();});
        topic.setOnAction(e->{selectedTopicId=topic.getValue()==null?null:topic.getValue().id();renderQuestions();});
        difficulty.setOnAction(e->{selectedDifficulty=difficulty.getValue();renderQuestions();});
        return new VBox(10,new FlowPane(10,8,subject,topic,difficulty),button("Xóa bộ lọc nâng cao",()->{selectedSubjectId=null;selectedTopicId=null;selectedDifficulty=null;subject.setValue(null);topic.setValue(null);difficulty.setValue(null);renderQuestions();}));
    }
    private void backToList(){if(confirmLeave()){dirty=false;workspace.getChildren().setAll(listPage);renderQuestions();}}
    private void showQuestion(Question q) {
        dirty=false;
        VBox history=new VBox(12);
        FlowPane actions=new FlowPane(10,8,button("Sửa thành phiên bản mới",()->openEditor(q)),
                button("Lịch sử phiên bản",()->run(()->v2.versions(q.questionId()),values->{history.getChildren().clear();for(Question version:values)history.getChildren().add(versionDetail(version));})));
        workspace.getChildren().setAll(button("Về ngân hàng câu hỏi",this::backToList),label("Chi tiết câu hỏi","page-title"),versionDetail(q),actions,history);
    }
    private VBox versionDetail(Question q) {
        VBox box=card(label(q.stem(),"section-title"),label(status(q)+" · Phiên bản "+q.versionNo(),"caption"));
        for(QuestionOption o:q.options())box.getChildren().add(label(o.position()+". "+o.text()+(o.correct()?" — Đáp án đúng":""),"muted"));
        if(!"APPROVED".equals(q.approvalStatus()))box.getChildren().add(button("Duyệt phiên bản "+q.versionNo(),()->run(()->v2.approve(q),approved->{
            if(!q.questionId().equals(approved.questionId())||!q.versionId().equals(approved.versionId())||!"APPROVED".equals(approved.approvalStatus())){feedback.setText("Máy chủ chưa xác nhận phiên bản đã duyệt.");return;}
            replaceLatest(approved);showQuestion(approved);feedback.setText("Đã duyệt phiên bản "+approved.versionNo()+".");
        })));
        return box;
    }
    private void replaceLatest(Question q) {
        if(selectedBankId!=null&&!selectedBankId.equals(q.bankId()))return;
        List<Question> updated=new ArrayList<>(questions);int at=-1;
        for(int i=0;i<updated.size();i++)if(updated.get(i).questionId().equals(q.questionId())){at=i;break;}
        if(at<0)updated.addFirst(q);else if(q.versionNo()>=updated.get(at).versionNo())updated.set(at,q);
        questions=List.copyOf(updated);
    }
    private void openEditor(Question previous) {
        loadCatalog(()->{
            VBox form=questionForm(previous);dirty=false;trackEdits(form);
            Button ai=button("Tạo bằng AI — Sắp có",()->{});ai.setDisable(true);ai.setTooltip(new Tooltip("Chưa nghiệm thu Gemini runtime; dùng Tự soạn."));
            workspace.getChildren().setAll(button("Về ngân hàng câu hỏi",this::backToList),label(previous==null?"Thêm câu hỏi":"Sửa câu hỏi","page-title"),
                    label("Tự soạn câu trắc nghiệm; lưu bản nháp rồi kiểm tra và duyệt.","muted"),ai,form);
            if(banks.isEmpty())workspace.getChildren().add(button("Tạo ngân hàng",()->{if(confirmLeave())createBankPage();}));
        });
    }
    private void createBankPage() {
        dirty=false;TextField name=field("Tên ngân hàng mới");name.textProperty().addListener((p,o,n)->dirty=true);
        workspace.getChildren().setAll(button("Về ngân hàng câu hỏi",this::backToList),label("Tạo ngân hàng","page-title"),name,button("Tạo ngân hàng",()->{
            if(name.getText().isBlank()){feedback.setText("Nhập tên ngân hàng.");return;}
            run(()->v2.createBank(name.getText().trim()),bank->{dirty=false;selectedBankId=bank.id();banks=new ArrayList<>(banks);banks.add(bank);loadQuestions("Đã tạo ngân hàng: "+bank.name());});
        }));
    }
    private void loadCatalog(Runnable next) {
        run(()->v2.subjects().thenCompose(values->{
            Map<UUID,List<CatalogItem>> loaded=new java.util.concurrent.ConcurrentHashMap<>();
            return CompletableFuture.allOf(values.stream().map(s->v2.topics(s.id()).thenAccept(t->loaded.put(s.id(),t))).toArray(CompletableFuture[]::new))
                .thenApply(ignored->new Catalog(values,loaded));
        }),value->{subjects=value.subjects();topics.clear();topics.putAll(value.topics());next.run();});
    }
    private record Catalog(List<CatalogItem> subjects,Map<UUID,List<CatalogItem>> topics){}
    private void catalogPage(){dirty=false;TitledPane form=catalogForm();form.setExpanded(true);trackEdits(form.getContent());workspace.getChildren().setAll(button("Về ngân hàng câu hỏi",this::backToList),label("Môn học / chủ đề","page-title"),form);}
    private void trackEdits(Node node) {
        if(node instanceof TextInputControl t)t.textProperty().addListener((p,o,n)->dirty=true);
        if(node instanceof ComboBox<?> c)c.valueProperty().addListener((p,o,n)->dirty=true);
        if(node instanceof RadioButton r)r.selectedProperty().addListener((p,o,n)->dirty=true);
        if(node instanceof TitledPane t)trackEdits(t.getContent());
        else if(node instanceof Parent p)for(Node child:p.getChildrenUnmodifiable())trackEdits(child);
    }
    private static String status(Question q){return "APPROVED".equals(q.approvalStatus())?"Đã duyệt (APPROVED)":"Chờ duyệt (DRAFT)";}
    private static <T>ComboBox<T> combo(List<T> values,Function<T,String> name){ComboBox<T> c=new ComboBox<>();c.getItems().setAll(values);c.setConverter(new StringConverter<>(){public String toString(T v){return v==null?"":name.apply(v);}public T fromString(String s){return null;}});return c;}
    private VBox questionForm(Question previous) {
        ComboBox<Bank> bank=combo(banks,Bank::name);bank.setPromptText("Ngân hàng");
        if(previous!=null)banks.stream().filter(b->b.id().equals(previous.bankId())).findFirst().ifPresent(bank::setValue);
        else banks.stream().filter(b->b.id().equals(selectedBankId)).findFirst().ifPresent(bank::setValue);
        if(previous!=null){bank.setDisable(true);bank.setTooltip(new Tooltip("Phiên bản mới giữ ngân hàng của câu hỏi gốc."));}
        TextArea stem=new TextArea(previous==null?"":previous.stem());stem.setPromptText("Nội dung câu hỏi trắc nghiệm");stem.setPrefRowCount(3);stem.setWrapText(true);
        ComboBox<String> difficulty=new ComboBox<>();difficulty.getItems().setAll("EASY","MEDIUM","HARD");difficulty.setValue(previous==null?"MEDIUM":previous.difficulty());
        ComboBox<CatalogItem> subject=combo(subjects,CatalogItem::name);subject.setPromptText("Môn học (tùy chọn)");
        ComboBox<CatalogItem> topic=combo(List.of(),CatalogItem::name);topic.setPromptText("Chủ đề (tùy chọn)");
        subject.setOnAction(e->{topic.setValue(null);topic.getItems().setAll(subject.getValue()==null?List.of():topics.getOrDefault(subject.getValue().id(),List.of()));});
        if(previous!=null){subjects.stream().filter(s->s.id().equals(previous.subjectId())).findFirst().ifPresent(subject::setValue);topic.getItems().stream().filter(t->t.id().equals(previous.topicId())).findFirst().ifPresent(topic::setValue);}
        VBox optionRows=new VBox(8);ToggleGroup correct=new ToggleGroup();List<TextField> optionTexts=new ArrayList<>();List<RadioButton> correctButtons=new ArrayList<>();
        List<Button> removeButtons=new ArrayList<>();
        Button add=button("Thêm lựa chọn",()->{});
        Runnable updateOptionControls=()->{add.setDisable(optionTexts.size()>=10);removeButtons.forEach(remove->remove.setDisable(optionTexts.size()<=2));};
        Runnable addOption=()->{
            if(optionTexts.size()>=10)return;
            TextField text=field("Nội dung lựa chọn");RadioButton radio=new RadioButton("Đúng");radio.setToggleGroup(correct);
            Button remove=button("Xóa lựa chọn",()->{});remove.setTooltip(new Tooltip("Câu hỏi phải còn ít nhất 2 lựa chọn."));
            HBox optionRow=row(text,radio,remove);
            remove.setOnAction(e->{if(optionTexts.size()<=2)return;radio.setToggleGroup(null);optionTexts.remove(text);correctButtons.remove(radio);removeButtons.remove(remove);optionRows.getChildren().remove(optionRow);updateOptionControls.run();dirty=true;});
            text.textProperty().addListener((p,o,n)->dirty=true);radio.selectedProperty().addListener((p,o,n)->dirty=true);
            optionTexts.add(text);correctButtons.add(radio);removeButtons.add(remove);optionRows.getChildren().add(optionRow);updateOptionControls.run();
        };
        add.setOnAction(e->{addOption.run();dirty=true;});add.setTooltip(new Tooltip("Tối đa 10 lựa chọn cho mỗi câu hỏi."));
        int count=previous==null?4:previous.options().size();for(int i=0;i<count;i++){addOption.run();if(previous!=null){optionTexts.get(i).setText(previous.options().get(i).text());correctButtons.get(i).setSelected(previous.options().get(i).correct());}}
        return card(label(previous==null?"Thêm câu hỏi thủ công":"Tạo phiên bản mới (giữ nguyên đề đã giao)","section-title"),bank,stem,new TitledPane("Phân loại (tùy chọn)",new FlowPane(10,8,difficulty,subject,topic)),
                row(button("Bỏ môn / chủ đề",()->{subject.setValue(null);topic.setValue(null);}),button("Bỏ chủ đề",()->topic.setValue(null))),
                label("Từ 2 đến 10 lựa chọn, đúng một đáp án đúng. Nội dung câu tối đa 20.000 ký tự; mỗi lựa chọn tối đa 10.000 ký tự.","caption"),optionRows,
                row(add,button("Lưu bản nháp",()->{
                    if(stem.getText().isBlank()||correct.getSelectedToggle()==null||optionTexts.stream().anyMatch(t->t.getText().isBlank())){feedback.setText("Nhập câu hỏi, các lựa chọn và chọn đúng một đáp án.");return;}
                    if(optionTexts.size()<2||optionTexts.size()>10||stem.getText().trim().length()>20000||optionTexts.stream().anyMatch(t->t.getText().trim().length()>10000)){feedback.setText("Câu hỏi cần 2–10 lựa chọn, nội dung câu tối đa 20.000 ký tự và mỗi lựa chọn tối đa 10.000 ký tự.");return;}
                    try {
                        Map<String,Object> body=new LinkedHashMap<>();body.put("stem",stem.getText().trim());body.put("difficulty",difficulty.getValue());
                        if(previous==null){if(bank.getValue()==null){feedback.setText("Chọn ngân hàng trước khi lưu.");return;}body.put("bankId",bank.getValue().id());}
                        if(subject.getValue()!=null)body.put("subjectId",subject.getValue().id());
                        if(topic.getValue()!=null)body.put("topicId",topic.getValue().id());
                        List<Map<String,Object>> options=new ArrayList<>();for(int i=0;i<optionTexts.size();i++)options.add(Map.of("text",optionTexts.get(i).getText().trim(),"correct",correctButtons.get(i).isSelected()));body.put("options",options);
                        run(()->previous==null?v2.createQuestion(body):v2.createVersion(previous.questionId(),body),q->{dirty=false;replaceLatest(q);showQuestion(q);feedback.setText("Đã lưu phiên bản "+q.versionNo()+" dạng nháp. Kiểm tra và duyệt khi sẵn sàng.");});
                    } catch(IllegalArgumentException error){feedback.setText("Dữ liệu câu hỏi chưa hợp lệ.");}
                })));
    }
    private TitledPane catalogForm(){
        TextField subjectCode=field("Mã môn"),subjectName=field("Tên môn"),topicCode=field("Mã chủ đề"),topicName=field("Tên chủ đề");
        ComboBox<CatalogItem> subject=combo(subjects,CatalogItem::name);subject.setPromptText("Môn của chủ đề");
        VBox catalog=new VBox(8);
        if(subjects.isEmpty())catalog.getChildren().add(label("Chưa có môn học. Thêm môn trước khi thêm chủ đề hoặc phân loại câu hỏi.","muted"));
        for(CatalogItem item:subjects){
            VBox entry=new VBox(5,label(item.code()+" · "+item.name(),"small-heading"));
            List<CatalogItem> children=topics.getOrDefault(item.id(),List.of());
            if(children.isEmpty())entry.getChildren().add(label("Chưa có chủ đề.","muted"));
            for(CatalogItem topic:children)entry.getChildren().add(label(topic.code()+" · "+topic.name(),"caption"));
            catalog.getChildren().add(entry);
        }
        TitledPane pane=new TitledPane("Danh mục môn học / chủ đề ("+subjects.size()+" môn)",card(catalog,row(subjectCode,subjectName,button("Thêm môn",()->{
            if(subjectCode.getText().isBlank()||subjectName.getText().isBlank()){feedback.setText("Nhập mã và tên môn.");return;}
            run(()->v2.createSubject(subjectCode.getText().trim(),subjectName.getText().trim()),v->{dirty=false;loadCatalog(this::catalogPage);});
        })),row(subject,topicCode,topicName,button("Thêm chủ đề",()->{
            if(subject.getValue()==null||topicCode.getText().isBlank()||topicName.getText().isBlank()){feedback.setText("Chọn môn, nhập mã và tên chủ đề.");return;}
            run(()->v2.createTopic(subject.getValue().id(),topicCode.getText().trim(),topicName.getText().trim()),v->{dirty=false;loadCatalog(this::catalogPage);});
        }))));pane.setExpanded(false);return pane;
    }

}
