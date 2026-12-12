package com.quizai.client.ui;
import com.quizai.client.ui.controllers.LearningStudioModel;
import com.quizai.common.api.StudyModels.Document;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class LearningStudioModelTest {
    @org.junit.jupiter.api.Test void aiConfigurationAndSafetyMessagesStaySpecificWithoutChangingUnknownWritePolicy(){
        var missing=new com.quizai.common.api.ApiException(503,"AI chưa cấu hình key và model trên máy chủ.");
        org.junit.jupiter.api.Assertions.assertEquals(missing.getMessage(),com.quizai.client.ui.controllers.LearningStudioModel.error(missing));
        org.junit.jupiter.api.Assertions.assertTrue(com.quizai.client.ui.controllers.LearningStudioModel.unknown(missing));
        var blocked=new com.quizai.common.api.ApiException(422,"AI từ chối nội dung theo chính sách an toàn.");
        org.junit.jupiter.api.Assertions.assertEquals(blocked.getMessage(),com.quizai.client.ui.controllers.LearningStudioModel.error(blocked));
        org.junit.jupiter.api.Assertions.assertFalse(com.quizai.client.ui.controllers.LearningStudioModel.unknown(blocked));
    }
    @Test void pdfTutorRequiresPdfAndReady() {
        assertTrue(LearningStudioModel.tutor(doc("PDF","READY")));
        assertFalse(LearningStudioModel.tutor(doc("DOCX","READY")));
        assertFalse(LearningStudioModel.tutor(doc("PDF","FAILED")));
    }
    @Test void boundariesNeverSilentlyTruncate() {
        assertNull(LearningStudioModel.pasteError("a".repeat(200),"b".repeat(100000)));
        assertNotNull(LearningStudioModel.pasteError("a".repeat(201),"x"));
        assertNotNull(LearningStudioModel.pasteError("title","b".repeat(100001)));
        assertNotNull(LearningStudioModel.pasteError("title"," "));
        assertNull(LearningStudioModel.messageError("a".repeat(4000)));
        assertNotNull(LearningStudioModel.messageError("a".repeat(4001)));
        assertNotNull(LearningStudioModel.messageError(" "));
    }
    @Test void fileLimitIsMebibytesAndAllowedExtensionsOnly() {
        assertNull(LearningStudioModel.fileError("a.PDF",5L*1024*1024));
        assertNull(LearningStudioModel.fileError("a.docx",1));
        assertNull(LearningStudioModel.fileError("a.txt",1));
        assertNotNull(LearningStudioModel.fileError("a.pdf",0));
        assertNotNull(LearningStudioModel.fileError("a.pdf",5L*1024*1024+1));
        assertNotNull(LearningStudioModel.fileError("a.exe",12));
    }
    @Test void generatedFormNeedsExactReadySourceAndValidCount() {
        assertNull(LearningStudioModel.generateError(doc("TXT","READY"),"Quiz",1));
        assertNull(LearningStudioModel.generateError(doc("TXT","READY"),"Quiz",20));
        assertNotNull(LearningStudioModel.generateError(null,"Quiz",5));
        assertNotNull(LearningStudioModel.generateError(doc("PDF","FAILED"),"Quiz",5));
        assertNotNull(LearningStudioModel.generateError(doc("PDF","READY"),"Quiz",21));
    }
    Document doc(String type,String state) {
        return new Document(UUID.randomUUID(),type,"Example",null,10,state,Instant.EPOCH);
    }
}
