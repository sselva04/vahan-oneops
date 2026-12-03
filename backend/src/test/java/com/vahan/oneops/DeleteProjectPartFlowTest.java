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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Deleting a child part and a whole project, including the records that point at them. */
@SpringBootTest
@AutoConfigureMockMvc
class DeleteProjectPartFlowTest {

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

    @Test
    void deletesAPartAndThenTheWholeProject() throws Exception {
        String admin = send(post("/api/auth/login"), null, Map.of("username", "admin", "password", "Admin#12345"), 200)
                .get("token").asText();
        long projectId = send(post("/api/admin/projects"), admin,
                Map.of("drawingNo", "DEL-0001-00-00", "name", "Delete test"), 201).get("id").asLong();
        send(post("/api/admin/projects/" + projectId + "/parts"), admin,
                Map.of("drawingNo", "DEL-0001-00-01", "name", "Plate A", "quantity", 2), 201);
        JsonNode two = send(post("/api/admin/projects/" + projectId + "/parts"), admin,
                Map.of("drawingNo", "DEL-0001-00-02", "name", "Plate B", "quantity", 3), 201);
        long partB = two.get("parts").get(1).get("id").asLong();
        long partA = two.get("parts").get(0).get("id").asLong();
        send(post("/api/admin/parts/" + partA + "/stages"), admin,
                Map.of("stages", List.of(Map.of("customName", "Wire Cut"))), 201);
        // a machine-hour entry on part A must not stop it from being deleted
        send(post("/api/admin/machine-hours"), admin, Map.of("entryDate", "2025-01-10", "projectId", projectId, "childPartId", partA, "quantity", 1,
                "hardened", false, "designMinutes", 0, "settingMinutes", 30, "runMinutes", 30), 201);

        JsonNode afterPart = send(delete("/api/admin/parts/" + partA), admin, null, 200);
        assertEquals(1, afterPart.get("parts").size());
        assertEquals(partB, afterPart.get("parts").get(0).get("id").asLong());

        send(delete("/api/admin/projects/" + projectId), admin, null, 204);
        send(get("/api/admin/projects/" + projectId), admin, null, 404);
        send(delete("/api/admin/projects/" + projectId), admin, null, 404);
        send(delete("/api/admin/parts/" + partB), admin, null, 404);
    }
}
