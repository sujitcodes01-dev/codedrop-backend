package com.sujitCodes01.CodeDrop.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Response returned immediately after a code snippet is created.
 * Includes the accessCode so the frontend can build a share URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCodeResponseDto {

    private String accessCode;
    private String content;
    private String language;
    private Instant createdAt;
    private Instant expiresAt;
}
