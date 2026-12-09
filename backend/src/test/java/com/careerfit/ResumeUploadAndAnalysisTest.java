package com.careerfit;

import com.careerfit.dto.auth.RegisterRequest;
import com.careerfit.dto.resume.LlmResumeAnalysisResult;
import com.careerfit.dto.resume.LlmResumeAnalysisResult.ExtractedSkillItem;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.SkillCategory;
import com.careerfit.service.LlmClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ResumeUploadAndAnalysisTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LlmClientService llmClientService;

    @Test
    void extractsPdfTextAndPersistsAiAnalysis() throws Exception {
        String token = registerUser("resume-user@example.com");

        when(llmClientService.analyzeResume(anyString(), any())).thenReturn(
            new LlmResumeAnalysisResult(
                86,
                ExperienceLevel.MID,
                "Experienced Java and Spring Boot engineer with strong MySQL background.",
                List.of(
                    new ExtractedSkillItem("Java", SkillCategory.LANGUAGE),
                    new ExtractedSkillItem("Spring Boot", SkillCategory.FRAMEWORK),
                    new ExtractedSkillItem("MySQL", SkillCategory.DATABASE)
                ),
                List.of("Clear backend project ownership"),
                List.of("Add quantified throughput or latency benchmarks"),
                List.of("Certifications")
            )
        );

        byte[] pdfBytes = createPdfBytes(
            "Rohan Kulkarni - Java Backend Developer",
            "Skills: Java 21, Spring Boot, MySQL, REST APIs, Docker"
        );

        MockMultipartFile file = new MockMultipartFile(
            "file",
            "rohan_resume.pdf",
            MediaType.APPLICATION_PDF_VALUE,
            pdfBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/resumes/upload")
                .file(file)
                .param("title", "Java Developer Resume")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Java Developer Resume"))
            .andExpect(jsonPath("$.analysisStatus").value("ANALYZED"))
            .andExpect(jsonPath("$.analysis.overallScore").value(86))
            .andExpect(jsonPath("$.skills.length()").value(3))
            .andReturn();

        long resumeId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/resumes/" + resumeId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.extractedText").value(org.hamcrest.Matchers.containsString("Java Backend Developer")));

        // Reject invalid non-PDF file
        MockMultipartFile badFile = new MockMultipartFile("file", "notes.txt", MediaType.TEXT_PLAIN_VALUE, "hello".getBytes());
        mockMvc.perform(multipart("/api/resumes/upload")
                .file(badFile)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest());
    }

    private String registerUser(String email) throws Exception {
        RegisterRequest req = new RegisterRequest("Rohan Kulkarni", email, "Password123!", "Backend Engineer");
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private byte[] createPdfBytes(String line1, String line2) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 720);
                stream.showText(line1);
                stream.newLineAtOffset(0, -20);
                stream.showText(line2);
                stream.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
