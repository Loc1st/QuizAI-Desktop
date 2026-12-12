package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import com.quizai.common.api.StudyModels.*;
import com.quizai.client.ui.navigation.*;
import com.quizai.client.ui.components.StudentStudyComponents;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
import static com.quizai.client.ui.controllers.LearningStudioModel.*;
/** Private metadata library and explicit server-side MCQ generation. */
public final class DocumentWorkspace extends LearningWorkspace {
    private final Consumer<StudyRoute> navigate;
    private List<Document> documents=List.of();
    private Document selected;
    private UUID requestedDocument;
    public void selectDocument(UUID id){requestedDocument=id;}
    private final ListView<Document> list=new ListView<>();
    private final VBox body=new VBox(16),catalog=panel("Thư viện tài liệu"),generator=panel("Tạo bộ đề bằng AI");
    private final Label notice=text("","ls-notice"),source=text("Chọn một tài liệu trong thư viện để bắt đầu.","ss-body"),error=text("","ls-error");
    private final TextField search=new TextField(),title=new TextField();
    private final ComboBox<String> type=new ComboBox<>(),sort=new ComboBox<>();
    private final Spinner<Integer> count=new Spinner<>(1,20,5);
    private final ToggleGroup difficulty=new ToggleGroup();
    private final VBox form=new VBox(8),outcome=new VBox(10);
    private final Button generate,refresh;
    private final Button configure=button("Thiết lập bộ đề",()-> {
        scrollTo(generator);
        title.requestFocus();
    });
    private ScrollPane bodyScroll;
    private boolean loading,generating,uncertain,importUncertain,importRead;
    private long epoch;
    private final Button importRecovery=button("Đọc lại thư viện tài liệu",this::resolveImport);
    private final Label total=text("—","ls-stat-value"),ready=text("—","ls-stat-value"),pdf=text("—","ls-stat-value");
    public DocumentWorkspace(QuizApiClient client,Runnable expired,Consumer<StudyRoute> navigate) {
        super(client,expired);
        this.navigate=navigate;
        setId("document-studio");
        refresh=button("Làm mới",this::load);
        refresh.setId("documents-refresh");
        HBox header=new HBox(12,text("Tài liệu học tập","ss-page-title"),spacer(),configure,refresh);
        configure.visibleProperty().bind(widthProperty().lessThan(950));
        configure.managedProperty().bind(configure.visibleProperty());
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("ss-toolbar");
        setTop(header);
        VBox hero=hero("Học thông minh hơn với AI","Tài liệu của bạn → bộ đề của bạn → luyện tập theo nhịp riêng.","Nhập tài liệu",()->importDialog(false));
        hero.getStyleClass().add("ls-document-hero");
        VBox heroCopy=(VBox)((HBox)hero.getChildren().getFirst()).getChildren().getFirst();
        Node upload=heroCopy.getChildren().removeLast();
        heroCopy.getChildren().add(new HBox(12,upload,button("Dán văn bản",()->importDialog(true))));
        HBox stats=new HBox(16,stat("Tài liệu của tôi",total),stat("Sẵn sàng tạo đề",ready),stat("Tài liệu PDF",pdf));
        stats.getChildren().forEach(n->HBox.setHgrow(n,Priority.ALWAYS));
        search.setId("documents-search");
        search.setPromptText("Tìm tài liệu theo tên");
        search.setPrefWidth(245);
        type.getItems().setAll("Tất cả","PDF","DOCX","TXT","Văn bản");
        type.setValue("Tất cả");
        type.setId("documents-type");
        sort.getItems().setAll("Mới nhập","Tên A–Z","Dung lượng giảm dần");
        sort.setValue("Mới nhập");
        sort.setId("documents-sort");
        search.textProperty().addListener((p,o,n)->filter());
        type.setOnAction(e->filter());
        sort.setOnAction(e->filter());
        list.setId("document-list");
        list.setMinWidth(0);
        list.setPrefHeight(350);
        list.setCellFactory(v->new ListCell<>() {
            protected void updateItem(Document d,boolean empty) {
                super.updateItem(d,empty);
                setText(null);
                if(empty||d==null) {
                    setGraphic(null);
                    return;
                }
                Label badge=text(type(d.inputType()),"ls-file-type");
                badge.setStyle("-fx-text-fill:"+color(d.inputType())+";-fx-background-color:"+tint(d.inputType())+";"+("PASTED_TEXT".equals(d.inputType())?"-fx-font-size:13px;":""));
                VBox info=new VBox(5,text(name(d),"ss-row-title"),text(size(d.sizeBytes())+" · "+date(d.createdAt()),"ss-muted"),text(state(d),"ls-ready"));
                info.setMinWidth(0);
                HBox row=new HBox(12,badge,info);
                row.setAlignment(Pos.CENTER_LEFT);
                row.prefWidthProperty().bind(widthProperty().subtract(32));
                setGraphic(row);
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((p,o,d)-> {
            if(d==null||generating)return;
            selected=d;
            showSource();
        });
        importRecovery.setVisible(false);
        importRecovery.setManaged(false);
        catalog.getChildren().addAll(new FlowPane(10,8,search,type,sort),text("Tối đa 100 tài liệu"+" trong danh sách đã tải · chỉ tài khoản của bạn.","ss-muted"),notice,importRecovery,list);
        title.setId("generator-title");
        title.setPromptText("Đặt tên bộ đề của bạn");
        title.setMaxWidth(Double.MAX_VALUE);
        count.setEditable(true);
        count.setId("generator-count");
        count.setMinWidth(90);
        count.setPrefWidth(90);
        count.setMaxWidth(90);
        FlowPane presets=new FlowPane(6,6);
        presets.setPrefWrapLength(168);
        presets.setMinWidth(0);
        presets.getStyleClass().add("ls-presets");
        for(int n:new int[] {
            5,10,15,20
        })presets.getChildren().add(button(String.valueOf(n),()->count.getValueFactory().setValue(n)));
        FlowPane levels=new FlowPane(8,8);
        for(String label:List.of("Dễ","Trung bình","Khó")) {
            ToggleButton b=new ToggleButton(label);
            b.setToggleGroup(difficulty);
            b.setUserData(label.equals("Dễ")?"EASY":label.equals("Khó")?"HARD":"MEDIUM");
            b.setOnAction(e->b.setSelected(true));
            if(label.equals("Trung bình"))b.setSelected(true);
            levels.getChildren().add(b);
        }
        generate=primary("Tạo bộ đề AI",this::generate);
        generate.setGraphic(icon("spark"));
        generate.setId("generate-quiz");
        generate.setMaxWidth(Double.MAX_VALUE);
        form.getChildren().setAll(text("Tên bộ đề","ss-row-title"),title,text("Số câu · 1–20","ss-row-title"),new HBox(10,count,presets),text("Độ khó","ss-row-title"),levels,generate);
        generator.getStyleClass().add("ls-generator");
        generator.getChildren().getFirst().setStyle("-fx-text-fill:#5930C9;");
        generator.getChildren().addAll(source,form,error,outcome,text("AI sử dụng nội dung tài liệu qua Gemini trên máy chủ. Hãy kiểm tra câu hỏi trước khi luyện tập.","ss-muted"));
        var pair=new StudentStudyComponents.Pair(catalog,generator,900,.60);
        body.getStyleClass().add("ss-body-wrap");
        body.getChildren().setAll(hero,stats,pair);
        ScrollPane scroll=new ScrollPane(body);
        bodyScroll=scroll;
        scroll.setId("document-body-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        setCenter(scroll);
        body.widthProperty().addListener((p,o,n)->Platform.runLater(()-> {
            if(active) {
                body.requestLayout();
                scroll.requestLayout();
            }
        }));
        showSource();
        Platform.runLater(this::load);
    }
    private Region spacer() {
        Region s=new Region();
        HBox.setHgrow(s,Priority.ALWAYS);
        return s;
    }
    private HBox stat(String label,Label value) {
        HBox b=new HBox(12,icon("file"),text(label,"ss-muted"),value);
        b.setAlignment(Pos.CENTER_LEFT);
        b.getStyleClass().add("ls-stat");
        b.setMinWidth(0);
        value.setMinWidth(24);
        return b;
    }
    private void load() {
        if(loading||generating)return;
        loading=true;
        refresh.setDisable(true);
        notice.setText("Đang tải tài liệu…");
        list.setDisable(true);
        long request=++epoch;
        receive(api.documents(),(v,e)-> {
            if(request!=epoch)return;
            loading=false;
            refresh.setDisable(false);
            list.setDisable(false);
            if(e!=null) {
                documents=List.of();
                selected=null;
                showSource();
                total.setText("—");
                ready.setText("—");
                pdf.setText("—");
                list.getItems().clear();
                notice.setText(error(e));
                list.setPlaceholder(empty("Chưa tải được thư viện","Kiểm tra kết nối rồi thử lại.",this::load,"Thử tải lại"));
                return;
            }
            documents=List.copyOf(v);
            total.setText(""+v.size());
            ready.setText(""+v.stream().filter(LearningStudioModel::ready).count());
            pdf.setText(""+v.stream().filter(d->"PDF".equals(d.inputType())).count());
            notice.setText("");
            if(requestedDocument!=null){UUID id=requestedDocument;requestedDocument=null;selected=v.stream().filter(d->d.id().equals(id)).findFirst().orElse(null);if(selected==null)notice.setText("Tài liệu không có trong danh sách đã tải. Hãy kiểm tra thư viện hoặc làm mới.");}
            if(selected!=null)selected=v.stream().filter(d->d.id().equals(selected.id())).findFirst().orElse(null);
            filter();
            showSource();
        });
    }
    private void filter() {
        UUID keep=selected==null?null:selected.id();
        Comparator<Document> cmp=switch(sort.getValue()) {
            case "Tên A–Z"->Comparator.comparing(LearningStudioModel::name,String.CASE_INSENSITIVE_ORDER);
            case "Dung lượng giảm dần"->Comparator.comparingLong(Document::sizeBytes).reversed();
            default->Comparator.comparing(Document::createdAt,Comparator.nullsLast(Comparator.reverseOrder()));
        };
        var values=documents.stream().filter(d->name(d).toLowerCase(Locale.ROOT).contains(search.getText().strip().toLowerCase(Locale.ROOT))).filter(d->type.getValue().equals("Tất cả")||type(d.inputType()).equals(type.getValue())).sorted(cmp).toList();
        list.setItems(FXCollections.observableArrayList(values));
        list.setPlaceholder(empty(documents.isEmpty()?"Thư viện đang chờ bạn":"Không tìm thấy tài liệu",documents.isEmpty()?"Nhập tài liệu đầu tiên để tạo bộ đề và học cùng AI.":"Thử tên khác hoặc bỏ bộ lọc.",()-> {
            if(documents.isEmpty())importDialog(false);
            else {
                search.clear();
                type.setValue("Tất cả");
            }
        },documents.isEmpty()?"Nhập tài liệu đầu tiên":"Xóa bộ lọc"));
        if(keep!=null)values.stream().filter(d->d.id().equals(keep)).findFirst().ifPresent(d->list.getSelectionModel().select(d));
    }
    private void showSource() {
        configure.setDisable(!ready(selected)||generating);
        source.setText(selected==null?"Chọn một tài liệu trong thư viện để bắt đầu.":name(selected)+" · "+state(selected));
        form.setVisible(selected!=null);
        form.setManaged(selected!=null);
        form.setDisable(!ready(selected)||generating||uncertain);
        outcome.getChildren().removeIf(n->"tutor-link".equals(n.getId()));
        if(tutor(selected)) {
            Button b=button("Học cùng Gia sư AI",()->navigate.accept(new StudyRoute(Screen.TUTOR,selected.id(),null)));
            b.setId("tutor-link");
            outcome.getChildren().add(b);
        }
    }
    private void generate() {
        int n;
        try {
            n=Integer.parseInt(count.getEditor().getText().strip());
        }
        catch(NumberFormatException e) {
            error.setText("Nhập số câu nguyên từ 1 đến 20.");
            return;
        }
        String problem=generateError(selected,title.getText(),n);
        if(problem!=null) {
            error.setText(problem);
            return;
        }
        if(generating||uncertain)return;
        UUID id=selected.id();
        String requestTitle=title.getText().strip();
        String level=(String)difficulty.getSelectedToggle().getUserData();
        generating=true;
        catalog.setDisable(true);
        error.setText("");
        outcome.getChildren().setAll(loading("AI đang tạo bộ đề… Máy chủ tự thử kết nối/model dự phòng khi phù hợp; tối đa 60 giây."));
        list.setDisable(true);
        refresh.setDisable(true);
        generate.setText("AI đang xử lý…");
        showSource();
        Platform.runLater(()->scrollTo(outcome));
        receive(api.generate(Map.of("documentId",id,"title",requestTitle,"count",n,"difficulty",level)),(result,e)-> {
            generating=false;
            generate.setText("Tạo bộ đề AI");
            catalog.setDisable(false);
            list.setDisable(false);
            refresh.setDisable(false);
            outcome.getChildren().clear();
            if(e==null) {
                outcome.getChildren().addAll(text("Đã tạo bộ đề · "+result.questionVersionIds().size()+" câu","ss-section"),text("Đã nhận xác nhận từ máy chủ. Bạn có thể mở bộ đề để bắt đầu luyện tập.","ss-muted"),primary("Xem bộ đề cá nhân",()->navigate.accept(new StudyRoute(Screen.QUIZZES,null,result.quizId()))));
            }
            else {
                uncertain=unknown(e);
                error.setText(error(e));
                if(uncertain) {
                    outcome.getChildren().addAll(text("Chưa xác định được bộ đề đã được tạo hay chưa. Không gửi lại yêu cầu trước khi đối chiếu.","ss-body"),button("Đối chiếu bộ đề",this::reconcileGeneration));
                }
            }
            showSource();
            Platform.runLater(()->scrollTo(outcome));
        });
    }
    private void scrollTo(Node node) {
        if(bodyScroll==null||!active)return;
        body.applyCss();
        body.layout();
        double max=body.getLayoutBounds().getHeight()-bodyScroll.getViewportBounds().getHeight();
        if(max>0) {
            double y=node.localToScene(0,0).getY()-body.localToScene(0,0).getY();
            bodyScroll.setVvalue(Math.min(1,Math.max(0,y/max)));
        }
    }
    private void reconcileGeneration() {
        if(generating)return;
        generating=true;
        outcome.getChildren().setAll(loading("Đang đọc thư viện bộ đề…"));
        receive(api.quizzes(),(quizzes,e)-> {
            generating=false;
            if(e!=null) {
                outcome.getChildren().setAll(text(error(e),"ls-error"),button("Đối chiếu bộ đề",this::reconcileGeneration));
                return;
            }
            outcome.getChildren().setAll(text("Đã đọc "+quizzes.size()+" bộ đề. Tên giống nhau không chứng minh đây là kết quả của yêu cầu trước.","ss-body"));
            quizzes.stream().limit(5).forEach(q->outcome.getChildren().add(button(q.title()+" · "+q.id().toString().substring(0,8),()->navigate.accept(new StudyRoute(Screen.QUIZZES,null,q.id())))));
            outcome.getChildren().add(button("Cho phép tạo yêu cầu mới",()-> {
                if(confirm("Tạo yêu cầu mới?","Chỉ tiếp tục khi bạn đã đối chiếu. Yêu cầu mới có thể tạo thêm một bộ đề.")) {
                    uncertain=false;
                    error.setText("");
                    outcome.getChildren().clear();
                    showSource();
                }
            }));
        });
    }
    private void importDialog(boolean pasted) {
        if(generating)return;
        if(importUncertain) {
            resolveImport();
            return;
        }
        new ImportDialog(pasted).show();
    }
    public void importFile(Path file) {
        if(generating)return;
        if(importUncertain) {
            resolveImport();
            return;
        }
        ImportDialog d=new ImportDialog(false);
        d.pick(file);
        d.show();
    }
    private void resolveImport() {
        if(importRead) {
            if(confirm("Cho phép lưu tài liệu mới?","Chỉ tiếp tục sau khi đối chiếu thư viện. Một yêu cầu mới có thể tạo thêm tài liệu.")) {
                importUncertain=false;
                importRead=false;
                importRecovery.setVisible(false);
                importRecovery.setManaged(false);
                notice.setText("Bạn đã xác nhận đối chiếu. Có thể chủ động nhập tài liệu mới.");
            }
            return;
        }
        importRecovery.setDisable(true);
        receive(api.documents(),(docs,e)-> {
            importRecovery.setDisable(false);
            if(e!=null) {
                notice.setText(error(e));
                return;
            }
            documents=List.copyOf(docs);
            total.setText(""+docs.size());
            ready.setText(""+docs.stream().filter(LearningStudioModel::ready).count());
            pdf.setText(""+docs.stream().filter(d->"PDF".equals(d.inputType())).count());
            search.clear();
            type.setValue("Tất cả");
            filter();
            importRead=true;
            notice.setText("Đã đọc thư viện. Kiểm tra tài liệu vừa nhập trước khi lưu lại; danh sách giới hạn 100 tài liệu.");
            importRecovery.setText("Đã đối chiếu, cho phép nhập mới");
        });
    }
    @Override public boolean confirmLeave() {
        if(generating)return false;
        return (!uncertain&&!importUncertain)||confirm("Rời kết quả chưa đối chiếu?","Thao tác có thể đã được máy chủ xử lý. Hãy đọc lại thư viện tương ứng trước khi gửi lại.");
    }
    @Override public void close() {
        super.close();
        ++epoch;
        documents=List.of();
        selected=null;
        list.getItems().clear();
        title.clear();
    }
    /** Owns draft until ACK; no text/file content is logged or persisted locally. */
    private final class ImportDialog {
        final Dialog<ButtonType>d;
        final TextField nameField=new TextField();
        final TextArea content=new TextArea();
        final Label info=text("","ss-muted"),problem=text("","ls-error");
        final VBox box=new VBox(12);
        final boolean pasted;
        Path file;
        boolean pending,writeUnknown;
        Button submit;
        final Button reread=button("Đọc lại thư viện",this::readLibrary);
        ImportDialog(boolean pasted) {
            this.pasted=pasted;
            d=dialog(pasted?"Dán văn bản học tập":"Nhập tài liệu học tập");
            ButtonType save=new ButtonType(pasted?"Lưu tài liệu":"Nhập tài liệu",ButtonBar.ButtonData.OK_DONE);
            d.getDialogPane().getButtonTypes().setAll(new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE),save);
            submit=(Button)d.getDialogPane().lookupButton(save);
            submit.getStyleClass().add("ss-primary");
            submit.setId("import-submit");
            submit.addEventFilter(javafx.event.ActionEvent.ACTION,e-> {
                e.consume();
                send();
            });
            if(pasted) {
                nameField.setId("paste-title");
                nameField.setPromptText("Tên tài liệu · tối đa 200 ký tự");
                content.setId("paste-content");
                content.setPromptText("Dán nội dung học tập của bạn…");
                content.setWrapText(true);
                content.setPrefRowCount(9);
                content.textProperty().addListener((p,o,n)-> {
                    info.setText(n.length()+" / 100.000 ký tự");
                    if(!pending&&!writeUnknown)problem.setText("");
                });
                nameField.textProperty().addListener((p,o,n)-> {
                    if(!pending&&!writeUnknown)problem.setText("");
                });
                info.setText("0 / 100.000 ký tự");
                box.getChildren().addAll(text("Tên tài liệu","ss-row-title"),nameField,text("Nội dung","ss-row-title"),content,info);
            }
            else {
                VBox drop=new VBox(12,icon("file"),text("Kéo một tệp vào đây","ss-section"),button("Chọn tệp",this::choose));
                drop.setAlignment(Pos.CENTER);
                drop.getStyleClass().add("ls-dropzone");
                drop.setId("upload-dropzone");
                drop.setOnDragOver(e-> {
                    if(!pending&&e.getDragboard().hasFiles())e.acceptTransferModes(TransferMode.COPY);
                    e.consume();
                });
                drop.setOnDragDropped(e-> {
                    var fs=e.getDragboard().getFiles();
                    boolean ok=fs.size()==1&&!pending;
                    if(ok)pick(fs.getFirst().toPath());
                    else problem.setText("Chọn một tệp mỗi lần.");
                    e.setDropCompleted(ok);
                    e.consume();
                });
                box.getChildren().addAll(drop,info,text("PDF, DOCX, TXT · tối đa 5 MiB. PDF tối đa 200 trang, có văn bản cho phép trích xuất; chưa hỗ trợ OCR tài liệu scan.","ss-muted"));
            }
            reread.setVisible(false);
            reread.setManaged(false);
            box.getChildren().addAll(problem,reread);
            d.getDialogPane().setContent(box);
            d.setOnCloseRequest(e-> {
                if(pending) {
                    e.consume();
                    return;
                }
                if(writeUnknown) {
                    if(!confirm("Đóng khi chưa rõ kết quả?","Tài liệu có thể đã được lưu. Đọc lại thư viện trước khi nhập lại.")) {
                        e.consume();
                        return;
                    }
                    importUncertain=true;
                    importRead=false;
                    importRecovery.setText("Đọc lại thư viện tài liệu");
                    importRecovery.setVisible(true);
                    importRecovery.setManaged(true);
                    notice.setText("Chưa xác nhận được kết quả nhập tài liệu. Đọc lại thư viện trước khi lưu mới.");
                }
            });
        }
        void show() {
            d.showAndWait();
        }
        void choose() {
            if(pending)return;
            FileChooser c=new FileChooser();
            c.setTitle("Chọn một tài liệu học tập");
            c.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF, DOCX, TXT","*.pdf","*.docx","*.txt"));
            var chosen=c.showOpenDialog(d.getOwner());
            if(chosen!=null)pick(chosen.toPath());
        }
        void pick(Path p) {
            if(pending)return;
            file=p;
            try {
                long n=Files.size(p);
                info.setText(p.getFileName()+" · "+size(n));
                problem.setText(Optional.ofNullable(fileError(p.getFileName().toString(),n)).orElse(""));
            }
            catch(Exception ex) {
                problem.setText("Không đọc được tệp đã chọn.");
            }
        }
        void send() {
            if(pending||writeUnknown)return;
            String validation;
            if(pasted)validation=pasteError(nameField.getText(),content.getText());
            else {
                try {
                    validation=file==null?"Chọn một tệp để nhập.":fileError(file.getFileName().toString(),Files.size(file));
                }
                catch(Exception e) {
                    validation="Không đọc được tệp đã chọn.";
                }
            }
            if(validation!=null) {
                problem.setText(validation);
                return;
            }
            pending=true;
            submit.setDisable(true);
            nameField.setDisable(true);
            content.setDisable(true);
            problem.setText("Đang gửi tài liệu… Chờ xác nhận từ máy chủ.");
            ProgressIndicator spinner=new ProgressIndicator();
            spinner.setMaxSize(22,22);
            box.getChildren().add(spinner);
            receive(pasted?api.paste(nameField.getText().strip(),content.getText()):api.upload(file),(ack,e)-> {
                box.getChildren().remove(spinner);
                pending=false;
                nameField.setDisable(false);
                content.setDisable(false);
                if(e!=null) {
                    writeUnknown=unknown(e);
                    problem.setText(error(e));
                    submit.setDisable(writeUnknown);
                    reread.setVisible(writeUnknown);
                    reread.setManaged(writeUnknown);
                    return;
                }
                d.setResult(ButtonType.CLOSE);
                d.close();
                selected=ack;
                search.clear();
                type.setValue("Tất cả");
                load();
            });
        }
        void readLibrary() {
            reread.setDisable(true);
            receive(api.documents(),(docs,e)-> {
                reread.setDisable(false);
                if(e!=null) {
                    problem.setText(error(e));
                    return;
                }
                problem.setText("Đã đọc "+docs.size()+" tài liệu. Kiểm tra thư viện trước khi lưu lại để tránh tạo trùng.");
                TextArea recent=new TextArea(docs.stream().limit(10).map(v->name(v)+" · "+date(v.createdAt())).collect(java.util.stream.Collectors.joining("\n")));
                recent.setEditable(false);
                recent.setWrapText(true);
                recent.setPrefRowCount(3);
                box.getChildren().add(recent);
                Button allow=button("Đã đối chiếu, cho phép lưu lại",()-> {
                    writeUnknown=false;
                    submit.setDisable(false);
                    problem.setText("Chỉ lưu lại nếu chưa có tài liệu mong muốn.");
                });
                box.getChildren().add(allow);
            });
        }
    }
}
