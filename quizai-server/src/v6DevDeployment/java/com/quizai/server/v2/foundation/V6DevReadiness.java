package com.quizai.server.v2.foundation;

import javax.sql.DataSource;

/** Invokes the unchanged production startup guard from the explicit operator task. */
public final class V6DevReadiness {
    private V6DevReadiness() { }
    public static void verify(DataSource source) { V2Readiness.verify(source, "quizai_v2_dev"); }
}
