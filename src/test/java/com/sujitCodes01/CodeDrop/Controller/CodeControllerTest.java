package com.sujitCodes01.CodeDrop.Controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sujitCodes01.CodeDrop.Dto.CodeResponseDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeRequestDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeResponseDto;
import com.sujitCodes01.CodeDrop.Exception.CodeExpiredException;
import com.sujitCodes01.CodeDrop.Exception.CodeNotFoundException;
import com.sujitCodes01.CodeDrop.Service.CodeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CodeController.class)
class CodeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CodeService codeService;

    @Test
    void createCode_withValidRequest_returns201() throws Exception {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("console.log('Hello World');")
                .language("javascript")
                .expirationMinutes(30)
                .build();

        CreateCodeResponseDto response = CreateCodeResponseDto.builder()
                .accessCode("A7X92K")
                .content("console.log('Hello World');")
                .language("javascript")
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build();

        when(codeService.createNewCode(any(CreateCodeRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessCode").value("A7X92K"))
                .andExpect(jsonPath("$.language").value("javascript"));
    }

    @Test
    void createCode_withBlankContent_returns400() throws Exception {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("")
                .language("javascript")
                .expirationMinutes(30)
                .build();

        mockMvc.perform(post("/api/codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createCode_withExpirationOutOfRange_returns400() throws Exception {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("code")
                .language("java")
                .expirationMinutes(5000)
                .build();

        mockMvc.perform(post("/api/codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getCode_withValidAccessCode_returns200() throws Exception {
        CodeResponseDto response = CodeResponseDto.builder()
                .content("console.log('Hello World');")
                .language("javascript")
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(30, ChronoUnit.MINUTES))
                .build();

        when(codeService.getContentByAccessCode(eq("A7X92K"))).thenReturn(response);

        mockMvc.perform(get("/api/codes/A7X92K"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("console.log('Hello World');"))
                .andExpect(jsonPath("$.language").value("javascript"));
    }

    @Test
    void getCode_withNonexistentAccessCode_returns404() throws Exception {
        when(codeService.getContentByAccessCode(eq("ZZZZZZ")))
                .thenThrow(new CodeNotFoundException("No code found with access code: ZZZZZZ"));

        mockMvc.perform(get("/api/codes/ZZZZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getCode_withExpiredAccessCode_returns410() throws Exception {
        when(codeService.getContentByAccessCode(eq("EXPIRD")))
                .thenThrow(new CodeExpiredException("This code has expired and is no longer available: EXPIRD"));

        mockMvc.perform(get("/api/codes/EXPIRD"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.status").value(410));
    }
}
