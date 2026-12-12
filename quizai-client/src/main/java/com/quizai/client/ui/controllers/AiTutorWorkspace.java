package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import com.quizai.common.api.StudyModels.*;
import com.quizai.client.ui.navigation.*;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.util.*;
import java.util.function.Consumer;
import static com.quizai.client.ui.components.StudentStudyComponents.*;
import static com.quizai.client.ui.controllers.LearningStudioModel.*;
/** Conversation-local drafts, read epochs and unknown-write guards; native text only. */
public final class AiTutorWorkspace extends LearningWorkspace {
    private final Consumer<StudyRoute> navigate;
    private final UUID requestedDocument;
    private List<Document> documents=List.of();
    private List<Conversation> conversations=List.of();
    private final Map<UUID,Chat> states=new HashMap<>();
    private Chat current;
    private final VBox side=panel("Nguồn & hội thoại"),messages=new VBox(16),chatHeader=new VBox(6),composer=new VBox(8),top=new VBox(10);
    private final ScrollPane sideScroll=new ScrollPane(side);
    private final BorderPane chat=new BorderPane();
    private final ScrollPane scroll=new ScrollPane(messages);
    private final ComboBox<Document> pdf=new ComboBox<>();
    private final ListView<Conversation> history=new ListView<>();
    private final TextField search=new TextField();
    private final TextArea draft=new TextArea();
    private final Label counter=text("0 / 4.000","ss-note"),status=text("","ls-notice");
    private final ComboBox<PracticeQuestion> question=new ComboBox<>();
    private final Button send,refresh,reread,newChat;
    private final ToggleButton reveal=new ToggleButton("Nguồn và hội thoại");
    private final VBox recovery=new VBox(8);
    private boolean loading,creating,creationUnknown,syncing,catalogError;
    private Boolean wide;
    private long epoch,selectionEpoch;
    private static final class Chat {
        final Conversation conversation;
        String draft="";
        List<Message> messages=List.of();
        Practice practice;
        boolean pending,reading,loaded,uncertain;
        long read;
        String notice="";
        Chat(Conversation c) {
            conversation=c;
        }
    }
    public AiTutorWorkspace(QuizApiClient client,Runnable expired,StudyRoute route,Consumer<StudyRoute> navigate) {
        super(client,expired);
        this.navigate=navigate;
        requestedDocument=route.documentId();
        setId("ai-tutor-workspace");
        refresh=button("Làm mới",this::load);
        refresh.setId("tutor-refresh");
        reveal.setOnAction(e->arrange());
        Region gap=new Region();
        HBox.setHgrow(gap,Priority.ALWAYS);
        HBox heading=new HBox(12,text("Gia sư AI","ss-page-title"),gap,reveal,refresh);
        heading.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("ss-toolbar");
        top.getChildren().add(heading);
        setTop(top);
        pdf.setId("tutor-pdf");
        pdf.setPromptText("Chọn PDF sẵn sàng");
        pdf.setMaxWidth(Double.MAX_VALUE);
        pdf.setConverter(new StringConverter<>() {
            public String toString(Document d) {
                return d==null?"":name(d);
            }
            public Document fromString(String s) {
                return null;
            }
        });
        newChat=primary("Hội thoại mới",this::create);
        newChat.setGraphic(icon("spark"));
        newChat.setMaxWidth(Double.MAX_VALUE);
        search.setId("conversation-search");
        search.setPromptText("Tìm hội thoại theo nguồn");
        search.textProperty().addListener((p,o,n)->filter());
        history.setId("conversation-list");
        history.setMinWidth(0);
        history.setPrefHeight(290);
        VBox.setVgrow(history,Priority.ALWAYS);
        history.setCellFactory(v->new ListCell<>() {
            protected void updateItem(Conversation c,boolean empty) {
                super.updateItem(c,empty);
                setText(null);
                if(empty||c==null) {
                    setGraphic(null);
                    return;
                }
                VBox row=new VBox(5,text(conversationName(c),"ss-row-title"),text(("PDF_TUTOR".equals(c.type())?"PDF Tutor":"Hội thoại luyện tập")+"\nTạo "+date(c.createdAt()),"ss-note"));
                row.prefWidthProperty().bind(widthProperty().subtract(28));
                setGraphic(row);
            }
        });
        history.getSelectionModel().selectedItemProperty().addListener((p,o,c)-> {
            if(c!=null)open(c);
        });
        side.getChildren().addAll(text("PDF cho hội thoại mới","ss-muted"),pdf,newChat,button("Nhập thêm tài liệu",()->navigate.accept(new StudyRoute(Screen.DOCUMENTS))),search,text("Tối đa 100 hội thoại · ngày hiển thị là ngày tạo.","ss-note"),history,recovery);
        side.setMinWidth(0);
        sideScroll.setFitToWidth(true);
        sideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sideScroll.setMinWidth(0);
        sideScroll.setPrefWidth(280);
        history.setMinHeight(100);
        scroll.setId("tutor-messages-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        messages.getStyleClass().add("ls-messages");
        chat.setCenter(scroll);
        chatHeader.getStyleClass().add("ls-chat-header");
        chat.setTop(chatHeader);
        setCenter(chat);
        draft.setId("tutor-composer");
        draft.setPromptText("Hỏi về tài liệu đang học…");
        draft.setWrapText(true);
        draft.setPrefRowCount(2);
        draft.setMaxHeight(110);
        send=primary("Gửi",this::send);
        send.setGraphic(icon("arrow"));
        send.setAccessibleText("Gửi tin nhắn");
        send.setId("tutor-send");
        reread=button("Đọc lại hội thoại",()-> {
            if(current!=null)read(current,false);
        });
        draft.textProperty().addListener((p,o,n)-> {
            if(!syncing&&current!=null)current.draft=n;
            controls();
        });
        draft.addEventFilter(KeyEvent.KEY_PRESSED,e-> {
            if(e.getCode()==KeyCode.ENTER&&!e.isShiftDown()) {
                e.consume();
                if(!send.isDisabled())send();
            }
        });
        question.setId("practice-question-context");
        question.setMaxWidth(Double.MAX_VALUE);
        question.setPromptText("Chọn câu hỏi đã hoàn thành để hỏi AI");
        question.setConverter(new StringConverter<>() {
            public String toString(PracticeQuestion q) {
                return q==null?"":"Câu "+q.position()+" · "+q.stem();
            }
            public PracticeQuestion fromString(String s) {
                return null;
            }
        });
        question.setOnAction(e->controls());
        Region footerGap=new Region();
        HBox.setHgrow(footerGap,Priority.ALWAYS);
        HBox actions=new HBox(10,text("Enter gửi · Shift+Enter xuống dòng","ss-note"),footerGap,counter,send);
        actions.setAlignment(Pos.CENTER_LEFT);
        composer.getStyleClass().add("ls-composer");
        composer.getChildren().setAll(question,draft,status,actions);
        chat.setBottom(composer);
        widthProperty().addListener((p,o,n)->arrange());
        arrange();
        render();
        Platform.runLater(this::load);
    }
    private void arrange() {
        boolean next=getWidth()>=1000;
        if(!Objects.equals(wide,next)) {
            wide=next;
            setLeft(null);
            top.getChildren().remove(sideScroll);
            if(next) {
                sideScroll.setPrefHeight(USE_COMPUTED_SIZE);
                sideScroll.setMaxHeight(Double.MAX_VALUE);
                sideScroll.setMaxWidth(280);
                setLeft(sideScroll);
                BorderPane.setMargin(sideScroll,new Insets(0,0,16,24));
            }
            else {
                sideScroll.setMaxWidth(Double.MAX_VALUE);
                sideScroll.setPrefHeight(255);
                sideScroll.setMaxHeight(255);
                top.getChildren().add(sideScroll);
            }
        }
        reveal.setVisible(!next);
        reveal.setManaged(!next);
        sideScroll.setVisible(next||reveal.isSelected());
        sideScroll.setManaged(sideScroll.isVisible());
    }
    private void load() {
        if(loading)return;
        long r=++epoch;
        loading=true;
        refresh.setDisable(true);
        recovery.getChildren().setAll(loading("Đang tải nguồn và hội thoại…"));
        receive(api.documents().thenCombine(api.conversations(),Catalog::new),(data,e)-> {
            if(r!=epoch)return;
            loading=false;
            refresh.setDisable(false);
            recovery.getChildren().clear();
            if(e!=null) {
                catalogError=true;
                recovery.getChildren().setAll(text(error(e),"ls-error"),button("Thử tải lại",this::load));
                if(current==null)render();
                return;
            }
            catalogError=false;
            documents=List.copyOf(data.docs());
            conversations=List.copyOf(data.chats());
            Document old=pdf.getValue();
            pdf.setItems(FXCollections.observableArrayList(documents.stream().filter(LearningStudioModel::tutor).toList()));
            UUID wanted=old!=null?old.id():requestedDocument;
            pdf.getItems().stream().filter(d->d.id().equals(wanted)).findFirst().ifPresent(pdf::setValue);
            filter();
            if(creationUnknown)recovery.getChildren().setAll(text("Đã đọc danh sách. Không thể xác định hội thoại của yêu cầu trước chỉ từ nguồn hoặc tên.","ss-muted"),button("Cho phép mở hội thoại mới",()-> {
                if(confirm("Mở yêu cầu mới?","Hãy kiểm tra lịch sử trước. Yêu cầu mới có thể tạo thêm một hội thoại.")) {
                    creationUnknown=false;
                    recovery.getChildren().clear();
                    controls();
                }
            }));
            if(current==null)render();
            controls();
        });
    }
    private record Catalog(List<Document>docs,List<Conversation>chats){}
    private String conversationName(Conversation c) {
        if("PDF_TUTOR".equals(c.type()))return documents.stream().filter(d->d.id().equals(c.documentId())).map(LearningStudioModel::name).findFirst().orElse("Tài liệu PDF · "+c.documentId().toString().substring(0,8));
        Chat s=states.get(c.id());
        return s!=null&&s.practice!=null?"Luyện tập · "+date(s.practice.startedAt()):"Lượt luyện tập · "+c.practiceSessionId().toString().substring(0,8);
    }
    private void filter() {
        UUID selected=current==null?null:current.conversation.id();
        history.setItems(FXCollections.observableArrayList(conversations.stream().filter(c->conversationName(c).toLowerCase(Locale.ROOT).contains(search.getText().strip().toLowerCase(Locale.ROOT))).toList()));
        history.setPlaceholder(text(conversations.isEmpty()?"Chưa có hội thoại. Chọn PDF và mở hội thoại đầu tiên.":"Không tìm thấy hội thoại.","ss-muted"));
        if(selected!=null)history.getItems().stream().filter(c->c.id().equals(selected)).findFirst().ifPresent(c->history.getSelectionModel().select(c));
    }
    private void create() {
        if(creating||creationUnknown)return;
        Document source=pdf.getValue();
        if(!tutor(source)) {
            recovery.getChildren().setAll(text("Chọn PDF đã sẵn sàng để mở hội thoại. DOCX, TXT và văn bản chỉ dùng tạo đề.","ls-error"));
            return;
        }
        if(!confirm("Mở hội thoại PDF?","Nguồn: "+name(source)+"\nAI dùng nội dung PDF qua Gemini trên máy chủ khi bạn gửi tin nhắn."))return;
        long before=selectionEpoch;
        creating=true;
        controls();
        recovery.getChildren().setAll(loading("Đang mở hội thoại…"));
        receive(api.conversation("PDF_TUTOR",source.id(),null),(c,e)-> {
            creating=false;
            recovery.getChildren().clear();
            if(e!=null) {
                creationUnknown=unknown(e);
                recovery.getChildren().addAll(text(error(e),"ls-error"),button("Đọc lại lịch sử hội thoại",this::load));
                controls();
                return;
            }
            if(!"PDF_TUTOR".equals(c.type())||!source.id().equals(c.documentId())||c.practiceSessionId()!=null) {
                creationUnknown=true;
                recovery.getChildren().addAll(text("Chưa xác nhận được đúng nguồn hội thoại.","ls-error"),button("Đọc lại lịch sử hội thoại",this::load));
                controls();
                return;
            }
            List<Conversation> next=new ArrayList<>(conversations);
            next.removeIf(v->v.id().equals(c.id()));
            next.addFirst(c);
            conversations=List.copyOf(next);
            filter();
            if(selectionEpoch==before)open(c);
            controls();
        });
    }
    private void open(Conversation c) {
        if(current!=null&&current.conversation.id().equals(c.id()))return;
        String initial=current==null?draft.getText():null;
        ++selectionEpoch;
        current=states.computeIfAbsent(c.id(),k->new Chat(c));
        if(initial!=null&&current.draft.isEmpty())current.draft=initial;
        reveal.setSelected(false);
        arrange();
        syncing=true;
        draft.setText(current.draft);
        syncing=false;
        question.getItems().clear();
        question.setValue(null);
        if("PRACTICE_SESSION".equals(c.type())&&current.practice==null) {
            Chat scope=current;
            receive(api.practice(c.practiceSessionId()),(p,e)-> {
                if(e==null&&p.id().equals(c.practiceSessionId())&&"COMPLETED".equals(p.status()))scope.practice=p;
                else scope.notice=e!=null?error(e):"Chỉ hỏi AI về lượt luyện tập đã hoàn thành.";
                if(current==scope) {
                    setQuestions();
                    render();
                }
            });
        }
        else setQuestions();
        render();
        if(!current.loaded)read(current,true);
    }
    private void setQuestions() {
        question.setItems(FXCollections.observableArrayList(current!=null&&current.practice!=null?current.practice.questions():List.of()));
    }
    private void read(Chat scope,boolean newScope) {
        if(scope.pending)return;
        long request=++scope.read;
        scope.reading=true;
        if(current==scope)render();
        double y=scroll.getVvalue();
        receive(api.messages(scope.conversation.id()),(v,e)-> {
            if(request!=scope.read)return;
            scope.reading=false;
            if(e!=null)scope.notice=error(e);
            else {
                scope.messages=List.copyOf(v);
                scope.loaded=true;
                scope.notice=scope.uncertain?"Đã đọc lại hội thoại. Kiểm tra tin nhắn trước khi gửi lại.":"Đã cập nhật hội thoại.";
                scope.uncertain=false;
            }
            if(current==scope) {
                render();
                Platform.runLater(()-> {
                    if(active&&current==scope)scroll.setVvalue(newScope||y>.93?1:y);
                });
            }
        });
    }
    private void send() {
        Chat scope=current;
        if(states.values().stream().anyMatch(s->s.pending))return;
        if(scope==null||scope.pending||scope.reading||scope.uncertain||!scope.loaded)return;
        String value=draft.getText();
        String validation=messageError(value);
        if(validation!=null) {
            status.setText(validation);
            return;
        }
        UUID q=null;
        if("PRACTICE_SESSION".equals(scope.conversation.type())) {
            if(scope.practice==null||question.getValue()==null) {
                status.setText("Chọn đúng câu hỏi trong lượt đã hoàn thành.");
                return;
            }
            q=question.getValue().id();
        }
        scope.pending=true;
        ++scope.read;
        scope.notice="Đang chờ AI… Máy chủ tự phục hồi kết nối khi phù hợp; tối đa 60 giây.";
        controls();
        render();
        receive(api.send(scope.conversation.id(),value.strip(),q),(ack,e)-> {
            scope.pending=false;
            controls();
            if(e!=null) {
                scope.uncertain=unknown(e);
                scope.notice=error(e)+(scope.uncertain?" Chưa rõ kết quả; đọc lại hội thoại trước khi gửi tiếp.":"");
                if(current==scope)render();
                return;
            }
            if(scope.draft.equals(value))scope.draft="";
            if(current==scope) {
                syncing=true;
                draft.setText(scope.draft);
                syncing=false;
            }
            scope.notice="Đã nhận xác nhận. Đang đọc tin nhắn từ máy chủ…";
            read(scope,true);
        });
    }
    private void render() {
        chatHeader.getChildren().clear();
        messages.getChildren().clear();
        if(current==null) {
            chatHeader.getChildren().addAll(text("Không gian học cùng QuizAI","ss-section"),text("PDF Tutor và giải thích lượt luyện tập đã hoàn thành.","ss-muted"));
            VBox welcome=hero("Hôm nay bạn muốn học gì?","Chọn một PDF của bạn, mở hội thoại và đặt câu hỏi đầu tiên.",pdf.getItems().isEmpty()?"Nhập PDF đầu tiên":"Chọn nguồn PDF",()-> {
                if(pdf.getItems().isEmpty())navigate.accept(new StudyRoute(Screen.DOCUMENTS));
                else {
                    reveal.setSelected(true);
                    arrange();
                    pdf.requestFocus();
                }
            });
            if(catalogError) {
                messages.getChildren().add(empty("Chưa tải được nguồn học tập","Kiểm tra kết nối và thử lại.",this::load,"Thử tải lại"));
                controls();
                return;
            }
            messages.getChildren().addAll(welcome,text("Bắt đầu bằng một câu hỏi","ss-section"));
            FlowPane chips=new FlowPane(10,10);
            for(String prompt:List.of("Tóm tắt nội dung tài liệu","Giải thích các kiến thức quan trọng","Cho ví dụ minh họa","Giải thích dễ hiểu hơn","Giúp tôi ôn tập kiến thức"))chips.getChildren().add(button(prompt,()-> {
                draft.setText(prompt);
                draft.requestFocus();
            }));
            messages.getChildren().add(chips);
            controls();
            return;
        }
        Chat s=current;
        HBox head=new HBox(12,text(conversationName(s.conversation),"ss-section"),reread);
        head.setAlignment(Pos.CENTER_LEFT);
        chatHeader.getChildren().addAll(head,text(("PDF_TUTOR".equals(s.conversation.type())?"Hỏi đáp theo PDF của bạn":"Giải thích câu hỏi trong lượt luyện tập hoàn thành")+" · tối đa 100 tin gần nhất","ss-muted"));
        for(Message m:s.messages) {
            boolean user="USER".equalsIgnoreCase(m.role());
            Label content=text(m.content(),"ls-message-text");
            content.setMaxWidth(650);
            Button copy=button("Sao chép",()-> {
                ClipboardContent clip=new ClipboardContent();
                clip.putString(m.content());
                Clipboard.getSystemClipboard().setContent(clip);
            });
            copy.getStyleClass().add("ls-copy");
            VBox bubble=new VBox(8,text(user?"Bạn":"QuizAI","ss-row-title"),content,new HBox(12,text(date(m.createdAt()),"ss-note"),copy));
            bubble.getStyleClass().add(user?"ls-user-bubble":"ls-ai-bubble");
            bubble.setMaxWidth(700);
            bubble.setMinWidth(0);
            HBox row=new HBox(10);
            row.setAlignment(user?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);
            if(!user)row.getChildren().add(icon("spark"));
            row.getChildren().add(bubble);
            messages.getChildren().add(row);
        }
        if(s.reading)messages.getChildren().add(loading("Đang đọc hội thoại…"));
        else if(s.pending)messages.getChildren().add(loading("Đang chờ AI… Máy chủ tự phục hồi kết nối khi phù hợp; tối đa 60 giây."));
        else if(s.messages.isEmpty())messages.getChildren().add(text(s.loaded?"Hội thoại đã sẵn sàng. Bạn có thể đặt câu hỏi đầu tiên.":"Chưa đọc được tin nhắn. Chọn Đọc lại hội thoại để thử lại.","ss-body"));
        if(s.messages.isEmpty()) {
            FlowPane chips=new FlowPane(8,8);
            for(String p:List.of("Tóm tắt nội dung tài liệu","Cho ví dụ minh họa","Giúp tôi ôn tập kiến thức"))chips.getChildren().add(button(p,()->draft.setText(p)));
            messages.getChildren().add(chips);
        }
        controls();
    }
    private void controls() {
        boolean practice=current!=null&&"PRACTICE_SESSION".equals(current.conversation.type());
        question.setVisible(practice);
        question.setManaged(practice);
        boolean locked=states.values().stream().anyMatch(s->s.pending)||current==null||!current.loaded||current.pending||current.reading||current.uncertain||(practice&&(current.practice==null||question.getValue()==null));
        send.setDisable(locked||messageError(draft.getText())!=null);
        counter.setText(draft.getLength()+" / 4.000");
        status.setText(current==null?"Chọn hoặc mở một hội thoại để gửi tin nhắn.":current.notice);
        reread.setDisable(current==null||current.pending||current.reading);
        newChat.setDisable(creating||creationUnknown||loading);
    }
    @Override public boolean confirmLeave() {
        boolean pending=creating||states.values().stream().anyMatch(s->s.pending);
        if(pending) {
            status.setText("Chờ xác nhận yêu cầu trước khi rời trang.");
            return false;
        }
        boolean unsent=creationUnknown||states.values().stream().anyMatch(s->!s.draft.isBlank()||s.uncertain);
        return !unsent||confirm("Rời Gia sư AI?","Bản nháp chưa gửi sẽ mất khi rời trang. Với yêu cầu chưa rõ kết quả, đọc lại hội thoại trước khi gửi lại.");
    }
    @Override public void close() {
        super.close();
        ++epoch;
        ++selectionEpoch;
        states.clear();
        current=null;
        documents=List.of();
        conversations=List.of();
        draft.clear();
        messages.getChildren().clear();
        history.getItems().clear();
    }
}
