package com.careerfit;

import com.careerfit.config.LlmProperties;
import com.careerfit.dto.resume.LlmResumeAnalysisResult;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.SkillCategory;
import com.careerfit.exception.ExternalServiceException;
import com.careerfit.service.LlmClientService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LlmClientServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void throwsWhenApiKeyIsMissing() {
        LlmProperties props = new LlmProperties();
        props.setApiKey("");

        LlmClientService service = new LlmClientService(RestClient.create(), props, objectMapper);

        assertThatThrownBy(() -> service.analyzeResume("Java Spring Boot developer", "Backend Engineer"))
            .isInstanceOf(ExternalServiceException.class)
            .hasMessageContaining("API key is not configured");
    }

    @Test
    void parsesOpenAiStructuredJsonResponse() {
        LlmProperties props = new LlmProperties();
        props.setProvider("openai");
        props.setApiKey("test-key");
        props.setBaseUrl("https://api.openai.com/v1");
        props.setModel("gpt-4o-mini");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LlmClientService service = new LlmClientService(builder.build(), props, objectMapper);

        String responsePayload = """
            {
              "choices": [
                {
                  "message": {
                    "content": "{\\"overallScore\\": 88, \\"experienceLevel\\": \\"MID\\", \\"summary\\": \\"Strong Java backend profile.\\", \\"skills\\": [{\\"name\\": \\"Java\\", \\"category\\": \\"LANGUAGE\\"}, {\\"name\\": \\"MySQL\\", \\"category\\": \\"DATABASE\\"}], \\"strengths\\": [\\"Clean REST API design\\"], \\"improvementSuggestions\\": [\\"Add system scale metrics\\"], \\"missingSections\\": []}"
                  }
                }
              ]
            }
            """;

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer test-key"))
            .andRespond(withSuccess(responsePayload, MediaType.APPLICATION_JSON));

        LlmResumeAnalysisResult result = service.analyzeResume("Java and MySQL developer", "Backend Engineer");

        assertThat(result.overallScore()).isEqualTo(88);
        assertThat(result.experienceLevel()).isEqualTo(ExperienceLevel.MID);
        assertThat(result.skills()).extracting(LlmResumeAnalysisResult.ExtractedSkillItem::name)
            .containsExactly("Java", "MySQL");
        assertThat(result.skills().get(0).category()).isEqualTo(SkillCategory.LANGUAGE);
        server.verify();
    }

    @Test
    void parsesGeminiStructuredJsonResponse() {
        LlmProperties props = new LlmProperties();
        props.setProvider("gemini");
        props.setApiKey("gem-key");
        props.setBaseUrl("https://generativelanguage.googleapis.com/v1beta");
        props.setModel("gemini-2.0-flash");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LlmClientService service = new LlmClientService(builder.build(), props, objectMapper);

        String responsePayload = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\\"overallScore\\": 79, \\"experienceLevel\\": \\"JUNIOR\\", \\"summary\\": \\"Promising full-stack developer.\\", \\"skills\\": [{\\"name\\": \\"React\\", \\"category\\": \\"FRAMEWORK\\"}], \\"strengths\\": [\\"Frontend UI projects\\"], \\"improvementSuggestions\\": [\\"Expand backend test coverage\\"], \\"missingSections\\": [\\"Certifications\\"]}"
                      }
                    ]
                  }
                }
              ]
            }
            """;

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=gem-key"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess(responsePayload, MediaType.APPLICATION_JSON));

        LlmResumeAnalysisResult result = service.analyzeResume("React developer", "Frontend Engineer");

        assertThat(result.overallScore()).isEqualTo(79);
        assertThat(result.experienceLevel()).isEqualTo(ExperienceLevel.JUNIOR);
        assertThat(result.missingSections()).containsExactly("Certifications");
        server.verify();
    }
}
