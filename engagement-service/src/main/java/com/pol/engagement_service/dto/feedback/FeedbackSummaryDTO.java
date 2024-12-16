package com.pol.engagement_service.dto.feedback;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class FeedbackSummaryDTO {
    private UUID id;
    private String name;
    private String email;
    private String feedback;
}
