package pl.nauka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Wznowienie przerwanej rundy i testu na innym urządzeniu (R-66). */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class ResumeTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private String body(long goal, String kind, String data) {
        return "{\"goalId\":" + goal + ",\"kind\":\"" + kind + "\",\"data\":" + data + "}";
    }

    @Test
    @DisplayName("[R-53][R-66] przerwana runda i test przechodzą między urządzeniami")
    void testAndRoundMoveBetweenDevices() throws Exception {
        String r = mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"Wznowienie\",\"setIds\":[\"be\"]}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long goal = new ObjectMapper().readTree(r).get("goal").get("id").asLong();

        // tablet: przerwany test (4 z 10)
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "test", "{\"v\":1,\"i\":4,\"plan\":[\"be|1\"]}")))
            .andExpect(status().isOk());
        // komputer: ten sam uczeń widzi test do dokończenia
        mvc.perform(get("/api/wznowienie").param("goal", String.valueOf(goal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.test.i").value(4))
            .andExpect(jsonPath("$.runda").doesNotExist());

        // nauka w międzyczasie kasuje przerwany test
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "runda", "{\"v\":1,\"round\":[\"be|1\"]}")))
            .andExpect(status().isOk());
        mvc.perform(get("/api/wznowienie").param("goal", String.valueOf(goal)))
            .andExpect(jsonPath("$.test").doesNotExist())
            .andExpect(jsonPath("$.runda.v").value(1));

        // test z poprzedniego dnia nie wraca
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "test", "{\"v\":1,\"i\":2}")))
            .andExpect(status().isOk());
        jdbc.update("UPDATE resume_state SET updated_at = ? WHERE kind = 'test'", Instant.now().minus(Duration.ofDays(2)).toString());
        mvc.perform(get("/api/wznowienie").param("goal", String.valueOf(goal)))
            .andExpect(jsonPath("$.test").doesNotExist())
            .andExpect(jsonPath("$.runda.v").value(1));

        // runda: null usuwa; starsza niż 14 dni nie wraca
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "runda", "null")))
            .andExpect(status().isOk());
        mvc.perform(get("/api/wznowienie").param("goal", String.valueOf(goal)))
            .andExpect(jsonPath("$.runda").doesNotExist());
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "runda", "{\"v\":1}")))
            .andExpect(status().isOk());
        jdbc.update("UPDATE resume_state SET updated_at = ? WHERE kind = 'runda'", Instant.now().minus(Duration.ofDays(15)).toString());
        mvc.perform(get("/api/wznowienie").param("goal", String.valueOf(goal)))
            .andExpect(jsonPath("$.runda").doesNotExist());

        // błędne dane
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(goal, "inne", "{}")))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/wznowienie").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(9999, "test", "{}")))
            .andExpect(status().isNotFound());
    }
}
