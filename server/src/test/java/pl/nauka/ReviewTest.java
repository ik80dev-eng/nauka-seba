package pl.nauka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.nauka.review.ReviewService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=review"
})
@AutoConfigureMockMvc
class ReviewTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ReviewService review;

    private static String ev(String id, String key, boolean ok, Instant at) {
        return "{\"id\":\"" + id + "\",\"setId\":\"be\",\"itemKey\":\"" + key + "\",\"correct\":" + ok + ",\"at\":\"" + at + "\"}";
    }

    @Test
    void powtorkaWOdstepachISeriaDni() throws Exception {
        // bez celu nie ma czego powtarzać, seria zerowa
        mvc.perform(get("/api/review")).andExpect(jsonPath("$.due").value(0)).andExpect(jsonPath("$.items", hasSize(0)));
        mvc.perform(get("/api/streak")).andExpect(jsonPath("$.current").value(0)).andExpect(jsonPath("$.today").value(false));

        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"be\",\"setIds\":[\"be\"],\"need\":2}"))
            .andExpect(status().isOk());
        JsonNode items = json.readTree(mvc.perform(get("/api/sets/be")).andReturn().getResponse().getContentAsString()).path("items");
        String a = items.get(0).path("key").asText(), b = items.get(1).path("key").asText(), c = items.get(2).path("key").asText();
        Instant now = Instant.now(), d1 = now.minus(1, ChronoUnit.DAYS), d2 = now.minus(2, ChronoUnit.DAYS), d10 = now.minus(10, ChronoUnit.DAYS);
        String events = "[" + String.join(",",
            ev("a1", a, true, d2),                                              // poziom 1, 2 dni temu → do powtórki (odstęp 1 dzień)
            ev("b1", b, true, d2), ev("b2", b, true, d2), ev("b3", b, true, d1),  // poziom 3, wczoraj → za 7 dni
            ev("c1", c, true, now),                                             // dziś → jutro
            ev("x1", items.get(3).path("key").asText(), false, d10)) + "]";     // dawno, z przerwą (poziom 0)
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(events))
            .andExpect(jsonPath("$.added").value(6));

        // najbardziej zaległe pierwsze: x (10 dni po), potem a; b i c jeszcze nie
        mvc.perform(get("/api/review"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.due").value(2))
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.items[0].setId").value("be"));
        ReviewService.Review r = review.due(1, now);
        assertThat(r.items()).extracting(i -> i.key()).containsExactlyInAnyOrder(a, items.get(3).path("key").asText());
        // za 8 dni wraca też b (poziom 3, odstęp 7 dni) i c
        assertThat(review.due(1, now.plus(8, ChronoUnit.DAYS)).due()).isEqualTo(4);

        // seria: przedwczoraj, wczoraj, dziś = 3 dni; jutro (bez nauki) nadal 3, ale „dziś jeszcze nie”; pojutrze przerwana
        mvc.perform(get("/api/streak")).andExpect(jsonPath("$.current").value(3)).andExpect(jsonPath("$.best").value(3))
            .andExpect(jsonPath("$.today").value(true));
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Warsaw"));
        assertThat(review.streak(1, today.plusDays(1))).isEqualTo(new ReviewService.Streak(3, 3, false, 4));
        assertThat(review.streak(1, today.plusDays(2)).current()).isZero();

        mvc.perform(get("/api/stats").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.summary.streak").value(3)).andExpect(jsonPath("$.summary.bestStreak").value(3));
        mvc.perform(get("/api/review").header("X-Student", "99")).andExpect(status().isNotFound());
    }
}
