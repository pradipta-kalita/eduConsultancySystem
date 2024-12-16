package com.pol.engagement_service.controller;

import com.pol.engagement_service.dto.contact.ContactusRequestDTO;
import com.pol.engagement_service.service.ContactusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ContactusControllerTest {

    @InjectMocks
    private ContactusController contactusController;

    @Mock
    private ContactusService contactusService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createContactUs_ShouldReturnSuccessMessage() {
        // Arrange
        ContactusRequestDTO contactusRequestDTO = new ContactusRequestDTO(
                "John Doe",
                1234567890L,
                "john.doe@example.com",
                "Inquiry",
                "This is a test message."
        );

        // Act
        ResponseEntity<ResponseDTO<Void>> response = contactusController.createContactUs(contactusRequestDTO);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("You have successfully submitted the message");
        assertThat(response.getBody().isSuccess()).isTrue();
        assertThat(response.getBody().getData()).isNull();

        // Verify that the service method was called exactly once
        verify(contactusService, times(1)).createContactUs(contactusRequestDTO);
    }
}
