package com.berberapp.config;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.media.Schema;

/** Documentation-only adjustments to the generated OpenAPI model. */
@Configuration
public class OpenApiDocumentationConfig {

    @Bean
    public OpenApiCustomizer berberAppDocumentationCustomizer() {
        return openApi -> {
            if (openApi.getComponents() != null
                    && openApi.getComponents().getSchemas() != null) {
                var schemas = openApi.getComponents().getSchemas();
                numericExample(schemas.get("AppointmentResponse"), "totalPrice", "350.00");
                numericExample(schemas.get("AppointmentSummaryResponse"), "expectedRevenue", "5950.00");
                numericExample(schemas.get("AppointmentSummaryResponse"), "completedRevenue", "3150.00");
                numericExample(schemas.get("AvailabilityResponse"), "price", "350.00");
                numericExample(schemas.get("BarberServiceRequest"), "price", "350.00");
                numericExample(schemas.get("BarberServiceResponse"), "price", "350.00");
                numericExample(schemas.get("EmployeeAppointmentResponse"), "totalPrice", "350.00");
                numericExample(schemas.get("EmployeeAppointmentStatisticsResponse"), "expectedRevenue", "5950.00");
                numericExample(schemas.get("EmployeeAppointmentStatisticsResponse"), "completedRevenue", "3150.00");
                numericExample(schemas.get("EmployeeOwnServiceResponse"), "price", "350.00");
                numericExample(schemas.get("EmployeeServiceAssignmentResponse"), "price", "350.00");
                objectExample(schemas.get("AppointmentResponse"), appointmentResponseExample());
                objectExample(schemas.get("EmployeeAppointmentResponse"), employeeAppointmentResponseExample());
                objectExample(schemas.get("BarberApplicationResponse"), barberApplicationResponseExample());
                objectExample(schemas.get("EmployeeLeaveRequestResponse"), employeeLeaveRequestResponseExample());
                objectExample(schemas.get("NotificationResponse"), notificationResponseExample());
            }

            // All current successful response bodies are JSON except /api/hello.
            // Only replace the wildcard in the generated documentation.
            if (openApi.getPaths() != null) {
                openApi.getPaths().forEach((path, item) -> {
                    if (!path.startsWith("/api/") || "/api/hello".equals(path)) {
                        return;
                    }
                    item.readOperations().forEach(operation -> {
                        if (operation.getResponses() == null) return;
                        operation.getResponses().forEach((status, response) -> {
                            if (!status.matches("2[0-9]{2}") || "204".equals(status)
                                    || response.getContent() == null) return;
                            var content = response.getContent();
                            if (content.containsKey("*/*") && content.size() == 1) {
                                var media = content.remove("*/*");
                                content.addMediaType("application/json", media);
                            }
                            // The create operation has a concrete, coherent example.
                            if ("/api/customer/appointments".equals(path)
                                    && "201".equals(status)
                                    && content.get("application/json") != null) {
                                content.get("application/json").setExample(appointmentResponseExample());
                            }
                        });
                    });
                });
            }
        };
    }

    private void numericExample(Schema<?> schema, String name, String value) {
        if (schema == null || schema.getProperties() == null) return;
        Schema<?> property = schema.getProperties().get(name);
        if (property == null) return;
        property.setType("number");
        if (property.getTypes() != null) {
            var types = new java.util.LinkedHashSet<>(property.getTypes());
            types.remove("string");
            types.add("number");
            property.setTypes(types);
        }
        property.setExample(new BigDecimal(value));
    }

    private void objectExample(Schema<?> schema, Map<String, Object> example) {
        if (schema != null) schema.setExample(example);
    }

    private Map<String, Object> appointmentResponseExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 1L);
        example.put("customerId", 10L);
        example.put("customerName", "Mehmet Yilmaz");
        example.put("shopId", 3L);
        example.put("shopName", "Modern Barber Shop");
        example.put("employeeId", 5L);
        example.put("employeeName", "Ahmet Kaya");
        example.put("serviceId", 2L);
        example.put("serviceName", "Sac ve sakal kesimi");
        example.put("totalPrice", new BigDecimal("350.00"));
        example.put("durationMinutes", 30);
        example.put("startDateTime", "2026-12-01T14:30:00");
        example.put("endDateTime", "2026-12-01T15:00:00");
        example.put("status", "PENDING");
        example.put("customerNote", "Sac kesimi kisa olsun.");
        example.put("cancellationReason", null);
        example.put("createdAt", "2026-11-27T10:00:00");
        example.put("updatedAt", "2026-11-27T10:00:00");
        return example;
    }

    private Map<String, Object> employeeAppointmentResponseExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 1L);
        example.put("customerId", 10L);
        example.put("customerName", "Mehmet Yilmaz");
        example.put("shopId", 3L);
        example.put("shopName", "Modern Barber Shop");
        example.put("employeeId", 5L);
        example.put("employeeName", "Ahmet Kaya");
        example.put("serviceId", 2L);
        example.put("serviceName", "Sac ve sakal kesimi");
        example.put("totalPrice", new BigDecimal("350.00"));
        example.put("durationMinutes", 30);
        example.put("startDateTime", "2026-12-01T14:30:00");
        example.put("endDateTime", "2026-12-01T15:00:00");
        example.put("status", "PENDING");
        example.put("customerNote", "Sac kesimi kisa olsun.");
        example.put("cancellationReason", null);
        example.put("createdAt", "2026-11-27T10:00:00");
        example.put("updatedAt", "2026-11-27T10:15:00");
        return example;
    }

    private Map<String, Object> barberApplicationResponseExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 1L);
        example.put("shopName", "Modern Barber Shop");
        example.put("city", "Gumushane");
        example.put("district", "Kelkit");
        example.put("address", "Ornek Mahallesi, Ornek Caddesi No: 10");
        example.put("phone", "+90 5XX XXX XX XX");
        example.put("description", "Profesyonel sac ve sakal kesim hizmetleri.");
        example.put("status", "PENDING");
        example.put("createdAt", "2026-11-27T10:00:00");
        example.put("reviewedAt", null);
        example.put("rejectionReason", null);
        return example;
    }

    private Map<String, Object> employeeLeaveRequestResponseExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 12L);
        example.put("employeeId", 5L);
        example.put("employeeName", "Ahmet Kaya");
        example.put("shopId", 3L);
        example.put("shopName", "Modern Barber Shop");
        example.put("leaveType", "PERSONAL_LEAVE");
        example.put("startDateTime", "2026-12-05T09:00:00");
        example.put("endDateTime", "2026-12-05T18:00:00");
        example.put("reason", "Kisisel nedenlerden dolayi izin talebi.");
        example.put("status", "PENDING");
        example.put("reviewedById", null);
        example.put("reviewedByName", null);
        example.put("reviewedAt", null);
        example.put("rejectionReason", null);
        example.put("approvedLeaveId", null);
        example.put("cancelledAt", null);
        example.put("createdAt", "2026-11-27T10:00:00");
        example.put("updatedAt", "2026-11-27T10:00:00");
        return example;
    }

    private Map<String, Object> notificationResponseExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 125L);
        example.put("type", "APPOINTMENT_REMINDER");
        example.put("title", "Randevu Hatirlatmasi");
        example.put("message", "Yaklasan bir randevunuz bulunmaktadir.");
        example.put("referenceType", "APPOINTMENT");
        example.put("referenceId", 42L);
        example.put("read", false);
        example.put("readAt", null);
        example.put("createdAt", "2026-11-27T10:00:00");
        return example;
    }
}
