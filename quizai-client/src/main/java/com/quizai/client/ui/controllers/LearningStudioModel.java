package com.quizai.client.ui.controllers;
import com.quizai.common.api.ApiException;
import com.quizai.common.api.StudyModels.Document;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
public final class LearningStudioModel {
    private LearningStudioModel(){}
    public static boolean ready(Document d) {
        return d!=null&&"READY".equals(d.extractionStatus());
    }
    public static boolean tutor(Document d) {
        return ready(d)&&"PDF".equals(d.inputType());
    }
    public static String name(Document d) {
        return d.fileName()==null?"Văn bản · "+date(d.createdAt()):d.fileName();
    }
    public static String date(java.time.Instant t) {
        return t==null?"Chưa có thời điểm":DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault()).format(t);
    }
    public static String type(String s) {
        return "PASTED_TEXT".equals(s)?"Văn bản":s;
    }
    public static String size(long n) {
        return n<1024?n+" B":n<1024*1024?String.format(Locale.ROOT,"%.1f KiB",n/1024.0):String.format(Locale.ROOT,"%.1f MiB",n/1048576.0);
    }
    public static String state(Document d) {
        return ready(d)?"Sẵn sàng":"FAILED".equals(d.extractionStatus())?"Trích xuất không thành công":"Trạng thái chưa hỗ trợ";
    }
    public static String color(String t) {
        return switch(t) {
            case "PDF"->"#B42332";
            case "DOCX"->"#3974D6";
            case "TXT"->"#237A35";
            default->"#7047EB";
        };
    }
    public static String tint(String t) {
        return switch(t) {
            case "PDF"->"#FCE5E7";
            case "DOCX"->"#E4EEFF";
            case "TXT"->"#E6F5E8";
            default->"#EDE7FF";
        };
    }
    public static String pasteError(String title,String text) {
        if(title.isBlank()||title.length()>200)return "Nhập tên tài liệu từ 1 đến 200 ký tự.";
        if(text.isBlank()||text.length()>100000)return "Nhập nội dung từ 1 đến 100.000 ký tự. Nội dung vượt giới hạn sẽ không được cắt tự động.";
        return null;
    }
    public static String fileError(String name,long size) {
        if(size<=0||size>5L*1024*1024)return "Chọn tệp không rỗng, tối đa 5 MiB.";
        if(name.length()>200||!name.toLowerCase(Locale.ROOT).matches(".*\\.(pdf|docx|txt)$"))return "Chỉ hỗ trợ PDF, DOCX, TXT; tên tệp tối đa 200 ký tự.";
        return null;
    }
    public static String generateError(Document d,String title,int n) {
        if(!ready(d))return "Chọn tài liệu sẵn sàng để tạo bộ đề.";
        if(title.isBlank()||title.length()>200)return "Tên bộ đề cần từ 1 đến 200 ký tự.";
        return n<1||n>20?"Số câu phải từ 1 đến 20.":null;
    }
    public static String messageError(String text) {
        return text.isBlank()||text.length()>4000?"Tin nhắn cần từ 1 đến 4.000 ký tự.":null;
    }
    public static Throwable cause(Throwable e) {
        while(e.getCause()!=null)e=e.getCause();
        return e;
    }
    public static int status(Throwable e) {
        return cause(e) instanceof ApiException a?a.status():0;
    }
    public static boolean unknown(Throwable e) {
        int s=status(e);
        return s==0||s==408||s>=500;
    }
    public static String error(Throwable e) {
        String publicMessage=cause(e) instanceof ApiException a?a.getMessage():null;
        boolean aiMessage=publicMessage!=null&&(publicMessage.startsWith("AI ")||publicMessage.startsWith("Gemini "));
        return switch(status(e)) {
            case 400->"Máy chủ từ chối dữ liệu. Kiểm tra nội dung, định dạng và ngữ cảnh đã chọn.";
            case 422->aiMessage?publicMessage:"AI từ chối nội dung hoặc định dạng không hợp lệ. Kiểm tra yêu cầu trước khi thử lại.";
            case 403,404->"Nguồn không còn khả dụng hoặc bạn không có quyền truy cập. Hãy làm mới.";
            case 409->"Ngữ cảnh đã thay đổi hoặc thao tác đang bị giới hạn. Đọc lại trạng thái; AI không được dùng khi đang làm bài kiểm tra được giao.";
            case 413->"Dữ liệu vượt giới hạn. Kiểm tra dung lượng, số trang PDF và độ dài nội dung.";
            case 429->aiMessage?publicMessage:"AI đang bận hoặc đã hết hạn mức. Chờ một lúc trước khi thử lại.";
            case 503,504->aiMessage?publicMessage:"AI hoặc máy chủ chưa sẵn sàng. Đối chiếu kết quả trước khi thử lại.";
            default->"AI hoặc máy chủ chưa sẵn sàng. Nếu yêu cầu đã gửi, cần đối chiếu kết quả trước khi thử lại.";
        };
    }
}
