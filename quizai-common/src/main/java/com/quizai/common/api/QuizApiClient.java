package com.quizai.common.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizai.common.api.ApiModels.ClassView;
import com.quizai.common.api.ApiModels.Member;
import com.quizai.common.api.ApiModels.User;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Asynchronous desktop transport. Credentials and session tokens remain in memory only. */
public final class QuizApiClient {
    private final URI baseUri;
    private final String expectedRole;
    private final String deviceSessionId = UUID.randomUUID().toString();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final ObjectMapper json = new ObjectMapper();
    private final AtomicLong generation = new AtomicLong();
    private volatile Session session;
    private volatile boolean v2Auth;

    private static final class Session {
        private final String token;
        private final Instant expiresAt;
        private volatile User user;
        private final Map<UUID, String> joinCodes = new ConcurrentHashMap<>();
        private volatile ServerDate serverDate;
        private Session(String token, Instant expiresAt, User user) {
            this.token = token;
            this.expiresAt = expiresAt;
            this.user = user;
        }
    }

    public QuizApiClient(URI baseUri, String expectedRole) {
        this.baseUri = validateBaseUri(baseUri);
        if (!List.of("STUDENT", "TEACHER").contains(expectedRole)) throw new IllegalArgumentException("Unsupported role");
        this.expectedRole = expectedRole;
    }

    public static QuizApiClient configured(String role) {
        String configured=System.getProperty("quizai.api.base-url");
        if(configured==null||configured.isBlank())configured=System.getenv("QUIZAI_API_BASE_URL");
        if(configured==null||configured.isBlank())configured="http://127.0.0.1:8080";
        return new QuizApiClient(URI.create(configured), role);
    }

    private static URI validateBaseUri(URI uri) {
        Objects.requireNonNull(uri, "API base URI");
        String host = uri.getHost();
        if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                || !(uri.getPath().isEmpty() || uri.getPath().equals("/"))) {
            throw new IllegalArgumentException("API URL must be an origin without credentials, query, or path");
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        boolean loopback = host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")
                || host.equals("[::1]") || host.equals("::1");
        if (!scheme.equals("https") && !(scheme.equals("http") && loopback)) {
            throw new IllegalArgumentException("HTTPS is required outside localhost");
        }
        return uri.resolve("/");
    }

    public CompletableFuture<User> register(String name,String username,String email,String phone,String password){return request("POST","/api/v2/auth/register",Map.of("displayName",name,"username",username,"email",email,"phone",phone,"password",password,"role",expectedRole),null).thenApply(this::user);}
    public CompletableFuture<User> profile(){Session owner=session;return authenticated("GET","/api/v2/account/profile",null).thenApply(n->profileAck(owner,n));}
    private synchronized User profileAck(Session owner,JsonNode n){User u=user(n);if(owner!=null&&session==owner&&u.id().equals(owner.user.id())&&u.role().equals(owner.user.role())&&(owner.user.updatedAt()==null||u.updatedAt()!=null&&!u.updatedAt().isBefore(owner.user.updatedAt())))owner.user=u;return u;}
    public CompletableFuture<User> updateProfile(Map<String,Object> fields,Instant expected,String password){if(!java.util.Set.of("displayName","username","email","phone").containsAll(fields.keySet()))throw new IllegalArgumentException("Unsupported profile fields");var body=new java.util.HashMap<String,Object>(fields);body.put("expectedUpdatedAt",expected==null?null:expected.toString());if(password!=null)body.put("currentPassword",password);Session owner=session;return authenticated("PATCH","/api/v2/account/profile",body).thenApply(n->profileAck(owner,n));}
    public CompletableFuture<Void> changePassword(String current,String next){Session owner=session;return authenticated("POST","/api/v2/account/password",Map.of("currentPassword",current,"newPassword",next)).thenAccept(n->{synchronized(this){if(session==owner)clearSession();}});}
    public User currentUser() {
        Session value = session;
        if (value != null && !value.expiresAt.isAfter(Instant.now())) {
            clearIfCurrent(value.token);
            return null;
        }
        return value == null ? null : value.user;
    }

    private record ServerDate(Instant value,long received) { }
    /** Presentation reference only, from a successful response in this session; not deadline authority. */
    public synchronized Optional<Instant> estimatedServerTime() {
        Session owner=session;
        if(owner==null||currentUser()==null)return Optional.empty();
        ServerDate reference=owner.serverDate;
        if(reference==null)return Optional.empty();
        long age=System.nanoTime()-reference.received();
        return age<0||age>Duration.ofMinutes(5).toNanos()?Optional.empty():Optional.of(reference.value().plusNanos(age));
    }

    /** Authenticated V2 business transport sharing this in-memory session. */
    public V2ApiClient v2() { return new V2ApiClient(this); }
    public StudyApiClient study() { return new StudyApiClient(this); }

    public CompletableFuture<User> register(String email, String password) {
        return request("POST", "/api/auth/register", Map.of("email", email, "password", password, "role", expectedRole), null)
                .thenApply(this::user);
    }

    public synchronized CompletableFuture<User> login(String email, String password) { return loginAt(email,password,false); }
    public synchronized CompletableFuture<User> loginV2(String identifier,String password){return loginAt(identifier,password,true);}
    private synchronized CompletableFuture<User> loginAt(String email,String password,boolean v2) {
        long attempt = generation.incrementAndGet();
        clearSession();
        return request("POST", v2?"/api/v2/auth/login":"/api/auth/login", Map.of(v2?"identifier":"email", email, "password", password,
                "deviceSessionId", deviceSessionId), null).thenCompose(node -> {
            String token = requiredText(node, "token");
            User user = user(node.path("user"));
            Instant expiry = Instant.parse(requiredText(node, "expiresAt"));
            synchronized(this){
                if(expectedRole.equals(user.role())&&generation.get()==attempt){v2Auth=v2;session=new Session(token,expiry,user);return CompletableFuture.completedFuture(user);}
            }
            {
                return request("POST",v2?"/api/v2/auth/logout":"/api/auth/logout",null,token).handle((ignored, error) -> {
                    throw new ApiException(403, "Tài khoản không thuộc ứng dụng này. Hãy dùng QuizAI "
                            + (expectedRole.equals("STUDENT") ? "Client cho sinh viên." : "Admin cho giảng viên."));
                });
            }
        });
    }

    public CompletableFuture<User> verifySession() {
        return authenticated("GET", v2Auth?"/api/v2/auth/session":"/api/auth/session", null).thenApply(node -> user(node.path("user")));
    }

    public synchronized CompletableFuture<Void> logout() {
        generation.incrementAndGet();
        Session previous = session;
        clearSession();
        return previous == null ? CompletableFuture.completedFuture(null) : revoke(previous.token);
    }

    private CompletableFuture<Void> revoke(String token) {
        return request("POST", v2Auth?"/api/v2/auth/logout":"/api/auth/logout", null, token).thenApply(ignored -> null);
    }

    public CompletableFuture<List<ClassView>> listClasses() {
        Session owner = session;
        return authenticated("GET", expectedRole.equals("TEACHER") ? "/api/classes" : "/api/classes/joined", null)
                .thenApply(node -> {
                    if (!node.isArray()) throw invalidResponse();
                    List<ClassView> values = new ArrayList<>();
                    node.forEach(item -> values.add(classView(item)));
                    values.forEach(value -> rememberCode(owner, value));
                    if (owner != null) owner.joinCodes.keySet().retainAll(values.stream().map(ClassView::id).toList());
                    return List.copyOf(values);
                });
    }

    public CompletableFuture<ClassView> createClass(String name) {
        return classMutation("POST", "/api/classes", Map.of("name", name));
    }

    public CompletableFuture<ClassView> updateClass(UUID id, String name, String status) {
        return classMutation("PATCH", "/api/classes/" + id, Map.of("name", name, "status", status));
    }

    public CompletableFuture<ClassView> setJoinEnabled(UUID id, boolean enabled) {
        return classMutation("PUT", "/api/classes/" + id + "/join-code", Map.of("enabled", enabled));
    }

    public CompletableFuture<ClassView> rotateJoinCode(UUID id) {
        return classMutation("POST", "/api/classes/" + id + "/join-code/rotate", null);
    }

    private CompletableFuture<ClassView> classMutation(String method, String path, Object body) {
        Session owner = session;
        return authenticated(method, path, body).thenApply(node -> {
            ClassView value = classView(node);
            rememberCode(owner, value);
            return value;
        });
    }

    private synchronized void rememberCode(Session owner, ClassView value) {
        if (owner == null || session != owner || !"TEACHER".equals(owner.user.role())
                || !owner.user.id().equals(value.teacherId())) return;
        if (!value.joinEnabled() || !"ACTIVE".equals(value.status())) owner.joinCodes.remove(value.id());
        else if (value.joinCode() != null && value.joinCode().matches("[0-9A-Fa-f]{32}"))
            owner.joinCodes.put(value.id(), value.joinCode());
    }

    /** A code is returned only after owner-authorized server validation in the current session. */
    public CompletableFuture<Optional<String>> verifiedJoinCode(UUID id) {
        Session owner = session;
        if (owner == null || currentUser() == null)
            return CompletableFuture.failedFuture(new ApiException(401, "Phiên đã hết hạn. Vui lòng đăng nhập lại."));
        String code = owner.joinCodes.get(id);
        if (code == null) return CompletableFuture.completedFuture(Optional.empty());
        return authenticated("POST", "/api/classes/" + id + "/join-code/verify", Map.of("code", code))
                .thenApply(node -> {
                    if (!node.path("valid").isBoolean()) throw invalidResponse();
                    synchronized (this) {
                        if (session != owner || !code.equals(owner.joinCodes.get(id))) return Optional.empty();
                        if (!node.path("valid").booleanValue()) {
                            owner.joinCodes.remove(id, code);
                            return Optional.empty();
                        }
                        return Optional.of(code);
                    }
                });
    }

    public CompletableFuture<List<Member>> listMembers(UUID id) {
        return authenticated("GET", "/api/classes/" + id + "/members", null).thenApply(node -> {
            if (!node.isArray()) throw invalidResponse();
            List<Member> values = new ArrayList<>();
            node.forEach(item -> values.add(new Member(uuid(item, "membershipId"), uuid(item, "studentId"),
                    requiredText(item, "email"), optionalInstant(item, "joinedAt"))));
            return List.copyOf(values);
        });
    }

    public CompletableFuture<ClassView> joinClass(String code) {
        return authenticated("POST", "/api/classes/join", Map.of("code", code)).thenApply(this::classView);
    }

    public CompletableFuture<Void> leaveClass(UUID id) {
        return authenticated("POST", "/api/classes/" + id + "/leave", null).thenApply(ignored -> null);
    }

    CompletableFuture<JsonNode> authenticated(String method, String path, Object body) {
        Session value = session;
        if (value == null || currentUser() == null) return CompletableFuture.failedFuture(new ApiException(401, "Phiên đã hết hạn. Vui lòng đăng nhập lại."));
        return request(method, path, body, value.token);
    }

    private CompletableFuture<JsonNode> request(String method, String path, Object body, String token) {
        try {
            HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
            if (body != null) {
                publisher = HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body), StandardCharsets.UTF_8);
            }
            return exchange(method,path,publisher,body==null?null:"application/json",token);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            return CompletableFuture.failedFuture(invalidResponse());
        }
    }

    CompletableFuture<JsonNode> upload(String path, byte[] bytes, String contentType) {
        Session value=session;
        if(value==null||currentUser()==null)return CompletableFuture.failedFuture(new ApiException(401,"Phiên đã hết hạn. Vui lòng đăng nhập lại."));
        return exchange("POST",path,HttpRequest.BodyPublishers.ofByteArray(bytes),contentType,value.token);
    }

    private CompletableFuture<JsonNode> exchange(String method,String path,HttpRequest.BodyPublisher publisher,String contentType,String token) {
        try {
            HttpRequest.Builder builder=HttpRequest.newBuilder(baseUri.resolve(path))
                    .timeout(requestTimeout(method,path)).header("Accept","application/json");
            if(token!=null)builder.header("Authorization","Bearer "+token);
            if(contentType!=null)builder.header("Content-Type",contentType);
            long sentAt=System.nanoTime();Session requestOwner=session;
            return http.sendAsync(builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .handle((response, failure) -> {
                        if (failure != null) throw transportFailure(method,path,failure);
                        int status = response.statusCode();
                        if (status < 200 || status >= 300) {
                            if (status == 401 && token != null) clearIfCurrent(token);
                            throw new ApiException(status, status==401&&token==null&&path.endsWith("/login")?"Thông tin tài khoản hoặc mật khẩu không chính xác.":status==422&&path.startsWith("/api/v2/account/")?"Mật khẩu hiện tại không chính xác. Vui lòng thử lại.":apiErrorMessage(path,status,response.body()));
                        }
                        if(token!=null&&System.nanoTime()-sentAt<Duration.ofSeconds(10).toNanos()) {
                            synchronized(this) {
                                Session owner=session;
                                if(owner!=null&&owner==requestOwner&&owner.token.equals(token)) {
                                    try {
                                        Instant date=java.time.ZonedDateTime.parse(response.headers().firstValue("Date").orElse(""),java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
                                        if(owner.serverDate==null||!date.isBefore(owner.serverDate.value()))owner.serverDate=new ServerDate(date,System.nanoTime());
                                    }catch(java.time.DateTimeException ignored){ /* Optional header: never fall back to device time. */ }
                                }
                            }
                        }
                        if (status == 204) return json.nullNode();
                        try { return json.readTree(response.body()); }
                        catch (JsonProcessingException exception) { throw invalidResponse(); }
                    });
        } catch (IllegalArgumentException exception) {
            return CompletableFuture.failedFuture(invalidResponse());
        }
    }

    /** AI has one60s server deadline outside DB transactions; leave room for final ACK. */
    static Duration requestTimeout(String method,String path) {
        if("POST".equals(method)&&"/api/v2/teacher/generation/preview".equals(path))return Duration.ofSeconds(75);
        return Duration.ofSeconds(isAiWrite(method,path)?75:20);
    }

    private static boolean isAiWrite(String method,String path) {
        return "POST".equals(method) && ("/api/v2/ai/generate".equals(path)
                || path.matches("/api/v2/ai/conversations/[^/]+/messages"));
    }

    static ApiException transportFailure(String method,String path,Throwable failure) {
        if("POST".equals(method)&&"/api/v2/teacher/generation/preview".equals(path))return new ApiException(0,"Chưa nhận được kết quả AI. Xem trước không lưu câu hỏi hay bộ đề. Giữ yêu cầu, giảm số câu và chủ động thử lại khi sẵn sàng.");
        if(isAiWrite(method,path)) {
            Throwable cause=failure;
            while(cause.getCause()!=null&&!(cause instanceof HttpTimeoutException))cause=cause.getCause();
            String message=cause instanceof HttpTimeoutException?"Hết thời gian chờ phản hồi AI. ":"Chưa nhận được xác nhận từ máy chủ AI. ";
            return new ApiException(0,message+(path.equals("/api/v2/ai/generate")
                    ?"Hãy làm mới danh sách bộ đề để kiểm tra dữ liệu đã lưu trước khi chủ động tạo lại."
                    :"Hãy tải lại lịch sử hội thoại để kiểm tra tin nhắn đã lưu trước khi chủ động gửi lại."));
        }
        return new ApiException(0,"Không thể kết nối máy chủ. Kiểm tra kết nối và thử lại.");
    }

    private synchronized void clearIfCurrent(String token) {
        Session value = session;
        if (value != null && value.token.equals(token)) clearSession();
    }

    private synchronized void clearSession() {
        Session previous = session;
        session = null;
        if (previous != null) previous.joinCodes.clear();
    }

    private User user(JsonNode node) {
        return new User(uuid(node,"id"),requiredText(node,"email"),requiredText(node,"role"),optionalText(node,"displayName"),optionalText(node,"username"),optionalText(node,"phone"),optionalInstant(node,"createdAt"),optionalInstant(node,"updatedAt"));
    }

    private ClassView classView(JsonNode node) {
        return new ClassView(uuid(node, "id"), uuid(node, "teacherId"), requiredText(node, "name"),
                requiredText(node, "status"), node.path("joinEnabled").asBoolean(), optionalText(node, "joinCode"),
                optionalUuid(node, "membershipId"), optionalInstant(node, "joinedAt"));
    }

    private static UUID uuid(JsonNode node, String field) {
        try { return UUID.fromString(requiredText(node, field)); }
        catch (IllegalArgumentException exception) { throw invalidResponse(); }
    }
    private static UUID optionalUuid(JsonNode node, String field) {
        return optionalText(node, field) == null ? null : uuid(node, field);
    }
    private static Instant optionalInstant(JsonNode node, String field) {
        String value = optionalText(node, field);
        try { return value == null ? null : Instant.parse(value); }
        catch (RuntimeException exception) { throw invalidResponse(); }
    }
    private static String requiredText(JsonNode node, String field) {
        String value = optionalText(node, field);
        if (value == null || value.isBlank()) throw invalidResponse();
        return value;
    }
    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value != null && value.isTextual() ? value.textValue() : null;
    }
    private static ApiException invalidResponse() { return new ApiException(0, "Phản hồi máy chủ không hợp lệ. Vui lòng thử lại."); }
    static String apiErrorMessage(String path,int status,String body) {
        // Fixed public copy only. Never echo a provider body, prompt, SQL or credential.
        if(path.startsWith("/api/v2/teacher/questions")||path.equals("/api/v2/teacher/banks")){
            String code="";try{if(body!=null&&body.length()<4096)code=new com.fasterxml.jackson.databind.ObjectMapper().readTree(body).path("code").asText("");}catch(Exception ignored){}
            String specific=switch(code){
                case "SUBJECT_BANK_MAPPING_CONFLICT" -> "Nơi lưu câu hỏi của môn bị trùng hoặc đã lưu trữ. Dữ liệu cũ vẫn được giữ; liên hệ người quản lý dự án.";
                case "SUBJECT_REQUIRED", "SUBJECT_INACTIVE" -> "Chọn môn học đang hoạt động trước khi lưu câu hỏi.";
                case "BANK_NAME_RESERVED" -> "Tên ngân hàng này dành riêng cho hệ thống. Chọn một tên khác.";
                default -> null;
            };if(specific!=null)return specific;
        }
        if(path.startsWith("/api/v2/ai/") || path.equals("/api/v2/teacher/generation/preview")) {
            String code="";
            try { if(body!=null && body.length()<4096) code=new com.fasterxml.jackson.databind.ObjectMapper().readTree(body).path("code").asText(""); }
            catch(Exception ignored) { }
            if(code.isEmpty() && status==504) code="AI_TIMEOUT";
            String specific=switch(code) {
                case "AI_NOT_CONFIGURED" -> "AI chưa được cấu hình. Điền API Key và danh sách model trong cấu hình local, rồi khởi động lại Backend.";
                case "AI_PROJECT_REJECTED" -> "Gemini từ chối API Key hoặc quyền của project. Kiểm tra cấu hình Backend.";
                case "AI_QUOTA" -> "Gemini đã hết hạn mức. Vui lòng chờ rồi thử lại; hệ thống không đổi model để vượt quota.";
                case "AI_TIMEOUT" -> "Gemini phản hồi quá chậm. Giữ nội dung, giảm số câu và thử lại.";
                case "AI_MODELS_UNAVAILABLE" -> "Chưa có model Gemini phù hợp đang khả dụng. Hệ thống sẽ kiểm tra lại sau thời gian tạm nghỉ.";
                case "AI_SAFETY" -> "Gemini từ chối nội dung theo chính sách an toàn. Điều chỉnh yêu cầu trước khi thử lại.";
                case "AI_INVALID_OUTPUT" -> "Gemini chưa tạo được bộ câu hỏi hợp lệ. Chưa lưu kết quả; giữ nội dung và thử lại.";
                default -> null;
            };
            if(specific!=null)return specific;
        }
        return message(status);
    }
    private static String message(int status) {
        return switch (status) {
            case 400, 422 -> "Thông tin chưa hợp lệ. Kiểm tra email, mật khẩu hoặc dữ liệu vừa nhập.";
            case 401 -> "Thông tin đăng nhập không đúng hoặc phiên đã hết hạn. Vui lòng đăng nhập lại.";
            case 403 -> "Bạn không có quyền thực hiện thao tác này.";
            case 404 -> "Không tìm thấy tài nguyên hoặc mã tham gia không hợp lệ.";
            case 409 -> "Dữ liệu đã tồn tại hoặc đã thay đổi. Làm mới và kiểm tra lại.";
            case 429 -> "Có quá nhiều yêu cầu. Vui lòng đợi một lúc rồi thử lại.";
            default -> status >= 500 ? "Máy chủ chưa sẵn sàng. Vui lòng thử lại sau." : "Yêu cầu chưa hoàn tất. Vui lòng thử lại.";
        };
    }
}
