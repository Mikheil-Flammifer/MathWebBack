package com.mathweb.exam;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.LoggerFactory;
@Component
public class ExamExpiryScheduler {
    private final ExamAttemptRepository attempts;
    private final ExamService service;
    public ExamExpiryScheduler(ExamAttemptRepository attempts,ExamService service) { this.attempts=attempts; this.service=service; }
    @Scheduled(fixedDelayString="${app.exams.expiry-ms:15000}")
    public void expire() {
        Instant now=Instant.now();
        for(Long id:attempts.findExpiredAssignmentIds(now,now.minusSeconds(45))) {
            try { service.expireAssignment(id); }
            catch(RuntimeException e) { LoggerFactory.getLogger(getClass()).warn("Could not expire exam {}",id,e); }
        }
    }
}
