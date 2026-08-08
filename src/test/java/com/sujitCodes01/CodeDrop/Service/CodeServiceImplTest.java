package com.sujitCodes01.CodeDrop.Service;

import com.sujitCodes01.CodeDrop.Dto.CodeResponseDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeRequestDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeResponseDto;
import com.sujitCodes01.CodeDrop.Entity.Code;
import com.sujitCodes01.CodeDrop.Exception.CodeExpiredException;
import com.sujitCodes01.CodeDrop.Exception.CodeNotFoundException;
import com.sujitCodes01.CodeDrop.Repository.CodeRepository;
import com.sujitCodes01.CodeDrop.Service.Impl.CodeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodeServiceImplTest {

    @Mock
    private CodeRepository codeRepository;

    // Real ModelMapper instance — cheap to construct and avoids
    // brittle mocking of simple property mapping behavior.
    private final ModelMapper modelMapper = new ModelMapper();

    private CodeServiceImpl codeService;

    @BeforeEach
    void setUp() {
        codeService = new CodeServiceImpl(codeRepository, modelMapper);
    }

    @Test
    void createNewCode_savesEntityAndReturnsResponseWithAccessCode() {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("console.log('hello');")
                .language("JavaScript")
                .expirationMinutes(30)
                .build();

        when(codeRepository.existsByAccessCode(anyString())).thenReturn(false);
        when(codeRepository.save(any(Code.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateCodeResponseDto response = codeService.createNewCode(request);

        assertThat(response.getAccessCode()).hasSize(6);
        assertThat(response.getAccessCode()).matches("^[A-Z0-9]{6}$");
        assertThat(response.getContent()).isEqualTo("console.log('hello');");
        assertThat(response.getLanguage()).isEqualTo("javascript");
        assertThat(response.getCreatedAt()).isNotNull();
        assertThat(response.getExpiresAt()).isAfter(response.getCreatedAt());

        verify(codeRepository).save(any(Code.class));
    }

    @Test
    void createNewCode_neverAllowsClientSuppliedFieldsToLeakThrough() {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("print('hi')")
                .language("python")
                .expirationMinutes(10)
                .build();

        when(codeRepository.existsByAccessCode(anyString())).thenReturn(false);

        ArgumentCaptor<Code> captor = ArgumentCaptor.forClass(Code.class);
        when(codeRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        codeService.createNewCode(request);

        Code savedCode = captor.getValue();
        assertThat(savedCode.getAccessCode()).isNotBlank();
        assertThat(savedCode.getCreatedAt()).isNotNull();
        assertThat(savedCode.getExpiresAt()).isNotNull();
    }

    @Test
    void createNewCode_regeneratesAccessCodeUntilUnique() {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("code")
                .language("java")
                .expirationMinutes(5)
                .build();

        // First candidate collides, second is unique.
        when(codeRepository.existsByAccessCode(anyString())).thenReturn(true, false);
        when(codeRepository.save(any(Code.class))).thenAnswer(invocation -> invocation.getArgument(0));

        codeService.createNewCode(request);

        verify(codeRepository, times(2)).existsByAccessCode(anyString());
    }

    @Test
    void createNewCode_calculatesExpirationFromExpirationMinutes() {
        CreateCodeRequestDto request = CreateCodeRequestDto.builder()
                .content("code")
                .language("java")
                .expirationMinutes(60)
                .build();

        when(codeRepository.existsByAccessCode(anyString())).thenReturn(false);
        when(codeRepository.save(any(Code.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateCodeResponseDto response = codeService.createNewCode(request);

        long minutesBetween = ChronoUnit.MINUTES.between(response.getCreatedAt(), response.getExpiresAt());
        assertThat(minutesBetween).isEqualTo(60);
    }

    @Test
    void getContentByAccessCode_returnsContentForValidCode() {
        Code code = Code.builder()
                .id(1L)
                .accessCode("A7X92K")
                .content("console.log('hi');")
                .language("javascript")
                .createdAt(Instant.now().minus(5, ChronoUnit.MINUTES))
                .expiresAt(Instant.now().plus(25, ChronoUnit.MINUTES))
                .build();

        when(codeRepository.findByAccessCode("A7X92K")).thenReturn(Optional.of(code));

        CodeResponseDto response = codeService.getContentByAccessCode("A7X92K");

        assertThat(response.getContent()).isEqualTo("console.log('hi');");
        assertThat(response.getLanguage()).isEqualTo("javascript");
        verify(codeRepository, never()).delete(any(Code.class));
    }

    @Test
    void getContentByAccessCode_normalizesAccessCodeBeforeLookup() {
        Code code = Code.builder()
                .id(1L)
                .accessCode("A7X92K")
                .content("code")
                .language("java")
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
                .build();

        when(codeRepository.findByAccessCode("A7X92K")).thenReturn(Optional.of(code));

        codeService.getContentByAccessCode(" a7x92k ");

        verify(codeRepository).findByAccessCode("A7X92K");
    }

    @Test
    void getContentByAccessCode_throwsNotFoundForNonexistentCode() {
        when(codeRepository.findByAccessCode("ZZZZZZ")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> codeService.getContentByAccessCode("ZZZZZZ"))
                .isInstanceOf(CodeNotFoundException.class);
    }

    @Test
    void getContentByAccessCode_throwsExpiredAndDeletesExpiredCode() {
        Code expiredCode = Code.builder()
                .id(1L)
                .accessCode("EXPIRD")
                .content("old code")
                .language("java")
                .createdAt(Instant.now().minus(2, ChronoUnit.HOURS))
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();

        when(codeRepository.findByAccessCode("EXPIRD")).thenReturn(Optional.of(expiredCode));

        assertThatThrownBy(() -> codeService.getContentByAccessCode("EXPIRD"))
                .isInstanceOf(CodeExpiredException.class);

        verify(codeRepository).delete(expiredCode);
    }
}
