package com.supportpilot.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 254) String customerEmail,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 5000) String body) {
}