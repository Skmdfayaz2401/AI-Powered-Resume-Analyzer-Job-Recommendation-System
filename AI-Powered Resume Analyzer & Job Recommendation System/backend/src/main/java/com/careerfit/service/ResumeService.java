package com.careerfit.service;

import com.careerfit.config.LlmProperties;
import com.careerfit.dto.resume.LlmResumeAnalysisResult;
import com.careerfit.dto.resume.ResumeDetailResponse;
import com.careerfit.dto.resume.ResumeSummaryResponse;
import com.careerfit.entity.*;
import com.careerfit.exception.BadRequestException;
import com.careerfit.exception.ExternalServiceException;
import com.careerfit.exception.ResourceNotFoundException;
import com.careerfit.repository.JobMatchRepository;
import com.careerfit.repository.ResumeAnalysisRepository;
import com.careerfit.repository.ResumeRepository;
import com.careerfit.repository.UserRepository;
import com.careerfit.service.SkillService.SkillInput;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final JobMatchRepository jobMatchRepository;
    private final UserRepository userRepository;
    private final PdfTextExtractor pdfTextExtractor;
    private final LlmClientService llmClientService;
    private final SkillService skillService;
    private final LlmProperties llmProperties;
    private final Path uploadRoot;

    public ResumeService(
        ResumeRepository resumeRepository,
        ResumeAnalysisRepository resumeAnalysisRepository,
        JobMatchRepository jobMatchRepository,
        UserRepository userRepository,
        PdfTextExtractor pdfTextExtractor,
        LlmClientService llmClientService,
        SkillService skillService,
        LlmProperties llmProperties,
        @Value("${app.storage.upload-dir}") String uploadDir
    ) {
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.jobMatchRepository = jobMatchRepository;
        this.userRepository = userRepository;
        this.pdfTextExtractor = pdfTextExtractor;
        this.llmClientService = llmClientService;
        this.skillService = skillService;
        this.llmProperties = llmProperties;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public ResumeDetailResponse uploadResume(Long userId, String title, MultipartFile file, boolean runAnalysis) {
        String extractedText = pdfTextExtractor.extractText(file);
        Resume saved = storeResumeRecord(userId, title, file, extractedText);

        if (runAnalysis) {
            try {
                return analyzeResume(userId, saved.getId());
            } catch (ExternalServiceException ex) {
                markAnalysisFailed(saved.getId());
                throw ex;
            }
        }
        return getResumeDetail(userId, saved.getId());
    }

    @Transactional
    protected Resume storeResumeRecord(Long userId, String title, MultipartFile file, String extractedText) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String resolvedTitle = StringUtils.hasText(title)
            ? title.trim()
            : stripExtension(originalFilename);

        if (resolvedTitle.length() > 150) {
            resolvedTitle = resolvedTitle.substring(0, 150);
        }

        Path destination = storePdfFile(userId, file);

        Resume resume = new Resume();
        resume.setUser(user);
        resume.setTitle(resolvedTitle);
        resume.setOriginalFilename(originalFilename);
        resume.setStoragePath(destination.toString());
        resume.setFileSizeBytes(file.getSize());
        resume.setExtractedText(extractedText);
        resume.setAnalysisStatus(AnalysisStatus.UPLOADED);

        return resumeRepository.save(resume);
    }

    @Transactional
    public ResumeDetailResponse analyzeResume(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        if (!StringUtils.hasText(resume.getExtractedText())) {
            throw new BadRequestException("Resume has no extracted text available for analysis");
        }

        LlmResumeAnalysisResult result = llmClientService.analyzeResume(
            resume.getExtractedText(),
            resume.getUser().getTargetRole()
        );

        List<SkillInput> skillInputs = result.skills().stream()
            .map(item -> new SkillInput(item.name(), item.category()))
            .toList();
        Set<Skill> resolvedSkills = skillService.resolveSkills(skillInputs);

        resume.getSkills().clear();
        resume.getSkills().addAll(resolvedSkills);
        resume.setAnalysisStatus(AnalysisStatus.ANALYZED);

        ResumeAnalysis analysis = resume.getAnalysis();
        if (analysis == null) {
            analysis = new ResumeAnalysis();
            analysis.setResume(resume);
        }
        analysis.setOverallScore(result.overallScore());
        analysis.setExperienceLevel(result.experienceLevel());
        analysis.setSummary(result.summary());
        analysis.setStrengths(result.strengths());
        analysis.setImprovementSuggestions(result.improvementSuggestions());
        analysis.setMissingSections(result.missingSections());
        analysis.setLlmProvider(llmProperties.getProvider());
        analysis.setLlmModel(llmProperties.getModel());

        resume.setAnalysis(analysis);
        resumeAnalysisRepository.save(analysis);
        Resume updated = resumeRepository.save(resume);

        return ResumeDetailResponse.from(updated);
    }

    @Transactional
    public void markAnalysisFailed(Long resumeId) {
        resumeRepository.findById(resumeId).ifPresent(resume -> {
            resume.setAnalysisStatus(AnalysisStatus.FAILED);
            resumeRepository.save(resume);
        });
    }

    @Transactional(readOnly = true)
    public List<ResumeSummaryResponse> listUserResumes(Long userId) {
        return resumeRepository.findByUserIdOrderByUploadedAtDesc(userId).stream()
            .map(ResumeSummaryResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public ResumeDetailResponse getResumeDetail(Long userId, Long resumeId) {
        return ResumeDetailResponse.from(findOwnedResume(userId, resumeId));
    }

    @Transactional(readOnly = true)
    public Resource loadResumePdf(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        try {
            Path filePath = Paths.get(resume.getStoragePath()).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume PDF file could not be found on storage");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Invalid resume storage path");
        }
    }

    @Transactional
    public void deleteResume(Long userId, Long resumeId) {
        Resume resume = findOwnedResume(userId, resumeId);
        String storagePath = resume.getStoragePath();

        jobMatchRepository.deleteByResumeId(resume.getId());
        resumeRepository.delete(resume);

        if (StringUtils.hasText(storagePath)) {
            try {
                Files.deleteIfExists(Paths.get(storagePath));
            } catch (IOException ignored) {
                // Keep DB deletion consistent even if storage cleanup encounters an OS file lock
            }
        }
    }

    @Transactional(readOnly = true)
    public Resume findOwnedResume(Long userId, Long resumeId) {
        return resumeRepository.findByIdAndUserId(resumeId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
    }

    private Path storePdfFile(Long userId, MultipartFile file) {
        try {
            Path userDir = uploadRoot.resolve(String.valueOf(userId)).normalize();
            if (!userDir.startsWith(uploadRoot)) {
                throw new BadRequestException("Invalid storage path");
            }
            Files.createDirectories(userDir);
            String storedFileName = UUID.randomUUID() + ".pdf";
            Path target = userDir.resolve(storedFileName);
            Files.write(target, file.getBytes());
            return target;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded resume PDF", ex);
        }
    }

    private String sanitizeFilename(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "resume.pdf";
        }
        String base = Paths.get(filename).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String stripExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx > 0 ? filename.substring(0, idx) : filename;
    }
}
