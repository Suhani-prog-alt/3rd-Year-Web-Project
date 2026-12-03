package com.venturearena.backend.dto;

import com.venturearena.backend.enums.PitchState;
import java.util.Map;

public record PitchExtractionResponse(
        Long pitchId,
        String fileName,
        int pageCount,
        String extractedText,
        Map<String, String> preparedFields,
        boolean aiStructuredExtractionApplied,
        PitchState status
) {
}
