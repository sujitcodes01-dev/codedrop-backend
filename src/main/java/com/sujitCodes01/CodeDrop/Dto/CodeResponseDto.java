package com.sujitCodes01.CodeDrop.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Response returned when a client retrieves a code snippet by its access code.
 * The access code itself is omitted since the client already knows it
 * (it was used to make the request).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeResponseDto {

    private String content;
    private String language;
    private Instant createdAt;
    private Instant expiresAt;
}
