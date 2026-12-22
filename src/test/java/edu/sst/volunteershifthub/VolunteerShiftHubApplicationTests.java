package edu.sst.volunteershifthub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VolunteerShiftHubApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullWorkflowAndErrorCases() throws Exception {
        // 1. Create OrganizerProfile
        String profileJson = """
                {
                  "name": "River Cleanup Collective",
                  "email": "river-team@example.test",
                  "mission": "Organizes riverside cleanups",
                  "causes": ["environment"]
                }
                """;

        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name", is("River Cleanup Collective")))
                .andExpect(jsonPath("$.email", is("river-team@example.test")))
                .andReturn();

        JsonNode profileNode = objectMapper.readTree(profileResult.getResponse().getContentAsString());
        long profileId = profileNode.get("id").asLong();

        // Duplicate email -> 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson))
                .andExpect(status().isConflict());

        // Invalid input -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"mission\":\"\",\"causes\":[]}"))
                .andExpect(status().isBadRequest());

        // 2. Create VolunteerShift under profile
        String shiftJson = """
                {
                  "title": "Riverside sorting shift",
                  "description": "Saturday 09:00 at the east entrance",
                  "causeTags": ["cleanup"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        MvcResult shiftResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shiftJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title", is("Riverside sorting shift")))
                .andExpect(jsonPath("$.ownerId", is((int) profileId)))
                .andReturn();

        long shiftId = objectMapper.readTree(shiftResult.getResponse().getContentAsString()).get("id").asLong();

        // 3. Mixed-case tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "EnViRoNmEnT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/listings/search").param("tag", "CLEANUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // No matches -> empty array
        mockMvc.perform(get("/api/listings/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 4. Find by owner
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Unknown owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999L))
                .andExpect(status().isNotFound());

        // 5. PATCH preserves unprovided/null fields
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mission\": \"Updated mission\", \"name\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("River Cleanup Collective")))
                .andExpect(jsonPath("$.mission", is("Updated mission")));

        // 6. PUT replaces full editable state
        String replaceShiftJson = """
                {
                  "title": "Riverside sorting shift (Updated)",
                  "description": "Sunday 10:00 at the west entrance",
                  "causeTags": ["cleanup", "water"],
                  "ownerId": %d
                }
                """.formatted(profileId);

        mockMvc.perform(put("/api/listings/{id}", shiftId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceShiftJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Riverside sorting shift (Updated)")))
                .andExpect(jsonPath("$.causeTags", hasSize(2)));

        // Missing record -> 404
        mockMvc.perform(get("/api/listings/{id}", 99999L))
                .andExpect(status().isNotFound());
    }
}
