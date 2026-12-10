package pl.nauka;

import org.junit.jupiter.api.DisplayName;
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
    @DisplayName("[R-40][R-41][R-42][R-44][R-45][R-46][R-52][R-67] materiał startowy: wszystkie tematy i zestawy")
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
        // R-67: ustawianie wskazówek
        mvc.perform(get("/api/sets/cz-ustaw")).andExpect(jsonPath("$.items", hasSize(24)))
            .andExpect(jsonPath("$.items[14].question").value("[ustaw 8:20] Jest godzina jak na zegarze. Ustaw wskazówki na godzinę za 2 h 30 min."));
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
    }

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Autowired
    pl.nauka.material.SeedLoader seed;

    /** Istniejąca baza (np. na malince) dostaje nowe tematy z kolejnej wersji, a zmiany rodzica zostają. */
    @Test
    @DisplayName("[R-25] istniejąca baza dostaje nowe tematy, zmiany rodzica zostają")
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
    @DisplayName("[R-01][R-03][R-34] tylko rodzic edytuje zestawy; błędne linijki zgłaszane")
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
    @DisplayName("[R-27][R-37][R-38][R-39][R-54][R-55][R-56] cel: wskaźniki, ekran startowy, poznanie, ustawienia")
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
        // domyślnie: test dopiero po poznaniu całej puli w nauce (R-39)
        mvc.perform(get("/api/home")).andExpect(jsonPath("$[0].goal.testUnlocked").value(false));

        // R-54: próg poziomu opanowania i wymóg nauki przed testem ustawiane w celu
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"zły poziom\",\"setIds\":[\"be\"],\"masteredLevel\":6}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"zły próg\",\"setIds\":[\"be\"],\"targets\":{\"testScore\":120}}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"Be — poziom 4\",\"setIds\":[\"be\"],\"masteredLevel\":4,"
                    + "\"learnFirst\":false,\"targets\":{\"masteredPct\":50}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.goal.masteredLevel").value(4))
            .andExpect(jsonPath("$.goal.learnFirst").value(false))
            .andExpect(jsonPath("$.testUnlocked").value(true))
            // „I ___ happy.” ma poziom 3: przy progu 4 jeszcze nie jest opanowane
            .andExpect(jsonPath("$.metrics[?(@.id == 'opanowane')].value", hasItem(0)))
            // R-55, R-56: bez ustawień — wartości domyślne
            .andExpect(jsonPath("$.goal.options.roundSize").value(8))
            .andExpect(jsonPath("$.goal.options.ignoreCase").value(true));

        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"Opcje\",\"setIds\":[\"be\"],"
                    + "\"options\":{\"testOrder\":\"kolejno\",\"answerTest\":\"wpisywanie\",\"ignoreCase\":false,\"testLen\":12}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.goal.options.testOrder").value("kolejno"))
            .andExpect(jsonPath("$.goal.options.answerTest").value("wpisywanie"))
            .andExpect(jsonPath("$.goal.options.ignoreCase").value(false))
            .andExpect(jsonPath("$.goal.options.learnOrder").value("mieszane"));
        mvc.perform(post("/api/goals").with(csrf()).with(user("rodzic").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"areaId\":\"angielski\",\"name\":\"zła opcja\",\"setIds\":[\"be\"],\"options\":{\"answerTest\":\"inaczej\"}}"))
            .andExpect(status().isBadRequest());
    }
}
