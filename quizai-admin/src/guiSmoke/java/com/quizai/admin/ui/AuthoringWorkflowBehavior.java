package com.quizai.admin.ui;

import com.quizai.admin.ui.components.QuestionPicker;
import com.quizai.admin.ui.components.AssignmentQuestionPicker;
import com.quizai.common.api.ApiModels.Question;
import com.quizai.admin.ui.controllers.QuizBuilderController;
import com.quizai.admin.ui.controllers.TeacherWorkspaceController;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.ApiModels.CatalogItem;
import com.sun.net.httpserver.*;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.*;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Native controls with strict, isolated loopback HTTP fixtures. Never real Gemini or database evidence. */
public final class AuthoringWorkflowBehavior {
    private static final String OWNER=id(1), BANK=id(2), SUBJECT=id(3), TOPIC1=id(4), TOPIC2=id(5), TOPIC3=id(6), CLASS=id(7);
    private static final String SUBJECT_NAME="Native catalog subject", CHAPTER1="Native chapter one", CHAPTER2="Native chapter two", CHAPTER3="Native chapter three";
    private static final Fixture fixture=new Fixture();
    private static Parent root;
    private static Stage stage;
    private static AutoCloseable controller;
    private static QuizApiClient api;

    public static void main(String[] args) throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",fixture::respond);server.start();
        Platform.startup(()->Platform.setImplicitExit(false));
        try {
            api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");
            api.login("teacher@fixture.invalid","fixture-only").get(5,TimeUnit.SECONDS);
            manualCatalogAndThreeQuestions();
            recoverExistingDraft();
            aiPreviewReviewAndSave();
            selectedQuestionsAssignmentAndReconciliation();
            multiSubjectBuilderAndAssignment();
            keyboardCatalogDialogs();
            catalogPartialFailureAndGeneralChapter();
            check(fixture.failure.get()==null,"Fixture contract error: "+fixture.failure.get());
            System.out.println("AUTHORING_WORKFLOW_NATIVE_HTTP_FIXTURE_PASS: catalog create/reuse; three manual questions/two chapters; recovered exact-version draft approval; AI-positive fixture/three chapters/distribution/provenance/order; chosen-question assignment/confirmation/quiz reuse/draft reconcile/publish. NO REAL_GEMINI OR DATABASE CLAIM.");
        } finally {
            fx(()->{for(Window window:List.copyOf(Window.getWindows()))if(window.isShowing()&&window.getScene().getRoot() instanceof DialogPane pane){Node cancel=pane.lookupButton(ButtonType.CANCEL);if(cancel instanceof Button button)button.fire();}if(controller!=null)controller.close();if(stage!=null)stage.close();return null;});
            server.stop(0);Platform.exit();
        }
    }

    private static void manualCatalogAndThreeQuestions() throws Exception {
        openBuilder();start("Three manual questions");click("Tạo thủ công");
        catalogDialog("+ Môn mới",SUBJECT_NAME);
        await(()->!busy()&&catalog("Môn học *").getValue()!=null,"created subject selected");
        check(fixture.subjectPosts.get()==1,"One catalog subject POST");
        catalogDialog("+ Môn mới",SUBJECT_NAME.toUpperCase(Locale.ROOT));
        await(()->!busy(),"reuse subject");check(fixture.subjectPosts.get()==1,"Existing subject must be reused without a second POST");
        catalogDialog("+ Thêm chương",CHAPTER1);await(()->!busy()&&catalog("Chương / chuyên đề *").getValue()!=null,"first chapter selected");
        catalogDialog("+ Thêm chương",CHAPTER1.toUpperCase(Locale.ROOT));await(()->!busy(),"reuse chapter");
        check(fixture.topicPosts.get()==1,"Existing chapter must be reused without a second POST");
        captureBoth("manual-catalog",false);fillManual("Manual question one",0);captureBoth("manual-filled",false);saveQuestion(1);
        assertEditorContext(TOPIC1);
        catalogDialog("+ Thêm chương",CHAPTER2);await(()->!busy()&&selectedId("Chương / chuyên đề *").equals(TOPIC2),"second chapter selected");
        fillManual("Manual question two",1);saveQuestion(2);assertEditorContext(TOPIC2);
        fillManual("Manual question three",2);saveQuestion(3);assertEditorContext(TOPIC2);
        check(fixture.subjectPosts.get()==1&&fixture.topicPosts.get()==2,"Catalog creates once and reuses shared entries");
        click("Tiếp tục");
        fx(()->{check(button("Lưu bộ đề").isDisabled(),"All three manual drafts need explicit approval");return null;});
        captureBoth("authoring-manual-review",false);
        approveAll(3);
        click("Lưu bộ đề");await(()->!busy()&&has("Về danh sách bộ đề"),"manual quiz ACK");
        List<String> expected=List.of(fixture.versionForStem("Manual question one"),fixture.versionForStem("Manual question two"),fixture.versionForStem("Manual question three"));
        check(fixture.versionsForQuiz("Three manual questions").equals(expected),"Manual quiz must contain exact approved versions in authored order");
        check(fixture.topicForStem("Manual question one").equals(TOPIC1)&&fixture.topicForStem("Manual question two").equals(TOPIC2)&&fixture.topicForStem("Manual question three").equals(TOPIC2),"Per-question chapter metadata survives context retention");
        System.out.println("PASS native catalog create/reuse and three manual questions across two retained chapters, explicit approval/save");
    }

    private static void recoverExistingDraft() throws Exception {
        fixture.seedDraft();int writes=fixture.questionPosts.get(), approvals=fixture.approvals.get();
        openBuilder();start("Recovered draft quiz");click("Tạo thủ công");click("Từ ngân hàng");
        await(()->!busy()&&has("Đưa vào bước kiểm tra"),"existing draft in bank");
        clickInCard("Recovered existing draft","Đưa vào bước kiểm tra");
        await(()->!busy(),"draft selected");click("Tiếp tục");
        fx(()->{check(button("Lưu bộ đề").isDisabled(),"Recovered DRAFT cannot be saved without approval");return null;});
        click("Kiểm tra & duyệt");click("Xác nhận duyệt phiên bản 3");
        await(()->!busy()&&fixture.approvals.get()==approvals+1,"exact recovered version approval");
        check(fixture.approvalIds.getLast().equals(id(81)),"Approve the recovered version ID, without creating a replacement");
        check(fixture.questionPosts.get()==writes,"Recovering an existing draft must not POST a new question");
        click("Lưu bộ đề");await(()->!busy()&&has("Về danh sách bộ đề"),"recovered quiz ACK");
        check(fixture.versionsForQuiz("Recovered draft quiz").equals(List.of(id(81))),"Saved recovered quiz must reference the exact approved draft version");
        System.out.println("PASS native existing DRAFT recovery via bank review with exact-version approval and no duplicate question");
    }

    private static void aiPreviewReviewAndSave() throws Exception {
        fixture.seedThirdChapter();int writes=fixture.questionPosts.get(), quizzes=fixture.quizPosts.get();
        openBuilder();start("AI fixture quiz");click("Tạo bằng AI");
        await(()->!busy()&&has("Tạo câu hỏi bằng AI")&&!button("Tạo câu hỏi bằng AI").isDisabled(),"AI availability");
        fx(()->{combo("Chọn môn học trước").getSelectionModel().selectFirst();return null;});
        await(()->!busy()&&nodes(CheckBox.class).stream().filter(c->c.getText().startsWith("Native chapter")).count()==3,"AI chapters");
        fx(()->{radio("Toàn bộ môn").fire();setTotalQuestions(5);area("Yêu cầu chung cho AI").setText("Common native fixture prompt");return null;});
        fixture.rejectGenerationOnce=true;click("Tạo câu hỏi bằng AI");
        await(()->!busy()&&labels().contains("Gemini từ chối API Key"),"Specific safe error");
        check(fx(()->area("Yêu cầu chung cho AI").getText().equals("Common native fixture prompt")),"Error retains prompt");
        int before=fixture.generationPosts.get();
        fx(()->{button("Tạo câu hỏi bằng AI").fire();button("Tạo câu hỏi bằng AI").fire();return null;});
        await(()->!busy()&&has("Duyệt tất cả câu hỏi hợp lệ"),"Automatic review transition");
        check(fixture.generationPosts.get()==before+1,"Generation double submit prevented");
        check(fixture.questionPosts.get()==writes&&fixture.quizPosts.get()==quizzes,"Preview has no writes");
        check(fx(()->button("Lưu bộ đề").isDisabled()&&labels().contains("Chờ duyệt: 5")&&labels().contains("Đáp án đúng")),"All answers visible, explicit approval required");
        captureBoth("authoring-ai-review-new",false);
        click("Quay lại");check(fx(()->area("Yêu cầu chung cho AI").getText().equals("Common native fixture prompt")),"Back preserves setup");click("Trở lại câu hỏi");
        click("Duyệt tất cả câu hỏi hợp lệ");
        check(fx(()->!button("Lưu bộ đề").isDisabled()),"Bulk approval enables save");
        fx(()->{Platform.runLater(()->{DialogPane pane=dialog();walkNodes(pane,TextArea.class).getFirst().setText("Edited AI question");((Button)pane.lookupButton(ButtonType.OK)).fire();});button("Chỉnh sửa").fire();return null;});
        check(fx(()->button("Lưu bộ đề").isDisabled()&&labels().contains("Chờ duyệt: 1")),"Editing approved draft resets confirmation");
        fx(()->{nodes(CheckBox.class).stream().filter(c->c.getText().equals("Duyệt câu này")&&!c.isSelected()).findFirst().orElseThrow().fire();return null;});
        check(fx(()->!button("Lưu bộ đề").isDisabled()),"Individual approval restores save");
        click("Bỏ duyệt tất cả");check(fx(()->button("Lưu bộ đề").isDisabled()),"Unapprove blocks save without server writes");
        click("Duyệt tất cả câu hỏi hợp lệ");fixture.rejectQuestionAt=writes+2;click("Lưu bộ đề");
        await(()->!busy()&&labels().contains("ACK đã nhận"),"partial save retains first question ACK after definite rejection");
        check(fixture.questionPosts.get()==writes+1&&fixture.quizPosts.get()==quizzes,"Partial save never reports whole quiz success");
        click("Lưu bộ đề");
        await(()->!busy()&&has("Về danh sách bộ đề"),"Create/approve/quiz server ACK");
        check(fixture.questionPosts.get()==writes+5&&fixture.quizPosts.get()==quizzes+1,"Five questions and one quiz saved exactly once");
        check(fixture.versionsForQuiz("AI fixture quiz").size()==5,"Saved quiz has five versions");
        captureBoth("completion",false);
        for(int size:new int[]{10,50,5}){
            fixture.previewSize=size;fixture.invalidPreview=size==5;openBuilder();start("Large AI fixture "+size);click("Tạo bằng AI");
            await(()->!busy()&&has("Tạo câu hỏi bằng AI")&&!button("Tạo câu hỏi bằng AI").isDisabled(),"Large availability");
            fx(()->{combo("Chọn môn học trước").getSelectionModel().selectFirst();return null;});await(()->!busy(),"Large chapters");
            fx(()->{radio("Toàn bộ môn").fire();setTotalQuestions(size);return null;});click("Tạo câu hỏi bằng AI");
            await(()->!busy()&&labels().contains("Tổng: "+size),"Large review");
            click("Duyệt tất cả câu hỏi hợp lệ");check(fx(()->button("Lưu bộ đề").isDisabled()==fixture.invalidPreview),"Bulk approval cannot bypass invalid questions");
            captureBoth("authoring-ai-review-"+size,false);
            click("Xóa");check(fx(()->labels().contains("Tổng: "+(size-1))),"Individual delete updates count");
            click("Chọn tất cả");confirmAction("Xóa câu hỏi đã chọn",ButtonType.OK);check(fx(()->button("Lưu bộ đề").isDisabled()&&labels().contains("Tổng: 0")),"Bulk delete blocks empty save");
        }
        fixture.previewSize=5;fixture.invalidPreview=false;
        System.out.println("AI_REVIEW_NATIVE_PASS: 5/10/50; auto step; answer visibility; explicit bulk approval; delete; ACK save; no real provider");
    }
    private static void selectedQuestionsAssignmentAndReconciliation() throws Exception {
        fixture.seedAssignmentSelectionData();
        int quizzes=fixture.quizPosts.get();openAssignments();click("+ Giao bài mới");captureBoth("selection-methods",false);
        check(fx(()->button("Tiếp tục").isDisabled()),"No source selected cannot continue");
        click("Chọn bộ đề có sẵn");await(()->!busy(),"existing quiz catalog");
        fx(()->{((ListView<?>)root.lookup("#assignment-quiz-list")).getSelectionModel().selectFirst();return null;});
        viewPreview("Xem toàn bộ đề","Manual question three",true);check(fixture.quizPosts.get()==quizzes&&fixture.assignmentPosts.get()==0,"Quiz selection/preview performs no writes");captureBoth("selection-quizzes",false);
        confirmAction("Quay lại",ButtonType.CANCEL);check(fx(()->root.lookup("#assignment-quiz-browser").isManaged()),"Cancel changing source preserves quiz");
        confirmAction("Quay lại",ButtonType.OK);click("Chọn từ ngân hàng câu hỏi");
        await(()->!busy()&&root.lookup("#assignment-bank-picker")!=null,"assignment-only picker loaded");
        check(fx(()->bankPicker().subjectId()==null&&button("Tiếp tục").isDisabled()),"No arbitrary default subject");captureBoth("selection-no-subject",false);
        chooseBankSubject(SUBJECT_NAME);await(()->!busy(),"first subject chapters");
        fx(()->{bankChapter(TOPIC1);field("Tìm nội dung trong môn đang chọn").setText("Manual question");bankCheck("Manual question one").fire();bankChapter(TOPIC2);bankCheck("Manual question two").fire();return null;});
        check(fx(()->bankPicker().selectedQuestions().size()==2),"Changing chapter preserves selection across two chapters");
        fx(()->{bankDifficulty("Khó");check(bankResults().getItems().isEmpty(),"Difficulty is combined with search and chapter");check(bankPicker().selectedQuestions().size()==2,"Filtering keeps selected versions");bankDifficulty("Tất cả");return null;});
        click("Chọn tất cả kết quả");check(fx(()->bankPicker().selectedQuestions().size()==3),"Bulk selects only matching current chapter");click("Bỏ chọn kết quả");check(fx(()->bankPicker().selectedQuestions().size()==1),"Bulk deselect preserves questions from other chapters");
        fx(()->{bankChapter(null);field("Tìm nội dung trong môn đang chọn").clear();return null;});click("Chọn tất cả kết quả");
        int selected=fx(()->bankPicker().selectedQuestions().size());click("Chọn tất cả kết quả");
        check(fx(()->bankPicker().selectedQuestions().size()==selected&&bankPicker().selectedQuestions().stream().map(Question::questionId).distinct().count()==selected),"Bulk selection is duplicate-safe by questionId");
        check(fx(()->bankPicker().selectedQuestions().stream().allMatch(q->q.subjectId().toString().equals(SUBJECT)&&q.approvalStatus().equals("APPROVED"))),"Only approved questions of one subject selected; no pending/unclassified-subject/foreign questions");
        captureBoth("selection-bank-selected",false);captureBoth("selection-bank-selected-bottom",true);
        fx(()->{Node list=root.lookup("#assignment-bank-selected");walkNodes(list,Button.class).stream().filter(b->"Bỏ câu đã chọn".equals(b.getAccessibleText())).findFirst().orElseThrow().fire();return null;});check(fx(()->bankPicker().selectedQuestions().size()==selected-1),"Remove individual selected row");click("Bỏ tất cả");check(fx(()->bankPicker().selectedQuestions().isEmpty()&&button("Tiếp tục").isDisabled()),"Clear all disables continue");
        fx(()->{bankResults().requestFocus();bankResults().getSelectionModel().selectFirst();bankResults().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.SPACE,false,false,false,false));check(bankPicker().selectedQuestions().size()==1,"Native ListView Space selects focused question");bankResults().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",KeyCode.SPACE,false,false,false,false));check(bankPicker().selectedQuestions().isEmpty(),"Space toggles selection without a POST");bankChapter(id(0));check(bankResults().getItems().size()==1&&bankResults().getItems().getFirst().topicId()==null&&bankResults().getItems().getFirst().subjectId().toString().equals(SUBJECT),"Unclassified chapter only includes selected subject");bankCheck("Câu chưa phân loại chương").fire();return null;});click("Bỏ tất cả");fx(()->{bankChapter(null);return null;});
        fx(()->{field("Tìm nội dung trong môn đang chọn").setText("Manual question");bankCheck("Manual question one").fire();bankCheck("Manual question two").fire();return null;});
        confirmBankSubject("Môn học thứ hai",ButtonType.CANCEL,"selection-change-subject-cancel");
        check(fx(()->bankPicker().subjectId().toString().equals(SUBJECT)&&bankPicker().selectedQuestions().size()==2),"Cancel subject change keeps subject, keyword and exact selection");
        confirmBankSubject("Môn học thứ hai",ButtonType.OK,"selection-change-subject-confirm");await(()->!busy(),"second subject topics");
        check(fx(()->bankPicker().subjectId().toString().equals(id(600))&&bankPicker().selectedQuestions().isEmpty()),"Confirm clears old subject selection");
        fx(()->{check(bankResults().getItems().stream().allMatch(q->id(600).equals(q.subjectId().toString())),"Foreign subject questions never leak");return null;});
        chooseBankSubject(SUBJECT_NAME);await(()->!busy(),"restore first subject");
        fx(()->{bankChapter(null);field("Tìm nội dung trong môn đang chọn").setText("Manual question");bankCheck("Manual question one").fire();bankCheck("Manual question two").fire();return null;});
        // Order controls operate on exact selected versions, independent from result filtering.
        fx(()->{walkNodes(root.lookup("#assignment-bank-selected"),Button.class).stream().filter(b->"Đưa câu xuống".equals(b.getAccessibleText())&&!b.isDisabled()).findFirst().orElseThrow().fire();return null;});
        check(fx(()->bankPicker().selectedQuestions().getFirst().stem().equals("Manual question two")),"Reorder selected questions");
        fx(()->{walkNodes(root.lookup("#assignment-bank-selected"),Button.class).stream().filter(b->"Đưa câu xuống".equals(b.getAccessibleText())&&!b.isDisabled()).findFirst().orElseThrow().fire();return null;});
        viewPreview("Xem toàn bộ câu đã chọn","Manual question two",false);fx(()->{bankChapter(TOPIC2);bankDifficulty("Trung bình");return null;});captureBoth("selection-bank-final",false);
        fixture.holdBankRead=true;try{click("Làm mới");check(fx(()->busy()&&button("Tiếp tục").isDisabled()),"Loading bank read disables continuation");captureBoth("selection-loading",false);}finally{fixture.holdBankRead=false;}await(()->!busy()&&bankPicker().validSelection(),"bank refresh retained selection");fx(()->{ComboBox<?> chapter=(ComboBox<?>)root.lookup("#assignment-bank-chapter");check(walkNodes(chapter,ListCell.class).stream().anyMatch(c->CHAPTER2.equals(c.getText())),"Chapter label survives refresh with the selected ID");return null;});
        fixture.rejectBankRead=true;click("Làm mới");await(()->!busy()&&labels().contains("Không tải được danh mục hoặc câu hỏi"),"bank read error");check(fx(()->bankPicker().selectedQuestions().size()==2&&button("Tiếp tục").isDisabled()),"Read failure preserves selection but blocks continuation");captureBoth("selection-error",false);fixture.rejectBankRead=false;click("Làm mới");await(()->!busy()&&bankPicker().validSelection(),"bank read retry");
        check(fixture.quizPosts.get()==quizzes&&fixture.assignmentPosts.get()==0&&fixture.publishPosts.get()==0,"Selecting, filtering, preview and source changes perform no POST");
        click("Tiếp tục");click("Quay lại");
        check(fx(()->bankPicker().subjectId().toString().equals(SUBJECT)&&bankPicker().selectedQuestions().size()==2&&field("Tìm nội dung trong môn đang chọn").getText().equals("Manual question")),"Setup Back preserves subject/search/selection/order");check(fx(()->((CatalogItem)((ComboBox<?>)root.lookup("#assignment-bank-chapter")).getValue()).id().toString().equals(TOPIC2)&&walkNodes(bankPicker(),ToggleButton.class).stream().anyMatch(t->t.getText().equals("Trung bình")&&t.isSelected())),"Setup Back also preserves chapter and difficulty");click("Tiếp tục");
        fx(()->{comboById("teacher-assignment-class").getSelectionModel().selectFirst();field("Tên bài kiểm tra").setText("Picked assignment");field("Mở: yyyy-MM-dd HH:mm").setText("2098-04-05 09:00");field("Đóng: yyyy-MM-dd HH:mm").setText("2098-04-05 10:00");return null;});
        await(()->!busy()&&labels().contains("2 thành viên hiện tại"),"assignment members");
        fx(()->{DatePicker start=nodes(DatePicker.class).getFirst();start.setValue(java.time.LocalDate.of(2098,4,6));check(field("Mở: yyyy-MM-dd HH:mm").getText().startsWith("2098-04-06"),"Native DatePicker updates existing timezone model");start.setValue(java.time.LocalDate.of(2098,4,5));field("HH:mm").setText("09:15");check(field("Mở: yyyy-MM-dd HH:mm").getText().equals("2098-04-05 09:15"),"Visible hour editor updates submit model");field("HH:mm").setText("09:00");return null;});
        fx(()->{String closing=field("Đóng: yyyy-MM-dd HH:mm").getText();field("Đóng: yyyy-MM-dd HH:mm").setText(field("Mở: yyyy-MM-dd HH:mm").getText());button("Tiếp tục").fire();check(root.lookup("#assignment-step2").isVisible()&&fixture.assignmentPosts.get()==0,"Invalid closing time cannot advance or write");field("Đóng: yyyy-MM-dd HH:mm").setText(closing);checkbox("Giao cho tất cả thành viên hiện tại").fire();checkbox("first@fixture.invalid").fire();return null;});captureBoth("assignment-recipients",false);fx(()->{checkbox("Giao cho tất cả thành viên hiện tại").fire();return null;});
        captureBoth("assignment-step2-settings",false);click("Quay lại");check(fixture.quizPosts.get()==quizzes&&fixture.assignmentPosts.get()==0,"Back navigation does not create quiz/assignment");click("Tiếp tục");check(fx(()->field("Tên bài kiểm tra").getText().equals("Picked assignment")),"Back/Next preserves input");click("Tiếp tục");check(fx(()->root.lookup("#assignment-step3").isVisible()),"Actual review step visible");
        captureBoth("authoring-assignment-chosen",true);
        confirmAction("Xác nhận giao bài",ButtonType.CANCEL);
        check(fixture.quizPosts.get()==quizzes&&fixture.assignmentPosts.get()==0&&fixture.publishPosts.get()==0,"Final confirm cancel performs no writes");
        fixture.rejectAssignmentOnce=true;confirmAction("Xác nhận giao bài",ButtonType.OK);
        await(()->!busy()&&fixture.assignmentPosts.get()==1,"rejected assignment ACK");
        check(fixture.quizPosts.get()==quizzes+1&&fixture.publishPosts.get()==0,"First rejected assignment retains one reusable selected-question quiz");
        confirmAction("Xác nhận giao bài",ButtonType.OK);
        await(()->!busy()&&fixture.assignmentPosts.get()==2&&fixture.publishPosts.get()==1,"uncertain publish");
        check(fixture.quizPosts.get()==quizzes+1,"Explicit retry reuses prepared quiz instead of duplicating it");
        check(fixture.assignment!=null&&fixture.assignment.get("status").equals("DRAFT"),"Failed publish leaves acknowledged server draft");
        click("Xác nhận giao bài");
        check(fixture.assignmentPosts.get()==2&&fixture.publishPosts.get()==1,"Uncertain publish cannot blindly create another assignment");
        confirmAction("Về danh sách bài giao",ButtonType.OK);click("Làm mới");
        await(()->!busy()&&has("Giao bài / đóng băng đề"),"reconcile existing server draft");
        confirmAction("Giao bài / đóng băng đề",ButtonType.OK);
        await(()->!busy()&&fixture.publishPosts.get()==2&&labels().contains("Đã giao"),"publish reconciled draft");
        check(fixture.quizPosts.get()==quizzes+1&&fixture.assignmentPosts.get()==2,"Reconciliation publishes existing draft without another quiz/assignment create");
        check(fixture.versionsForQuiz("Picked assignment").equals(List.of(fixture.versionForStem("Manual question one"),fixture.versionForStem("Manual question two"))),"Chosen-question quiz uses exact ordered approved IDs");
        check(fixture.assignmentRequest.get("classId").equals(CLASS)&&!fixture.assignmentRequest.containsKey("studentIds"),"Assignment targets all current members of the selected class");
        check(Objects.equals(fixture.assignmentRequest.get("opensAt"),fixture.assignmentRequest.get("scoreReleaseAt"))&&Objects.equals(fixture.assignmentRequest.get("closesAt"),fixture.assignmentRequest.get("answerReleaseAt"))&&"OPEN".equals(fixture.assignmentRequest.get("scoreTiming"))&&"CLOSE".equals(fixture.assignmentRequest.get("answerTiming")),"New draft sends independent score-at-open and answer-at-close intent; server finalizes immediate time");
        captureBoth("authoring-assignment-published",false);
        click("Cài đặt công bố");fx(()->{
            DialogPane pane=dialog();((ComboBox<?>)pane.lookup("#results-release-score-choice")).getSelectionModel().select(3);
            ((DatePicker)pane.lookup("#results-release-score-date")).setValue(java.time.LocalDate.of(2098,4,5));
            ((Spinner<Integer>)pane.lookup("#results-release-score-hour")).getValueFactory().setValue(11);((Spinner<Integer>)pane.lookup("#results-release-score-minute")).getValueFactory().setValue(0);
            ((ComboBox<?>)pane.lookup("#results-release-answer-choice")).getSelectionModel().select(1);
            ((Button)pane.lookup("#publication-save")).fire();return null;});await(()->dialog()==null,"independent release ACK");check(fixture.assignment.get("scoreReleaseAt")!=null&&fixture.assignment.get("answerReleaseAt")==null,"Score release does not reveal answers");
        fixture.holdAssignmentRead=true;try{click("Làm mới");check(fx(()->busy()),"Actual loading indicator visible");captureBoth("assignment-loading",false);}finally{fixture.holdAssignmentRead=false;}await(()->!busy(),"loading completes");
        fixture.manyAssignments=true;click("Làm mới");await(()->!busy(),"many assignments");captureBoth("assignment-many",false);
        fx(()->{ComboBox<String> state=(ComboBox<String>)root.lookup("#assignment-state-filter");state.setValue("Đã kết thúc (theo giờ đóng)");check(nodes(Label.class).stream().filter(l->l.getStyleClass().contains("qa-badge")).count()==4,"Derived ended filter matches four real fixture deadlines");state.setValue("Tất cả");return null;});
        fx(()->{((TextField)root.lookup("#assignment-search")).setText("___no_match___");return null;});check(fx(()->labels().contains("Không tìm thấy bài kiểm tra")),"No result distinct from empty");captureBoth("assignment-no-result",false);
        fixture.rejectAssignmentList=true;click("Làm mới");await(()->!busy(),"list503");captureBoth("assignment-error",false);fixture.rejectAssignmentList=false;fixture.manyAssignments=false;click("Làm mới");await(()->!busy(),"list retry");
        System.out.println("PASS native selected-question assignment: final confirm/cancel, quiz reuse after422, draft reconciliation after503 publish, exact IDs/order and confirmed publish");
    }

    private static AssignmentQuestionPicker bankPicker(){return (AssignmentQuestionPicker)root.lookup("#assignment-bank-picker");}
    @SuppressWarnings("unchecked") private static ListView<Question> bankResults(){return (ListView<Question>)root.lookup("#assignment-bank-results");}
    @SuppressWarnings("unchecked") private static void bankChapter(String id){ComboBox<CatalogItem> combo=(ComboBox<CatalogItem>)root.lookup("#assignment-bank-chapter");combo.setValue(combo.getItems().stream().filter(t->Objects.equals(id,t.id()==null?null:t.id().toString())).findFirst().orElseThrow());}
    private static CheckBox bankCheck(String stem){return walkNodes(root.lookup("#assignment-bank-results"),CheckBox.class).stream().filter(c->c.getAccessibleText()!=null&&c.getAccessibleText().startsWith("Chọn câu hỏi: "+stem)).findFirst().orElseThrow(()->new AssertionError("Visible bank row missing: "+stem));}
    private static void bankDifficulty(String name){walkNodes(bankPicker(),ToggleButton.class).stream().filter(t->name.equals(t.getText())).findFirst().orElseThrow().fire();}
    private static void chooseBankSubject(String name)throws Exception{fx(()->{walkNodes(bankPicker(),ToggleButton.class).stream().filter(t->name.equals(t.getText())).findFirst().orElseThrow().fire();return null;});}
    private static void confirmBankSubject(String name,ButtonType answer,String capture)throws Exception{fx(()->{Platform.runLater(()->{DialogPane pane=dialog();check(pane!=null,"Subject change confirmation");check(walkNodes(pane,Label.class).stream().anyMatch(l->l.getText().contains("Đổi môn học sẽ bỏ các câu hỏi đang chọn")),"Consequences stated clearly");try{captureDialog(pane,capture);}catch(Exception error){throw new RuntimeException(error);}((Button)pane.lookupButton(answer)).fire();});walkNodes(bankPicker(),ToggleButton.class).stream().filter(t->name.equals(t.getText())).findFirst().orElseThrow().fire();return null;});}
    private static void viewPreview(String action,String expected,boolean third)throws Exception{fx(()->{new AnimationTimer(){public void handle(long now){DialogPane pane=dialog();if(pane==null)return;stop();String text=walkNodes(pane,Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);check(text.contains(expected),"Preview full question: "+expected);String stem=third?"Manual question three":"Manual question two";for(int i=1;i<=4;i++)check(text.contains(stem+" option "+i),"Every answer in teacher preview");try{captureDialog(pane,third?"selection-quiz-preview":"selection-bank-preview");}catch(Exception error){throw new RuntimeException(error);}Platform.runLater(()->((Button)pane.lookupButton(ButtonType.CLOSE)).fire());}}.start();button(action).fire();return null;});}
    private static void multiSubjectBuilderAndAssignment()throws Exception{
        int beforeQuiz=fixture.quizPosts.get();openBuilder();click("+ Tạo bộ đề mới");await(()->!busy()&&has("Từ ngân hàng câu hỏi"),"builder methods loaded");click("Từ ngân hàng câu hỏi");await(()->!busy(),"builder source loaded");
        fx(()->{field("Tên bộ đề").setText("Native multi subject quiz");return null;});
        for(String subject:List.of(SUBJECT_NAME,"Môn học thứ hai")){
            click("Chọn theo môn / chương");await(()->nodes(QuestionPicker.class).stream().anyMatch(p->!p.isDisabled()),"legacy builder picker ready");
            fx(()->{ComboBox<CatalogItem> c=catalog("Chọn môn học");c.setValue(c.getItems().stream().filter(v->subject.equals(v.name())).findFirst().orElseThrow());return null;});await(()->nodes(QuestionPicker.class).stream().anyMatch(p->!p.isDisabled()),"legacy subject ready");
            fx(()->{field("Tìm câu hỏi đã duyệt").setText(subject.equals(SUBJECT_NAME)?"Manual question one":"Câu đã duyệt môn thứ hai");nodes(CheckBox.class).stream().filter(c->c.getText().startsWith(subject.equals(SUBJECT_NAME)?"Manual question one":"Câu đã duyệt môn thứ hai")).findFirst().orElseThrow().fire();return null;});click("Dùng các câu đã chọn");await(()->!busy(),"add from legacy picker");
        }
        click("Tiếp tục");check(fx(()->!button("Lưu bộ đề").isDisabled()),"Multi-subject Builder remains valid");click("Lưu bộ đề");await(()->!busy()&&fixture.quizPosts.get()==beforeQuiz+1,"multi-subject quiz ACK");
        check(fixture.versionsForQuiz("Native multi subject quiz").equals(List.of(fixture.versionForStem("Manual question one"),id(603))),"Builder retains two subjects and exact order");
        openAssignments();click("+ Giao bài mới");click("Chọn bộ đề có sẵn");await(()->!busy(),"multi-subject quiz browser");
        fx(()->{field("Tìm tên bộ đề, môn hoặc chương").setText("Native multi subject quiz");((ListView<?>)root.lookup("#assignment-quiz-list")).getSelectionModel().selectFirst();return null;});click("Tiếp tục");await(()->!busy(),"multi-subject preview loaded");
        fx(()->{field("Tên bài kiểm tra").setText("Multi-subject assignment");comboById("teacher-assignment-class").getSelectionModel().selectFirst();field("Mở: yyyy-MM-dd HH:mm").setText("2098-04-05 09:00");field("Đóng: yyyy-MM-dd HH:mm").setText("2098-04-05 10:00");return null;});await(()->!busy(),"multi-subject recipients");click("Tiếp tục");
        check(fx(()->labels().contains("Manual question one")&&labels().contains("Câu đã duyệt môn thứ hai")),"Existing multi-subject quiz full review allowed");
        confirmAction("Xác nhận giao bài",ButtonType.OK);await(()->!busy()&&fixture.publishPosts.get()==3,"multi-subject publish ACK");check(fixture.assignment.get("status").equals("PUBLISHED")&&fixture.quizPosts.get()==beforeQuiz+1,"Saved multi-subject quiz published without an extra quiz copy");
        System.out.println("PASS assignment-only single subject rule; legacy Builder creates multi-subject quiz and existing multi-subject quiz publishes with server ACK");
    }

    private static void keyboardCatalogDialogs() throws Exception {
        int subjectPosts=fixture.subjectPosts.get(),topicPosts=fixture.topicPosts.get();
        openBuilder();start("Keyboard dialog fixture");click("Tạo thủ công");
        keyboardDialog("+ Môn mới",SUBJECT_NAME,KeyCode.ENTER);
        await(()->dialog()==null&&!busy()&&selectedId("Môn học *").equals(SUBJECT),"native Enter accepts catalog dialog");
        keyboardDialog("+ Thêm chương","Cancelled keyboard chapter",KeyCode.ESCAPE);
        await(()->dialog()==null&&!busy(),"native Escape cancels catalog dialog");
        check(fixture.subjectPosts.get()==subjectPosts&&fixture.topicPosts.get()==topicPosts,"Keyboard reuse/cancel must not create catalog records");
        fx(()->{check(field("Tên bộ đề").getText().equals("Keyboard dialog fixture"),"Dialog Escape preserves builder input");return null;});
        System.out.println("PASS focused JavaFX Enter/Escape event dispatch to actual dialog editor; reuse/cancel performs no extra catalog POST (physical Robot input delivery NOT_VERIFIED)");
    }
    private static void catalogPartialFailureAndGeneralChapter()throws Exception{
        fixture.extraCatalog=true;int subjects=fixture.subjectPosts.get(),topics=fixture.topicPosts.get(),writes=fixture.questionPosts.get();
        openBuilder();start("Catalog partial ACK fixture");click("Tạo bằng AI");await(()->!busy()&&has("+ Môn mới"),"catalog AI setup");
        fx(()->{area("Yêu cầu chung cho AI").setText("Retain this prompt");button("+ Môn mới").fire();DialogPane pane=dialog();walkNodes(pane,TextField.class).getFirst().setText("Cancelled subject");((Button)pane.lookupButton(ButtonType.CANCEL)).fire();return null;});
        check(fixture.subjectPosts.get()==subjects,"Opening/canceling popup performs no catalog writes");
        fixture.rejectTopicOnce=true;
        fx(()->{button("+ Môn mới").fire();DialogPane pane=dialog();walkNodes(pane,TextField.class).getFirst().setText("New subject fixture");walkNodes(pane,CheckBox.class).getFirst().fire();((Button)pane.lookupButton(ButtonType.OK)).fire();return null;});
        await(()->dialog()!=null&&walkNodes(dialog(),Label.class).stream().anyMatch(l->l.getText().contains("Môn đã được lưu"))&&!busy(),"subject ACK retained on chapter failure");
        check(fixture.subjectPosts.get()==subjects+1&&fixture.topicPosts.get()==topics,"Subject committed once, failed chapter not fabricated");
        fx(()->{captureDialog(dialog(),"catalog-partial-failure");check(area("Yêu cầu chung cho AI").getText().equals("Retain this prompt"),"Partial failure preserves AI input");((Button)dialog().lookupButton(ButtonType.OK)).fire();return null;});
        await(()->dialog()==null&&!busy()&&labels().contains("Kiến thức chung"),"retry creates real general chapter and refreshes setup");
        check(fixture.subjectPosts.get()==subjects+1&&fixture.topicPosts.get()==topics+1,"Retry never recreates acknowledged subject");
        fx(()->{check(((CatalogItem)combo("Chọn môn học trước").getValue()).id().toString().equals(id(9001)),"New subject automatically selected");check(field("Tên bộ đề").getText().equals("Catalog partial ACK fixture")&&area("Yêu cầu chung cho AI").getText().equals("Retain this prompt"),"Catalog refresh preserves full form");return null;});
        click("+ Thêm chương");fx(()->{DialogPane pane=dialog();walkNodes(pane,TextField.class).getFirst().setText("Kiến thức chung");((Button)pane.lookupButton(ButtonType.OK)).fire();return null;});
        await(()->dialog()==null&&!busy(),"existing general chapter reused");check(fixture.topicPosts.get()==topics+1&&fixture.questionPosts.get()==writes,"Reuse creates no duplicate topic or question/bank");
        captureBoth("ai-setup-catalog",false);fixture.extraCatalog=false;
        System.out.println("CATALOG_NATIVE_PARTIAL_ACK_PASS: cancel, subject ACK/chapter503, retry, real general chapter, duplicate reuse, auto select, form retention; no question writes");
    }
    private static void keyboardDialog(String action,String value,KeyCode key) throws Exception {
        CompletableFuture<Void> sent=new CompletableFuture<>();
        fx(()->{
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);
            new AnimationTimer(){TextField editor;public void handle(long now){try{
                if(System.nanoTime()>deadline)throw new AssertionError("Native dialog focus timeout: "+action);
                DialogPane pane=dialog();if(pane==null)return;
                if(editor==null){editor=walkNodes(pane,TextField.class).getFirst();editor.setText(value);pane.getScene().getWindow().requestFocus();editor.requestFocus();return;}
                if(!editor.isFocused()||!pane.getScene().getWindow().isFocused())return;
                stop();TextField target=editor;
                Platform.runLater(()->{try{target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED,"","",key,false,false,false,false));target.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED,"","",key,false,false,false,false));sent.complete(null);}catch(Throwable error){sent.completeExceptionally(error);}});
            }catch(Throwable error){stop();sent.completeExceptionally(error);}}}.start();
            Platform.runLater(()->button(action).fire());return null;
        });
        sent.get(10,TimeUnit.SECONDS);
    }
    @SuppressWarnings("unchecked") private static void setTotalQuestions(int value){((Spinner<Integer>)nodes(Spinner.class).getFirst()).getValueFactory().setValue(value);}

    private static void openBuilder() throws Exception {open("/fxml/quiz-builder.fxml");fx(()->{((QuizBuilderController)controller).configure(api,()->{throw new AssertionError("Unexpected session expiry");},id->{});return null;});await(()->!busy()&&has("+ Tạo bộ đề mới"),"builder list");captureBoth("quiz-list",false);fx(()->{TextField find=(TextField)root.lookup("#quiz-list-search");find.setText("___absent___");check(labels().contains("Không tìm thấy bộ đề")||labels().contains("Chưa có bộ đề"),"real list search");find.clear();return null;});}
    private static void openAssignments() throws Exception {open("/fxml/workspace.fxml");fx(()->{((TeacherWorkspaceController)controller).configure(api,()->{throw new AssertionError("Unexpected expiry");},Screen.ASSIGN,s->{});return null;});await(()->!busy()&&has("+ Giao bài mới"),"assignment list");captureBoth("assignment-list",false);}
    private static void open(String resource) throws Exception {fx(()->{if(controller!=null)controller.close();if(stage!=null)stage.close();FXMLLoader loader=new FXMLLoader(AuthoringWorkflowBehavior.class.getResource(resource));Parent surface=loader.load();controller=(AutoCloseable)loader.getController();if((resource.equals("/fxml/quiz-builder.fxml")||resource.equals("/fxml/workspace.fxml"))){FXMLLoader shell=new FXMLLoader(AuthoringWorkflowBehavior.class.getResource("/fxml/shell.fxml"));root=shell.load();for(String chromeId:java.util.List.of("sidebar","businessTopbar")){javafx.scene.Node chrome=(javafx.scene.Node)shell.getNamespace().get(chromeId);chrome.setVisible(true);chrome.setManaged(true);}((javafx.scene.layout.StackPane)shell.getNamespace().get("contentHost")).getChildren().setAll(surface);((Label)shell.getNamespace().get("pageTitle")).setText(resource.equals("/fxml/workspace.fxml")?"Giảng dạy":"Bộ đề");((Label)shell.getNamespace().get("sessionLabel")).setText("HTTP fixture · kiểm thử");com.quizai.admin.ui.controllers.SidebarController sidebar=(com.quizai.admin.ui.controllers.SidebarController)shell.getNamespace().get("sidebarController");sidebar.setSignedIn(true);sidebar.select(resource.equals("/fxml/workspace.fxml")?Screen.ASSIGN:Screen.QUIZZES);}else root=surface;root.getStyleClass().add("theme-light");stage=new Stage();Scene scene=new Scene(root,1024,720);scene.getStylesheets().add(AuthoringWorkflowBehavior.class.getResource("/css/theme.css").toExternalForm());stage.setTitle("TASK008 authoring — HTTP FIXTURE ONLY");stage.setScene(scene);stage.show();return null;});}
    private static void start(String name) throws Exception {click("+ Tạo bộ đề mới");await(()->!busy()&&has("Tạo thủ công"),"source choices");captureBoth("methods",false);click("Tạo thủ công");fx(()->{field("Tên bộ đề").setText(name);return null;});}
    private static void catalogDialog(String action,String value) throws Exception {fx(()->{Platform.runLater(()->{DialogPane pane=dialog();check(pane!=null,"Catalog dialog opened");walkNodes(pane,TextField.class).getFirst().setText("");((Button)pane.lookupButton(ButtonType.OK)).fire();check(pane.getScene().getWindow().isShowing()&&walkNodes(pane,Label.class).stream().anyMatch(l->l.getText().contains("Nhập tên từ")),"Inline catalog validation retains dialog");walkNodes(pane,TextField.class).getFirst().setText(value);try{captureDialog(pane,action.equals("+ Môn mới")?"create-subject":"create-chapter");}catch(Exception error){throw new RuntimeException(error);}((Button)pane.lookupButton(ButtonType.OK)).fire();});button(action).fire();return null;});}
    private static void captureDialog(DialogPane pane,String name)throws Exception{
        pane.applyCss();pane.layout();var image=pane.getScene().snapshot(null);BufferedImage png=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));Path folder=Path.of(System.getProperty("quizai.authoring.evidenceRoot","build/task012/authoring"));Files.createDirectories(folder);ImageIO.write(png,"png",folder.resolve(name+".png").toFile());
    }
    private static void fillManual(String stem,int correct) throws Exception {fx(()->{area("Nội dung câu hỏi *").setText(stem);List<TextField> options=nodes(TextField.class).stream().filter(f->"Nội dung lựa chọn".equals(f.getPromptText())).toList();check(options.size()==4,"Four manual choices by default");for(int i=0;i<4;i++)options.get(i).setText(stem+" option "+(i+1));nodes(RadioButton.class).get(correct).fire();return null;});}
    private static void saveQuestion(int expectedWrites) throws Exception {click("Lưu câu hỏi (chờ duyệt)");await(()->!busy()&&fixture.questionPosts.get()==expectedWrites,"question save ACK "+expectedWrites);}
    private static void assertEditorContext(String topic) throws Exception {fx(()->{check(selectedId("Môn học *").equals(SUBJECT)&&selectedId("Chương / chuyên đề *").equals(topic),"Next editor retains subject and chapter context");check(nodes(ComboBox.class).stream().noneMatch(c->c.getItems().stream().anyMatch(v->v instanceof com.quizai.common.api.ApiModels.Bank)),"Physical storage is never shown");return null;});}
    private static void approveAll(int count) throws Exception {for(int i=0;i<count;i++){click("Kiểm tra & duyệt");fx(()->{Button approve=nodes(Button.class).stream().filter(b->b.getText().startsWith("Xác nhận duyệt phiên bản")).findFirst().orElseThrow();approve.fire();return null;});await(()->!busy(),"explicit question approval");}fx(()->{check(!button("Lưu bộ đề").isDisabled(),"Only acknowledged approved versions enable save");return null;});}
    private static void confirmAction(String action,ButtonType answer) throws Exception {fx(()->{Platform.runLater(()->{DialogPane pane=dialog();check(pane!=null,"Expected confirmation: "+action);if(action.equals("Xác nhận giao bài"))try{captureDialog(pane,"assignment-confirm");}catch(Exception failure){throw new RuntimeException(failure);}((Button)pane.lookupButton(answer)).fire();});button(action).fire();return null;});}
    private static void clickInCard(String text,String action) throws Exception {fx(()->{for(Node node:nodes(Parent.class)){if(node.getStyleClass().contains("card")&&walkNodes(node,Label.class).stream().anyMatch(l->l.getText().equals(text))){for(Button b:walkNodes(node,Button.class))if(b.getText().equals(action)){b.fire();return null;}}}throw new AssertionError("Missing card action "+action+" for "+text);});}
    private static ScrollPane pageScroll(){return nodes(ScrollPane.class).stream().filter(s->s.getContent()!=null&&s.getContent().lookup("#workspace")!=null).findFirst().orElseThrow(()->new AssertionError("Workspace scroll pane missing"));}
    private static void captureBoth(String prefix,boolean bottom) throws Exception {for(int[] size:new int[][]{{1024,720},{1280,800},{1920,1080}}){fx(()->{stage.setWidth(size[0]);stage.setHeight(size[1]);pageScroll().setVvalue(bottom?1:0);return null;});await(()->stage.getScene().getWidth()>size[0]-60&&stage.getScene().getWidth()<=size[0],"native resize");Thread.sleep(180);fx(()->{root.applyCss();root.layout();root.layout();pageScroll().setVvalue(bottom?1:0);return null;});Thread.sleep(80);fx(()->{root.applyCss();root.layout();root.layout();var image=stage.getScene().snapshot(null);BufferedImage png=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));Path folder=Path.of(System.getProperty("quizai.authoring.evidenceRoot","build/task012/authoring"));Files.createDirectories(folder);ImageIO.write(png,"png",folder.resolve(prefix+"-"+size[0]+"x"+size[1]+".png").toFile());check(stage.isShowing(),"Native stage visible at capture");
                Node methodNode=root.lookup("#quiz-methods");if(methodNode instanceof javafx.scene.layout.GridPane g){check(g.getChildren().size()==4,"Four supported method cards");for(int i=0;i<4;i++){Node n=g.getChildren().get(i);check(Objects.equals(javafx.scene.layout.GridPane.getColumnIndex(n),i%2)&&Objects.equals(javafx.scene.layout.GridPane.getRowIndex(n),i/2),"Balanced two-column method grid at "+size[0]);check(n.getBoundsInParent().getMaxX()<=g.getWidth()+1,"Method card stays inside viewport");}}
                if(root.lookup("#quiz-manual-grid")!=null)for(ComboBox<?> combo:nodes(ComboBox.class)){if(combo.isVisible()&&combo.getBackground()!=null)check(combo.getBackground().getFills().stream().noneMatch(f->f.getFill() instanceof javafx.scene.paint.LinearGradient),"No Modena gradient on manual combo");}
if(bottom&&prefix.contains("bank-selected-bottom"))check(pageScroll().getVvalue()>.99,"Selected summary captured at actual scroll bottom");
                if(prefix.startsWith("selection-")&&root.lookup("#assignment-source-cards") instanceof javafx.scene.layout.GridPane cards&&cards.isManaged()){
                    Node a=cards.getChildren().get(0),b=cards.getChildren().get(1);check(Math.abs(a.getBoundsInParent().getWidth()-b.getBoundsInParent().getWidth())<2&&Math.abs(a.getBoundsInParent().getHeight()-b.getBoundsInParent().getHeight())<2,"Balanced source cards at "+size[0]);
                }
                if(prefix.equals("selection-quizzes"))for(ScrollBar bar:walkNodes(root.lookup("#assignment-quiz-list"),ScrollBar.class))if(bar.getOrientation()==javafx.geometry.Orientation.HORIZONTAL)check(!bar.isVisible(),"Quiz metadata wraps without horizontal scrolling");
System.out.println("CAPTURE "+prefix+" Stage="+stage.getWidth()+"x"+stage.getHeight()+" Scene="+image.getWidth()+"x"+image.getHeight()+" Content="+(root.lookup("#workspace")==null?"n/a":root.lookup("#workspace").getLayoutBounds()));return null;});}}
    private static DialogPane dialog(){return Window.getWindows().stream().filter(Window::isShowing).map(w->w.getScene().getRoot()).filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElse(null);}
    private static ComboBox<?> combo(String prompt){return nodes(ComboBox.class).stream().filter(c->prompt.equals(c.getPromptText())).findFirst().orElseThrow(()->new AssertionError("Missing combo "+prompt));}
    private static ComboBox<?> comboById(String id){return nodes(ComboBox.class).stream().filter(c->id.equals(c.getId())).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private static ComboBox<CatalogItem> catalog(String prompt){return (ComboBox<CatalogItem>)combo(prompt);}
    private static String selectedId(String prompt){CatalogItem value=catalog(prompt).getValue();return value==null?"":value.id().toString();}
    private static TextField field(String prompt){return nodes(TextField.class).stream().filter(f->prompt.equals(f.getPromptText())).findFirst().orElseThrow(()->new AssertionError("Missing field "+prompt));}
    private static TextArea area(String prompt){return nodes(TextArea.class).stream().filter(f->prompt.equals(f.getPromptText())).findFirst().orElseThrow(()->new AssertionError("Missing area "+prompt));}
    private static RadioButton radio(String text){return nodes(RadioButton.class).stream().filter(r->text.equals(r.getText())).findFirst().orElseThrow();}
    private static CheckBox checkbox(String text){return nodes(CheckBox.class).stream().filter(c->text.equals(c.getText())).findFirst().orElseThrow();}
    private static boolean hasCheck(String text){return nodes(CheckBox.class).stream().anyMatch(c->text.equals(c.getText()));}
    private static Button button(String text){return nodes(Button.class).stream().filter(b->(text.equals(b.getText())||text.equals("Tiếp tục")&&"Kiểm tra & giao".equals(b.getText()))).findFirst().orElseThrow(()->new AssertionError("Missing button "+text));}
    private static boolean has(String text){return nodes(Button.class).stream().anyMatch(b->(text.equals(b.getText())||text.equals("Tiếp tục")&&"Kiểm tra & giao".equals(b.getText())));}
    private static void click(String text) throws Exception {fx(()->{if(List.of("Tạo thủ công","Nhập từ PDF","Tạo bằng AI").contains(text)&&!has(text)){if(text.equals("Tạo thủ công")&&root.lookup("#quiz-manual-grid")!=null)return null;button("Quay lại phương thức").fire();}Button b=button(text);check(!b.isDisabled(),"Disabled button "+text);b.fire();return null;});}
    private static boolean busy(){return nodes(ProgressIndicator.class).stream().filter(p->!(p instanceof ProgressBar)).anyMatch(Node::isVisible);}
    private static String labels(){return nodes(Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);}
    private static <T extends Node> List<T> nodes(Class<T> type){return walkNodes(root,type);}
    private static <T extends Node> List<T> walkNodes(Node root,Class<T> type){List<T> result=new ArrayList<>();walk(root,type,result,Collections.newSetFromMap(new IdentityHashMap<>()));return result;}
    private static <T extends Node> void walk(Node node,Class<T> type,List<T> result,Set<Node> visited){if(node==null||!visited.add(node))return;if(type.isInstance(node))result.add(type.cast(node));if(node instanceof ScrollPane s)walk(s.getContent(),type,result,visited);if(node instanceof TitledPane t)walk(t.getContent(),type,result,visited);if(node instanceof Parent p)for(Node child:p.getChildrenUnmodifiable())walk(child,type,result,visited);}
    private static <T> T fx(Callable<T> action) throws Exception {FutureTask<T> task=new FutureTask<>(action);Platform.runLater(task);return task.get(15,TimeUnit.SECONDS);}
    private static void await(BooleanSupplier condition,String action) throws Exception {CompletableFuture<Void> done=new CompletableFuture<>();fx(()->{long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);new AnimationTimer(){public void handle(long now){try{if(fixture.failure.get()!=null)throw new AssertionError("Fixture failed",fixture.failure.get());if(condition.getAsBoolean()){stop();done.complete(null);}else if(System.nanoTime()>deadline){stop();done.completeExceptionally(new AssertionError("Timeout "+action+"\n"+labels()));}}catch(Throwable error){stop();done.completeExceptionally(error);}}}.start();return null;});done.get(12,TimeUnit.SECONDS);}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String id(int value){return new UUID(0,value).toString();}
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object value){return (Map<String,Object>)value;}
    @SuppressWarnings("unchecked") private static List<Object> list(Map<String,Object> body,String name){return (List<Object>)body.get(name);}
    private static Map<String,Object> obj(Object... pairs){Map<String,Object> result=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)result.put((String)pairs[i],pairs[i+1]);return result;}

    private static final class Fixture {
        final AtomicInteger subjectPosts=new AtomicInteger(),topicPosts=new AtomicInteger(),questionPosts=new AtomicInteger(),quizPosts=new AtomicInteger(),approvals=new AtomicInteger(),generationPosts=new AtomicInteger(),assignmentPosts=new AtomicInteger(),publishPosts=new AtomicInteger();
        final AtomicReference<Throwable> failure=new AtomicReference<>();
        final List<Map<String,Object>> subjects=new ArrayList<>(),topics=new ArrayList<>(),questions=new ArrayList<>(),quizzes=new ArrayList<>();
        final List<String> approvalIds=new CopyOnWriteArrayList<>();
        volatile boolean manyAssignments,rejectAssignmentList,holdAssignmentRead,rejectBankRead,holdBankRead;
        volatile Map<String,Object> generationRequest,assignmentRequest,assignment;
        volatile boolean rejectAssignmentOnce,rejectGenerationOnce,extraCatalog,rejectTopicOnce; int previewSize=5; boolean invalidPreview; int rejectQuestionAt=-1;
        int sequence=100;
        synchronized void seedAssignmentSelectionData(){
            subjects.add(obj("id",id(600),"code","SECOND","name","Môn học thứ hai"));
            topics.add(obj("id",id(601),"subjectId",id(600),"code","SECOND_CHAPTER","name","Chương môn thứ hai"));
            Map<String,Object> foreign=question(id(602),id(603),1,"Câu đã duyệt môn thứ hai",id(601),"MANUAL","APPROVED",standardOptions("Môn thứ hai"));foreign.put("subjectId",id(600));questions.add(foreign);
            questions.add(question(id(604),id(605),1,"Câu đang chờ duyệt",TOPIC1,"MANUAL","DRAFT",standardOptions("Chờ duyệt")));
            Map<String,Object> unclassified=question(id(606),id(607),1,"Câu thiếu môn học",null,"MANUAL","APPROVED",standardOptions("Thiếu môn"));unclassified.put("subjectId",null);questions.add(unclassified);
            questions.add(question(id(608),id(609),1,"Câu chưa phân loại chương",null,"MANUAL","APPROVED",standardOptions("Thiếu chương")));
            for(int i=0;i<60;i++){Map<String,Object> q=question(id(700+i*2),id(701+i*2),1,"Câu hỏi ôn tập "+(i+1)+": lựa chọn phương án phù hợp với nội dung đã học trong chương.",i%2==0?TOPIC1:TOPIC2,"MANUAL","APPROVED",standardOptions("Ôn tập "+(i+1)));q.put("difficulty",List.of("EASY","MEDIUM","HARD").get(i%3));questions.add(q);}
        }
        synchronized void seedDraft(){questions.add(question(id(80),id(81),3,"Recovered existing draft",TOPIC1,"MANUAL","DRAFT",standardOptions("Recovered")));}
        synchronized void seedThirdChapter(){topics.add(topic(TOPIC3,CHAPTER3));}
        synchronized Map<String,Object> questionForStem(String stem){return questions.stream().filter(q->q.get("stem").equals(stem)).findFirst().orElseThrow();}
        synchronized String versionForStem(String stem){return (String)questionForStem(stem).get("versionId");}
        synchronized String topicForStem(String stem){return (String)questionForStem(stem).get("topicId");}
        synchronized List<String> versionsForQuiz(String title){return list(quizzes.stream().filter(q->q.get("title").equals(title)).findFirst().orElseThrow(),"questionVersionIds").stream().map(String.class::cast).toList();}
        synchronized void respond(HttpExchange exchange) throws java.io.IOException {
            String path=exchange.getRequestURI().getPath(),method=exchange.getRequestMethod();int status=200;Object output=List.of();
            String input=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
            Map<String,Object> body=input.isBlank()?Map.of():map(Json.parse(input));
            try {
                if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))output=obj("token","authoring-fixture-token","expiresAt","2099-01-01T00:00:00Z","user",obj("id",OWNER,"email","teacher@fixture.invalid","role","TEACHER"));
                else {
                    check("Bearer authoring-fixture-token".equals(exchange.getRequestHeaders().getFirst("Authorization")),"Authenticated teacher transport: "+path);
                    if(extraCatalog&&path.equals("/api/catalog/subjects")&&method.equals("POST")){
                        check(body.get("name").equals("New subject fixture")&&body.get("code").equals("NEW_SUBJECT_FIXTURE"),"Generated stable catalog code");check(subjects.stream().noneMatch(v->v.get("id").equals(id(9001))),"No repeated subject create after partial ACK");subjectPosts.incrementAndGet();Map<String,Object> created=obj("id",id(9001),"code",body.get("code"),"name",body.get("name"));subjects.add(created);output=created;
                    }else if(path.equals("/api/catalog/subjects/"+id(9001)+"/topics")){
                        if(method.equals("POST")){if(rejectTopicOnce){rejectTopicOnce=false;status=503;output=obj("message","Fixture topic unavailable");}else{check(body.get("name").equals("Kiến thức chung"),"Real general chapter payload");Map<String,Object> created=obj("id",id(9002),"subjectId",id(9001),"code",body.get("code"),"name",body.get("name"));topics.add(created);topicPosts.incrementAndGet();output=created;}}else output=topics.stream().filter(t->id(9001).equals(t.get("subjectId"))).toList();
                    }else if(path.equals("/api/catalog/subjects")){
                        if(method.equals("POST")){check(body.get("name").equals(SUBJECT_NAME)&&body.get("code").equals("NATIVE_CATALOG_SUBJECT"),"Stable subject catalog payload");subjectPosts.incrementAndGet();Map<String,Object> value=obj("id",SUBJECT,"code",body.get("code"),"name",body.get("name"));subjects.add(value);output=value;}else output=subjects;
                    }else if(path.equals("/api/catalog/subjects/"+SUBJECT+"/topics")){
                        if(method.equals("POST")){int n=topicPosts.incrementAndGet();String name=n==1?CHAPTER1:CHAPTER2;check(body.get("name").equals(name),"Chapter catalog payload and order");Map<String,Object> value=topic(n==1?TOPIC1:TOPIC2,name);topics.add(value);output=value;}else output=topics.stream().filter(t->SUBJECT.equals(t.get("subjectId"))).toList();
                    }else if(path.equals("/api/catalog/subjects/"+id(600)+"/topics")){output=topics.stream().filter(t->id(600).equals(t.get("subjectId"))).toList();
                    }else if(path.equals("/api/v2/teacher/banks"))output=List.of(obj("id",BANK,"name","Native authoring bank"));
                    else if(path.equals("/api/v2/teacher/questions")&&method.equals("POST")){
                        if(questionPosts.get()+1==rejectQuestionAt){rejectQuestionAt=-1;status=409;output=obj("message","Fixture definite rejection before insert");}
                        else{
                        check(!body.containsKey("bankId")&&SUBJECT.equals(body.get("subjectId")),"New questions request automatic owner/subject resolution");
                        check(topics.stream().anyMatch(t->t.get("id").equals(body.get("topicId"))),"Question references actual chapter");
                        List<Object> options=list(body,"options");check(options.size()==4&&options.stream().filter(o->Boolean.TRUE.equals(map(o).get("correct"))).count()==1,"Question has four choices and exactly one answer");
                        String origin=(String)body.getOrDefault("origin","MANUAL");if(((String)body.get("stem")).startsWith("Reviewed AI")){check(origin.equals("AI")&&body.containsKey("sourceDocumentId")&&body.get("sourceDocumentId")==null,"Prompt-only AI provenance transmitted without fake source ID");}
                        Map<String,Object> q=question(id(sequence++),id(sequence++),1,(String)body.get("stem"),(String)body.get("topicId"),origin,"DRAFT",options);q.put("difficulty",body.get("difficulty"));questions.add(q);questionPosts.incrementAndGet();output=q;}
                    }else if(path.equals("/api/v2/teacher/questions")){while(holdBankRead)Thread.sleep(25);if(rejectBankRead){status=503;output=obj("message","Selection read fixture unavailable");}else output=questions;}
                    else if(path.endsWith("/approve")){
                        String[] parts=path.split("/");String questionId=parts[5],versionId=parts[7];Map<String,Object> q=questions.stream().filter(v->v.get("questionId").equals(questionId)&&v.get("versionId").equals(versionId)).findFirst().orElseThrow();q.put("approvalStatus","APPROVED");approvals.incrementAndGet();approvalIds.add(versionId);output=q;
                    }else if(path.endsWith("/versions")){String questionId=path.split("/")[5];output=questions.stream().filter(q->q.get("questionId").equals(questionId)).toList();}
                    else if(path.equals("/api/v2/teacher/quizzes")){
                        if(method.equals("POST")){List<Object> ids=list(body,"questionVersionIds");check(!ids.isEmpty()&&new HashSet<>(ids).size()==ids.size(),"Quiz contains distinct version IDs");for(Object version:ids)check(questions.stream().anyMatch(q->q.get("versionId").equals(version)&&q.get("approvalStatus").equals("APPROVED")),"Quiz uses approved exact versions only");output=obj("id",id(sequence++),"title",body.get("title"),"status","READY","questionVersionIds",ids);quizzes.add(map(output));quizPosts.incrementAndGet();}else output=quizzes;
                    }else if(path.equals("/api/v2/teacher/generation/availability"))output=obj("available",true,"reason","NATIVE_HTTP_FIXTURE_ONLY_NO_REAL_GEMINI");
                    else if(path.equals("/api/v2/teacher/generation/preview")){
                        if(rejectGenerationOnce){rejectGenerationOnce=false;generationPosts.incrementAndGet();status=503;output=obj("code","AI_PROJECT_REJECTED","message","Never display provider-private-response");}else{
                        generationPosts.incrementAndGet();generationRequest=body;check(body.get("subjectId").equals(SUBJECT)&&list(body,"chapters").size()==3,"AI fixture actual catalog allocation");List<Object> items=new ArrayList<>();for(int i=1;i<=previewSize;i++)items.add(obj("sourceIndex",i,"stem","AI source question "+(invalidPreview&&i==previewSize?1:i),"options",standardOptions("AI "+i),"subjectId",SUBJECT,"topicId",i<=2?TOPIC1:i<=4?TOPIC2:TOPIC3,"difficulty","MEDIUM","warnings",List.of("HTTP fixture only; no provider call.")));output=obj("sourceDocumentId",null,"questions",items,"warnings",List.of("NATIVE HTTP FIXTURE ONLY — NOT REAL GEMINI"));
                        }
                    }else if(path.equals("/api/classes"))output=List.of(obj("id",CLASS,"teacherId",OWNER,"name","Native assignment class","status","ACTIVE","joinEnabled",true,"joinCode",null));
                    else if(path.equals("/api/classes/"+CLASS+"/members"))output=List.of(obj("membershipId",id(50),"studentId",id(51),"email","first@fixture.invalid","joinedAt","2026-11-01T00:00:00Z"),obj("membershipId",id(52),"studentId",id(53),"email","second@fixture.invalid","joinedAt","2026-11-01T00:00:00Z"));
                    else if(path.equals("/api/v2/teacher/assignments")){if(method.equals("GET"))while(holdAssignmentRead)Thread.sleep(25);
                        if(method.equals("POST")){assignmentPosts.incrementAndGet();assignmentRequest=body;check(quizzes.stream().anyMatch(q->q.get("id").equals(body.get("quizId"))&&(q.get("title").equals("Picked assignment")||q.get("title").equals("Native multi subject quiz"))),"Assignment uses prepared picked-question quiz ID");if(rejectAssignmentOnce){rejectAssignmentOnce=false;status=422;output=obj("message","Fixture rejects configuration once");}else{assignment=obj("id",id(88+assignmentPosts.get()),"classId",CLASS,"quizId",body.get("quizId"),"title",body.get("title"),"opensAt",body.get("opensAt"),"closesAt",body.get("closesAt"),"durationMinutes",body.get("durationMinutes"),"maxAttempts",body.get("maxAttempts"),"status","DRAFT","scoreReleaseAt",body.get("scoreReleaseAt"),"answerReleaseAt",body.get("answerReleaseAt"),"answerReleaseMode",body.get("answerReleaseMode"));output=assignment;}}
                        else if(rejectAssignmentList){status=503;output=obj("message","Fixture offline");}else if(manyAssignments&&assignment!=null){List<Object> list=new ArrayList<>();list.add(assignment);for(int i=0;i<8;i++){Map<String,Object> copy=new LinkedHashMap<>(assignment);copy.put("id",id(100+i));copy.put("title","Bài kiểm tra fixture "+(i+1));if(i%2==0){copy.put("opensAt","2020-01-01T00:00:00Z");copy.put("closesAt","2020-01-01T01:00:00Z");}list.add(copy);}output=list;}else output=assignment==null?List.of():List.of(assignment);
                    }else if(path.equals("/api/v2/teacher/assignments/"+id(90)+"/releases")){check(method.equals("PUT"),"Release update method");check(body.containsKey("scoreReleaseAt")&&body.containsKey("answerReleaseAt"),"Independent release fields");assignment.put("scoreReleaseAt",body.get("scoreReleaseAt"));assignment.put("answerReleaseAt",body.get("answerReleaseAt"));assignment.put("answerReleaseMode",body.get("answerReleaseMode"));output=assignment;
                    }else if(assignment!=null&&path.equals("/api/v2/teacher/assignments/"+assignment.get("id")+"/publish")){
                        int n=publishPosts.incrementAndGet();check(assignment!=null,"Publish acknowledged existing draft");if(n==1){status=503;output=obj("message","Uncertain publish fixture");}else{assignment.put("status","PUBLISHED");output=assignment;}
                    }else throw new AssertionError("Unexpected fixture request "+method+" "+path);
                }
            }catch(Throwable error){failure.compareAndSet(null,error);status=500;output=obj("message","Fixture contract failure");}
            byte[] bytes=Json.encode(output).getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().set("Content-Type","application/json");exchange.sendResponseHeaders(status,bytes.length);exchange.getResponseBody().write(bytes);exchange.close();
        }
        private static Map<String,Object> topic(String id,String name){return obj("id",id,"subjectId",SUBJECT,"code",name.toUpperCase(Locale.ROOT).replace(' ','_'),"name",name);}
        private static List<Object> standardOptions(String prefix){List<Object> result=new ArrayList<>();for(int i=0;i<4;i++)result.add(obj("text",prefix+" option "+(i+1),"correct",i==0));return result;}
        private static Map<String,Object> question(String question,String version,int number,String stem,String topic,String origin,String approval,List<?> options){List<Object> rows=new ArrayList<>();for(int i=0;i<options.size();i++){Map<String,Object> value=map(options.get(i));rows.add(obj("id",id(1000+i),"position",i+1,"text",value.get("text"),"correct",value.get("correct")));}return obj("questionId",question,"versionId",version,"bankId",BANK,"versionNo",number,"stem",stem,"subjectId",SUBJECT,"topicId",topic,"difficulty","MEDIUM","approvalStatus",approval,"origin",origin,"options",rows);}
    }

    /** Fixture-local JSON codec keeps test setup independent of the production transport parser. */
    private static final class Json {
        private final String text;private int offset;private Json(String text){this.text=text;}
        static Object parse(String text){Json parser=new Json(text);Object result=parser.value();parser.space();check(parser.offset==text.length(),"Trailing fixture JSON input");return result;}
        private void space(){while(offset<text.length()&&Character.isWhitespace(text.charAt(offset)))offset++;}
        private Object value(){space();char c=text.charAt(offset);if(c=='"')return string();if(c=='{'){offset++;Map<String,Object> value=new LinkedHashMap<>();space();if(text.charAt(offset)=='}'){offset++;return value;}do{space();String key=string();space();check(text.charAt(offset++)==':',"JSON colon");value.put(key,value());space();c=text.charAt(offset++);}while(c==',');check(c=='}',"JSON object end");return value;}if(c=='['){offset++;List<Object> value=new ArrayList<>();space();if(text.charAt(offset)==']'){offset++;return value;}do{value.add(value());space();c=text.charAt(offset++);}while(c==',');check(c==']',"JSON array end");return value;}if(text.startsWith("true",offset)){offset+=4;return true;}if(text.startsWith("false",offset)){offset+=5;return false;}if(text.startsWith("null",offset)){offset+=4;return null;}int start=offset;while(offset<text.length()&&"-0123456789".indexOf(text.charAt(offset))>=0)offset++;check(offset>start,"JSON number");return Long.parseLong(text.substring(start,offset));}
        private String string(){check(text.charAt(offset++)=='"',"JSON string");StringBuilder value=new StringBuilder();while(true){char c=text.charAt(offset++);if(c=='"')return value.toString();if(c=='\\'){c=text.charAt(offset++);if(c=='u'){value.append((char)Integer.parseInt(text.substring(offset,offset+4),16));offset+=4;continue;}c=switch(c){case 'n'->'\n';case 'r'->'\r';case 't'->'\t';case 'b'->'\b';case 'f'->'\f';default->c;};}value.append(c);}}
        static String encode(Object value){if(value==null)return "null";if(value instanceof Map<?,?> map){List<String> fields=new ArrayList<>();map.forEach((k,v)->fields.add(encode(k.toString())+":"+encode(v)));return "{"+String.join(",",fields)+"}";}if(value instanceof Iterable<?> values){List<String> list=new ArrayList<>();values.forEach(v->list.add(encode(v)));return "["+String.join(",",list)+"]";}if(value instanceof Number||value instanceof Boolean)return value.toString();return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
    }
}
