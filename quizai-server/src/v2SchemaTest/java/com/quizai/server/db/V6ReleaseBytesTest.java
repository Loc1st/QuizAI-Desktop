package com.quizai.server.db;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class V6ReleaseBytesTest {
    @Test void stagesOnlyTheExactSignedLfBytesWithoutEditingTheCheckout() {
        byte[] lf = "approved\nDDL\n".getBytes(StandardCharsets.UTF_8);
        byte[] checkout = "approved\r\nDDL\r\n".getBytes(StandardCharsets.UTF_8);
        byte[] before = checkout.clone();
        assertArrayEquals(lf, V2ReleaseManifest.appliedBytes(checkout, V2ReleaseManifest.sha(lf)));
        assertArrayEquals(before, checkout);
        assertArrayEquals(lf, V2ReleaseManifest.appliedBytes(lf, V2ReleaseManifest.sha(lf)));
    }
    @Test void substantiveDriftCannotBeRebasedAsANewExpectedChecksum() {
        byte[] signed = "approved\nDDL\n".getBytes(StandardCharsets.UTF_8);
        assertThrows(IllegalStateException.class, () -> V2ReleaseManifest.appliedBytes(
                "modified\r\nDDL\r\n".getBytes(StandardCharsets.UTF_8), V2ReleaseManifest.sha(signed)));
    }
}
