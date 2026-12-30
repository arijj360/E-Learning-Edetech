package tn.esprit.edetech.feedbackservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.edetech.feedbackservice.config.SecurityConfig;
import tn.esprit.edetech.feedbackservice.controllers.FeedbackController;
import tn.esprit.edetech.feedbackservice.dto.FeedbackResponse;
import tn.esprit.edetech.feedbackservice.entities.FeedbackStatus;
import tn.esprit.edetech.feedbackservice.exceptions.GlobalExceptionHandler;
import tn.esprit.edetech.feedbackservice.exceptions.ServiceUnavailableException;
import tn.esprit.edetech.feedbackservice.services.FeedbackService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeedbackController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class SecurityAndControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FeedbackService feedbackService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void helloEndpoint_isPublicWithoutToken() throws Exception {
        when(feedbackService.hello()).thenReturn("hello service feedback");

        mockMvc.perform(get("/api/feedbacks/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("hello service feedback"));
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/feedbacks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validateEndpoint_withApprenantRole_returns403() throws Exception {
        mockMvc.perform(put("/api/feedbacks/1/validate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENANT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trainerId": 9, "comment": "Test", "validated": true}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteEndpoint_withApprenantRole_returns403() throws Exception {
        mockMvc.perform(delete("/api/feedbacks/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void validateEndpoint_withFormateurRole_returns200() throws Exception {
        FeedbackResponse response = new FeedbackResponse(
                1L, 10L, 5L, "Synthèse", 15.0, 14.0, 16.0, "C1",
                FeedbackStatus.VALIDATED, LocalDateTime.now(),
                List.of(), List.of(), List.of());
        when(feedbackService.validateFeedback(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/feedbacks/1/validate")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_FORMATEUR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"trainerId": 9, "comment": "Validé", "validated": true}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void learnerProfileEndpoint_returns503WhenUserProgressServiceDown() throws Exception {
        when(feedbackService.getLearnerProfile(5L))
                .thenThrow(new ServiceUnavailableException("user-progress-service indisponible"));

        mockMvc.perform(get("/api/feedbacks/user/5/profile")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isServiceUnavailable());
    }
}
