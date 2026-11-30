package com.berberapp.repository;

import java.time.Instant;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.berberapp.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {
    @Modifying
    @Query(value = """
        WITH candidates AS (
            SELECT id FROM public.audit_logs
            WHERE created_at < :cutoff
            ORDER BY created_at, id
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
        )
        DELETE FROM public.audit_logs a USING candidates c
        WHERE a.id = c.id
        """, nativeQuery = true)
    int deleteExpiredBatch(@Param("cutoff") Instant cutoff,
                           @Param("batchSize") int batchSize);
}
