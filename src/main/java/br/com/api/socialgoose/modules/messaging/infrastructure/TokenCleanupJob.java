package br.com.api.socialgoose.modules.messaging.infrastructure;

import br.com.api.socialgoose.modules.auth.infrastructure.RefreshTokenRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class TokenCleanupJob implements Job {

    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) {
        log.info("Starting token cleanup job");
        LocalDateTime now = LocalDateTime.now();
        int revoked = refreshTokenRepository.revokeAllExpired(now);
        log.info("Token cleanup completed. {} expired tokens revoked.", revoked);
    }
}
