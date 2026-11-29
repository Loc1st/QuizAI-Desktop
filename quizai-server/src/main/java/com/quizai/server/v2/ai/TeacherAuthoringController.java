package com.quizai.server.v2.ai;

import com.quizai.server.security.SessionPrincipal;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import static com.quizai.server.v2.ai.TeacherAuthoringDtos.*;

@RestController @RequestMapping("/api/v2/teacher") @Profile({"v2-dev","v2-test"})
public class TeacherAuthoringController {
    private final TeacherAuthoringService service;
    public TeacherAuthoringController(TeacherAuthoringService service){this.service=service;}
    @PostMapping("/import/pdf-preview") public ResponseEntity<Preview> pdf(@AuthenticationPrincipal SessionPrincipal actor,@RequestBody PdfPreviewRequest request){return ok(service.pdfPreview(actor,request));}
    @GetMapping("/generation/availability") public ResponseEntity<Availability> availability(@AuthenticationPrincipal SessionPrincipal actor){return ok(service.availability(actor));}
    @PostMapping("/generation/preview") public ResponseEntity<Preview> generate(@AuthenticationPrincipal SessionPrincipal actor,@RequestBody GenerationPreviewRequest request){return ok(service.generationPreview(actor,request));}
    private static <T> ResponseEntity<T> ok(T value){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);}
}
