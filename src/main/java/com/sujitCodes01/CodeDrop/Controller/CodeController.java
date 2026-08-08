package com.sujitCodes01.CodeDrop.Controller;

import com.sujitCodes01.CodeDrop.Dto.CodeResponseDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeRequestDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeResponseDto;
import com.sujitCodes01.CodeDrop.Service.CodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/codes")
public class CodeController {

    private final CodeService codeService;

    @PostMapping
    public ResponseEntity<CreateCodeResponseDto> createCode(
            @Valid @RequestBody CreateCodeRequestDto request) {
        CreateCodeResponseDto response = codeService.createNewCode(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{accessCode}")
    public ResponseEntity<CodeResponseDto> getCode(@PathVariable String accessCode) {
        CodeResponseDto response = codeService.getContentByAccessCode(accessCode);
        return ResponseEntity.ok(response);
    }
}
