package com.venturearena.backend.service;

import com.venturearena.backend.dto.PitchExtractionResponse;
import com.venturearena.backend.entity.Pitch;
import com.venturearena.backend.enums.PitchState;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import com.venturearena.backend.exception.ResourceNotFoundException;
import com.venturearena.backend.repository.PitchRepository;
import com.venturearena.backend.validation.FileValidationUtil;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class PitchExtractionService {

    private final PitchRepository pitchRepository;
    private final com.venturearena.backend.repository.StartupRepository startupRepository;
    private final AiEngineClient aiEngineClient;

    public PitchExtractionService(
            PitchRepository pitchRepository,
            com.venturearena.backend.repository.StartupRepository startupRepository,
            AiEngineClient aiEngineClient) {
        this.pitchRepository = pitchRepository;
        this.startupRepository = startupRepository;
        this.aiEngineClient = aiEngineClient;
    }

    @Transactional
    public PitchExtractionResponse extractAndStorePdf(Long pitchId, MultipartFile file) {
        FileValidationUtil.validatePdfUpload(file);

        Pitch pitch;
        if (pitchId != null) {
            pitch = pitchRepository.findByIdWithStartup(pitchId)
                    .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));
        } else {
            com.venturearena.backend.entity.Startup startup = new com.venturearena.backend.entity.Startup();
            String baseName = file.getOriginalFilename() != null
                    ? file.getOriginalFilename().replaceFirst("(?i)\\.pdf$", "").trim()
                    : "";
            startup.setStartupName(baseName.isBlank() ? "Uploaded Startup" : baseName);
            startup = startupRepository.save(startup);

            pitch = new Pitch();
            pitch.setStartup(startup);
            pitch.setStatus(PitchState.CREATED);
            pitch = pitchRepository.save(pitch);
        }

        if (pitch.getStatus() == PitchState.DEAL_ACCEPTED || pitch.getStatus() == PitchState.COMPLETED) {
            throw new InvalidStateTransitionException("Cannot upload a new pitch deck after deal closure");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessValidationException("Unable to read uploaded PDF file: " + ex.getMessage());
        }
        FileValidationUtil.validatePdfMagicBytes(bytes);

        String extractedText;
        int pageCount;
        try (PDDocument document = Loader.loadPDF(bytes)) {
            pageCount = document.getNumberOfPages();
            if (pageCount > 25) {
                throw new BusinessValidationException("PDF must have at most 25 pages");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            extractedText = stripper.getText(document).trim();
        } catch (IOException ex) {
            throw new BusinessValidationException("Unable to read or parse uploaded PDF file: " + ex.getMessage());
        }

        if (extractedText.isBlank()) {
            throw new BusinessValidationException("Uploaded PDF contains no extractable text");
        }

        Map<String, String> preparedFields = aiEngineClient.extractStructuredFields(extractedText);

        pitch.setExtractedText(extractedText);
        if (pitch.getProblemStatement() == null && preparedFields.containsKey("problemStatement")) {
            pitch.setProblemStatement(preparedFields.get("problemStatement"));
        }
        if (pitch.getProposedSolution() == null && preparedFields.containsKey("proposedSolution")) {
            pitch.setProposedSolution(preparedFields.get("proposedSolution"));
        }
        if (pitch.getTraction() == null && preparedFields.containsKey("traction")) {
            pitch.setTraction(preparedFields.get("traction"));
        }
        if (pitch.getTeamDetails() == null && preparedFields.containsKey("teamDetails")) {
            pitch.setTeamDetails(preparedFields.get("teamDetails"));
        }

        if (pitch.getStatus() == PitchState.CREATED) {
            pitch.setStatus(PitchState.PITCH_UPLOADED);
        }

        pitchRepository.save(pitch);

        return new PitchExtractionResponse(
                pitch.getId(),
                file.getOriginalFilename(),
                pageCount,
                extractedText,
                preparedFields,
                aiEngineClient.isLiveAiConnected(),
                pitch.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> extractRawPdfPreview(MultipartFile file) {
        FileValidationUtil.validatePdfUpload(file);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessValidationException("Unable to read uploaded PDF file: " + ex.getMessage());
        }
        FileValidationUtil.validatePdfMagicBytes(bytes);
        try (PDDocument document = Loader.loadPDF(bytes)) {
            int pages = document.getNumberOfPages();
            if (pages > 25) {
                throw new BusinessValidationException("PDF must have at most 25 pages");
            }
            String text = new PDFTextStripper().getText(document).trim();
            if (text.isBlank()) {
                throw new BusinessValidationException("Uploaded PDF contains no extractable text");
            }
            return Map.of("text", text, "pages", pages);
        } catch (IOException ex) {
            throw new BusinessValidationException("Unable to parse uploaded PDF file: " + ex.getMessage());
        }
    }
}
