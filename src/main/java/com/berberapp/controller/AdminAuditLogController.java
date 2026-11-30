package com.berberapp.controller;

import java.time.Instant;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.berberapp.dto.AuditLogResponse;
import com.berberapp.dto.AuditLogPageResponse;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;
import com.berberapp.service.AuditLogQueryService;

@RestController
@RequestMapping("/api/admin/audit-logs")
@Tag(name = "Admin Audit Logs")
public class AdminAuditLogController {
    private final AuditLogQueryService service;
    public AdminAuditLogController(AuditLogQueryService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Audit kayitlarini filtrele ve listele", description = "UTC ISO-8601 tarihleri; baslangic dahil, bitis haric. Sayfa numarasi sifirdan baslar.")
    public AuditLogPageResponse search(
            @RequestParam(name="actorUserId", required=false) Long actorUserId,
            @RequestParam(name="actorRole", required=false) String actorRole,
            @RequestParam(name="action", required=false) AuditAction action,
            @RequestParam(name="outcome", required=false) AuditOutcome outcome,
            @RequestParam(name="targetType", required=false) String targetType,
            @RequestParam(name="targetId", required=false) Long targetId,
            @RequestParam(name="requestId", required=false) UUID requestId,
            @RequestParam(name="startDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(name="endDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @RequestParam(name="page", defaultValue="0") int page,
            @RequestParam(name="size", defaultValue="20") int size) {
        return service.search(actorUserId, actorRole, action, outcome, targetType, targetId,
            requestId, startDate, endDate, page, size);
    }
    @GetMapping("/{id}")
    @Operation(summary = "Audit kaydi detayini getir")
    public AuditLogResponse getById(@PathVariable("id") Long id) { return service.getById(id); }
}
