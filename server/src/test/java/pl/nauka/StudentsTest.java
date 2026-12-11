package pl.nauka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false",
    "nauka.test.context=students"
})
@AutoConfigureMockMvc
class StudentsTest {

    @Autowired
    MockMvc mvc;

    static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    @DisplayName("[R-51] każdy uczeń ma osobne cele, postęp i statystyki")
    void eachStudentHasOwnGoalsProgressAndStats() throws Exception {
        // pierwszy uczeń (z instalacji) i nowa uczennica
        mvc.perform(json(post("/api/student/name"), "{\"name\":\"Seba\"}")).andExpect(jsonPath("$.id").value(1));
        mvc.perform(json(post("/api/students"), "{\"name\":\"ola\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Ola"));
        mvc.perform(json(post("/api/students"), "{\"name\":\"OLA\"}")).andExpect(status().isConflict());
        String ola = mvc.perform(get("/api/students")).andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].name").value("Ola")).andReturn().getResponse().getContentAsString()
            .replaceAll("(?s).*\"id\":(\\d+),\"name\":\"Ola\".*", "$1");

        // cele: ten sam obszar u dwojga uczniów — oba aktywne
        mvc.perform(json(post("/api/goals"), "{\"areaId\":\"matematyka\",\"name\":\"Tabliczka Seby\",\"setIds\":[\"tab\"]}").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.goal.studentId").value(1));
        mvc.perform(json(post("/api/goals"), "{\"areaId\":\"matematyka\",\"name\":\"Zegar Oli\",\"setIds\":[\"cz-zegar\"],\"studentId\":" + ola + "}")
                .with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.goal.studentId").value(Integer.parseInt(ola)));
        mvc.perform(get("/api/home")).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].goal.goal.name").value("Tabliczka Seby"));
        mvc.perform(get("/api/home").header("X-Student", ola)).andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].goal.goal.name").value("Zegar Oli"));
        mvc.perform(get("/api/goals?student=" + ola).with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/home").header("X-Student", "999")).andExpect(status().isNotFound());

        // odpowiedzi Oli nie liczą się Sebie
        mvc.perform(json(post("/api/events"), "[{\"id\":\"o1\",\"setId\":\"cz-zegar\",\"itemKey\":\"k\",\"correct\":true}]").header("X-Student", ola))
            .andExpect(jsonPath("$.added").value(1));
        mvc.perform(get("/api/progress").header("X-Student", ola)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/progress")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/stats?student=" + ola).with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$.studentName").value("Ola"));

        // usuwa tylko rodzic; potem zaległe odpowiedzi z urządzenia są przyjmowane i pomijane
        mvc.perform(delete("/api/students/" + ola).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(delete("/api/students/" + ola).with(csrf()).with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$.deleted").value(true));
        mvc.perform(json(post("/api/events"), "[{\"id\":\"o2\",\"setId\":\"cz-zegar\",\"itemKey\":\"k\",\"correct\":true}]").header("X-Student", ola))
            .andExpect(status().isOk()).andExpect(jsonPath("$.added").value(0));
        mvc.perform(get("/api/goals").with(user("rodzic").roles("ADMIN"))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(delete("/api/students/1").with(csrf()).with(user("rodzic").roles("ADMIN"))).andExpect(status().isBadRequest());
        mvc.perform(json(put("/api/students/1"), "{\"name\":\"Sebastian\"}")).andExpect(jsonPath("$.name").value("Sebastian"));
    }

    @Test
    @DisplayName("[R-79] motyw klocki i bloki osobno dla każdego ucznia — zmienia tylko rodzic")
    void themePerStudent() throws Exception {
        String id = mvc.perform(json(post("/api/students"), "{\"name\":\"Kuba\"}")).andExpect(jsonPath("$.theme").value("zwykly"))
            .andReturn().getResponse().getContentAsString().replaceAll("(?s).*\"id\":(\\d+).*", "$1");
        mvc.perform(json(put("/api/students/" + id + "/motyw"), "{\"theme\":\"klocki\"}")).andExpect(status().is3xxRedirection());   // tylko rodzic
        mvc.perform(json(put("/api/students/" + id + "/motyw"), "{\"theme\":\"klocki\"}").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$.theme").value("klocki"));
        mvc.perform(get("/api/student").header("X-Student", id)).andExpect(jsonPath("$.theme").value("klocki"));
        mvc.perform(json(put("/api/students/" + id + "/motyw"), "{\"theme\":\"kosmos\"}").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isBadRequest());
        mvc.perform(json(put("/api/students/999/motyw"), "{\"theme\":\"klocki\"}").with(user("rodzic").roles("ADMIN")))
            .andExpect(status().isNotFound());
        // sprzątanie: drugi test liczy uczniów w tej samej bazie
        mvc.perform(delete("/api/students/" + id).with(csrf()).with(user("rodzic").roles("ADMIN"))).andExpect(status().isOk());
    }
}
