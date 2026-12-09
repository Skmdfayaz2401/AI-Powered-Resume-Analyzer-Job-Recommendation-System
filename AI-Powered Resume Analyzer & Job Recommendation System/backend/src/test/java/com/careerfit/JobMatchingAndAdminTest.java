package com.careerfit;

import com.careerfit.dto.admin.AdminUserUpdateRequest;
import com.careerfit.dto.auth.LoginRequest;
import com.careerfit.dto.job.JobRequest;
import com.careerfit.dto.resume.LlmResumeAnalysisResult;
import com.careerfit.dto.resume.LlmResumeAnalysisResult.ExtractedSkillItem;
import com.careerfit.entity.*;
import com.careerfit.repository.UserRepository;
import com.careerfit.service.LlmClientService;
import com.careerfit.service.LlmClientService.LlmJobMatchEvaluation;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class JobMatchingAndAdminTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private LlmClientService llmClientService;

    @Test
    void adminCreatesJobsAndCandidateComputesJobRecommendations() throws Exception {
        User admin = new User();
        admin.setFullName("Admin User");
        admin.setEmail("admin-test@careerfit.local");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin = userRepository.save(admin);

        String adminToken = login("admin-test@careerfit.local", "AdminPass123!");

        JobRequest jobRequest = new JobRequest(
            "Senior Java Developer",
            "TechCore Systems",
            "Bengaluru",
            EmploymentType.FULL_TIME,
            ExperienceLevel.SENIOR,
            4,
            "25 - 32 LPA",
            "Build scalable backend APIs using Java, Spring Boot, MySQL, and Docker containers.",
            true,
            List.of("Java", "Spring Boot", "MySQL", "Docker")
        );

        MvcResult jobResult = mockMvc.perform(post("/api/jobs")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(jobRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Senior Java Developer"))
            .andExpect(jsonPath("$.requiredSkills.length()").value(4))
            .andReturn();

        long jobId = objectMapper.readTree(jobResult.getResponse().getContentAsString()).get("id").asLong();

        // Candidate registers and uploads resume
        String candidateJson = """
            {"fullName":"Meera Iyer","email":"meera@example.com","password":"Password123!","targetRole":"Java Developer"}
            """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(candidateJson))
            .andExpect(status().isCreated())
            .andReturn();
        String candidateToken = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("accessToken").asText();
        long candidateId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("user").get("id").asLong();

        // Candidate cannot access admin overview
        mockMvc.perform(get("/api/admin/overview")
                .header("Authorization", "Bearer " + candidateToken))
            .andExpect(status().isForbidden());

        when(llmClientService.analyzeResume(anyString(), any())).thenReturn(
            new LlmResumeAnalysisResult(
                82,
                ExperienceLevel.MID,
                "Strong Java and Spring Boot background.",
                List.of(
                    new ExtractedSkillItem("Java", SkillCategory.LANGUAGE),
                    new ExtractedSkillItem("Spring Boot", SkillCategory.FRAMEWORK),
                    new ExtractedSkillItem("MySQL", SkillCategory.DATABASE)
                ),
                List.of("Strong REST API engineering"),
                List.of("Add Docker and Kubernetes deployment details"),
                List.of()
            )
        );
        when(llmClientService.evaluateJobMatch(anyString(), anyList(), any(), anyList(), anyList()))
            .thenReturn(new LlmJobMatchEvaluation(85, "Matches 3 of 4 core backend skills; missing Docker."));

        byte[] pdfBytes = createPdfBytes("Meera Iyer - Java Engineer", "Java, Spring Boot, MySQL");
        MockMultipartFile file = new MockMultipartFile("file", "meera.pdf", MediaType.APPLICATION_PDF_VALUE, pdfBytes);

        MvcResult uploadRes = mockMvc.perform(multipart("/api/resumes/upload")
                .file(file)
                .header("Authorization", "Bearer " + candidateToken))
            .andExpect(status().isCreated())
            .andReturn();
        long resumeId = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("id").asLong();

        // Compute job recommendations
        mockMvc.perform(post("/api/matches/resume/" + resumeId + "/compute")
                .header("Authorization", "Bearer " + candidateToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].jobId").value(jobId))
            .andExpect(jsonPath("$[0].skillMatchPercentage").value(75))
            .andExpect(jsonPath("$[0].matchedSkills.length()").value(3))
            .andExpect(jsonPath("$[0].missingSkills[0]").value("Docker"));

        // Admin overview & user role update
        mockMvc.perform(get("/api/admin/overview")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalJobs").value(1))
            .andExpect(jsonPath("$.totalUsers").value(2));

        mockMvc.perform(put("/api/admin/users/" + candidateId)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AdminUserUpdateRequest(Role.USER, false))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false));
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
            .andExpect(status().isOk())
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
