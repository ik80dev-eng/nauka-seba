package pl.nauka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** R-67: czas nauki liczony z odpowiedzi, podejścia, czas nad celem. */
@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=time"
})
@AutoConfigureMockMvc
class TimeTest {

    @Autowired MockMvc mvc;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private static String ev(String id, String key, boolean ok, Instant at) {
        return "{\"id\":\"" + id + "\",\"setId\":\"be\",\"itemKey\":\"" + key + "\",\"correct\":" + ok + ",\"at\":\"" + at + "\"}";
    }

    @Test
    void czasPodejsciaICel() throws Exception {
        mvc.perform(get("/api/stats/time")).andExpect(status().is3xxRedirection());   // tylko rodzic

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant t0 = now.minus(2, ChronoUnit.DAYS);
        // podejście 1 (przedwczoraj): 20 s + 30 s + 60 s = 110 s, zakończone sesją rundy
        // podejście 2 (teraz): po przerwie 2 dni; 20 s + 60 s = 80 s, trwa
        String events = "[" + String.join(",",
            ev("a", "I ___ happy.→am", true, t0), ev("b", "He ___ tall.→is", false, t0.plusSeconds(30)), ev("c", "He ___ tall.→is", true, t0.plusSeconds(90)),
            ev("d", "I ___ happy.→am", true, now.minusSeconds(120)), ev("e", "He ___ tall.→is", true, now.minusSeconds(60))) + "]";
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(events)).andExpect(jsonPath("$.added").value(5));
        mvc.perform(post("/api/sessions").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":\"s1\",\"setIds\":[\"be\"],\"mode\":\"nauka\",\"questions\":3,\"correct\":2,\"startedAt\":\"" + t0
                    + "\",\"endedAt\":\"" + t0.plusSeconds(100) + "\"}"))
            .andExpect(status().isOk());
        // cel powstaje między podejściami: liczy się do niego tylko drugie
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"be\",\"setIds\":[\"be\"],\"need\":2}"))
            .andExpect(status().isOk());
        // cel „utworzony” wczoraj — między podejściami
        jdbc.update("UPDATE goal SET created_at = ?", now.minus(1, ChronoUnit.DAYS).toString());
        mvc.perform(get("/api/stats/time").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.monthSeconds").value(190))
            .andExpect(jsonPath("$.weekSeconds").value(190))
            .andExpect(jsonPath("$.days", hasSize(30)))
            .andExpect(jsonPath("$.recent", hasSize(2)))
            .andExpect(jsonPath("$.recent[0].seconds").value(80))
            .andExpect(jsonPath("$.recent[0].live").value(true))
            .andExpect(jsonPath("$.recent[0].finished").value(false))
            .andExpect(jsonPath("$.recent[1].seconds").value(110))
            .andExpect(jsonPath("$.recent[1].answers").value(3))
            .andExpect(jsonPath("$.recent[1].wrong").value(1))
            .andExpect(jsonPath("$.recent[1].finished").value(true))
            .andExpect(jsonPath("$.recent[1].mode").value("nauka"))
            .andExpect(jsonPath("$.recent[1].sets[0].name").value("to be: am / is / are"))
            .andExpect(jsonPath("$.setSeconds.be").value(190))
            .andExpect(jsonPath("$.goalSeconds.1").value(80))
            .andExpect(jsonPath("$.recent[0].goals[0].name").value("be"))
            .andExpect(jsonPath("$.recent[1].goals", hasSize(0)));
    }
}
