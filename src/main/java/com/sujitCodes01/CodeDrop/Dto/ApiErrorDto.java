package com.sujitCodes01.CodeDrop.Dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Standard error payload returned for all failed requests.
 * Never contains stack traces, SQL errors, or other internal details.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorDto {

    private Instant timestamp;
    private int status;
    private String error;
    private String message;
}
