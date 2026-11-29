package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PdfQuizParserTest {
    private final UUID subject=UUID.randomUUID(), document=UUID.randomUUID();
    @Test void parsesAnActualGeneratedPdfWithEndOfFileAnswerKeyInSourceOrder() throws Exception {
        String input="Question 1. What is two plus two?\nA. Three\nB. Four\nC. Five\nD. Six\nQuestion 2. Select a vowel.\nA. a B. b C. c D. d\nQuestion 3. Select a colour.\nA. Red\nB. Book\nC. Chair\nD. Table\nAnswer key: 1-B, 2-A, 3-A";
        String extracted=new DocumentExtractor().extract("PDF",pdf(input));
        var result=PdfQuizParser.parse(extracted,document,subject);
        assertEquals(document,result.sourceDocumentId());assertEquals(3,result.questions().size());
        assertEquals("What is two plus two?",result.questions().getFirst().stem());
        assertEquals("Four",result.questions().getFirst().options().get(1).text());
        assertTrue(result.questions().getFirst().options().get(1).correct());
        assertEquals(4,result.questions().get(1).options().size());
        assertTrue(result.questions().get(2).options().getFirst().correct());
        assertEquals(subject,result.questions().getFirst().subjectId());
        assertNull(result.questions().getFirst().topicId());
    }
    @Test void missingOrConflictingKeysLeaveEveryAnswerUnselectedAndKeepIncompleteQuestions() {
        var result=PdfQuizParser.parse("Câu 1: Nội dung gốc\nA. Một\nB. Hai\nCâu 2: Câu thiếu\nA. Giữ nguyên\nĐáp án: 1-A, 1-B",document,subject);
        assertEquals(2,result.questions().size());
        assertTrue(result.questions().stream().flatMap(q->q.options().stream()).noneMatch(TeacherAuthoringDtos.PreviewOption::correct));
        assertFalse(result.questions().getFirst().warnings().isEmpty());
        assertEquals(1,result.questions().get(1).options().size());assertFalse(result.questions().get(1).warnings().isEmpty());
    }
    @Test void wrappedTextAndOptionsAreRetainedAndUnknownFormulaGlyphIsFlagged() {
        var result=PdfQuizParser.parse("1. Source formula �\nsecond line\nA) first line\nwrapped option\nB) second\n2. Another question\nA) a\nB) b",document,subject);
        assertEquals("Source formula �\nsecond line",result.questions().getFirst().stem());
        assertEquals("first line\nwrapped option",result.questions().getFirst().options().getFirst().text());
        assertFalse(result.questions().getFirst().warnings().isEmpty());
    }
    @Test void unsupportedLayoutFailsExplicitlyInsteadOfInventingQuestions() {
        assertEquals(400,assertThrows(ApiException.class,()->PdfQuizParser.parse("An essay without numbered multiple choice questions",document,subject)).status());
    }
    @Test void punctuatedOrAnnotatedInlineAnswersNeverConsumeLaterQuestions(){
        for(String answer:java.util.List.of("Đáp án: A.","Answer: A (explanation)")){
            var result=PdfQuizParser.parse("Câu 1: First source question\nA. First\nB. Second\n"+answer+"\nCâu 2: Second source question\nA. Third\nB. Fourth",document,subject);
            assertEquals(2,result.questions().size(),"An uncertain inline answer must not hide later source questions");
            assertEquals("Second source question",result.questions().get(1).stem());
            assertTrue(result.questions().getFirst().options().stream().noneMatch(TeacherAuthoringDtos.PreviewOption::correct));
            assertFalse(result.questions().getFirst().warnings().isEmpty());
        }
    }
    private static byte[] pdf(String text) throws Exception {
        try(var pdf=new PDDocument()){
            var page=new PDPage();pdf.addPage(page);
            try(var stream=new PDPageContentStream(pdf,page)){
                stream.beginText();stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),11);stream.setLeading(17);stream.newLineAtOffset(40,740);
                for(String line:text.split("\n")){stream.showText(line);stream.newLine();}stream.endText();
            }
            var out=new ByteArrayOutputStream();pdf.save(out);return out.toByteArray();
        }
    }
}
