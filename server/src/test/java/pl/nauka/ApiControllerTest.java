package pl.nauka;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "nauka.admin.password=test-haslo-123",
    "spring.datasource.url=jdbc:sqlite:target/test-nauka.db",
    "server.servlet.session.cookie.secure=false"
})
@AutoConfigureMockMvc
class ApiControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void settingsReadIsPublic() throws Exception {
        mvc.perform(get("/api/settings")).andExpect(status().isOk());
    }

    @Test
    void anonymousCannotWriteSettings() throws Exception {
        mvc.perform(put("/api/settings").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"powtorki\":3}"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void adminPageRequiresLogin() throws Exception {
        mvc.perform(get("/admin/index.html")).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanWriteAndReadSettings() throws Exception {
        mvc.perform(put("/api/settings").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"powtorki\":4}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/settings"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.powtorki").value(4));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void writeWithoutCsrfIsRejected() throws Exception {
        mvc.perform(put("/api/settings")
                .contentType(MediaType.APPLICATION_JSON).content("{\"powtorki\":5}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidJsonIsRejected() throws Exception {
        mvc.perform(put("/api/settings").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("[1,2,3]"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/settings").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{zly json"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("powtorki"))));
    }
}
