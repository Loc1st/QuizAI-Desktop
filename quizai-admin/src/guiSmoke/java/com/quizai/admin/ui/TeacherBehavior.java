package com.quizai.admin.ui;

import com.quizai.admin.ui.controllers.TeacherWorkspaceController;
import com.quizai.admin.ui.controllers.QuestionBankController;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.ApiModels.Bank;
import com.quizai.common.api.ApiModels.ClassView;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.ApiModels.StudentStudySummary;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Native configured controllers using actual HTTP to a loopback fixture only.
 * This never connects to the application backend, PostgreSQL, Gemini or external hosts. */
public final class TeacherBehavior {
    private static final String TEACHER="00000000-0000-0000-0000-000000000001";
    private static final String CLASS="00000000-0000-0000-0000-000000000002";
    private static final String BANK_A="00000000-0000-0000-0000-000000000003";
    private static final String BANK_B="00000000-0000-0000-0000-000000000004";
    private static final String QUESTION="00000000-0000-0000-0000-000000000005";
    private static final String OLD="00000000-0000-0000-0000-000000000006";
    private static final String LATEST="00000000-0000-0000-0000-000000000007";
    private static final String CLASS_SECOND="00000000-0000-0000-0000-000000000008";
    private static final String ASSIGNMENT="00000000-0000-0000-0000-000000000009";
    private static final String OTHER_STUDENT="00000000-0000-0000-0000-000000000010";
    private static final String NOW="2026-11-18T00:00:00Z";
    private static final AtomicBoolean classCreated=new AtomicBoolean(),bankCreated=new AtomicBoolean();
    private static final AtomicInteger historyReads=new AtomicInteger(),summaryReads=new AtomicInteger();
    private static final AtomicInteger manualPosts=new AtomicInteger(),versionPosts=new AtomicInteger(),approvalPosts=new AtomicInteger(),catalogReads=new AtomicInteger();
    private static final AtomicReference<String> manual=new AtomicReference<>();
    private static volatile boolean rejectManual,rejectQuestionRead;
    private static final AtomicReference<String> subjectData=new AtomicReference<>(),topicData=new AtomicReference<>();
    private static final AtomicInteger subjectPosts=new AtomicInteger(),topicPosts=new AtomicInteger(),bankPosts=new AtomicInteger();
    private static final AtomicReference<String> questionQuery=new AtomicReference<>(),quizBody=new AtomicReference<>();
    private static final AtomicReference<Throwable> fixtureFailure=new AtomicReference<>();
    private static final AtomicInteger memberReads=new AtomicInteger(),resultReads=new AtomicInteger();
    private static final AtomicBoolean assignmentMode=new AtomicBoolean(),published=new AtomicBoolean();
    private static final AtomicReference<String> assignmentBody=new AtomicReference<>();
    private static volatile boolean rejectAssignment;
    private static Stage stage;
    private static Parent view;
    private static AutoCloseable controller;
    private static long deadline;

    public static void main(String[] args) throws Exception {
        deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(90);
        HttpServer fixture=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        fixture.createContext("/",TeacherBehavior::respond);fixture.start();
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            QuizApiClient api=new QuizApiClient(URI.create("http://127.0.0.1:"+fixture.getAddress().getPort()),"TEACHER");
            api.login("teacher@fixture.invalid","fixture-only").get(5,TimeUnit.SECONDS);
            classCreateRendersServerCode(api);
            bankDefaultIsSimple(api);
            bankCreateRefreshSelectsServerBank(api);
            questionOptionBoundsAreEnforced();
            approvedHistoricalSelectionSurvivesBankChange();
            bankWriteFlowUsesServerState();
            QuizBuilderBehavior.run();
            summaryRendersOnlyServerAggregates(api);
            assignmentCreatePublishAndResultsUseServerState(api);
            check(fixtureFailure.get()==null,"Fixture request failure: "+fixtureFailure.get());
            System.out.println("TEACHER_JAVAFX_HTTP_FIXTURE_PASS (native configured controllers + loopback fixtures only; no PostgreSQL/Gemini/backend E2E claim)");
        } finally {
            fx(()->{if(controller!=null)controller.close();if(stage!=null)stage.close();return null;});
            fixture.stop(0);Platform.exit();
        }
    }

    private static void classCreateRendersServerCode(QuizApiClient api) throws Exception {
        open(api,Screen.CLASSES);await(()->!progress()&&hasButton("Tạo lớp"),"class load");
        fx(()->{field("Tên lớp").setText("Fixture class");button("Tạo lớp").fire();return null;});
        await(()->classCreated.get()&&!progress()&&labelText().contains("FIXTURE-CODE"),"create class response/code");
        check(fx(()->labelText().contains("Fixture class")),"Created class must render its server response");
        System.out.println("PASS teacher create class sends name and renders server join code");
    }

    private static void bankCreateRefreshSelectsServerBank(QuizApiClient api) throws Exception {
        open(api,Screen.BANK);await(()->!progress()&&hasButton("+ Thêm câu hỏi"),"bank load");
        fx(()->{nodes(MenuButton.class).getFirst().getItems().stream().filter(i->i.getText().equals("Tạo ngân hàng")).findFirst().orElseThrow().fire();return null;});
        fx(()->{field("Tên ngân hàng mới").setText("Fixture second bank");button("Tạo ngân hàng").fire();button("Tạo ngân hàng").fire();return null;});
        await(()->bankCreated.get()&&!progress()&&("bankId="+BANK_B).equals(questionQuery.get()),"new bank refresh");
        check(fx(()->((Bank)combo("teacher-bank-filter").getValue()).id().toString().equals(BANK_B)),"New bank must stay selected after refreshed list");
        check(fx(()->labelText().contains("Đã tạo ngân hàng: Fixture second bank")),"Create success must survive refresh");
        check(bankPosts.get()==1,"Double-click bank creation must send one POST");
        System.out.println("PASS teacher create bank refresh keeps server-created bank selected and success visible");
    }

    private static void bankDefaultIsSimple(QuizApiClient api) throws Exception {
        open(api,Screen.BANK);await(()->!progress(),"bank list");
        fx(()->{
            check(labelText().contains("Ngân hàng câu hỏi"),"Bank title");
            check(hasButton("+ Thêm câu hỏi"),"TASK007 explicit add action");
            check(nodes(TextArea.class).isEmpty(),"TASK007 editor hidden on default bank");
            check(nodes(RadioButton.class).isEmpty(),"TASK007 no always-open MCQ");
            check(!hasButton("Tạo câu hỏi AI")&&!hasButton("Thay danh sách câu bằng các phiên bản đang chọn"),"TASK007 no AI/quiz forms");
            check(nodes(TextField.class).stream().anyMatch(f->"Tìm câu hỏi".equals(f.getPromptText())),"TASK007 search visible");
            check(catalogReads.get()==0,"Default bank does not load catalog or documents");
            return null;
        });
    }

    private static void questionOptionBoundsAreEnforced() throws Exception {
        click("+ Thêm câu hỏi");await(()->!progress()&&hasButton("Thêm lựa chọn"),"explicit editor");
        fx(()->{
            check(nodes(RadioButton.class).size()==4,"Manual MCQ starts with four options");
            for(int i=0;i<6;i++)button("Thêm lựa chọn").fire();
            check(nodes(RadioButton.class).size()==10,"MCQ must permit ten options");
            check(button("Thêm lựa chọn").isDisabled(),"Add must disable at ten options");
            check(button("Thêm lựa chọn").getTooltip()!=null,"Disabled add must explain its limit");
            for(int i=0;i<8;i++)button("Xóa lựa chọn").fire();
            check(nodes(RadioButton.class).size()==2,"MCQ must permit two options");
            check(nodes(Button.class).stream().filter(b->b.getText().equals("Xóa lựa chọn")).allMatch(Node::isDisabled),"Remove must disable at two options");
            return null;
        });
        System.out.println("PASS teacher MCQ add/remove enforces 2–10 options in native controls");
        fx(()->{Platform.runLater(()->answerDialog(ButtonType.CANCEL));check(!((QuestionBankController)controller).confirmLeave(),"Changing option count is unsaved form state");return null;});
        // This test changes option controls but does not enter content; explicitly discard.
        fx(()->{Platform.runLater(()->answerDialog(ButtonType.OK));button("Về ngân hàng câu hỏi").fire();return null;});
    }

    private static void approvedHistoricalSelectionSurvivesBankChange() throws Exception {
        selectBank(BANK_A);await(()->!progress()&&hasButton("Latest draft fixture"),"first bank questions");
        click("Latest draft fixture");
        click("Lịch sử phiên bản");await(()->historyReads.get()==1&&!progress()&&labelText().contains("Approved historical fixture"),"version history");
        fx(()->{check(labelText().contains("APPROVED")&&labelText().contains("DRAFT"),"History preserves exact approval states");check(nodes(CheckBox.class).isEmpty(),"Bank detail must not contain quiz selection");return null;});
        click("Về ngân hàng câu hỏi");
        selectBank(BANK_B);await(()->!progress()&&("bankId="+BANK_B).equals(questionQuery.get())&&!hasButton("Lịch sử phiên bản"),"second bank");
        selectBank(BANK_A);await(()->!progress()&&hasButton("Latest draft fixture"),"return to first bank without losing question");
        fx(()->{field("Tìm câu hỏi").setText("absent");check(!hasButton("Latest draft fixture"),"Search filters cards");field("Tìm câu hỏi").clear();check(hasButton("Latest draft fixture"),"Clearing search restores questions");return null;});
        rejectQuestionRead=true;selectBank(BANK_B);await(()->!progress(),"failed bank filter read");
        fx(()->{check(!hasButton("Latest draft fixture"),"Failed bank load must not show old bank under a new selector");return null;});
        rejectQuestionRead=false;click("Thử tải lại câu hỏi");await(()->!progress(),"retry bank filter read");
        selectBank(BANK_A);await(()->!progress()&&hasButton("Latest draft fixture"),"restore A after retry");
        check(fx(()->!hasButton("Tạo bộ đề")),"Bank management must use the dedicated builder for creation");
        System.out.println("PASS bank detail/history keeps APPROVED/DRAFT states; search and bank filters restore server questions, without quiz controls");
    }

    private static void bankWriteFlowUsesServerState() throws Exception {
        fx(()->{nodes(TitledPane.class).stream().filter(t->t.getText().equals("Bộ lọc nâng cao")).findFirst().orElseThrow().setExpanded(true);return null;});
        await(()->!progress()&&catalogReads.get()>0,"advanced filters lazy catalog");
        fx(()->{ComboBox<?> difficulty=nodes(ComboBox.class).stream().filter(c->"Độ khó".equals(c.getPromptText())).findFirst().orElseThrow();difficulty.getSelectionModel().select(0);check(!hasButton("Latest draft fixture"),"Advanced difficulty filter");button("Xóa bộ lọc nâng cao").fire();check(hasButton("Latest draft fixture"),"Reset restores server cards");return null;});
        click("+ Thêm câu hỏi");await(()->!progress()&&hasButton("Lưu bản nháp"),"manual editor");
        fx(()->{check(button("Tạo bằng AI — Sắp có").isDisabled(),"Bank AI disabled");ComboBox<?> target=nodes(ComboBox.class).stream().filter(c->"Ngân hàng".equals(c.getPromptText())).findFirst().orElseThrow();target.getSelectionModel().select(1);nodes(TextArea.class).getFirst().setText("Bank manual fixture");for(TextField f:nodes(TextField.class))if("Nội dung lựa chọn".equals(f.getPromptText()))f.setText("Option fixture");nodes(RadioButton.class).getFirst().fire();return null;});
        rejectManual=true;click("Lưu bản nháp");await(()->manualPosts.get()==1&&!progress(),"rejected manual save");
        fx(()->{check(nodes(TextArea.class).getFirst().getText().equals("Bank manual fixture"),"HTTP error preserves draft input");Platform.runLater(()->answerDialog(ButtonType.CANCEL));button("Về ngân hàng câu hỏi").fire();check(hasButton("Lưu bản nháp"),"Cancel departure preserves editor");return null;});
        rejectManual=false;
        fx(()->{button("Lưu bản nháp").fire();button("Lưu bản nháp").fire();return null;});
        await(()->manual.get()!=null&&!progress()&&labelText().contains("Chi tiết câu hỏi"),"manual server DRAFT");
        check(manualPosts.get()==2,"Double click creates exactly one successful question");
        click("Duyệt phiên bản 1");await(()->approvalPosts.get()==1&&!progress()&&labelText().contains("APPROVED"),"manual approve response");
        click("Sửa thành phiên bản mới");await(()->!progress()&&hasButton("Lưu bản nháp"),"new version editor");
        fx(()->{nodes(TextArea.class).getFirst().setText("Bank edited fixture");button("Lưu bản nháp").fire();return null;});
        await(()->versionPosts.get()==1&&!progress()&&labelText().contains("DRAFT"),"new immutable version");
        click("Duyệt phiên bản 2");await(()->approvalPosts.get()==2&&!progress()&&labelText().contains("APPROVED"),"new version approve");
        click("Về ngân hàng câu hỏi");
        fx(()->{check(!hasButton("Bank edited fixture"),"Saving into bank B must not leak into bank A filter");return null;});
        selectBank(BANK_B);await(()->!progress()&&hasButton("Bank edited fixture"),"saved question belongs to bank B");
        fx(()->{check(hasButton("Bank edited fixture"),"Saved question remains on bank list");nodes(MenuButton.class).getFirst().getItems().stream().filter(i->i.getText().equals("Môn học / chủ đề")).findFirst().orElseThrow().fire();return null;});
        await(()->!progress()&&hasButton("Thêm môn"),"explicit catalog page");
        fx(()->{field("Mã môn").setText("CS");field("Tên môn").setText("Fixture subject");button("Thêm môn").fire();return null;});
        await(()->!progress()&&subjectPosts.get()==1&&labelText().contains("CS · Fixture subject"),"catalog create subject");
        fx(()->{nodes(ComboBox.class).stream().filter(c->"Môn của chủ đề".equals(c.getPromptText())).findFirst().orElseThrow().getSelectionModel().selectFirst();field("Mã chủ đề").setText("DATA");field("Tên chủ đề").setText("Fixture topic");button("Thêm chủ đề").fire();return null;});
        await(()->!progress()&&topicPosts.get()==1&&labelText().contains("DATA · Fixture topic"),"catalog create topic");
        click("Về ngân hàng câu hỏi");
        System.out.println("PASS TASK007 bank lazy advanced filters/catalog, explicit manual DRAFT/approve/new-version, error retention, unsaved guard and double-submit");
    }

    private static void summaryRendersOnlyServerAggregates(QuizApiClient api) throws Exception {
        open(api,Screen.SUMMARY);await(()->!progress()&&hasCombo("teacher-summary-class"),"summary class list");
        fx(()->{ComboBox<?> groups=combo("teacher-summary-class");check(groups.getItems().size()==1,"Summary uses returned classes");check(groups.getItems().getFirst() instanceof ClassView,"Configured controller must use class DTO");groups.getSelectionModel().selectFirst();return null;});
        await(()->summaryReads.get()==1&&!progress()&&view.lookup("#learning-table")!=null,"study-summary response");
        check(fx(()->{
            @SuppressWarnings("unchecked") TableView<StudentStudySummary> table=(TableView<StudentStudySummary>)view.lookup("#learning-table");
            StudentStudySummary actual=table.getItems().stream().filter(r->r.email().equals("summary-student@fixture.invalid")).findFirst().orElseThrow();
            return labelText().contains("75%")&&actual.completedSessions()==2&&actual.totalQuestions()==4&&actual.correctAnswers()==3&&actual.accuracy().compareTo(new java.math.BigDecimal(".75"))==0&&table.getItems().stream().anyMatch(r->r.email().equals("no-activity@fixture.invalid")&&r.accuracy()==null);
        }),"Summary must render server counts, ratio and null-accuracy empty state");
        check(fx(()->labelText().contains("Không hiển thị tài liệu")),"Summary must explain student privacy");
        System.out.println("PASS teacher SUMMARY calls class study-summary endpoint and renders actual aggregate/null data");
    }

    private static void assignmentCreatePublishAndResultsUseServerState(QuizApiClient api) throws Exception {
        api.v2().createQuiz("Historical version quiz",List.of(UUID.fromString(OLD))).get(5,TimeUnit.SECONDS);
        assignmentMode.set(true);open(api,Screen.ASSIGN);
        await(()->!progress()&&hasButton("+ Giao bài mới"),"separate assignment list");click("+ Giao bài mới");click("Chọn bộ đề có sẵn");await(()->!progress(),"quiz source catalog");
        await(()->!progress()&&hasCombo("teacher-assignment-class"),"assignment form load");
        fx(()->{((ListView<?>)view.lookup("#assignment-quiz-list")).getSelectionModel().selectFirst();button("Tiếp tục").fire();return null;});await(()->!progress(),"quiz preview before settings");
        fx(()->{combo("teacher-assignment-class").getSelectionModel().selectFirst();return null;});
        await(()->memberReads.get()==1&&!progress()&&hasCheckBox("first-class@fixture.invalid"),"first class members");
        fx(()->{combo("teacher-assignment-class").getSelectionModel().select(1);return null;});
        await(()->memberReads.get()==2&&!progress()&&hasCheckBox("selected-recipient@fixture.invalid"),"changed class members");
        check(!fx(()->hasCheckBox("first-class@fixture.invalid")),"Changing class must remove stale recipient controls");
        fx(()->{
            field("Tên bài kiểm tra").setText("Fixture assigned test");
            checkBox("Mở ngay khi giao bài").fire();checkBox("Tự động đóng sau khoảng thời gian mở bài").fire();
            field("Mở: yyyy-MM-dd HH:mm").setText("2098-01-01 09:00");
            field("Đóng: yyyy-MM-dd HH:mm").setText("2098-01-01 10:30");
            setSpinner("teacher-assignment-duration",35);setSpinner("teacher-assignment-max-attempts",3);
            checkBox("Giao cho tất cả thành viên hiện tại").fire();
            checkBox("selected-recipient@fixture.invalid").fire();
            return null;
        });
        click("Cài đặt công bố");
        fx(()->{
            DialogPane pane=javafx.stage.Window.getWindows().stream().filter(javafx.stage.Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElseThrow();
            for(String key:List.of("score","answer")){
                ComboBox<?> choice=(ComboBox<?>)pane.lookup("#results-release-"+key+"-choice");for(int i=0;i<choice.getItems().size();i++)if(choice.getItems().get(i).toString().equals("Hẹn lịch công bố"))choice.getSelectionModel().select(i);
                ((DatePicker)pane.lookup("#results-release-"+key+"-date")).setValue(java.time.LocalDate.of(2098,1,1));
                ((Spinner<Integer>)pane.lookup("#results-release-"+key+"-hour")).getValueFactory().setValue(10);
                ((Spinner<Integer>)pane.lookup("#results-release-"+key+"-minute")).getValueFactory().setValue(key.equals("score")?35:40);
            }
            ((Button)pane.lookup("#publication-save")).fire();return null;
        });
        await(()->javafx.stage.Window.getWindows().stream().noneMatch(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane),"draft popup acknowledged without server write");
        await(()->!progress(),"exact-version preview read completed");click("Tiếp tục");
        await(()->!progress()&&labelText().contains("Approved historical fixture"),"preview resolves exact historical quiz versions");captureAssignment("assignment-form");
        fx(()->{Platform.runLater(()->answerDialog(ButtonType.CANCEL));button("Về danh sách bài giao").fire();check(field("Tên bài kiểm tra").getText().equals("Fixture assigned test"),"Inline Back cancellation preserves assignment input");Platform.runLater(()->answerDialog(ButtonType.CANCEL));button("Xác nhận giao bài").fire();check(assignmentBody.get()==null&&!published.get(),"Cancel final confirmation must not create or publish");return null;});
        rejectAssignment=true;fx(()->{Platform.runLater(()->answerDialog(ButtonType.OK));button("Xác nhận giao bài").fire();return null;});
        await(()->!progress()&&labelText().contains("Máy chủ từ chối cấu hình"),"definite 400 retains correctable form");
        rejectAssignment=false;fx(()->{check(field("Tên bài kiểm tra").getText().equals("Fixture assigned test"),"Rejected assignment keeps input for correction");Platform.runLater(()->answerDialog(ButtonType.OK));button("Xác nhận giao bài").fire();return null;});
        await(()->published.get()&&!progress()&&labelText().contains("Đã giao")&&!hasButton("Giao bài / đóng băng đề"),"publish and canonical assignment reload");
        check(fx(()->labelText().contains("Fixture assigned test")&&labelText().contains("35 phút · 3 lượt")),"Published assignment renders server configuration");
        captureAssignment("assignments");
        click("Xem kết quả");
        await(()->resultReads.get()==1&&!progress()&&labelText().contains("selected-recipient@fixture.invalid"),"server assignment results");
        check(fx(()->labelText().contains("Điểm cao nhất: 7.5 / 10")&&labelText().contains("Lượt 1 · SUBMITTED · 7.5 / 10")),"Result controls must display server best score and attempt history");
        System.out.println("PASS teacher class switch reloads recipients; assignment POST preserves selected recipient/time/duration/max/release; draft publish and GET results render server state");
    }

    private static void open(QuizApiClient api,Screen screen) throws Exception {
        fx(()->{
            if(controller!=null)controller.close();if(stage!=null)stage.close();
            FXMLLoader loader=new FXMLLoader(TeacherBehavior.class.getResource(screen==Screen.BANK?"/fxml/question-bank.fxml":"/fxml/workspace.fxml"));view=loader.load();controller=loader.getController();
            stage=new Stage();view.getStyleClass().add("theme-light");Scene scene=new Scene(view,1280,850);scene.getStylesheets().add(TeacherBehavior.class.getResource("/css/theme.css").toExternalForm());stage.setScene(scene);stage.show();view.applyCss();view.layout();
            check(stage.isShowing(),"Native teacher stage must be showing");
            if(controller instanceof QuestionBankController bank)bank.configure(api,()->{throw new AssertionError("Unexpected session expiry");});
            else ((TeacherWorkspaceController)controller).configure(api,()->{throw new AssertionError("Unexpected session expiry");},screen,s->{});return null;
        });
    }
    private static void captureAssignment(String prefix)throws Exception{
        for(int width:new int[]{1280,1024}){
            fx(()->{stage.setWidth(width);stage.setHeight(width==1280?800:720);return null;});
            await(()->width==1280?stage.getScene().getWidth()>1200:stage.getScene().getWidth()<1100,"native assignment resize");
            fx(()->{view.applyCss();view.layout();var snapshot=stage.getScene().snapshot(null);var png=new java.awt.image.BufferedImage((int)snapshot.getWidth(),(int)snapshot.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,snapshot.getPixelReader().getArgb(x,y));var folder=java.nio.file.Path.of("build","task008-evidence");java.nio.file.Files.createDirectories(folder);javax.imageio.ImageIO.write(png,"png",folder.resolve(prefix+"-"+width+".png").toFile());check(stage.isShowing(),"Native assignment stage showing at capture");return null;});
        }
    }
    private static void selectBank(String id) throws Exception {fx(()->{ComboBox<?> filter=combo("teacher-bank-filter");for(int i=0;i<filter.getItems().size();i++)if(Objects.equals(((Bank)filter.getItems().get(i)).id(),UUID.fromString(id))){filter.getSelectionModel().select(i);return null;}throw new AssertionError("Bank missing: "+id);});}
    private static void click(String text) throws Exception {fx(()->{Button value=button(text);check(!value.isDisabled(),"Button disabled: "+text);value.fire();return null;});}
    private static TextField field(String prompt){return nodes(TextField.class).stream().filter(f->prompt.equals(f.getPromptText())).findFirst().orElseThrow();}
    private static boolean hasButton(String text){return nodes(Button.class).stream().anyMatch(b->(b.getText().equals(text)||text.equals("Tiếp tục")&&b.getText().equals("Kiểm tra & giao")));}
    private static Button button(String text){return nodes(Button.class).stream().filter(b->(b.getText().equals(text)||text.equals("Tiếp tục")&&b.getText().equals("Kiểm tra & giao"))).findFirst().orElseThrow(()->new AssertionError("Missing button: "+text));}
    private static boolean hasCombo(String id){return nodes(ComboBox.class).stream().anyMatch(c->id.equals(c.getId()));}
    private static ComboBox<?> combo(String id){return nodes(ComboBox.class).stream().filter(c->id.equals(c.getId())).findFirst().orElseThrow();}
    private static boolean hasSelection(String id){return nodes(CheckBox.class).stream().anyMatch(c->("teacher-select-version-"+id).equals(c.getId()));}
    private static CheckBox selection(String id){return nodes(CheckBox.class).stream().filter(c->("teacher-select-version-"+id).equals(c.getId())).findFirst().orElseThrow();}
    private static boolean hasCheckBox(String text){return nodes(CheckBox.class).stream().anyMatch(c->text.equals(c.getText()));}
    private static CheckBox checkBox(String text){return nodes(CheckBox.class).stream().filter(c->text.equals(c.getText())).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private static void setSpinner(String id,int value){Spinner<Integer> spinner=(Spinner<Integer>)nodes(Spinner.class).stream().filter(s->id.equals(s.getId())).findFirst().orElseThrow();spinner.getValueFactory().setValue(value);}
    private static String labelText(){return nodes(Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);}
    private static boolean progress(){return nodes(ProgressIndicator.class).stream().anyMatch(Node::isVisible);}
    private static <T extends Node> List<T> nodes(Class<T> type){List<T> found=new ArrayList<>();walk(view,type,found,Collections.newSetFromMap(new IdentityHashMap<>()));return found;}
    private static <T extends Node> void walk(Node node,Class<T> type,List<T> found,Set<Node> seen){if(node==null||!seen.add(node))return;if(type.isInstance(node))found.add(type.cast(node));if(node instanceof ScrollPane scroll)walk(scroll.getContent(),type,found,seen);if(node instanceof TitledPane titled)walk(titled.getContent(),type,found,seen);if(node instanceof Parent parent)for(Node child:parent.getChildrenUnmodifiable())walk(child,type,found,seen);}
    private static <T> T fx(Callable<T> action) throws Exception {if(Platform.isFxApplicationThread())return action.call();FutureTask<T> task=new FutureTask<>(action);Platform.runLater(task);return task.get(5,TimeUnit.SECONDS);}
    private static void await(BooleanSupplier condition,String description) throws Exception {
        CompletableFuture<Void> ready=new CompletableFuture<>();long until=Math.min(deadline,System.nanoTime()+TimeUnit.SECONDS.toNanos(8));
        fx(()->{new AnimationTimer(){@Override public void handle(long now){try{if(fixtureFailure.get()!=null)throw new AssertionError("HTTP fixture failed",fixtureFailure.get());if(condition.getAsBoolean()){stop();ready.complete(null);}else if(System.nanoTime()>until){stop();ready.completeExceptionally(new AssertionError("Timed out waiting for "+description+"; "+labelText()));}}catch(Throwable error){stop();ready.completeExceptionally(error);}}}.start();return null;});
        ready.get(9,TimeUnit.SECONDS);
    }
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void answerDialog(ButtonType choice){for(var w:List.copyOf(javafx.stage.Window.getWindows()))if(w.isShowing()&&w.getScene().getRoot() instanceof DialogPane p)((Button)p.lookupButton(choice)).fire();}

    private static void respond(HttpExchange exchange) throws IOException {
        String path=exchange.getRequestURI().getPath(),method=exchange.getRequestMethod();
        String input=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8),output="[]";int status=200;
        try {
            if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login"))){check(method.equals("POST"),"Login method");output="{\"token\":\"fixture-only-teacher-token\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"user\":{\"id\":\""+TEACHER+"\",\"email\":\"teacher@fixture.invalid\",\"role\":\"TEACHER\"}}";}
            else {
                check("Bearer fixture-only-teacher-token".equals(exchange.getRequestHeaders().getFirst("Authorization")),"Missing teacher session: "+path);
                if(path.equals("/api/classes")&&method.equals("POST")){check(input.contains("\"name\":\"Fixture class\""),"Class name request");classCreated.set(true);output=group(true);}
                else if(path.equals("/api/classes")&&method.equals("GET"))output=classCreated.get()?"["+group(false)+(assignmentMode.get()?","+group(false).replace(CLASS,CLASS_SECOND).replace("Fixture class","Fixture second class"):"")+"]":"[]";
                else if(path.equals("/api/classes/"+CLASS+"/members")&&method.equals("GET")){memberReads.incrementAndGet();output="["+member(OLD,"first-class@fixture.invalid")+"]";}
                else if(path.equals("/api/classes/"+CLASS_SECOND+"/members")&&method.equals("GET")){memberReads.incrementAndGet();output="["+member(LATEST,"selected-recipient@fixture.invalid")+","+member(OTHER_STUDENT,"unselected-recipient@fixture.invalid")+"]";}
                else if(path.equals("/api/v2/teacher/banks")&&method.equals("POST")){bankPosts.incrementAndGet();check(input.contains("\"name\":\"Fixture second bank\""),"Bank name request");bankCreated.set(true);output=bank(BANK_B,"Fixture second bank");}
                else if(path.equals("/api/v2/teacher/banks")&&method.equals("GET"))output="["+bank(BANK_A,"Fixture first bank")+(bankCreated.get()?","+bank(BANK_B,"Fixture second bank"):"")+"]";
                else if(path.equals("/api/v2/teacher/questions")&&method.equals("POST")){
                    manualPosts.incrementAndGet();check(input.contains("Bank manual fixture")&&input.contains(BANK_B),"Manual question payload/bank");
                    if(rejectManual){status=422;output="{\"message\":\"Fixture validation error\"}";}
                    else {manual.set(manualQuestion(CLASS_SECOND,1,"DRAFT","Bank manual fixture"));output=manual.get();}
                }
                else if(path.equals("/api/v2/teacher/questions/"+OTHER_STUDENT+"/versions")&&method.equals("POST")){
                    versionPosts.incrementAndGet();check(input.contains("Bank edited fixture")&&!input.contains("bankId"),"New version request without reparenting");manual.set(manualQuestion(ASSIGNMENT,2,"DRAFT","Bank edited fixture"));output=manual.get();
                }
                else if(path.startsWith("/api/v2/teacher/questions/"+OTHER_STUDENT+"/versions/")&&path.endsWith("/approve")){
                    approvalPosts.incrementAndGet();manual.set(manual.get().replace("DRAFT","APPROVED"));output=manual.get();
                }
                else if(path.equals("/api/v2/teacher/questions")&&method.equals("GET")){questionQuery.set(exchange.getRequestURI().getQuery());if(rejectQuestionRead){status=503;output="{}";}else output=("bankId="+BANK_B).equals(questionQuery.get())?(manual.get()==null?"[]":"["+manual.get()+"]"):"["+question(LATEST,2,"DRAFT","Latest draft fixture")+"]";}
                else if(path.equals("/api/v2/teacher/questions/"+QUESTION+"/versions")&&method.equals("GET")){historyReads.incrementAndGet();output="["+question(LATEST,2,"DRAFT","Latest draft fixture")+","+question(OLD,1,"APPROVED","Approved historical fixture")+"]";}
                else if(path.equals("/api/v2/teacher/quizzes")&&method.equals("POST")){check(input.contains("\"title\":\"Historical version quiz\"")&&input.contains(OLD),"Selected historical version request");quizBody.set(input);output="{\"id\":\""+CLASS+"\",\"title\":\"Historical version quiz\",\"status\":\"READY\",\"questionVersionIds\":[\""+OLD+"\"]}";}
                else if(path.equals("/api/v2/teacher/quizzes")&&method.equals("GET"))output=quizBody.get()==null?"[]":"[{\"id\":\""+CLASS+"\",\"title\":\"Historical version quiz\",\"status\":\"READY\",\"questionVersionIds\":[\""+OLD+"\"]}]";
                else if(path.equals("/api/v2/teacher/assignments")&&method.equals("POST")){
                    requireString(input,"title","Fixture assigned test");requireString(input,"classId",CLASS_SECOND);requireString(input,"quizId",CLASS);
                    requireString(input,"opensAt",utc("2098-01-01 09:00"));requireString(input,"closesAt",utc("2098-01-01 10:30"));
                    requireString(input,"scoreReleaseAt",utc("2098-01-01 10:35"));requireString(input,"answerReleaseAt",utc("2098-01-01 10:40"));
                    requireString(input,"answerReleaseMode","AFTER_ASSIGNMENT_CLOSE");
                    check(input.contains("\"durationMinutes\":35")&&input.contains("\"maxAttempts\":3"),"Assignment duration/max attempts request");
                    check(input.contains("\"studentIds\":[\""+LATEST+"\"]")&&!input.contains(OTHER_STUDENT)&&!input.contains(OLD),"Only explicitly selected current-class recipient must be posted");
                    if(rejectAssignment){status=400;output="{}";}else{assignmentBody.set(input);output=assignment();}
                }
                else if(path.equals("/api/v2/teacher/assignments")&&method.equals("GET"))output=assignmentBody.get()==null?"[]":"["+assignment()+"]";
                else if(path.equals("/api/v2/teacher/assignments/"+ASSIGNMENT+"/publish")&&method.equals("POST")){
                    check(assignmentBody.get()!=null,"Cannot publish before create");check(input.isBlank(),"Publish should use existing assignment, without replacement client content");published.set(true);output=assignment();
                }
                else if(path.equals("/api/v2/teacher/assignments/"+ASSIGNMENT+"/results")&&method.equals("GET")){
                    check(published.get(),"Results must be read after fixture publish");resultReads.incrementAndGet();
                    output="[{\"studentId\":\""+LATEST+"\",\"email\":\"selected-recipient@fixture.invalid\",\"attemptsUsed\":1,\"bestScore\":0.75,\"attempts\":[{\"id\":\""+QUESTION+"\",\"attemptNo\":1,\"status\":\"SUBMITTED\",\"startedAt\":\""+NOW+"\",\"deadlineAt\":\""+NOW+"\",\"submittedAt\":\""+NOW+"\",\"earnedPoints\":3,\"possiblePoints\":4,\"normalizedScore\":0.75}]}]";
                }
                else if(path.equals("/api/classes/"+CLASS+"/study-summary")&&method.equals("GET")){summaryReads.incrementAndGet();output="[{\"studentId\":\""+OLD+"\",\"email\":\"summary-student@fixture.invalid\",\"completedSessions\":2,\"totalQuestions\":4,\"correctAnswers\":3,\"accuracy\":0.75},{\"studentId\":\""+LATEST+"\",\"email\":\"no-activity@fixture.invalid\",\"completedSessions\":0,\"totalQuestions\":0,\"correctAnswers\":0,\"accuracy\":null}]";}
                else if(method.equals("GET")&&path.equals("/api/catalog/subjects")){catalogReads.incrementAndGet();output=subjectData.get()==null?"[]":"["+subjectData.get()+"]";}
                else if(method.equals("POST")&&path.equals("/api/catalog/subjects")){subjectPosts.incrementAndGet();check(input.contains("Fixture subject")&&input.contains("CS"),"subject payload");subjectData.set("{\"id\":\""+CLASS+"\",\"code\":\"CS\",\"name\":\"Fixture subject\"}");output=subjectData.get();}
                else if(path.equals("/api/catalog/subjects/"+CLASS+"/topics")&&method.equals("GET"))output=topicData.get()==null?"[]":"["+topicData.get()+"]";
                else if(path.equals("/api/catalog/subjects/"+CLASS+"/topics")&&method.equals("POST")){topicPosts.incrementAndGet();check(input.contains("Fixture topic")&&input.contains("DATA"),"topic payload");topicData.set("{\"id\":\""+CLASS_SECOND+"\",\"code\":\"DATA\",\"name\":\"Fixture topic\"}");output=topicData.get();}
                else throw new AssertionError("Unexpected fixture request: "+method+" "+path);
            }
        } catch(Throwable failure){fixtureFailure.compareAndSet(null,failure);status=500;output="{}";}
        byte[] data=output.getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(status,data.length);exchange.getResponseBody().write(data);exchange.close();
    }
    private static String group(boolean code){return "{\"id\":\""+CLASS+"\",\"teacherId\":\""+TEACHER+"\",\"name\":\"Fixture class\",\"status\":\"ACTIVE\",\"joinEnabled\":true,\"joinCode\":"+(code?"\"FIXTURE-CODE\"":"null")+"}";}
    private static String member(String id,String email){return "{\"membershipId\":\""+id+"\",\"studentId\":\""+id+"\",\"email\":\""+email+"\",\"joinedAt\":\""+NOW+"\"}";}
    private static String utc(String local){return LocalDateTime.parse(local.replace(' ','T')).atZone(ZoneId.systemDefault()).toInstant().toString();}
    private static void requireString(String body,String key,String value){check(body.contains("\""+key+"\":\""+value+"\""),"Assignment request field mismatch: "+key);}
    private static String manualQuestion(String version,int number,String status,String stem){return question(version,number,status,stem).replace(QUESTION,OTHER_STUDENT).replace(BANK_A,BANK_B);}
    private static String assignment(){return "{\"id\":\""+ASSIGNMENT+"\",\"classId\":\""+CLASS_SECOND+"\",\"quizId\":\""+CLASS+"\",\"title\":\"Fixture assigned test\",\"opensAt\":\""+utc("2098-01-01 09:00")+"\",\"closesAt\":\""+utc("2098-01-01 10:30")+"\",\"durationMinutes\":35,\"maxAttempts\":3,\"status\":\""+(published.get()?"PUBLISHED":"DRAFT")+"\",\"scoreReleaseAt\":\""+utc("2098-01-01 10:35")+"\",\"answerReleaseAt\":\""+utc("2098-01-01 10:40")+"\",\"answerReleaseMode\":\"AFTER_ASSIGNMENT_CLOSE\"}";}
    private static String bank(String id,String name){return "{\"id\":\""+id+"\",\"name\":\""+name+"\",\"archivedAt\":null,\"createdAt\":\""+NOW+"\"}";}
    private static String question(String version,int number,String approval,String stem){return "{\"questionId\":\""+QUESTION+"\",\"versionId\":\""+version+"\",\"bankId\":\""+BANK_A+"\",\"versionNo\":"+number+",\"stem\":\""+stem+"\",\"subjectId\":null,\"topicId\":null,\"difficulty\":\"MEDIUM\",\"approvalStatus\":\""+approval+"\",\"origin\":\"MANUAL\",\"options\":[{\"id\":\""+OLD+"\",\"position\":1,\"text\":\"First\",\"correct\":true},{\"id\":\""+LATEST+"\",\"position\":2,\"text\":\"Second\",\"correct\":false}]}";}
}
