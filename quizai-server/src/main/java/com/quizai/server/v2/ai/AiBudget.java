package com.quizai.server.v2.ai;

import com.quizai.server.web.ApiException;
import java.time.Duration;

/** One monotonic deadline, with independent bounded auxiliary and content calls. */
final class AiBudget {
    final long deadline;
    int auxiliary=8,content;
    AiBudget(Duration duration,int batches){deadline=System.nanoTime()+Math.min(duration.toNanos(),Duration.ofSeconds(60).toNanos());content=3*Math.max(1,Math.min(200,batches));}
    Duration remaining(){long left=deadline-System.nanoTime();if(left<=0)throw new ApiException(504,"AI hết thời gian xử lý; hãy giảm số câu và thử lại.");return Duration.ofNanos(left);}
    Duration call(Duration cap,boolean aux){remaining();if(aux?--auxiliary<0:--content<0)throw new ApiException(503,"AI đã hết ngân sách thử kết nối của thao tác này.");Duration left=remaining();return left.compareTo(cap)<0?left:cap;}
}
