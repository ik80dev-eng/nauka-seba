package pl.nauka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-${random.uuid}.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class MaterialGoalTest {

    @Autowired
    MockMvc mvc;

    @Test
    void seedContainsExistingMaterial() throws Exception {
        mvc.perform(get("/api/areas"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem("angielski")))
            .andExpect(jsonPath("$[*].id", hasItem("matematyka")));
        mvc.perform(get("/api/sets/be")).andExpect(jsonPath("$.items", hasSize(12)));
        mvc.perform(get("/api/sets/dodoes")).andExpect(jsonPath("$.items", hasSize(12)));
        mvc.perform(get("/api/sets/hsi")).andExpect(jsonPath("$.items", hasSize(22)));
        mvc.perform(get("/api/sets/tab")).andExpect(jsonPath("$.items", hasSize(100)));
        mvc.perform(get("/api/sets/pdz"))
            .andExpect(jsonPath("$.items", hasSize(9)))
            .andExpect(jsonPath("$.set.generated").value(true));
        mvc.perform(get("/api/sets/zw")).andExpect(jsonPath("$.items", hasSize(16)));
        // zamiana jednostek, data i czas, kierunki świata
        mvc.perform(get("/api/areas")).andExpect(jsonPath("$[*].id", hasItem("przyroda")));
        mvc.perform(get("/api/sets/jd-dlugosc")).andExpect(jsonPath("$.items", hasSize(18)));
        mvc.perform(get("/api/sets/cz-zegar")).andExpect(jsonPath("$.items", hasSize(14)));
        mvc.perform(get("/api/sets/cz-kalendarz")).andExpect(jsonPath("$.items", hasSize(33)));
        mvc.perform(get("/api/sets/kr-mapa")).andExpect(jsonPath("$.items", hasSize(22)));
        // obrazki: Europa (mapa, flagi), angielski z obrazków, zegary
        mvc.perform(get("/api/sets/eu-mapa-wsch")).andExpect(jsonPath("$.items", hasSize(23)))
            .andExpect(jsonPath("$.items[0].question").value("[europa pl] Jaki kraj jest zaznaczony na mapie?"));
        mvc.perform(get("/api/sets/eu-flagi-zach")).andExpect(jsonPath("$.items", hasSize(23)));
        mvc.perform(get("/api/sets/ob-przedmioty")).andExpect(jsonPath("$.set.topicId").value("obrazki"));
        mvc.perform(get("/api/sets/ob-pory")).andExpect(jsonPath("$.items", hasSize(18)));
        mvc.perform(get("/api/sets/cz-zegary")).andExpect(jsonPath("$.items", hasSize(18)));
        // rozumienie ze słuchu
        mvc.perform(get("/api/sets/sl-slowa")).andExpect(jsonPath("$.items", hasSize(30)))
            .andExpect(jsonPath("$.items[0].answers[0]").value("[ang 1f34c]"));
        mvc.perform(get("/api/sets/sl-teksty")).andExpect(jsonPath("$.set.topicId").value("sluchanie"))
            .andExpect(jsonPath("$.items", hasSize(23)));
        // logika (Mensa)
        mvc.perform(get("/api/sets/lg-matryce")).andExpect(jsonPath("$.set.topicId").value("mensa-figury"))
            .andExpect(jsonPath("$.items", hasSize(23)))
            .andExpect(jsonPath("$.items[0].answers[0]").value("[figura s3e]"));
        mvc.perform(get("/api/sets/lg-ciagi-liczb")).andExpect(jsonPath("$.items", hasSize(24)));
        mvc.perform(get("/api/sets/lg-analogie")).andExpect(jsonPath("$.items", hasSize(22)));
        mvc.perform(get("/api/sets/lg-zagadki")).andExpect(jsonPath("$.set.topicId").value("mensa-zagadki"));
        // R-56: reguły z gry he/she/it jako zestaw generowany
        mvc.perform(get("/api/sets/hsi-reguly")).andExpect(jsonPath("$.set.topicId").value("gra-hsi"))
            .andExpect(jsonPath("$.items", hasSize(8)));
        // R-60, R-11: polski — ortografia i dyktando
        mvc.perform(get("/api/sets/pl-rz-z")).andExpect(jsonPath("$.set.topicId").value("ortografia"))
            .andExpect(jsonPath("$.items", hasSize(26)))
            .andExpect(jsonPath("$.items[0].answers[0]").value("rz")).andExpect(jsonPath("$.items[0].wrong[0]").value("ż"));
        mvc.perform(get("/api/sets/pl-wielka")).andExpect(jsonPath("$.items[0].answers[0]").value("Warszawie"))
            .andExpect(jsonPath("$.items[0].wrong[0]").value("warszawie"));
        mvc.perform(get("/api/sets/pl-nie")).andExpect(jsonPath("$.items[0].answers[0]").value("nie lubię"));
        mvc.perform(get("/api/sets/pl-dyktando-slowa")).andExpect(jsonPath("$.set.topicId").value("dyktando"))
            .andExpect(jsonPath("$.items", hasSize(24)))
            .andExpect(jsonPath("$.items[0].question").value("[dyktuj rzeka] Napisz słowo, które słyszysz."))
            .andExpect(jsonPath("$.items[0].wrong", hasSize(0)));
        // R-62…R-66: angielski — phrasal verbs, conditionals, czasy na osi, słownictwo IT, podobna wymowa
        mvc.perform(get("/api/sets/pv-zdania")).andExpect(jsonPath("$.set.topicId").value("phrasal"))
            .andExpect(jsonPath("$.items", hasSize(61))).andExpect(jsonPath("$.items[0].answers[0]").value("turn on"));
        mvc.perform(get("/api/sets/pv-obrazki")).andExpect(jsonPath("$.items[0].question").value(org.hamcrest.Matchers.startsWith("[obraz ang/23f0.svg]")));
        mvc.perform(get("/api/sets/wr-2")).andExpect(jsonPath("$.items[0].question").value(org.hamcrest.Matchers.startsWith("[warunek 2]")))
            .andExpect(jsonPath("$.items[0].answers[0]").value("were"));
        mvc.perform(get("/api/sets/cz-osie")).andExpect(jsonPath("$.items", hasSize(22)));
        mvc.perform(get("/api/sets/it-ogolne")).andExpect(jsonPath("$.items[?(@.question == '„wdrożyć na serwer” — po angielsku?')].answers[1]",
            org.hamcrest.Matchers.hasItem("deploy")));
        mvc.perform(get("/api/sets/wy-sluch")).andExpect(jsonPath("$.items", hasSize(40)));
        mvc.perform(get("/api/sets/pl-dyktando-zdania")).andExpect(jsonPath("$.items[0].answers[0]").value("Ala ma kota."));
    }

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Autowired
    pl.nauka.material.SeedLoader seed;

    /** Istniejąca baza (np. na malince) dostaje nowe tematy z kolejnej wersji, a zmiany rodzica zostają. */
    @Test
    void seedAddsMissingTopicsToExistingDatabase() throws Exception {
        jdbc.update("DELETE FROM item WHERE set_id LIKE 'kr-%'");
        jdbc.update("DELETE FROM item_set WHERE id LIKE 'kr-%'");
        jdbc.update("DELETE FROM topic WHERE id = 'kierunki'");
        jdbc.update("UPDATE item_set SET name = 'zmienione przez rodzica' WHERE id = 'be'");
        seed.run(null);
        mvc.perform(get("/api/sets/kr-podstawy")).andExpect(status().isOk()).andExpect(jsonPath("$.set.topicId").value("kierunki"));
        mvc.perform(get("/api/sets/be")).andExpect(jsonPath("$.set.name").value("zmienione przez rodzica"));
    }

    @Test
    void onlyAdminCanEditSets() throws Exception {
        String body = "{\"topicId\":\"slowka\",\"name\":\"Kolory\",\"reverse\":false,\"text\":\"czerwony = red\\nzły wiersz\\nniebieski = blue\"}";
        mvc.perform(put("/api/sets/kolory").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().is3xxRedirection());
        mvc.perform(put("/api/sets/kolory").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.set.items").value(2))
            .andExpect(jsonPath("$.errors", hasSize(1)));
        mvc.perform(put("/api/sets/pdz").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"topicId\":\"podzielnosc\",\"name\":\"x\",\"text\":\"a = b\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void goalProgressAndHome() throws Exception {
        mvc.perform(get("/api/goals")).andExpect(status().is3xxRedirection());

        String goal = "{\"areaId\":\"angielski\",\"name\":\"Sprawdzian: be\",\"setIds\":[\"be\"],\"need\":2,"
            + "\"targets\":{\"masteredPct\":50,\"practiceDays\":1}}";
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(goal))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.poolSize").value(12))
            .andExpect(jsonPath("$.achieved").value(false));

        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"zły\",\"setIds\":[\"pdz\"]}"))
            .andExpect(status().isBadRequest());

        // wymóg wymowy (R-27): domyślnie 0 = bez wymogu, rodzic zmienia maks. liczbę prób w istniejącym celu, zakres 0–10
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.goal.sayTries").value(0));
        mvc.perform(put("/api/goals/1/say").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"sayTries\":5}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.goal.sayTries").value(5));
        mvc.perform(put("/api/goals/1/say").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"sayTries\":11}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/goals/1/say").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"sayTries\":1}"))
            .andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.goal.sayTries").value(5));

        mvc.perform(get("/api/home"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].areaId").value("angielski"))
            .andExpect(jsonPath("$[0].app").value("angielski"));

        String events = "[{\"id\":\"e1\",\"setId\":\"be\",\"itemKey\":\"I ___ happy.→am\",\"correct\":true},"
            + "{\"id\":\"e2\",\"setId\":\"be\",\"itemKey\":\"I ___ happy.→am\",\"correct\":true},"
            + "{\"id\":\"e3\",\"setId\":\"be\",\"itemKey\":\"I ___ happy.→am\",\"correct\":true},"
            + "{\"id\":\"e4\",\"setId\":\"be\",\"itemKey\":\"He ___ tall.→is\",\"correct\":false}]";
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(events))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.added").value(4));
        mvc.perform(post("/api/events").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(events))
            .andExpect(jsonPath("$.added").value(0));

        mvc.perform(get("/api/progress").param("set", "be"))
            .andExpect(jsonPath("$[?(@.itemKey == 'I ___ happy.→am')].level", hasItem(3)))
            .andExpect(jsonPath("$[?(@.itemKey == 'He ___ tall.→is')].level", hasItem(0)));

        mvc.perform(get("/api/home"))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id == 'opanowane')].value", hasItem(8)))
            .andExpect(jsonPath("$[0].goal.metrics[?(@.id == 'dni')].met", hasItem(true)));

        mvc.perform(get("/api/goals/1/items")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(12)));

        // nowy cel w tym samym obszarze zastępuje poprzedni (jeden bieżący cel na obszar)
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"Do/Does\",\"setIds\":[\"dodoes\",\"dont\"],\"poolSize\":10}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.poolSize").value(10));
        mvc.perform(get("/api/home"))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].goal.goal.name").value("Do/Does"));
        mvc.perform(get("/api/goals").with(user("rodzic").roles("ADMIN")))
            .andExpect(jsonPath("$[?(@.goal.id == 1)].goal.status", hasItem("zakończony")));
        mvc.perform(get("/api/goals/2/items")).andExpect(jsonPath("$", hasSize(10)));
    }
}
