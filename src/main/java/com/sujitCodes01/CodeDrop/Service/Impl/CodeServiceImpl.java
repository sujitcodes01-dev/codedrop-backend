package com.sujitCodes01.CodeDrop.Service.Impl;

import com.sujitCodes01.CodeDrop.Dto.CodeResponseDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeRequestDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeResponseDto;
import com.sujitCodes01.CodeDrop.Entity.Code;
import com.sujitCodes01.CodeDrop.Exception.CodeExpiredException;
import com.sujitCodes01.CodeDrop.Exception.CodeNotFoundException;
import com.sujitCodes01.CodeDrop.Repository.CodeRepository;
import com.sujitCodes01.CodeDrop.Service.CodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeServiceImpl implements CodeService {

    private final CodeRepository codeRepository;
    private final ModelMapper modelMapper;

    // Characters chosen to avoid ambiguous look-alikes: no O, 0, I, 1.
    private static final String ACCESS_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int ACCESS_CODE_LENGTH = 6;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    public CreateCodeResponseDto createNewCode(CreateCodeRequestDto request) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(request.getExpirationMinutes()));

        Code code = modelMapper.map(request, Code.class);

        // Normalize language for consistent Monaco compatibility. Content is left untouched.
        code.setLanguage(request.getLanguage().trim().toLowerCase());

        // Backend-controlled fields — never trusted from the client.
        code.setAccessCode(generateUniqueAccessCode());
        code.setCreatedAt(now);
        code.setExpiresAt(expiresAt);

        Code savedCode = codeRepository.save(code);

        return modelMapper.map(savedCode, CreateCodeResponseDto.class);
    }

    @Override
    public CodeResponseDto getContentByAccessCode(String accessCode) {
        String normalizedAccessCode = accessCode.trim().toUpperCase();

        Code code = codeRepository.findByAccessCode(normalizedAccessCode)
                .orElseThrow(() -> new CodeNotFoundException(
                        "No code found with access code: " + normalizedAccessCode));

        if (Instant.now().isAfter(code.getExpiresAt())) {
            // Clean up eagerly so the expired row doesn't linger until the scheduler runs.
            codeRepository.delete(code);
            throw new CodeExpiredException(
                    "This code has expired and is no longer available: " + normalizedAccessCode);
        }

        return modelMapper.map(code, CodeResponseDto.class);
    }

    /**
     * Generates a random 6-character uppercase alphanumeric access code
     * and guarantees uniqueness by checking against the repository.
     */
    private String generateUniqueAccessCode() {
        String candidate;
        do {
            candidate = generateAccessCode();
        } while (codeRepository.existsByAccessCode(candidate));
        return candidate;
    }

    private String generateAccessCode() {
        StringBuilder sb = new StringBuilder(ACCESS_CODE_LENGTH);
        for (int i = 0; i < ACCESS_CODE_LENGTH; i++) {
            int index = SECURE_RANDOM.nextInt(ACCESS_CODE_ALPHABET.length());
            sb.append(ACCESS_CODE_ALPHABET.charAt(index));
        }
        return sb.toString();
    }

    /**
     * Runs approximately every 5 minutes and permanently removes
     * any code snippet whose expiration timestamp has already passed.
     */
    @Transactional
    @Scheduled(fixedRate = 300_000)
    public void cleanupExpiredCodes() {
        Instant now = Instant.now();
        codeRepository.deleteByExpiresAtBefore(now);
        log.info("Expired code cleanup executed at {}", now);
    }
}
