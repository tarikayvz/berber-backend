package com.berberapp.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record AuditLogPageResponse(List<AuditLogResponse> content, int page, int size,
        long totalElements, int totalPages, boolean first, boolean last) {
    public AuditLogPageResponse(Page<AuditLogResponse> result) {
        this(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements(),
            result.getTotalPages(), result.isFirst(), result.isLast());
    }
}
