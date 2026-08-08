package com.sujitCodes01.CodeDrop.Service;

import com.sujitCodes01.CodeDrop.Dto.CodeResponseDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeRequestDto;
import com.sujitCodes01.CodeDrop.Dto.CreateCodeResponseDto;

public interface CodeService {

    CreateCodeResponseDto createNewCode(CreateCodeRequestDto request);

    CodeResponseDto getContentByAccessCode(String accessCode);
}
