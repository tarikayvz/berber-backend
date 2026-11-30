package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.MediaType;
import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
    "app.security.rate-limit.enabled=true",
    "app.security.rate-limit.general.capacity=3",
    "app.security.rate-limit.general.window=10m",
    "app.security.rate-limit.refresh.capacity=2",
    "app.security.rate-limit.logout.capacity=2",
    "app.security.rate-limit.password.capacity=2",
    "app.security.rate-limit.appointment.capacity=2"
})
class RateLimitAdvancedIntegrationTest extends BaseIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtService jwt;

    private String customerToken() {
        User u = new User();
        u.setName("Rate Limit Test");
        u.setEmail(UUID.randomUUID()+"@example.com");
        u.setPhone("05551234567");
        u.setPassword("unused-test-password");
        u.setRole("CUSTOMER");
        u.setActive(true);
        u.setPasswordChangeRequired(false);
        return jwt.generateToken(users.saveAndFlush(u));
    }

    @Test void userLimitSurvivesIpChanges() throws Exception {
        String token = customerToken();
        for(int i=1;i<=3;i++) profile(token,"192.0.2."+i).andExpect(status().isOk());
        profile(token,"192.0.2.4").andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));
        profile(customerToken(),"192.0.2.4").andExpect(status().isOk());
    }
    private org.springframework.test.web.servlet.ResultActions profile(String token,String ip) throws Exception {
        return mvc.perform(get("/api/customer/profile").header("Authorization","Bearer "+token)
            .with(r->{r.setRemoteAddr(ip);return r;}));
    }
    @Test void generalIpLimit() throws Exception {
        for(int i=0;i<3;i++) mvc.perform(get("/api/hello").with(r->{r.setRemoteAddr("192.0.2.20");return r;})).andExpect(status().isOk());
        mvc.perform(get("/api/hello").with(r->{r.setRemoteAddr("192.0.2.20");return r;})).andExpect(status().isTooManyRequests());
    }
    @Test void refreshLimit() throws Exception { publicLimit("/api/auth/refresh","192.0.2.30"); }
    @Test void logoutLimit() throws Exception { publicLimit("/api/auth/logout","192.0.2.31"); }
    private void publicLimit(String path,String ip) throws Exception {
        for(int i=0;i<3;i++) mvc.perform(post(path).with(r->{r.setRemoteAddr(ip);return r;})
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(i<2?status().isBadRequest():status().isTooManyRequests());
    }
    @Test void passwordLimit() throws Exception {
        String token=customerToken();
        for(int i=0;i<3;i++) mvc.perform(patch("/api/auth/change-password").header("Authorization","Bearer "+token)
            .with(r->{r.setRemoteAddr("192.0.2.40");return r;}).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(i<2?status().isBadRequest():status().isTooManyRequests());
    }
    @Test void appointmentLimit() throws Exception {
        String token=customerToken();
        for(int i=0;i<3;i++) mvc.perform(post("/api/customer/appointments").header("Authorization","Bearer "+token)
            .with(r->{r.setRemoteAddr("192.0.2.41");return r;}).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(i<2?status().isBadRequest():status().isTooManyRequests());
    }
}
