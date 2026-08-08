package com.sujitCodes01.CodeDrop.Dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Inbound payload for creating a new shared code snippet.
 *
 * Only these three fields are ever accepted from the client.
 * Backend-controlled fields (id, accessCode, createdAt, expiresAt)
 * are intentionally absent here.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCodeRequestDto {

    @NotBlank(message = "Content cannot be empty")
    @Size(max = 500_000, message = "Content cannot exceed 500,000 characters")
    private String content;

    @NotBlank(message = "Language cannot be empty")
    @Size(max = 50, message = "Language cannot exceed 50 characters")
    private String language;

    @NotNull(message = "Expiration minutes is required")
    @Min(value = 1, message = "Expiration must be at least 1 minute")
    @Max(value = 1440, message = "Expiration cannot exceed 1440 minutes (24 hours)")
    private Integer expirationMinutes;
}
