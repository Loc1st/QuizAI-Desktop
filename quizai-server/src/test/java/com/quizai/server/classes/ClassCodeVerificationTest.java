package com.quizai.server.classes;

import com.quizai.server.security.SessionPrincipal;
import com.quizai.server.web.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClassCodeVerificationTest {
    private final ClassRepository repository = mock(ClassRepository.class);
    private final JoinCodeCodec codec = new JoinCodeCodec("0123456789abcdef0123456789abcdef");
    private final ClassService service = new ClassService(repository, codec, Clock.systemUTC());
    private final UUID classId = UUID.randomUUID();
    private final SessionPrincipal teacher = actor("TEACHER");
    private final String code = "0123456789ABCDEF0123456789ABCDEF";

    @Test void verifiesCurrentCodeWithoutRotatingOrDisclosingTheDigest() {
        store(true, "ACTIVE");
        assertTrue(service.verifyJoinCode(teacher, classId, code.toLowerCase()));
        assertFalse(service.verifyJoinCode(teacher, classId, "F".repeat(32)));
        verify(repository, never()).updateJoinCode(any(), any(), anyBoolean());
        verify(repository, never()).lockJoinCodeGeneration();
    }

    @Test void disabledAndArchivedCodesAreNotCopyable() {
        store(false, "ACTIVE");
        assertFalse(service.verifyJoinCode(teacher, classId, code));
        store(true, "ARCHIVED");
        assertFalse(service.verifyJoinCode(teacher, classId, code));
    }

    @Test void foreignTeachersAndStudentsCannotProbeCodes() {
        store(true, "ACTIVE");
        assertStatus(404, () -> service.verifyJoinCode(actor("TEACHER"), classId, code));
        assertStatus(403, () -> service.verifyJoinCode(actor("STUDENT"), classId, code));
        assertStatus(401, () -> service.verifyJoinCode(null, classId, code));
    }

    @Test void malformedCodesAreRejectedForTheOwner() {
        store(true, "ACTIVE");
        assertStatus(400, () -> service.verifyJoinCode(teacher, classId, null));
        assertStatus(400, () -> service.verifyJoinCode(teacher, classId, "digest-is-not-a-code"));
    }

    private void store(boolean enabled, String status) {
        when(repository.findClass(classId)).thenReturn(Optional.of(new Classroom(classId, teacher.userId(),
                "Class", codec.digest(code), enabled, status, Instant.now())));
    }
    private static SessionPrincipal actor(String role) {
        return new SessionPrincipal(UUID.randomUUID(), "fixture@example.invalid", role, UUID.randomUUID(), Instant.now().plusSeconds(3600));
    }
    private static void assertStatus(int status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ApiException.class, action).status());
    }
}
