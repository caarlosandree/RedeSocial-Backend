package br.com.api.socialgoose.modules.audit.infrastructure;

import br.com.api.socialgoose.modules.audit.domain.AuditLog;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Optional<AuditLog> findByTraceId(String traceId);

    Page<AuditLog> findByActorId(UUID actorId, Pageable pageable);

    Page<AuditLog> findByEventType(String eventType, Pageable pageable);

    Page<AuditLog> findByEventCategory(String eventCategory, Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.createdAt BETWEEN :start AND :end ORDER BY al.createdAt DESC")
    List<AuditLog> findByCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT al FROM AuditLog al WHERE al.actorId = :actorId AND al.eventType = :eventType AND al.createdAt BETWEEN :start AND :end ORDER BY al.createdAt DESC")
    List<AuditLog> findByActorIdAndEventTypeAndCreatedAtBetween(
        @Param("actorId") UUID actorId,
        @Param("eventType") String eventType,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end
    );
}
