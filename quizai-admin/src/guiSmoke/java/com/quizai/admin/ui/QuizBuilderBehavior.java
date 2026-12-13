package com.quizai.admin.ui;

import com.quizai.common.api.ApiModels.Bank;

import com.quizai.admin.ui.controllers.QuizBuilderController;
import com.quizai.admin.ui.controllers.TeacherWorkspaceController;
import com.quizai.admin.ui.controllers.ShellController;
import com.quizai.admin.ui.navigation.Screen;
import com.quizai.common.api.QuizApiClient;
import com.quizai.common.api.ApiModels.Quiz;
import com.sun.net.httpserver.*;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

/** Real native controls and HTTP transport; exclusively a localhost fixture. */
public final class QuizBuilderBehavior {
    private static final String BANK=id(1), QUESTION=id(2), OLD=id(3), DRAFT=id(4), NEW=id(5), QUIZ=id(6), OTHER=id(7);
    private static final AtomicInteger posts=new AtomicInteger(), drafts=new AtomicInteger();
    private static final AtomicInteger updates=new AtomicInteger();
    private static final AtomicReference<Throwable> failure=new AtomicReference<>();
    private static volatile boolean bankExists, approved, errorSave, saved, expireQuestions, wrongApproval;
    private static volatile String body="";
    private static volatile boolean pdfMode;
    private static final AtomicInteger previews=new AtomicInteger();
    private static final AtomicReference<String> pdfQuestion=new AtomicReference<>();
    private static final AtomicInteger pdfWrites=new AtomicInteger();
    private static volatile boolean rejectQuestion;
    private static final AtomicInteger questionAttempts=new AtomicInteger();
    private static Parent root;
    private static Stage stage;
    private static QuizBuilderController builder;
    private static final AtomicReference<UUID> assigned=new AtomicReference<>();
    public static void run() throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",QuizBuilderBehavior::respond);server.start();
        QuizApiClient api=new QuizApiClient(URI.create("http://127.0.0.1:"+server.getAddress().getPort()),"TEACHER");
        api.login("teacher@fixture.invalid","fixture-only").get(5,TimeUnit.SECONDS);
        try {
            fx(()->{FXMLLoader loader=new FXMLLoader(QuizBuilderBehavior.class.getResource("/fxml/quiz-builder.fxml"));root=loader.load();builder=loader.getController();stage=new Stage();Scene scene=new Scene(root,1024,720);scene.getStylesheets().add(QuizBuilderBehavior.class.getResource("/css/theme.css").toExternalForm());root.getStyleClass().add("theme-light");stage.setScene(scene);stage.show();builder.configure(api,()->{throw new AssertionError("Session expired");},assigned::set);return null;});
            await(()->has("+ Tạo bộ đề mới"));click("+ Tạo bộ đề mới");await(()->has("Tạo thủ công")&&!busy());
            fx(()->{check(has("Nhập từ PDF")&&has("Tạo bằng AI")&&nodes(TextArea.class).isEmpty(),"TASK008 exactly three entry choices without open editors");button("Tạo thủ công").fire();button("Tiếp tục").fire();check(!has("Lưu bộ đề"),"UX12 blank title blocked");title().setText(" Fixture quiz ");button("Tiếp tục").fire();check(!has("Lưu bộ đề"),"UX12 empty selection blocked");return null;});
            click("Tạo bằng AI");await(()->!busy()&&labels().contains("AI chưa khả dụng"));
            fx(()->{check(button("Tạo câu hỏi bằng AI").isDisabled(),"TASK008 unaccepted Gemini disabled");return null;});
            click("Tạo thủ công");
            fx(()->{check(nodes(RadioButton.class).size()==4,"UX08 default four");for(int i=0;i<6;i++)button("Thêm lựa chọn").fire();check(nodes(RadioButton.class).size()==10&&button("Thêm lựa chọn").isDisabled(),"ten bound");for(int i=0;i<8;i++)removeOption().fire();check(nodes(RadioButton.class).size()==2&&removeOption().isDisabled(),"two bound");button("Lưu câu hỏi (chờ duyệt)").fire();check(drafts.get()==0,"invalid manual blocked");check(nodes(ComboBox.class).stream().noneMatch(c->c.getItems().stream().anyMatch(v->v instanceof Bank)),"Storage is automatic before first bank exists");return null;});
            await(()->!busy());
            selectCatalog();
            rejectQuestion=true;
            fx(()->{nodes(TextArea.class).getFirst().setText("Manual fixture");for(TextField f:nodes(TextField.class))if("Nội dung lựa chọn".equals(f.getPromptText()))f.setText("Option");nodes(RadioButton.class).getFirst().fire();button("Lưu câu hỏi (chờ duyệt)").fire();return null;});
            await(()->!busy()&&questionAttempts.get()==1);
            fx(()->{check(button("Lưu câu hỏi (chờ duyệt)").isDisabled(),"Unknown question write must block blind retry");button("Lưu câu hỏi (chờ duyệt)").fire();check(questionAttempts.get()==1&&nodes(TextArea.class).getFirst().getText().equals("Manual fixture"),"Unknown write preserves input without duplicate POST");return null;});
            click("Đối chiếu câu hỏi đã lưu");await(()->!busy()&&has("Đã đối chiếu, chưa có câu — cho phép gửi lại"));click("Đã đối chiếu, chưa có câu — cho phép gửi lại");rejectQuestion=false;click("Lưu câu hỏi (chờ duyệt)");
            await(()->drafts.get()==1&&!busy());click("Tiếp tục");
            fx(()->{check(button("Lưu bộ đề").isDisabled(),"UX09 draft cannot save quiz");return null;});
            wrongApproval=true;click("Kiểm tra & duyệt");click("Xác nhận duyệt phiên bản 2");await(()->!busy());
            fx(()->{check(button("Lưu bộ đề").isDisabled()&&labels().contains("Máy chủ chưa xác nhận"),"Mismatched approval version cannot replace selected draft");return null;});
            wrongApproval=false;click("Xác nhận duyệt phiên bản 2");await(()->approved&&!busy());
            click("Quay lại");click("Từ ngân hàng");await(()->!busy()&&has("Lịch sử phiên bản"));
            fx(()->{check(byId("quiz-add-"+DRAFT).isDisabled(),"UX05 latest draft disabled");return null;});
            click("Lịch sử phiên bản");await(()->!busy()&&has("Thêm phiên bản 1"));click("Thêm phiên bản 1");await(()->!busy());
            fx(()->{check(nodes(ComboBox.class).stream().noneMatch(c->c.getItems().stream().anyMatch(v->v instanceof Bank)),"No bank selector in reuse flow");return null;});
            click("Thử tải lại câu hỏi");await(()->!busy());click("Tiếp tục");
            fx(()->{check(labels().contains("Đã thêm 2"),"UX04 unique selection survives bank changes");button("Xuống").fire();button("Quay lại").fire();return null;});
            await(()->!busy());click("Tiếp tục");
            errorSave=true;click("Lưu bộ đề");await(()->posts.get()==1&&!busy());
            fx(()->{check(!has("Giao cho lớp")&&title().getText().equals(" Fixture quiz "),"UX15 failure retains input without fake success");check(button("Lưu bộ đề").isDisabled(),"UX15 ambiguous save blocked");return null;});
            click("Kiểm tra danh sách bộ đề");await(()->!busy()&&has("Đã kiểm tra, chưa có bộ đề — cho phép thử lại"));click("Đã kiểm tra, chưa có bộ đề — cho phép thử lại");errorSave=false;
            fx(()->{button("Lưu bộ đề").fire();button("Lưu bộ đề").fire();check(button("Lưu bộ đề").isDisabled(),"UX14 in-flight disabled");return null;});await(()->saved&&!busy()&&has("Giao cho lớp"));
            check(posts.get()==2,"UX14 exactly one request per explicit save");
            check(body.contains("\"title\":\"Fixture quiz\"")&&body.indexOf(OLD)<body.indexOf(NEW)&&!body.contains(DRAFT),"UX06/10/13 exact ordered approved IDs and trimmed title");
            click("Giao cho lớp");check(assigned.get().equals(UUID.fromString(QUIZ)),"UX18 saved ID callback");
            click("Về danh sách bộ đề");await(()->!busy()&&labels().contains("Fixture quiz"));
            fx(()->{check(!builder.hasUnsavedChanges(),"clean after server save");return null;});
            click("Chỉnh sửa bộ đề");await(()->!busy()&&has("Tiếp tục"));
            fx(()->{check(title().getText().equals("Fixture quiz")&&labels().contains("Đã thêm 2"),"Existing quiz loads its exact approved history");button("Tiếp tục").fire();button("Xuống").fire();button("Lưu thay đổi").fire();return null;});
            await(()->updates.get()==1&&!busy()&&has("Về danh sách bộ đề"));
            check(posts.get()==2&&body.indexOf(NEW)<body.indexOf(OLD),"Quiz edit uses PUT on same ID, preserves reordered historical versions; no duplicate create");
            click("Về danh sách bộ đề");await(()->!busy()&&has("+ Tạo bộ đề mới"));
            click("+ Tạo bộ đề mới");await(()->!busy()&&has("Tạo thủ công"));click("Tạo thủ công");click("Từ ngân hàng");await(()->!busy()&&has("Lịch sử phiên bản"));
            click("Lịch sử phiên bản");await(()->!busy()&&has("Thêm phiên bản 1"));click("Thêm phiên bản 1");await(()->!busy());
            click("Lịch sử phiên bản");await(()->!busy()&&has("Thêm phiên bản 2"));click("Thêm phiên bản 2");await(()->!busy());
            fx(()->{title().setText("Edited quiz");button("Tiếp tục").fire();button("Sửa").fire();nodes(TextArea.class).getFirst().setText("Edited version");button("Quay lại").fire();return null;});await(()->!busy());click("Tự soạn");
            selectCatalog();
            fx(()->{check(nodes(TextArea.class).getFirst().getText().equals("Edited version"),"UX16 review editor preserved when selecting manual source");check(nodes(RadioButton.class).stream().anyMatch(RadioButton::isSelected),"Version editor preserves selected correct answer");check(nodes(TextField.class).stream().filter(f->"Nội dung lựa chọn".equals(f.getPromptText())).allMatch(f->!f.getText().isBlank()),"Version editor preserves option text");button("Lưu câu hỏi (chờ duyệt)").fire();return null;});
            await(()->!busy());click("Tiếp tục");
            await(()->!busy()&&labels().contains("Đã thêm 3"));
            fx(()->{check(button("Lưu bộ đề").isDisabled(),"UX11 new DRAFT cannot silently replace original");return null;});
            click("Kiểm tra & duyệt");click("Xác nhận duyệt phiên bản 3");await(()->!busy()&&labels().contains("Đã thêm 2"));
            fx(()->{check(labels().indexOf("Phiên bản 3")<labels().indexOf("Phiên bản 2"),"UX11 edited question retains original position");return null;});
            // Reproduce dirty editor survival on both source and step changes.
            click("Quay lại");await(()->!busy());click("Tạo thủ công");
            fx(()->{nodes(TextArea.class).getFirst().setText("Unsaved editor");button("Tiếp tục").fire();button("Quay lại").fire();check(nodes(TextArea.class).getFirst().getText().equals("Unsaved editor"),"UX16 unsaved editor retained");return null;});
            fx(()->{Platform.runLater(()->answerDialog(ButtonType.CANCEL));check(!builder.confirmLeave(),"UX19 stay");check(builder.hasUnsavedChanges(),"UX19 stay keeps state");Platform.runLater(()->answerDialog(ButtonType.OK));check(builder.confirmLeave(),"UX19 leave");return null;});
            // Verify assignment selection uses the saved server UUID, without a POST.
            TeacherWorkspaceController[] teacher=new TeacherWorkspaceController[1];
            fx(()->{builder.close();FXMLLoader loader=new FXMLLoader(QuizBuilderBehavior.class.getResource("/fxml/workspace.fxml"));root=loader.load();root.getStyleClass().add("theme-light");teacher[0]=loader.getController();stage.getScene().setRoot(root);teacher[0].setAssignmentQuizId(UUID.fromString(QUIZ));teacher[0].configure(api,()->{},Screen.ASSIGN,s->{});return null;});
            await(()->!busy()&&nodes(ComboBox.class).stream().anyMatch(c->"teacher-assignment-quiz".equals(c.getId())));
            fx(()->{ComboBox<?> quiz=nodes(ComboBox.class).stream().filter(c->"teacher-assignment-quiz".equals(c.getId())).findFirst().orElseThrow();check(((Quiz)quiz.getValue()).id().toString().equals(QUIZ),"UX18 preselection");teacher[0].close();return null;});
            check(failure.get()==null,"Unexpected request: "+failure.get());
            shellGuards(server.getAddress().getPort());
            pdfPreviewWorkflow(api);
            System.out.println("PASS QUIZ_WIZARD UX01-19 HTTP_FIXTURE: manual draft/approval, version edit, historical IDs/order, filters, unsaved editor, MCQ bounds, validation, ambiguous save, double-submit, list, assignment preselection, shell navigation/logout/session expiry guards");
        } finally {fx(()->{builder.close();stage.close();return null;});server.stop(0);}
    }
    private static void respond(HttpExchange x) throws java.io.IOException {
        String path=x.getRequestURI().getPath(),method=x.getRequestMethod(),out="[]";int status=200;
        String input=new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
        try {
            if((path.equals("/api/auth/login")||path.equals("/api/v2/auth/login")))out="{\"token\":\"fixture\",\"expiresAt\":\"2099-01-01T00:00:00Z\",\"user\":{\"id\":\""+BANK+"\",\"email\":\"teacher@fixture.invalid\",\"role\":\"TEACHER\"}}";
            else if(path.endsWith("/banks")){if(method.equals("POST")){bankExists=true;out=bank();}else out=bankExists?"["+bank()+"]":"[]";}
            else if(path.endsWith("/approve")){approved=true;out=path.contains(OTHER)?question(OTHER,3,"APPROVED"):question(wrongApproval?DRAFT:NEW,2,"APPROVED");}
            else if(path.endsWith("/versions")&&method.equals("POST")){check(input.contains("Edited version"),"UX11 edit payload");out=question(OTHER,3,"DRAFT");}
            else if(path.endsWith("/versions"))out="["+question(OLD,1,"APPROVED")+(saved?","+question(NEW,2,"APPROVED"):"")+"]";
            else if(path.endsWith("/questions")&&method.equals("POST")){questionAttempts.incrementAndGet();if(rejectQuestion){status=500;out="{}";}else{drafts.incrementAndGet();if(pdfMode){check(input.contains("\"sourceDocumentId\":\""+id(22)+"\"")&&input.contains("\"origin\":\"MANUAL\""),"PDF provenance in actual REST create");pdfQuestion.set(input);int n=pdfWrites.incrementAndGet();out=question(n==1?OTHER:NEW,2,"DRAFT").replace("Fixture question",input.contains("PDF source 2")?"Reviewed PDF source 2":"Reviewed PDF source 1");}else out=question(NEW,2,"DRAFT");}}
            else if(path.endsWith("/questions")){if(expireQuestions){status=401;out="{}";}else out="["+question(DRAFT,2,"DRAFT")+"]";}
            else if(path.endsWith("/quizzes")&&method.equals("POST")){posts.incrementAndGet();body=input;if(errorSave){status=500;out="{}";}else{saved=true;out=quiz();}}
            else if(path.equals("/api/v2/teacher/quizzes/"+QUIZ)&&method.equals("PUT")){updates.incrementAndGet();body=input;out=quiz();}
            else if(path.endsWith("/quizzes"))out=saved?"["+quiz()+"]":"[]";
            else if(path.equals("/api/catalog/subjects"))out="[{\"id\":\""+id(20)+"\",\"code\":\"CS\",\"name\":\"Fixture subject\"}]";
            else if(path.equals("/api/catalog/subjects/"+id(20)+"/topics"))out="[{\"id\":\""+id(21)+"\",\"subjectId\":\""+id(20)+"\",\"code\":\"ONE\",\"name\":\"Fixture chapter\"}]";
            else if(path.endsWith("/generation/availability"))out="{\"available\":false,\"reason\":\"Chưa nghiệm thu Gemini thật\"}";
            else if(path.equals("/api/v2/documents/upload")){check(x.getRequestHeaders().getFirst("Content-Type").startsWith("multipart/form-data"),"Actual multipart upload");out="{\"id\":\""+id(22)+"\",\"inputType\":\"PDF\",\"sizeBytes\":30,\"extractionStatus\":\"READY\",\"createdAt\":\"2026-11-30T00:00:00Z\"}";}
            else if(path.equals("/api/v2/teacher/import/pdf-preview")){previews.incrementAndGet();check(input.contains(id(22))&&input.contains(id(20)),"PDF preview owned document and subject");out="{\"sourceDocumentId\":\""+id(22)+"\",\"warnings\":[],\"questions\":[{\"sourceIndex\":1,\"stem\":\"Imported fixture question\",\"subjectId\":\""+id(20)+"\",\"difficulty\":\"MEDIUM\",\"warnings\":[\"Chưa nhận diện đáp án. Hãy xác nhận.\"],\"options\":[{\"text\":\"One\",\"correct\":false},{\"text\":\"Two\",\"correct\":false},{\"text\":\"Three\",\"correct\":false},{\"text\":\"Four\",\"correct\":false}]}]}";}
            else if(method.equals("GET")&&(path.equals("/api/classes")||path.endsWith("/assignments")))out="[]";
            else throw new AssertionError("Unexpected: "+method+" "+path);
            if(path.equals("/api/v2/teacher/import/pdf-preview")){String item=out.substring(out.indexOf("\"questions\":[")+13,out.length()-2);out=out.substring(0,out.length()-2)+","+item.replace("\"sourceIndex\":1","\"sourceIndex\":2").replace("Imported fixture question","Second imported fixture question")+"]}";}
        }catch(Throwable e){failure.set(e);status=500;out="{}";}
        byte[] bytes=out.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json");x.sendResponseHeaders(status,bytes.length);x.getResponseBody().write(bytes);x.close();
    }
    private static String id(int n){return new UUID(0,n).toString();}
    private static void pdfPreviewWorkflow(QuizApiClient api)throws Exception{
        pdfMode=true;int before=drafts.get();java.nio.file.Path file=java.nio.file.Files.createTempFile("quizai-native-fixture-",".pdf");
        // The native transport fixture does not parse this payload; real generated-PDF parsing is tested in server tests.
        java.nio.file.Files.writeString(file,"%PDF-transport-fixture-only");
        try{
            fx(()->{builder.close();FXMLLoader loader=new FXMLLoader(QuizBuilderBehavior.class.getResource("/fxml/quiz-builder.fxml"));root=loader.load();root.getStyleClass().add("theme-light");builder=loader.getController();stage.getScene().setRoot(root);builder.configure(api,()->{throw new AssertionError("Unexpected expiry");},assigned::set);return null;});
            await(()->!busy()&&has("+ Tạo bộ đề mới"));click("+ Tạo bộ đề mới");await(()->!busy());click("Nhập từ PDF");
            fx(()->{title().setText("Imported PDF quiz");builder.importPdf(file,UUID.fromString(id(20)));return null;});
            await(()->!busy()&&has("Lưu bộ đề"));
            check(previews.get()==1&&drafts.get()==before,"PDF preview automatically advances without question writes");
            await(()->nodes(ComboBox.class).stream().anyMatch(c->"Chương / chuyên đề *".equals(c.getPromptText())&&!c.getItems().isEmpty())&&!busy());
            fx(()->{nodes(ComboBox.class).stream().filter(c->"Chương / chuyên đề *".equals(c.getPromptText())).findFirst().orElseThrow().getSelectionModel().selectFirst();button("Áp dụng phân loại cho câu chưa lưu").fire();return null;});
            editPdf(2,"Reviewed PDF source 2",true);
            check(drafts.get()==before,"Editing local PDF review does not persist early");
            click("Quay lại");click("Trở lại câu hỏi");
            check(fx(()->labels().contains("Reviewed PDF source 2")),"Back preserves PDF edits and provenance");
            editPdf(1,"Reviewed PDF source 1",false);
            fx(()->{check(button("Lưu bộ đề").isDisabled(),"PDF review requires explicit approval");check(labels().indexOf("Reviewed PDF source 1")<labels().indexOf("Reviewed PDF source 2"),"Editing source 2 before 1 preserves source order");return null;});
            captureAtBothSizes("pdf-review");
            click("Duyệt tất cả câu hỏi hợp lệ");
            fx(()->{check(!button("Lưu bộ đề").isDisabled(),"Valid classified confirmed PDF questions can save without bank selection");return null;});
            click("Lưu bộ đề");await(()->!busy()&&pdfWrites.get()==2&&has("Về danh sách bộ đề"));
            check(pdfQuestion.get().contains("Reviewed PDF source 2"),"Sequential create follows original PDF order and carries source-document provenance");
            System.out.println("PASS PDF native HTTP_FIXTURE: upload, automatic review/no-write, missing answer validation, chapter classification, local editing, Back preservation, explicit approval, ordered save ACK and provenance");        }finally{pdfMode=false;java.nio.file.Files.deleteIfExists(file);}
    }
    private static void editPdf(int number,String stem,boolean validateMissingAnswer)throws Exception{
        fx(()->{Platform.runLater(()->{DialogPane pane=(DialogPane)Window.getWindows().stream().filter(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane).findFirst().orElseThrow().getScene().getRoot();
            List<RadioButton> radios=new ArrayList<>();walk(pane,RadioButton.class,radios,Collections.newSetFromMap(new IdentityHashMap<>()));
            if(validateMissingAnswer){check(radios.stream().noneMatch(RadioButton::isSelected),"No fabricated PDF answer");((Button)pane.lookupButton(ButtonType.OK)).fire();check(pane.getScene().getWindow().isShowing(),"Missing answer blocks local confirmation");}
            List<TextArea> areas=new ArrayList<>();walk(pane,TextArea.class,areas,Collections.newSetFromMap(new IdentityHashMap<>()));areas.getFirst().setText(stem);radios.getFirst().fire();((Button)pane.lookupButton(ButtonType.OK)).fire();
        });List<Button> actions=new ArrayList<>();walk(root.lookup("#ai-review-question-"+number),Button.class,actions,Collections.newSetFromMap(new IdentityHashMap<>()));actions.stream().filter(b->"Chỉnh sửa".equals(b.getText())).findFirst().orElseThrow().fire();return null;});
    }
    private static void shellGuards(int port)throws Exception{
        String previous=System.getProperty("quizai.api.base-url");System.setProperty("quizai.api.base-url","http://127.0.0.1:"+port);
        ShellController[] shell=new ShellController[1];
        try{
            fx(()->{FXMLLoader loader=new FXMLLoader(QuizBuilderBehavior.class.getResource("/fxml/shell.fxml"));root=loader.load();shell[0]=loader.getController();stage.getScene().setRoot(root);stage.setWidth(1280);stage.setHeight(800);field("Email của bạn").setText("teacher@fixture.invalid");field("Mật khẩu").setText("fixture-only");button("Đăng nhập").fire();return null;});
            await(()->root.lookup("#overview-dashboard")!=null);
            fx(()->{shell[0].navigate(Screen.BANK);return null;});await(()->!busy()&&has("+ Thêm câu hỏi"));
            captureAtBothSizes("bank");
            fx(()->{nodes(ToggleButton.class).stream().filter(b->b.getText().equals("Chưa phân loại")).findFirst().orElseThrow().fire();return null;});
            fx(()->{
                @SuppressWarnings("unchecked") ListView<com.quizai.common.api.ApiModels.Question> rows=(ListView<com.quizai.common.api.ApiModels.Question>)root.lookup("#bank-browse-results");
                check(rows.getItems().size()==1&&!has("Sửa")&&!has("Kiểm tra & duyệt"),"TASK008 null classification remains reachable without mutation controls");
                TextField search=(TextField)root.lookup("#bank-search");search.setText("absent");check(rows.getItems().isEmpty(),"Browse search intersects current filters");search.clear();
                ((ToggleButton)root.lookup("#bank-difficulty-HARD")).fire();check(rows.getItems().isEmpty(),"Difficulty filters unclassified scope");
                ((ToggleButton)root.lookup("#bank-difficulty-ALL")).fire();check(rows.getItems().size()==1,"All difficulty restores current scope");return null;
            });
            captureAtBothSizes("bank-questions");
            fx(()->{check(nodes(TextArea.class).isEmpty()&&nodes(RadioButton.class).isEmpty()&&has("+ Thêm câu hỏi"),"TASK008 shell bank is browse-only with no mutation controls");shell[0].navigate(Screen.QUIZZES);return null;});
            await(()->!busy()&&has("+ Tạo bộ đề mới"));captureAtBothSizes("quizzes");
            click("+ Tạo bộ đề mới");await(()->!busy()&&has("Tạo thủ công"));click("Tạo thủ công");click("Từ ngân hàng");await(()->!busy());
            fx(()->{stage.setWidth(1280);stage.setHeight(800);return null;});
            await(()->stage.getScene().getWidth()>1200);
            fx(()->{title().setText("Unsaved shell fixture");snapshot("wizard-1280.png");stage.setWidth(1024);stage.setHeight(720);return null;});
            await(()->stage.getScene().getWidth()<1100);
            fx(()->{snapshot("wizard-1024.png");Button next=button("Tiếp tục");var bounds=next.localToScene(next.getBoundsInLocal());check(bounds.getMaxX()<=stage.getScene().getWidth()&&bounds.getMaxY()<=stage.getScene().getHeight(),"UX20 fixed primary action fits small window");return null;});
            fx(()->{Platform.runLater(()->answerDialog(ButtonType.CANCEL));shell[0].navigate(Screen.CLASSES);check(title().getText().equals("Unsaved shell fixture"),"UX19 navigation cancel keeps controller");Platform.runLater(()->answerDialog(ButtonType.CANCEL));button("Đăng xuất").fire();check(has("Tiếp tục"),"UX19 logout cancelled");return null;});
            expireQuestions=true;
            fx(()->{new AnimationTimer(){public void handle(long now){if(Window.getWindows().stream().anyMatch(w->w.isShowing()&&w.getScene().getRoot() instanceof DialogPane)){stop();answerDialog(ButtonType.CANCEL);}}}.start();button("Thử tải lại câu hỏi").fire();return null;});
            await(()->!busy()&&labels().contains("Phiên đăng nhập đã hết hạn"));
            fx(()->{check(title().getText().equals("Unsaved shell fixture"),"401 preserves dirty input after cancel");Platform.runLater(()->answerDialog(ButtonType.OK));button("Đăng xuất").fire();check(has("Đăng nhập"),"UX19 logout accepted");return null;});
        }finally{expireQuestions=false;if(previous==null)System.clearProperty("quizai.api.base-url");else System.setProperty("quizai.api.base-url",previous);}
    }
    private static void snapshot(String name)throws Exception{
        root.applyCss();root.layout();var image=stage.getScene().snapshot(null);
        java.awt.image.BufferedImage png=new java.awt.image.BufferedImage((int)image.getWidth(),(int)image.getHeight(),java.awt.image.BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));
        java.nio.file.Path folder=java.nio.file.Path.of("build","task008-evidence");java.nio.file.Files.createDirectories(folder);javax.imageio.ImageIO.write(png,"png",folder.resolve(name).toFile());
        check(stage.isShowing(),"Native stage showing at capture");
    }
    private static void captureAtBothSizes(String prefix)throws Exception{
        fx(()->{stage.setWidth(1280);stage.setHeight(800);return null;});await(()->stage.getScene().getWidth()>1200);
        fx(()->{snapshot(prefix+"-1280.png");stage.setWidth(1024);stage.setHeight(720);return null;});await(()->stage.getScene().getWidth()<1100);
        fx(()->{snapshot(prefix+"-1024.png");Button main=button(prefix.startsWith("bank")?"+ Thêm câu hỏi":prefix.equals("pdf-review")?"Lưu bộ đề":"+ Tạo bộ đề mới");var b=main.localToScene(main.getBoundsInLocal());check(b.getMinX()>=0&&b.getMaxX()<=stage.getScene().getWidth()&&b.getMaxY()<=stage.getScene().getHeight(),"Primary action visible in small shell: "+prefix);return null;});
    }
    private static void selectCatalog() throws Exception {
        fx(()->{nodes(ComboBox.class).stream().filter(c->"Môn học *".equals(c.getPromptText())).findFirst().orElseThrow().getSelectionModel().selectFirst();return null;});
        await(()->!busy());
        fx(()->{ComboBox<?> subject=nodes(ComboBox.class).stream().filter(c->"Môn học *".equals(c.getPromptText())).findFirst().orElseThrow();ComboBox<?> topic=nodes(ComboBox.class).stream().filter(c->"Chương / chuyên đề *".equals(c.getPromptText())).findFirst().orElseThrow();check(subject.getValue()!=null,"Catalog subject loaded for editor");check(!topic.getItems().isEmpty(),"Catalog topics loaded for editor");topic.getSelectionModel().selectFirst();check(topic.getValue()!=null,"Catalog topic selected for editor");return null;});
    }
    private static void answerDialog(ButtonType choice){for(Window w:List.copyOf(Window.getWindows()))if(w.isShowing()&&w.getScene().getRoot() instanceof DialogPane pane)((Button)pane.lookupButton(choice)).fire();}
    private static String bank(){return "{\"id\":\""+BANK+"\",\"name\":\"Fixture bank\"}";}
    private static String quiz(){return "{\"id\":\""+QUIZ+"\",\"title\":\"Fixture quiz\",\"status\":\"READY\",\"questionVersionIds\":[\""+OLD+"\",\""+NEW+"\"]}";}
    private static String question(String version,int number,String status){return "{\"questionId\":\""+QUESTION+"\",\"versionId\":\""+version+"\",\"bankId\":\""+BANK+"\",\"versionNo\":"+number+",\"stem\":\"Fixture question\",\"difficulty\":\"MEDIUM\",\"approvalStatus\":\""+status+"\",\"origin\":\"MANUAL\",\"options\":[{\"id\":\""+OLD+"\",\"position\":1,\"text\":\"First\",\"correct\":true},{\"id\":\""+NEW+"\",\"position\":2,\"text\":\"Second\",\"correct\":false}]}";}
    private static <T>T fx(Callable<T> action)throws Exception{FutureTask<T> f=new FutureTask<>(action);Platform.runLater(f);return f.get(8,TimeUnit.SECONDS);}
    private static void await(BooleanSupplier condition)throws Exception{CompletableFuture<Void> done=new CompletableFuture<>();long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);fx(()->{new AnimationTimer(){public void handle(long n){try{if(condition.getAsBoolean()){stop();done.complete(null);}else if(System.nanoTime()>end){stop();done.completeExceptionally(new AssertionError("Timeout: "+labels()));}}catch(Throwable e){stop();done.completeExceptionally(e);}}}.start();return null;});done.get(9,TimeUnit.SECONDS);}
    private static void click(String name)throws Exception{fx(()->{if(List.of("Tạo thủ công","Nhập từ PDF","Tạo bằng AI").contains(name)&&!has(name)){if(name.equals("Tạo thủ công")&&root.lookup("#quiz-manual-grid")!=null)return null;button("Quay lại phương thức").fire();}Button b=button(name);check(!b.isDisabled(),"Disabled: "+name);b.fire();return null;});}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static boolean busy(){return nodes(ProgressIndicator.class).stream().filter(p->!(p instanceof ProgressBar)).anyMatch(Node::isVisible);}
    private static boolean has(String s){return nodes(Button.class).stream().anyMatch(b->s.equals(b.getText()));}
    private static Button removeOption(){return nodes(Button.class).stream().filter(b->"quiz-remove-option".equals(b.getId())).findFirst().orElseThrow();}
    private static Button button(String s){return nodes(Button.class).stream().filter(b->s.equals(b.getText())).findFirst().orElseThrow(()->new AssertionError("Missing: "+s));}
    private static Button byId(String id){return nodes(Button.class).stream().filter(b->id.equals(b.getId())).findFirst().orElseThrow();}
    private static TextField title(){return field("Tên bộ đề");}
    private static TextField field(String s){return nodes(TextField.class).stream().filter(t->s.equals(t.getPromptText())).findFirst().orElseThrow();}
    private static String labels(){return nodes(Label.class).stream().map(Label::getText).reduce("",(a,b)->a+"\n"+b);}
    private static <T extends Node>List<T> nodes(Class<T> type){List<T> result=new ArrayList<>();walk(root,type,result,Collections.newSetFromMap(new IdentityHashMap<>()));return result;}
    private static <T extends Node>void walk(Node n,Class<T> type,List<T> result,Set<Node> seen){if(n==null||!seen.add(n))return;if(type.isInstance(n))result.add(type.cast(n));if(n instanceof ScrollPane s)walk(s.getContent(),type,result,seen);if(n instanceof TitledPane t)walk(t.getContent(),type,result,seen);if(n instanceof Parent p)for(Node c:p.getChildrenUnmodifiable())walk(c,type,result,seen);}
}
