package org.example.eventpro;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void eventCatalogIsPublic() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedRequestsReceiveJson401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"))
                .andExpect(jsonPath("$.path").value("/api/auth/me"))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"EventPro\""));
    }

    @Test
    void authenticatedUserCanReadOwnIdentity() throws Exception {
        mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, basicAuth("client", "Client@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("client"))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_CLIENT"));
    }

            @Test
            void registeredUserCanLoginAndAuthenticateWithBasicAuth() throws Exception {
            String email = "registered" + System.nanoTime() + "@example.com";
            String password = "secret123";
            String registration = """
                {"name":"New Client","email":"%s","password":"%s","phone":"12345678"}
                """.formatted(email, password);

            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registration))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CLIENT"));

            String login = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(email))
                .andExpect(jsonPath("$.authorities[0]").value("ROLE_CLIENT"));

            mockMvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, basicAuth(email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(email));
            }

    @Test
    void configuredAccountsHaveTheirDocumentedAuthorities() throws Exception {
        String[][] accounts = {
                {"admin", "Admin@123", "ROLE_ADMIN"},
                {"organisateur", "Orga@123", "ROLE_ORGANISATEUR"},
                {"agent", "Agent@123", "ROLE_AGENT_CONTROLE"},
                {"client", "Client@123", "ROLE_CLIENT"}
        };

        for (String[] account : accounts) {
            mockMvc.perform(get("/api/auth/me")
                            .header(HttpHeaders.AUTHORIZATION, basicAuth(account[0], account[1])))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.authorities[0]").value(account[2]));
        }
    }

    @Test
    void onlyAdministratorsCanReadTheDashboard() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth("admin", "Admin@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventCount").exists())
                .andExpect(jsonPath("$.reservationCount").exists())
                .andExpect(jsonPath("$.userCount").exists());

        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth("client", "Client@123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void userWithoutEventManagementRoleReceivesJson403() throws Exception {
        mockMvc.perform(post("/api/events/organizers/1")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth("client", "Client@123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

            @Test
            void promotionCategoryAndFinancialRoutesEnforceTheirRoles() throws Exception {
            String clientAuth = basicAuth("client", "Client@123");

            mockMvc.perform(get("/api/promotions")).andExpect(status().isOk());
            mockMvc.perform(get("/api/categories")).andExpect(status().isOk());

            mockMvc.perform(post("/api/promotions").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/categories").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/evnt-categories").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/payments/1/status").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/payments/1").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/refunds/1/status").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/refunds/1").header(HttpHeaders.AUTHORIZATION, clientAuth))
                .andExpect(status().isForbidden());
            }

    @Test
    void unknownRoutesStillRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/unmapped"))
                .andExpect(status().isUnauthorized());
    }

    private String basicAuth(String username, String password) {
        String credentials = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }
}
