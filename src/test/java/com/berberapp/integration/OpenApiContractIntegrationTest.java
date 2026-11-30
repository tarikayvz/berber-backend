package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@AutoConfigureMockMvc
@TestPropertySource(properties = "app.swagger.enabled=true")
class OpenApiContractIntegrationTest extends BaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private JsonNode document() throws Exception {
        return mapper.readTree(mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test void localReferencesResolve() throws Exception {
        JsonNode root = document();
        verifyReferences(root, root);
    }

    private void verifyReferences(JsonNode root, JsonNode node) {
        if (node.isObject() && node.has("$ref")) {
            String ref = node.path("$ref").asText();
            if (ref.startsWith("#/")) {
                assertFalse(root.at(ref.substring(1)).isMissingNode(), ref);
            }
        }
        for (JsonNode child : node) verifyReferences(root, child);
    }

    @Test void bearerSchemeIsDocumented() throws Exception {
        JsonNode root = document();
        JsonNode scheme = root.at("/components/securitySchemes/bearerAuth");
        assertEquals("http", scheme.path("type").asText());
        assertEquals("bearer", scheme.path("scheme").asText());
        assertEquals("JWT", scheme.path("bearerFormat").asText());
        assertTrue(root.at("/security/0/bearerAuth").isArray());
    }

    @Test void publicOperationsOverrideGlobalSecurity() throws Exception {
        JsonNode root = document();
        for (String pointer : new String[]{"/paths/~1api~1hello/get", "/paths/~1api~1barbershops/get",
                "/paths/~1api~1auth~1register/post", "/paths/~1api~1auth~1login/post"}) {
            JsonNode security = root.at(pointer).path("security");
            assertTrue(security.isArray() && security.size() == 0, pointer);
        }
    }

    @Test void sharedErrorsAreRegisteredAndReferenced() throws Exception {
        JsonNode root = document();
        for (String name : new String[]{"BadRequest", "Unauthorized", "Forbidden", "NotFound",
                "MethodNotAllowed", "Conflict", "UnsupportedMediaType", "InternalServerError"}) {
            JsonNode media = root.at("/components/responses/" + name + "/content/application~1json");
            assertEquals("#/components/schemas/ApiErrorResponse", media.at("/schema/$ref").asText(), name);
            assertTrue(media.path("examples").size() > 0, name);
        }
        JsonNode responses = root.at("/paths/~1api~1customer~1appointments/post/responses");
        String[][] expected = {{"400","BadRequest"},{"401","Unauthorized"},{"403","Forbidden"},
            {"404","NotFound"},{"409","Conflict"},{"415","UnsupportedMediaType"},{"500","InternalServerError"}};
        for (String[] pair : expected) {
            assertEquals("#/components/responses/" + pair[1], responses.at("/" + pair[0] + "/$ref").asText());
        }
    }

    @Test void enumSchemasContainExpectedValues() throws Exception {
        JsonNode schemas = document().at("/components/schemas");
        assertEnum(schemas, "ApplicationStatus", com.berberapp.enums.ApplicationStatus.values());
        assertEnum(schemas, "AppointmentStatus", com.berberapp.enums.AppointmentStatus.values());
        assertEnum(schemas, "EmployeeWorkStatus", com.berberapp.enums.EmployeeWorkStatus.values());
        assertEnum(schemas, "LeaveRequestStatus", com.berberapp.enums.LeaveRequestStatus.values());
        assertEnum(schemas, "LeaveType", com.berberapp.enums.LeaveType.values());
        assertEnum(schemas, "NotificationReferenceType", com.berberapp.enums.NotificationReferenceType.values());
        assertEnum(schemas, "NotificationType", com.berberapp.enums.NotificationType.values());
    }

    private void assertEnum(JsonNode schemas, String name, Enum<?>[] values) {
        JsonNode entries = schemas.path(name).path("enum");
        assertEquals(values.length, entries.size(), name);
        for (Enum<?> value : values) {
            boolean found = false;
            for (JsonNode entry : entries) if (value.name().equals(entry.asText())) found = true;
            assertTrue(found, name + ": " + value.name());
        }
    }

    @Test void appointmentExampleAndMediaTypeAreCorrect() throws Exception {
        JsonNode root = document();
        JsonNode media = root.at("/paths/~1api~1customer~1appointments/post/responses/201/content/application~1json");
        JsonNode example = media.path("example");
        assertTrue(example.path("totalPrice").isNumber());
        assertEquals("PENDING", example.path("status").asText());
        assertTrue(example.path("cancellationReason").isNull());
        assertTrue(root.at("/paths/~1api~1hello/get/responses/200/content/text~1plain").isObject());
        JsonNode noContent = root.at("/paths/~1api~1employee~1change-password/patch/responses/204");
        assertTrue(noContent.isObject());
        assertTrue(noContent.path("content").size() == 0);
    }
}
