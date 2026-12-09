package com.careerfit.service;

import com.careerfit.config.LlmProperties;
import com.careerfit.dto.resume.LlmResumeAnalysisResult;
import com.careerfit.dto.resume.LlmResumeAnalysisResult.ExtractedSkillItem;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.entity.Job;
import com.careerfit.entity.SkillCategory;
import com.careerfit.exception.ExternalServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.*;

@Service
public class LlmClientService {

    private static final Logger log = LoggerFactory.getLogger(LlmClientService.class);
    private static final int MAX_RESUME_CHARS = 16000;

    private final RestClient restClient;
    private final LlmProperties properties;
    private final ObjectMapper objectMapper;

    public LlmClientService(RestClient llmRestClient, LlmProperties properties, ObjectMapper objectMapper) {
        this.restClient = llmRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public LlmResumeAnalysisResult analyzeResume(String resumeText, String targetRole) {
        ensureConfigured();
        String truncatedText = resumeText.length() > MAX_RESUME_CHARS
            ? resumeText.substring(0, MAX_RESUME_CHARS)
            : resumeText;

        String roleHint = StringUtils.hasText(targetRole) ? targetRole : "Not specified";
        String systemPrompt = """
            You are an experienced technical recruiter and engineering hiring manager.
            Analyze the candidate resume text and return ONLY valid JSON with no markdown or extra commentary.
            JSON schema:
            {
              "overallScore": <integer 0-100>,
              "experienceLevel": "<ENTRY|JUNIOR|MID|SENIOR|LEAD>",
              "summary": "<concise 2-3 sentence objective assessment>",
              "skills": [
                { "name": "<canonical skill name>", "category": "<LANGUAGE|FRAMEWORK|DATABASE|CLOUD|TOOL|CONCEPT|OTHER>" }
              ],
              "strengths": ["<specific strength>", "..."],
              "improvementSuggestions": ["<actionable suggestion>", "..."],
              "missingSections": ["<missing resume section if any>", "..."]
            }
            """;

        String userPrompt = "Target role: " + roleHint + "\n\nResume text:\n" + truncatedText;
        String rawJson = executeChatCompletion(systemPrompt, userPrompt);
        return parseResumeAnalysis(rawJson);
    }

    public LlmJobMatchEvaluation evaluateJobMatch(
        String resumeText,
        List<String> resumeSkills,
        Job job,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {
        ensureConfigured();
        String truncatedResume = resumeText != null && resumeText.length() > 6000
            ? resumeText.substring(0, 6000)
            : (resumeText != null ? resumeText : "");

        String systemPrompt = """
            You are a technical talent matching assistant. Evaluate how well the candidate resume fits the job posting.
            Return ONLY valid JSON with no markdown:
            {
              "aiFitScore": <integer 0-100>,
              "recommendationNote": "<2-3 sentence factual explanation referencing aligned experience and specific skill gaps>"
            }
            """;

        String userPrompt = """
            Job Title: %s
            Company: %s
            Experience Level: %s (min %d years)
            Job Description: %s
            Matched Skills: %s
            Missing Skills: %s

            Candidate Skills: %s
            Resume Excerpt:
            %s
            """.formatted(
            job.getTitle(),
            job.getCompany(),
            job.getExperienceLevel(),
            job.getMinYearsExperience(),
            job.getDescription(),
            String.join(", ", matchedSkills),
            String.join(", ", missingSkills),
            String.join(", ", resumeSkills),
            truncatedResume
        );

        String rawJson = executeChatCompletion(systemPrompt, userPrompt);
        return parseJobMatchEvaluation(rawJson);
    }

    private void ensureConfigured() {
        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new ExternalServiceException(
                "AI service API key is not configured. Set LLM_API_KEY (and LLM_PROVIDER / LLM_MODEL) in your environment."
            );
        }
    }

    private String executeChatCompletion(String systemPrompt, String userPrompt) {
        String provider = properties.getProvider() == null
            ? "openai"
            : properties.getProvider().trim().toLowerCase(Locale.ROOT);

        try {
            if ("gemini".equals(provider)) {
                return callGemini(systemPrompt, userPrompt);
            }
            return callOpenAiCompatible(systemPrompt, userPrompt);
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (RestClientException ex) {
            log.error("LLM HTTP request failed for provider={}", provider, ex);
            throw new ExternalServiceException("Failed to reach configured AI service: " + ex.getMessage(), ex);
        } catch (Exception ex) {
            log.error("Unexpected LLM response parsing failure", ex);
            throw new ExternalServiceException("AI service returned an unreadable response", ex);
        }
    }

    private String callOpenAiCompatible(String systemPrompt, String userPrompt) throws Exception {
        String baseUrl = properties.getBaseUrl().replaceAll("/+$", "");
        String endpoint = baseUrl + "/chat/completions";

        Map<String, Object> body = Map.of(
            "model", properties.getModel(),
            "temperature", 0.2,
            "response_format", Map.of("type", "json_object"),
            "messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
            )
        );

        String responseText = restClient.post()
            .uri(endpoint)
            .contentType(MediaType.APPLICATION_JSON)
            .header("Authorization", "Bearer " + properties.getApiKey())
            .body(body)
            .retrieve()
            .body(String.class);

        JsonNode root = objectMapper.readTree(responseText);
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
            throw new ExternalServiceException("AI service returned an empty completion");
        }
        return stripMarkdownFence(contentNode.asText());
    }

    private String callGemini(String systemPrompt, String userPrompt) throws Exception {
        String baseUrl = StringUtils.hasText(properties.getBaseUrl()) && !properties.getBaseUrl().contains("openai.com")
            ? properties.getBaseUrl().replaceAll("/+$", "")
            : "https://generativelanguage.googleapis.com/v1beta";

        String endpoint = baseUrl + "/models/" + properties.getModel() + ":generateContent?key=" + properties.getApiKey();

        Map<String, Object> body = Map.of(
            "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
            "contents", List.of(Map.of("parts", List.of(Map.of("text", userPrompt)))),
            "generationConfig", Map.of(
                "temperature", 0.2,
                "responseMimeType", "application/json"
            )
        );

        String responseText = restClient.post()
            .uri(endpoint)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(String.class);

        JsonNode root = objectMapper.readTree(responseText);
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            throw new ExternalServiceException("Gemini API returned an empty response");
        }
        return stripMarkdownFence(textNode.asText());
    }

    private LlmResumeAnalysisResult parseResumeAnalysis(String rawJson) {
        try {
            JsonNode node = objectMapper.readTree(rawJson);
            int score = clampScore(node.path("overallScore").asInt(70));
            ExperienceLevel level = parseExperienceLevel(node.path("experienceLevel").asText("MID"));
            String summary = node.path("summary").asText("").trim();

            List<ExtractedSkillItem> skills = new ArrayList<>();
            JsonNode skillsNode = node.path("skills");
            if (skillsNode.isArray()) {
                for (JsonNode item : skillsNode) {
                    String name = item.isTextual() ? item.asText() : item.path("name").asText("");
                    if (!name.isBlank()) {
                        SkillCategory category = parseSkillCategory(item.path("category").asText("OTHER"));
                        skills.add(new ExtractedSkillItem(name.trim(), category));
                    }
                }
            }

            return new LlmResumeAnalysisResult(
                score,
                level,
                summary,
                skills,
                readStringList(node.path("strengths")),
                readStringList(node.path("improvementSuggestions")),
                readStringList(node.path("missingSections"))
            );
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to parse AI resume analysis JSON", ex);
        }
    }

    private LlmJobMatchEvaluation parseJobMatchEvaluation(String rawJson) {
        try {
            JsonNode node = objectMapper.readTree(rawJson);
            int aiFitScore = clampScore(node.path("aiFitScore").asInt(50));
            String note = node.path("recommendationNote").asText("").trim();
            return new LlmJobMatchEvaluation(aiFitScore, note);
        } catch (Exception ex) {
            throw new ExternalServiceException("Failed to parse AI job match JSON", ex);
        }
    }

    private List<String> readStringList(JsonNode arrayNode) {
        List<String> values = new ArrayList<>();
        if (arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                String text = item.asText("").trim();
                if (!text.isEmpty()) {
                    values.add(text);
                }
            }
        }
        return values;
    }

    private ExperienceLevel parseExperienceLevel(String raw) {
        try {
            return ExperienceLevel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return ExperienceLevel.MID;
        }
    }

    private SkillCategory parseSkillCategory(String raw) {
        try {
            return SkillCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return SkillCategory.OTHER;
        }
    }

    private int clampScore(int score) {
        return Math.max(0, Math.min(100, score));
    }

    private String stripMarkdownFence(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline != -1) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    public record LlmJobMatchEvaluation(int aiFitScore, String recommendationNote) {
    }
}
