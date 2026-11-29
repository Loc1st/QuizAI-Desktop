package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import java.util.*;
import java.util.regex.*;
import static com.quizai.server.v2.ai.TeacherAuthoringDtos.*;

/** Conservative deterministic parsing of numbered text MCQs. No generation or answer guessing. */
final class PdfQuizParser {
    private static final Pattern QUESTION=Pattern.compile("(?iu)^(?:(?:câu|question)\\s*(\\d{1,4})\\s*[.:)–-]?|([0-9]{1,4})[.)])\\s*(.*)$");
    private static final Pattern OPTION=Pattern.compile("(?:^|\\s)([A-J])[.)]\\s+");
    private static final Pattern KEY_HEADER=Pattern.compile("(?iu)^(?:đáp\\s*án|dap\\s*an|answer\\s*key|answers?)(?=\\s|[:：-]|$)\\s*[:：-]?\\s*(.*)$");
    private static final Pattern KEY=Pattern.compile("(?i)(?<![0-9])([0-9]{1,4})\\s*[.):-]?\\s*([A-J])(?![a-z])");
    private PdfQuizParser() { }

    static Preview parse(String text, UUID documentId, UUID subjectId) {
        if(text==null || text.isBlank())throw new ApiException(400,"Không có văn bản để nhập. PDF scan cần nhập thủ công; MVP không có OCR.");
        if(text.length()>DocumentExtractor.MAX_TEXT_CHARS)throw new ApiException(413,"PDF text exceeds preview limit");
        List<Draft> drafts=new ArrayList<>();Map<Integer,Set<String>> keys=new HashMap<>();
        List<String> warnings=new ArrayList<>(List.of("Chỉ hỗ trợ câu đánh số và lựa chọn A.–J. hoặc A)–J). Kiểm tra lại toàn bộ nội dung và xác nhận đáp án trước khi lưu; không hỗ trợ OCR."));
        Draft current=null;boolean keySection=false;StringBuilder keyText=new StringBuilder();
        int unparsed=0;
        for(String raw:text.replace("\r\n","\n").replace('\r','\n').split("\n")){
            String line=raw.strip();if(line.isEmpty())continue;
            Matcher header=KEY_HEADER.matcher(line);
            if(header.matches()){
                String answer=header.group(1).strip();
                if(current!=null && answer.matches("(?i)[A-J]"))keys.computeIfAbsent(current.number,k->new HashSet<>()).add(answer.toUpperCase(Locale.ROOT));
                else if(answer.isEmpty()||KEY.matcher(answer).find()){keySection=true;keyText.append(answer).append('\n');}
                else if(current!=null)current.warnings.add("Dòng đáp án chưa được nhận diện chắc chắn; hãy đối chiếu nguồn: "+line);
                else warnings.add("Chưa nhận diện được dòng khóa đáp án: "+line);
                continue;
            }
            Matcher question=QUESTION.matcher(line);
            // A key heading is not terminal: later explicit questions must remain reviewable.
            // Bare numbered one-letter entries remain key data rather than invented questions.
            if(keySection&&question.matches()&&(question.group(1)!=null||
                    (!question.group(3).isBlank()&&!question.group(3).matches("(?i)[A-J](?:[\\s,;]+[0-9]+\\s*[.):\\-]?\\s*[A-J])*[.,;]?")))){
                keySection=false;
                warnings.add("Có câu hỏi sau phần khóa đáp án; đã tiếp tục đọc câu hỏi và cần đối chiếu bố cục nguồn.");
            }
            if(keySection){keyText.append(line).append('\n');continue;}
            if(question.matches()){
                if(drafts.size()>=200)throw new ApiException(413,"PDF contains more than 200 questions; split the file before preview");
                int number=Integer.parseInt(question.group(1)==null?question.group(2):question.group(1));
                current=new Draft(number);drafts.add(current);current.append(question.group(3));continue;
            }
            if(current!=null)current.append(line);else unparsed++;
        }
        Matcher key=KEY.matcher(keyText);
        while(key.find())keys.computeIfAbsent(Integer.parseInt(key.group(1)),k->new HashSet<>()).add(key.group(2).toUpperCase(Locale.ROOT));
        if(drafts.isEmpty())throw new ApiException(400,"Không nhận diện được câu hỏi. Dùng PDF văn bản có câu đánh số và lựa chọn A–D, hoặc nhập thủ công.");
        if(unparsed>0)warnings.add("Có "+unparsed+" dòng trước câu đầu không được xem là câu hỏi; đối chiếu với tài liệu nguồn.");
        Map<Integer,Long> counts=new HashMap<>();for(Draft d:drafts)counts.merge(d.number,1L,Long::sum);
        for(Integer number:keys.keySet())if(!counts.containsKey(number))warnings.add("Khóa đáp án có số câu không nhận diện được: "+number+".");
        List<PreviewQuestion> questions=new ArrayList<>();
        for(Draft draft:drafts){
            List<String> issues=new ArrayList<>(draft.warnings);Set<String> answers=keys.getOrDefault(draft.number,Set.of());
            boolean uniqueNumber=counts.get(draft.number)==1;
            if(!uniqueNumber)issues.add("Số câu bị trùng; chưa chọn đáp án.");
            if(answers.isEmpty())issues.add("Chưa có khóa đáp án rõ ràng. Hãy chọn một đáp án.");
            else if(answers.size()!=1)issues.add("Khóa đáp án mâu thuẫn. Hãy đối chiếu và chọn lại.");
            if(draft.options.size()<2 || draft.options.size()>10)issues.add("Câu cần từ 2 đến 10 lựa chọn; nội dung nguồn được giữ để sửa.");
            if(draft.stem.toString().isBlank())issues.add("Nội dung câu hỏi chưa nhận diện được.");
            if(draft.stem.indexOf("�")>=0 || draft.options.stream().anyMatch(o->o.text.indexOf("�")>=0))issues.add("Có ký tự không đọc được; kiểm tra công thức hoặc sửa từ PDF nguồn.");
            Set<String> letters=new HashSet<>();boolean duplicateLabels=draft.options.stream().anyMatch(o->!letters.add(o.letter));
            if(duplicateLabels)issues.add("Nhãn lựa chọn bị trùng; hãy kiểm tra bố cục nguồn.");
            boolean answerValid=answers.size()==1&&uniqueNumber&&!duplicateLabels&&letters.contains(answers.iterator().next());
            if(answers.size()==1&&!letters.contains(answers.iterator().next()))issues.add("Đáp án trong khóa không có lựa chọn tương ứng.");
            List<PreviewOption> options=draft.options.stream().map(o->new PreviewOption(o.text.toString().strip(),answerValid&&answers.contains(o.letter))).toList();
            questions.add(new PreviewQuestion(draft.number,draft.stem.toString().strip(),options,subjectId,null,"MEDIUM",List.copyOf(issues)));
        }
        return new Preview(documentId,List.copyOf(questions),List.copyOf(warnings));
    }
    private static final class Draft {
        final int number;final StringBuilder stem=new StringBuilder();final List<Choice> options=new ArrayList<>();final List<String> warnings=new ArrayList<>();
        Draft(int number){this.number=number;}
        void append(String line){
            Matcher option=OPTION.matcher(line);int previous=0;Choice active=options.isEmpty()?null:options.getLast();
            while(option.find()){
                appendText(active==null?stem:active.text,line.substring(previous,option.start()));
                active=new Choice(option.group(1));options.add(active);previous=option.end();
            }
            appendText(active==null?stem:active.text,line.substring(previous));
        }
    }
    private static final class Choice { final String letter;final StringBuilder text=new StringBuilder();Choice(String letter){this.letter=letter;} }
    private static void appendText(StringBuilder target,String value){if(value.isBlank())return;if(!target.isEmpty())target.append('\n');target.append(value.strip());}
}
