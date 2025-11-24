package com.example.currency.api;

import com.example.currency.provider.ProviderAggregationService;
import com.example.currency.security.SecurityConfig;
import com.example.currency.security.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RefreshController.class)
@Import({SecurityConfig.class, UserRepository.class})
class RefreshControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProviderAggregationService aggregationService;

    @MockBean
    private UserRepository userRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldTriggerRefresh() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/currencies/refresh")
                .with(csrf()))
                .andExpect(status().isAccepted());

        verify(aggregationService, times(1)).refreshAll();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnAcceptedStatus() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/currencies/refresh")
                .with(csrf()))
                .andExpect(status().isAccepted());
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCannotTriggerRefresh() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/currencies/refresh")
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(aggregationService, times(0)).refreshAll();
    }

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void premiumUserCannotTriggerRefresh() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/currencies/refresh")
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(aggregationService, times(0)).refreshAll();
    }

    @Test
    void unauthenticatedUserCannotTriggerRefresh() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/currencies/refresh")
                .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(aggregationService, times(0)).refreshAll();
    }
}
