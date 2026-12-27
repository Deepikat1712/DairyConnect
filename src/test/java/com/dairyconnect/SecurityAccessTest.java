package com.dairyconnect;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTest {
    @Autowired MockMvc mvc;

    @Test
    void publicPagesAreOpen() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register/farmer")).andExpect(status().isOk());
        mvc.perform(get("/register/consumer")).andExpect(status().isOk());
        mvc.perform(get("/register/delivery")).andExpect(status().isOk());
    }

    @Test
    void dashboardsRequireLogin() throws Exception {
        for (String url : new String[]{"/farmer/dashboard", "/consumer/dashboard", "/delivery/dashboard", "/admin/dashboard", "/notifications"}) {
            mvc.perform(get(url)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    @WithMockUser(roles = "CONSUMER")
    void consumerCannotOpenFarmerOrAdminAreas() throws Exception {
        mvc.perform(get("/farmer/dashboard")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
        mvc.perform(get("/delivery/available")).andExpect(status().isForbidden());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/register/farmer")).andExpect(status().isForbidden());
    }
}
