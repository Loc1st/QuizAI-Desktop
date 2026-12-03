package com.quizai.client.ui.controllers;
import com.quizai.common.api.*;
import com.quizai.common.api.StudyModels.*;
import com.quizai.client.ui.components.StudentStudyComponents;
import com.quizai.client.ui.navigation.Screen;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static com.quizai.client.ui.components.StudentStudyComponents.*;
/** Two distinct private study destinations. History snapshot retained while playing/reviewing. */

public final class StudentStudyWorkspace extends BorderPane implements AutoCloseable {
    private final QuizApiClient client;
    private final StudyApiClient api;
    private final Runnable expired;
    private final Consumer<Screen> navigate;
    private final boolean library;
    private UUID requestedQuiz;
    private UUID routedSession;
    private List<PrivateQuiz> quizzes=List.of();
    private List<Practice> history=List.of();
    private boolean active=true,loading,starting,startUnknown,historyChecked,grid=true;
    private boolean layoutQueued;
    private int renderedColumns;
    private long epoch;
    private UUID uncertainQuiz,selectedHistory;
    private double previousScroll;
    private Set<UUID> beforeStart=Set.of();
    private PracticePlayerWorkspace player;
    private HBox pageHeader;
    private final VBox body=new VBox(16),rows=new VBox(12);
    private final ScrollPane scroll=new ScrollPane(body);
    private final TextField search=new TextField();
    private final ComboBox<String> filter=new ComboBox<>(),order=new ComboBox<>();
    private final Label count=text("","ss-muted"),notice=text("","ss-muted");
    private final Button refresh;
    private final TableView<Practice> table=new TableView<>();
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    public StudentStudyWorkspace(QuizApiClient client,Runnable expired,Screen screen,Consumer<Screen> navigate) {this(client,expired,screen,navigate,null);}
    public StudentStudyWorkspace(QuizApiClient client,Runnable expired,Screen screen,Consumer<Screen> navigate,UUID requestedQuiz) {
        this.requestedQuiz=requestedQuiz;
        this.client=client;
        api=client.study();
        this.expired=expired;
        this.navigate=navigate;
        library=screen==Screen.QUIZZES;
        setId(library?"personal-quiz-library":"practice-dashboard");
        getStyleClass().add("qa-study");
        getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());
        setMinWidth(0);
        notice.managedProperty().bind(notice.textProperty().isNotEmpty());
        notice.visibleProperty().bind(notice.managedProperty());
        body.getStyleClass().add("ss-body-wrap");
        scroll.setId("study-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        setCenter(scroll);
        body.widthProperty().addListener((p,o,n)-> {
            if(layoutQueued)return;
            layoutQueued=true;
            Platform.runLater(()-> {
                layoutQueued=false;
                if(!active)return;
                if(library&&grid&&!loading&&player==null&&renderedColumns!=columns())display();
                body.requestLayout();
                scroll.requestLayout();
                requestLayout();
            });
        });
        refresh=button("Làm mới",this::load);
        refresh.setId("study-refresh");
        Label heading=text(library?"Bộ đề cá nhân":"Tự học / Luyện tập","ss-page-title");
        Region space=new Region();
        HBox.setHgrow(space,Priority.ALWAYS);
        HBox top=new HBox(12,heading,space,refresh);
        if(library)top.getChildren().add(2,primary("Tạo bộ đề",()->navigate.accept(Screen.DOCUMENTS)));
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("ss-toolbar");
        pageHeader=top;
        setTop(top);
        search.setId("study-search");
        search.setPromptText("Tìm theo tên bộ đề");
        search.setPrefWidth(280);
        search.textProperty().addListener((p,o,n)->display());
        filter.getItems().setAll(library?List.of("Tất cả","Đã có lượt hoàn thành","Có lượt đang làm","Chưa có lượt trong lịch sử"):List.of("Tất cả","Đang luyện tập","Hoàn thành"));
        filter.setValue("Tất cả");
        filter.setId("study-filter");
        filter.setOnAction(e->display());
        order.getItems().setAll(library?List.of("Tên A–Z","Tên Z–A","Nhiều câu nhất"):List.of("Mới nhất","Cũ nhất","Tên A–Z"));
        order.getSelectionModel().selectFirst();
        order.setId("study-order");
        order.setOnAction(e->display());
        Platform.runLater(this::load);
    }

    private void load() {
        if(!active||loading||starting)return;
        long request=++epoch;
        loading=true;
        refresh.setDisable(true);
        body.getChildren().setAll(loading("Đang tải thư viện và lịch sử riêng tư…"));
        api.quizzes().thenCombine(api.history(),Data::new).whenComplete((data,error)->Platform.runLater(()-> {
            if(!active||request!=epoch)return;
            loading=false;
            refresh.setDisable(false);
            if(error!=null) {
                if(unauthorized(error))return;
                body.getChildren().setAll(empty("Chưa tải được dữ liệu","Kiểm tra kết nối và thử lại.",this::load,"Thử tải lại"));
                return;
            }
            quizzes=List.copyOf(data.quizzes());
            history=List.copyOf(data.history());
            if(startUnknown)historyChecked=true;
            render();
            if(routedSession!=null){UUID session=routedSession;routedSession=null;open(session);}
        }));
    }

    private record Data(List<PrivateQuiz> quizzes,List<Practice> history){}
    private boolean unauthorized(Throwable error) {
        while(error.getCause()!=null)error=error.getCause();
        if(error instanceof ApiException a&&a.status()==401) {
            expired.run();
            return true;
        }
        return false;
    }

    private String title(UUID quiz) {
        return quizzes.stream().filter(q->q.id().equals(quiz)).map(PrivateQuiz::title).findFirst().orElse("Bộ đề cá nhân · "+quiz.toString().substring(0,8));
    }

    private void render() {
        body.getChildren().clear();
        body.getChildren().add(notice);
        if(startUnknown) {
            notice.setText("Chưa rõ kết quả bắt đầu lượt. Đọc lại lịch sử, kiểm tra đúng lượt trước khi tạo lượt khác.");
            Button read=button("Đọc lại lịch sử",this::load);
            body.getChildren().add(read);
            if(historyChecked) {
                var candidates=history.stream().filter(p->p.quizId().equals(uncertainQuiz)&&!beforeStart.contains(p.id())).toList();
                for(Practice p:candidates)body.getChildren().add(button("Mở lượt mới tìm thấy · "+date(p.startedAt()),()->open(p.id())));
                if(candidates.isEmpty())body.getChildren().add(button("Đã kiểm tra lịch sử, cho phép bắt đầu lượt mới",()-> {
                    startUnknown=false;
                    notice.setText("Bạn đã xác nhận kiểm tra lịch sử. Chỉ bắt đầu lượt mới khi cần.");
                    render();
                }));
            }
        }
        if(requestedQuiz!=null)body.getChildren().add(button("Xem tất cả bộ đề",()->{requestedQuiz=null;render();}));
        if(library)renderLibrary();
        else renderDashboard();
        display();
    }

    private FlowPane toolbar() {
        Button clear=button("Xóa tìm kiếm",search::clear);
        clear.disableProperty().bind(search.textProperty().isEmpty());
        return new FlowPane(12,8,search,clear,filter,order);
    }

    private void renderLibrary() {
        VBox intro=new VBox(5,text("Nội dung của bạn, nhịp học của bạn","ss-section"),text("Tạo đề từ tài liệu và luyện tập trong không gian riêng tư.","ss-muted"));
        intro.setMinWidth(0);
        HBox.setHgrow(intro,Priority.ALWAYS);
        HBox introRow=new HBox(16,intro);
        introRow.managedProperty().bind(body.widthProperty().greaterThan(800));
        introRow.visibleProperty().bind(introRow.managedProperty());
        introRow.setAlignment(Pos.CENTER_LEFT);
        introRow.getStyleClass().add("ss-library-intro");
        body.getChildren().add(introRow);
        body.getChildren().add(kpis(libraryMetric("Bộ đề trong thư viện",String.valueOf(quizzes.size()),"library-kpi-quizzes","layers"),libraryMetric("Câu trong thư viện đã tải",String.valueOf(quizzes.stream().mapToLong(PrivateQuiz::questionCount).sum()),"library-kpi-questions","book")));
        if(quizzes.isEmpty()) {
            body.getChildren().add(rows);
            return;
        }
        ToggleButton gridButton=new ToggleButton("Dạng lưới"),listButton=new ToggleButton("Dạng danh sách");
        ToggleGroup mode=new ToggleGroup();
        gridButton.setToggleGroup(mode);
        listButton.setToggleGroup(mode);
        gridButton.setSelected(grid);
        listButton.setSelected(!grid);
        gridButton.setOnAction(e-> {
            grid=true;
            gridButton.setSelected(true);
            display();
        });
        listButton.setOnAction(e-> {
            grid=false;
            listButton.setSelected(true);
            display();
        });
        body.getChildren().addAll(text("Tiến độ trên thẻ chỉ từ 50 lượt gần nhất đã tải; không phải thống kê trọn đời.","ss-muted"),toolbar(),new HBox(12,gridButton,listButton,count),rows);
    }

    private VBox libraryMetric(String title,String value,String id,String kind) {
        Label n=text(value,"ss-kpi-value");
        n.setId(id);
        Label caption=text(title,"ss-muted");
        caption.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caption,Priority.ALWAYS);
        HBox row=new HBox(12,icon(kind),caption,n);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox card=panel("",row);
        card.getChildren().removeFirst();
        return card;
    }

    private void renderDashboard() {
        body.getChildren().add(hero("Mỗi lần luyện tập, hiểu thêm một chút","Tiếp nối điều đang học, xem lại câu trả lời và chọn bước tiếp theo của bạn.",quizzes.isEmpty()?"Tạo bộ đề đầu tiên":"Bắt đầu luyện tập",()->navigate.accept(quizzes.isEmpty()?Screen.DOCUMENTS:Screen.QUIZZES)));
        var s=StudentStudyModel.summary(history);
        body.getChildren().add(kpis(kpi("Lượt hoàn thành",String.valueOf(s.completed()),"Trong 50 lượt gần nhất",PURPLE,"check","practice-kpi-completed"),kpi("Lượt đang làm",String.valueOf(s.inProgress()),"Trong lịch sử đã tải",BLUE,"clock","practice-kpi-progress"),kpi("Câu đã luyện tập",String.valueOf(s.questions()),"Từ lượt hoàn thành có số liệu",CYAN,"book","practice-kpi-questions"),kpi("Tỷ lệ đúng tổng hợp",StudentStudyModel.percent(s.accuracy()),"Tổng câu đúng / tổng số câu",GREEN,"chart","practice-kpi-accuracy")));
        if(history.isEmpty()) {
            body.getChildren().add(empty("Hành trình học tập bắt đầu từ đây","Tạo bộ đề từ tài liệu, sau đó luyện tập theo nhịp của bạn.",()->navigate.accept(Screen.DOCUMENTS),"Tạo bộ đề đầu tiên"));
            return;
        }
        VBox ongoing=panel("Tiếp tục luyện tập",text("Chọn lượt bạn muốn tiếp tục theo thời điểm bắt đầu.","ss-muted"));
        List<Practice> current=history.stream().filter(p->"IN_PROGRESS".equals(p.status())).limit(3).toList();
        if(current.isEmpty())ongoing.getChildren().add(text("Không có lượt đang làm trong lịch sử đã tải.","ss-muted"));
        for(Practice p:current) {
            VBox info=new VBox(4,text(title(p.quizId()),"ss-row-title"),text("Bắt đầu "+date(p.startedAt())+" · Đang luyện tập","ss-muted"));
            info.setMinWidth(0);
            HBox.setHgrow(info,Priority.ALWAYS);
            Button resume=button("Tiếp tục",()->open(p.id()));
            resume.setMinWidth(92);
            HBox line=new HBox(12,icon("book"),info,resume);
            line.setAlignment(Pos.CENTER_LEFT);
            ongoing.getChildren().add(line);
        }
        body.getChildren().add(ongoing);
        CategoryAxis x=new CategoryAxis();
        NumberAxis y=new NumberAxis();
        y.setLabel("Lượt hoàn thành");
        y.setMinorTickVisible(false);
        y.setAutoRanging(false);
        var days=StudentStudyModel.days(history,LocalDate.now(),ZoneId.systemDefault());
        long max=days.stream().mapToLong(StudentStudyModel.Day::count).max().orElse(0);
        y.setLowerBound(0);
        y.setUpperBound(Math.max(1,max+1));
        y.setTickUnit(Math.max(1,Math.ceil((max+1)/4.0)));
        BarChart<String,Number> chart=new BarChart<>(x,y);
        chart.setId("practice-activity-chart");
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setPrefHeight(205);
        chart.setMinHeight(205);
        chart.setMinWidth(0);
        chart.setVerticalGridLinesVisible(false);
        XYChart.Series<String,Number> series=new XYChart.Series<>();
        for(var day:days) {
            var d=new XYChart.Data<String,Number>(day.date().format(DateTimeFormatter.ofPattern("dd/MM")),day.count());
            StackPane bar=new StackPane();
            bar.setStyle("-fx-background-color:"+BLUE+";-fx-background-radius:5 5 0 0;");
            Label n=text(String.valueOf(day.count()),"ss-note");
            StackPane.setAlignment(n,Pos.TOP_CENTER);
            n.setTranslateY(-18);
            bar.getChildren().add(n);
            Tooltip.install(bar,new Tooltip(day.date()+": "+day.count()+" lượt hoàn thành"));
            d.setNode(bar);
            series.getData().add(d);
        }
        chart.getData().add(series);
        body.getChildren().add(new StudentStudyComponents.Pair(panel("7 ngày trong lịch sử đã tải",chart,text("Theo ngày hoàn thành · "+ZoneId.systemDefault()+". Giới hạn 50 lượt nên có thể thiếu hoạt động cũ.","ss-muted")),donut("Kết quả luyện tập",List.of(new Slice("Trả lời đúng",s.correct(),GREEN),new Slice("Còn lại",s.questions()-s.correct(),ROSE)),StudentStudyModel.percent(s.accuracy())),850,.60));
        body.getChildren().addAll(text("Lịch sử luyện tập","ss-section"),toolbar(),count,table);
        configureTable();
    }

    private void configureTable() {
        table.setId("practice-history");
        table.setPrefHeight(330);
        table.setMinHeight(220);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().clear();
        TableColumn<Practice,String> name=column("Bộ đề",p->title(p.quizId()),230),when=column("Bắt đầu",p->date(p.startedAt()),160),state=column("Trạng thái",p->StudentStudyModel.state(p.status()),135),score=column("Kết quả",StudentStudyModel::score,130);
        TableColumn<Practice,Practice>action=new TableColumn<>("Thao tác");
        action.setMinWidth(110);
        action.setSortable(false);
        action.setCellValueFactory(c->new javafx.beans.property.ReadOnlyObjectWrapper<>(c.getValue()));
        action.setCellFactory(c->new TableCell<>() {
            protected void updateItem(Practice p,boolean empty) {
                super.updateItem(p,empty);
                setGraphic(empty||p==null?null:button("IN_PROGRESS".equals(p.status())?"Tiếp tục":"Xem kết quả",()->open(p.id())));
            }
        });
        table.getColumns().setAll(List.of(name,when,state,score,action));
        // The toolbar orders by Instant; do not sort formatted dd/MM strings lexically.
        table.getColumns().forEach(c->c.setSortable(false));
        table.setPlaceholder(text("Không tìm thấy lượt khớp bộ lọc.","ss-muted"));
        table.setOnKeyPressed(e-> {
            if(e.getCode()==javafx.scene.input.KeyCode.ENTER&&table.getSelectionModel().getSelectedItem()!=null) {
                open(table.getSelectionModel().getSelectedItem().id());
                e.consume();
            }
        });
    }

    private TableColumn<Practice,String> column(String label,java.util.function.Function<Practice,String> f,double width) {
        var col=new TableColumn<Practice,String>(label);
        col.setPrefWidth(width);
        col.setMinWidth(width>200?140:95);
        col.setCellValueFactory(c->new javafx.beans.property.ReadOnlyObjectWrapper<>(f.apply(c.getValue())));
        return col;
    }

    private void display() {
        if(!active||loading||player!=null)return;
        String query=search.getText().strip().toLowerCase(Locale.ROOT);
        if(!library) {
            if(history.isEmpty())return;
            var values=history.stream().filter(p->title(p.quizId()).toLowerCase(Locale.ROOT).contains(query)).filter(p->filter.getValue().equals("Tất cả")||StudentStudyModel.state(p.status()).equals(filter.getValue())).sorted(order.getValue().equals("Tên A–Z")?Comparator.comparing(p->title(p.quizId()),String.CASE_INSENSITIVE_ORDER):order.getValue().equals("Cũ nhất")?Comparator.comparing(Practice::startedAt,Comparator.nullsLast(Comparator.naturalOrder())):Comparator.comparing(Practice::startedAt,Comparator.nullsLast(Comparator.reverseOrder()))).toList();
            table.setItems(FXCollections.observableArrayList(values));
            count.setText(values.size()+" / "+history.size()+" lượt đã tải");
            return;
        }
        var values=quizzes.stream().filter(q->requestedQuiz==null||q.id().equals(requestedQuiz)).filter(q->q.title().toLowerCase(Locale.ROOT).contains(query)).filter(q->switch(filter.getValue()) {
            case "Đã có lượt hoàn thành"->history.stream().anyMatch(p->p.quizId().equals(q.id())&&"COMPLETED".equals(p.status()));
            case "Có lượt đang làm"->history.stream().anyMatch(p->p.quizId().equals(q.id())&&"IN_PROGRESS".equals(p.status()));
            case "Chưa có lượt trong lịch sử"->history.stream().noneMatch(p->p.quizId().equals(q.id()));
            default->true;
        }).sorted(order.getValue().equals("Nhiều câu nhất")?Comparator.comparingInt(PrivateQuiz::questionCount).reversed():order.getValue().equals("Tên Z–A")?Comparator.comparing(PrivateQuiz::title,String.CASE_INSENSITIVE_ORDER).reversed():Comparator.comparing(PrivateQuiz::title,String.CASE_INSENSITIVE_ORDER)).toList();
        rows.getChildren().clear();
        count.setText(values.size()+" / "+quizzes.size()+" bộ đề đã tải");
        if(values.isEmpty()) {
            rows.getChildren().add(empty(quizzes.isEmpty()?"Bạn chưa có bộ đề nào":"Không tìm thấy bộ đề",quizzes.isEmpty()?"Biến tài liệu học tập thành những lượt luyện tập của riêng bạn.":"Thử tên khác hoặc xóa bộ lọc.",quizzes.isEmpty()?()->navigate.accept(Screen.DOCUMENTS):()-> {
                search.clear();
                filter.setValue("Tất cả");
            },quizzes.isEmpty()?"Tạo bộ đề đầu tiên":"Xóa bộ lọc"));
            return;
        }
        if(grid) {
            GridPane cards=new GridPane();
            cards.setHgap(16);
            cards.setVgap(16);
            cards.setMinWidth(0);
            int columns=columns();
            renderedColumns=columns;
            for(int n=0;n<columns;n++) {
                ColumnConstraints c=new ColumnConstraints();
                c.setPercentWidth(100.0/columns);
                c.setMinWidth(0);
                cards.getColumnConstraints().add(c);
            }
            for(int i=0;i<values.size();i++)cards.add(quizCard(values.get(i),false),i%columns,i/columns);
            rows.getChildren().add(cards);
        }
        else for(PrivateQuiz q:values)rows.getChildren().add(quizCard(q,true));
    }

    private int columns(){return body.getWidth()>1400?4:body.getWidth()>900?3:2;}

    private VBox quizCard(PrivateQuiz q,boolean list) {
        String color=List.of(PURPLE,BLUE,CYAN,ROSE).get(Math.floorMod(q.id().hashCode(),4));
        Label cover=text("","ss-quiz-cover");
        cover.setGraphic(icon("book"));
        cover.setStyle("-fx-background-color:"+color+"18;");
        Label title=text(q.title(),"ss-quiz-title");
        title.setTooltip(new Tooltip(q.title()));
        title.setMinHeight(44);
        Label meta=text(q.questionCount()+" câu · "+StudentStudyModel.state(q.status()),"ss-muted");
        List<Practice> done=history.stream().filter(p->p.quizId().equals(q.id())&&"COMPLETED".equals(p.status())).toList();
        var best=done.stream().filter(StudentStudyModel::valid).map(StudentStudyModel::ratio).filter(Objects::nonNull).max(java.math.BigDecimal::compareTo).orElse(null);
        Label results=text(done.isEmpty()?"Chưa có kết quả trong lịch sử đã tải":done.size()+" lượt hoàn thành · Tốt nhất "+StudentStudyModel.percent(best),"ss-note");
        boolean ongoing=history.stream().anyMatch(p->p.quizId().equals(q.id())&&"IN_PROGRESS".equals(p.status()));
        Button start=primary(ongoing?"Tiếp tục luyện tập":"Luyện tập ngay",()->choose(q));
        start.setMaxWidth(Double.MAX_VALUE);
        start.setDisable(starting||startUnknown);
        Button fresh=button("Bắt đầu lượt mới",()->confirmStart(q.id()));
        fresh.setDisable(starting||startUnknown);
        fresh.setVisible(ongoing);
        fresh.setManaged(ongoing);
        VBox card=new VBox(10,cover,title,meta,results,start,fresh);
        card.setMinWidth(0);
        card.getStyleClass().add("ss-quiz-card");
        if(list) {
            cover.setMinHeight(48);
            cover.setMinWidth(64);
            cover.setMaxWidth(64);
            title.setMinHeight(0);
            VBox info=new VBox(5,title,meta,results);
            info.setMinWidth(0);
            HBox.setHgrow(info,Priority.ALWAYS);
            start.setMinWidth(170);
            HBox line=new HBox(16,cover,info,new VBox(8,start,fresh));
            line.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().setAll(line);
        }
        return card;
    }

    private void choose(PrivateQuiz quiz) {
        List<Practice> ongoing=history.stream().filter(p->p.quizId().equals(quiz.id())&&"IN_PROGRESS".equals(p.status())).toList();
        if(ongoing.isEmpty()) {
            confirmStart(quiz.id());
            return;
        }
        if(ongoing.size()==1) {
            open(ongoing.getFirst().id());
            return;
        }
        Dialog<ButtonType>d=dialog("Chọn lượt đang luyện tập");
        VBox choices=new VBox(12);
        for(Practice p:ongoing)choices.getChildren().add(button("Tiếp tục · "+date(p.startedAt()),()-> {
            d.close();
            open(p.id());
        }));
        d.getDialogPane().setContent(choices);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Đóng",ButtonBar.ButtonData.CANCEL_CLOSE));
        d.showAndWait();
    }

    private void confirmStart(UUID quiz) {
        if(starting||startUnknown)return;
        Dialog<ButtonType>d=dialog("Bắt đầu lượt luyện tập mới?");
        d.getDialogPane().setContent(text(title(quiz)+"\nTiến trình và kết quả được lưu riêng cho từng lượt. Các lượt đang làm vẫn được giữ.","ss-body"));
        ButtonType start=new ButtonType("Bắt đầu luyện tập",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().setAll(new ButtonType("Hủy",ButtonBar.ButtonData.CANCEL_CLOSE),start);
        d.getDialogPane().lookupButton(start).getStyleClass().add("ss-primary");
        d.showAndWait().filter(start::equals).ifPresent(x->start(quiz));
    }

    private void start(UUID quiz) {
        if(starting||startUnknown)return;
        if(player==null)previousScroll=scroll.getVvalue();
        starting=true;
        notice.setText("Đang bắt đầu lượt…");
        beforeStart=history.stream().map(Practice::id).collect(java.util.stream.Collectors.toSet());
        display();
        api.start(quiz).whenComplete((snapshot,error)->Platform.runLater(()-> {
            if(!active)return;
            starting=false;
            if(error==null&&quiz.equals(snapshot.quizId())) {
                mount(snapshot);
                return;
            }
            if(error!=null&&unauthorized(error))return;
            startUnknown=true;
            historyChecked=false;
            uncertainQuiz=quiz;
            if(player!=null) {
                player.close();
                player=null;
                setTop(pageHeader);
                setCenter(scroll);
                refresh.setDisable(false);
            }
            render();
        }));
    }

    public void openSession(UUID session){routedSession=session;}
    private void open(UUID session) {
        if(starting)return;
        selectedHistory=session;
        previousScroll=scroll.getVvalue();
        long request=++epoch;
        starting=true;
        notice.setText("Đang đọc đúng lượt luyện tập…");
        api.practice(session).whenComplete((p,error)->Platform.runLater(()-> {
            if(!active||request!=epoch)return;
            starting=false;
            if(error==null&&session.equals(p.id())) {
                if(startUnknown&&p.quizId().equals(uncertainQuiz)&&!beforeStart.contains(p.id())) {
                    startUnknown=false;
                    notice.setText("");
                }
                mount(p);
            }
            else {
                if(error!=null&&unauthorized(error))return;
                notice.setText("Không mở được lượt. Hãy làm mới và thử đọc lại.");
            }
        }));
    }

    private void mount(Practice p) {
        notice.setText("");
        if(player!=null)player.close();
        player=new PracticePlayerWorkspace(api,p,title(p.quizId()),expired,this::returnToLibrary,()->navigate.accept(Screen.PRACTICE),this::confirmStart);
        setTop(null);
        setCenter(player);
        refresh.setDisable(true);
    }

    private void returnToLibrary() {
        if(player!=null)player.close();
        player=null;
        setTop(pageHeader);
        setCenter(scroll);
        refresh.setDisable(true);
        loading=true;
        long request=++epoch;
        api.history().whenComplete((h,error)->Platform.runLater(()-> {
            if(!active||player!=null||request!=epoch)return;
            loading=false;
            refresh.setDisable(false);
            if(error==null) {
                history=List.copyOf(h);
                render();
                display();
                history.stream().filter(p->p.id().equals(selectedHistory)).findFirst().ifPresent(p->table.getSelectionModel().select(p));
                Platform.runLater(()-> {
                    if(active&&player==null)scroll.setVvalue(previousScroll);
                });
            }
            else {
                if(unauthorized(error))return;
                notice.setText("Đã trở về. Làm mới để cập nhật lịch sử.");
                render();
            }
        }));
    }

    private Dialog<ButtonType>dialog(String title) {
        Dialog<ButtonType>d=new Dialog<>();
        d.setTitle(title);
        d.setHeaderText(title);
        d.initOwner(getScene().getWindow());
        d.getDialogPane().getStyleClass().addAll("theme-light","qa-study");
        d.getDialogPane().getStylesheets().add(getClass().getResource("/css/student-study.css").toExternalForm());
        d.getDialogPane().setPrefWidth(500);
        return d;
    }

    public boolean confirmLeave() {
        if(starting) {
            notice.setText("Chờ yêu cầu hoàn tất trước khi rời trang.");
            return false;
        }
        if(startUnknown) {
            notice.setText("Đọc lại lịch sử và xác nhận đối chiếu trước khi rời trang hoặc tạo lượt khác.");
            return false;
        }
        return player==null||player.confirmLeave();
    }

    private static String date(Instant i) {
        return i==null?"Chưa có thời điểm":DATE.format(i);
    }
    @Override public void close() {
        active=false;
        ++epoch;
        if(player!=null)player.close();
        history=List.of();
        quizzes=List.of();
        body.getChildren().clear();
    }
}
