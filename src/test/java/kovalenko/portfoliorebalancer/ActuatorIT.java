package kovalenko.portfoliorebalancer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ContainersConfig.class)
class ActuatorIT {

    @Autowired MockMvc mockMvc;

    @Test
    void healthIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void unlistedEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(get("/actuator/env").with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void pageSizeIsCappedByConfiguredMax() throws Exception {
        mockMvc.perform(get("/api/v1/instruments?size=1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void unknownSortFieldIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/instruments?sort=string")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/instruments").param("sort", "[\"name,desc\"]"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/instruments?sort=name,desc")).andExpect(status().isOk());
    }
}
