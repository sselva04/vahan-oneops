package com.vahan.oneops;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Release E: PO number, automatic order number, deleting several projects, correcting a stage. */
@SpringBootTest
@AutoConfigureMockMvc
class ReleaseEFlowTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    private JsonNode send(MockHttpServletRequestBuilder request, String token, Object body, int expectedStatus) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        MvcResult result = mvc.perform(request).andExpect(status().is(expectedStatus)).andReturn();
        String text = result.getResponse().getContentAsString();
        return text.isBlank() ? json.nullNode() : json.readTree(text);
    }

    private String adminToken() throws Exception {
        return send(post("/api/auth/login"), null, Map.of("username", "admin", "password", "Admin#12345"), 200)
                .get("token").asText();
    }

    private int sequenceOf(String orderNumber) {
        assertTrue(orderNumber.matches("ORD/\\d{3}/\\d{4}-\\d{2}"), orderNumber);
        return Integer.parseInt(orderNumber.split("/")[1]);
    }

    @Test
    void orderNumbersPoNumberStageEditAndBulkDelete() throws Exception {
        String admin = adminToken();

        Map<String, Object> first = new HashMap<>();
        first.put("drawingNo", "E-0001-00-00");
        first.put("name", "Release E one");
        first.put("poNumber", "PO-7781");
        JsonNode p1 = send(post("/api/admin/projects"), admin, first, 201);
        assertEquals("PO-7781", p1.get("poNumber").asText());
        int n1 = sequenceOf(p1.get("orderNumber").asText());

        JsonNode p2 = send(post("/api/admin/projects"), admin, Map.of("drawingNo", "E-0002-00-00", "name", "Release E two"), 201);
        assertNull(p2.get("poNumber").isNull() ? null : p2.get("poNumber").asText());
        assertEquals(n1 + 1, sequenceOf(p2.get("orderNumber").asText()));
        assertEquals(p1.get("orderNumber").asText().split("/")[2], p2.get("orderNumber").asText().split("/")[2]);

        long id2 = p2.get("id").asLong();
        JsonNode withPo = send(put("/api/admin/projects/" + id2 + "/po-number"), admin, Map.of("poNumber", "  PO-9 "), 200);
        assertEquals("PO-9", withPo.get("poNumber").asText());
        assertTrue(send(put("/api/admin/projects/" + id2 + "/po-number"), admin, Map.of("poNumber", " "), 200).get("poNumber").isNull());

        // the list shows both numbers
        JsonNode list = send(get("/api/admin/projects"), admin, null, 200);
        boolean found = false;
        for (JsonNode row : list) {
            if (row.get("id").asLong() == p1.get("id").asLong()) {
                found = true;
                assertEquals("PO-7781", row.get("poNumber").asText());
                assertNotNull(row.get("orderNumber").asText());
            }
        }
        assertTrue(found);

        // correct a stage: rename it and mark it done, then not started again
        long id1 = p1.get("id").asLong();
        JsonNode withPart = send(post("/api/admin/projects/" + id1 + "/parts"), admin,
                Map.of("drawingNo", "E-0001-00-01", "name", "Plate", "quantity", 2), 201);
        long partId = withPart.get("parts").get(0).get("id").asLong();
        JsonNode staged = send(post("/api/admin/parts/" + partId + "/stages"), admin,
                Map.of("stages", List.of(Map.of("customName", "Wire Cut"))), 201);
        long stageId = staged.get("parts").get(0).get("stages").get(0).get("id").asLong();

        JsonNode edited = send(put("/api/admin/stages/" + stageId + "/details"), admin,
                Map.of("stageName", "Surface Grinding", "status", "DONE"), 200);
        JsonNode stage = edited.get("parts").get(0).get("stages").get(0);
        assertEquals("Surface Grinding", stage.get("stageName").asText());
        assertEquals("DONE", stage.get("status").asText());
        assertNotNull(stage.get("completedAt").asText());

        JsonNode reset = send(put("/api/admin/stages/" + stageId + "/details"), admin,
                Map.of("stageName", "Surface Grinding", "status", "NOT_STARTED"), 200);
        assertTrue(reset.get("parts").get(0).get("stages").get(0).get("completedAt").isNull());
        send(put("/api/admin/stages/" + stageId + "/details"), admin, Map.of("stageName", " ", "status", "DONE"), 400);

        // delete both projects together
        send(post("/api/admin/projects/delete"), admin, Map.of("ids", List.of(id1, id2)), 204);
        send(get("/api/admin/projects/" + id1), admin, null, 404);
        send(get("/api/admin/projects/" + id2), admin, null, 404);
        send(post("/api/admin/projects/delete"), admin, Map.of("ids", List.of()), 400);
    }
}
