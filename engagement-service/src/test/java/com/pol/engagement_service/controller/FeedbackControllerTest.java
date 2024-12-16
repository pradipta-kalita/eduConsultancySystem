package com.pol.engagement_service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pol.engagement_service.dto.feedback.FeedbackRequestDTO;
import com.pol.engagement_service.service.FeedbackService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FeedbackControllerTest {

    @InjectMocks
    private FeedbackController feedbackController;

    @Mock
    private FeedbackService feedbackService;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(feedbackController).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createFeedback_ShouldReturnSuccessResponse_WhenRequestIsValid() throws Exception {
        // Arrange
        FeedbackRequestDTO feedbackRequestDTO = new FeedbackRequestDTO("John Doe", "john.doe@example.com", "Great service!");

        // Act & Assert
        mockMvc.perform(post("/feedbacks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(feedbackRequestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Feedback successfully sent"));

        verify(feedbackService, times(1)).createFeedback(feedbackRequestDTO);
    }

    @Test
    void createFeedback_ShouldCallServiceAndReturnResponse() {
        // Arrange
        FeedbackRequestDTO feedbackRequestDTO = new FeedbackRequestDTO("John Doe", "john.doe@example.com", "Excellent support!");

        // Act
        ResponseEntity<ResponseDTO<Void>> response = feedbackController.createFeedback(feedbackRequestDTO);

        // Assert
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isTrue();
        assertThat(response.getBody().getMessage()).isEqualTo("Feedback successfully sent");
        verify(feedbackService, times(1)).createFeedback(feedbackRequestDTO);
    }
}
