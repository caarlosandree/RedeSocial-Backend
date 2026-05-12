package br.com.api.socialgoose.modules.audit.application;

import br.com.api.socialgoose.modules.audit.domain.AuditLog;
import br.com.api.socialgoose.modules.audit.infrastructure.AuditLogRepository;
import java.net.InetAddress;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void logAuthEvent(String eventType, String category, UUID actorId, String targetType, String action, String result, String ip, String userAgent) {
        logEvent(eventType, category, actorId, targetType, null, action, result, ip, userAgent, null, null);
    }

    @Transactional
    public void logAuthEvent(String eventType, String category, UUID actorId, String targetType, String action, String result, String ip, String userAgent, String details) {
        logEvent(eventType, category, actorId, targetType, null, action, result, ip, userAgent, details, null);
    }

    @Transactional
    public void logEvent(String eventType, String category, UUID actorId, String targetType, String targetId,
                         String action, String result, String ip, String userAgent, String details, String severity) {
        try {
            AuditLog auditLog = AuditLog.builder()
                .traceId(MDC.get("traceId"))
                .requestId(MDC.get("requestId"))
                .eventType(eventType)
                .eventCategory(category)
                .actorId(actorId)
                .targetType(targetType)
                .targetId(targetId)
                .action(action)
                .result(result)
                .ipAddress(parseIp(ip))
                .userAgent(userAgent)
                .details(details)
                .severity(severity != null ? severity : ("FAILURE".equals(result) ? "WARN" : "INFO"))
                .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to save audit log: {}", e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public AuditLog findByTraceId(String traceId) {
        return auditLogRepository.findByTraceId(traceId)
            .orElse(null);
    }

    private InetAddress parseIp(String ip) {
        try {
            return ip != null ? InetAddress.getByName(ip) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
