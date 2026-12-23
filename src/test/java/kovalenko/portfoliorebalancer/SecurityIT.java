package kovalenko.portfoliorebalancer;

import kovalenko.portfoliorebalancer.domain.Instrument;
import kovalenko.portfoliorebalancer.dto.InstrumentCreateRequest;
import kovalenko.portfoliorebalancer.service.InstrumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class SecurityIT {

    @Autowired MockMvc mockMvc;
    @Autowired JsonMapper json;
    @Autowired InstrumentService instrumentService;

    @Test
    void deleteRequiresAdminRole() throws Exception {
        Long id = instrumentService.create(new InstrumentCreateRequest(
                UUID.randomUUID().toString().substring(0, 8), "Test", Instrument.Type.STOCK)).id();
        String url = "/api/v1/instruments/" + id;

        mockMvc.perform(delete(url)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(url).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(url).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminStatsAreClosedForUser() throws Exception {
        mockMvc.perform(get("/api/v1/admin/stats").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/stats").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void catalogIsPublicButChangesNeedToken() throws Exception {
        mockMvc.perform(get("/api/v1/instruments")).andExpect(status().isOk());
        postJson("/api/v1/instruments", null, "{}").andExpect(status().isUnauthorized());
    }

    @Test
    void registerHidesPasswordHashAndRejectsDuplicateEmail() throws Exception {
        String body = credentials(randomEmail(), "secret123");

        postJson("/api/v1/auth/register", null, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(content().string(not(containsString("assword"))));
        postJson("/api/v1/auth/register", null, body).andExpect(status().isConflict());
    }

    @Test
    void tooLongPasswordIsRejectedAsBadRequest() throws Exception {
        postJson("/api/v1/auth/register", null, credentials(randomEmail(), "я".repeat(40)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void wrongPasswordGivesProblemDetail() throws Exception {
        String email = randomEmail();
        postJson("/api/v1/auth/register", null, credentials(email, "secret123")).andExpect(status().isCreated());

        postJson("/api/v1/auth/login", null, credentials(email, "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void userWorksOnlyWithOwnPortfolios() throws Exception {
        String ann = registerAndLogin();
        String bob = registerAndLogin();
        String created = postJson("/api/v1/investors/with-portfolio", ann,
                "{\"fullName\":\"Ann Lee\",\"portfolioName\":\"Balanced\",\"toleranceBand\":4.0}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String url = "/api/v1/portfolios/" + json.readTree(created).at("/portfolio/id").asLong();

        mockMvc.perform(get("/api/v1/me/portfolios").header("Authorization", ann))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        mockMvc.perform(get("/api/v1/me/portfolios").header("Authorization", bob))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mockMvc.perform(get(url).header("Authorization", ann)).andExpect(status().isOk());
        mockMvc.perform(get(url).header("Authorization", bob)).andExpect(status().isForbidden());
        mockMvc.perform(patch(url).header("Authorization", bob)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Hacked\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(url).header("Authorization", ann)).andExpect(status().isForbidden());
    }

    private String registerAndLogin() throws Exception {
        String body = credentials(randomEmail(), "secret123");
        postJson("/api/v1/auth/register", null, body).andExpect(status().isCreated());
        String response = postJson("/api/v1/auth/login", null, body)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).at("/accessToken").asString();
    }

    private ResultActions postJson(String url, String authorization, String body) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return mockMvc.perform(request);
    }

    private static String randomEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }
}
