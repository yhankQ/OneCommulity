package com.onecommunity.property.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AdminAiChatRequest;
import com.onecommunity.property.controller.dto.AdminAiProviderConfigSaveRequest;
import com.onecommunity.property.controller.dto.AdminAiSummaryRecordSaveRequest;
import com.onecommunity.property.controller.dto.OwnerAiImageSummaryRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.AiProviderConfigEntity;
import com.onecommunity.property.domain.entity.AiSummaryRecordEntity;
import com.onecommunity.property.domain.model.AiProviderType;
import com.onecommunity.property.repository.AiProviderConfigRepository;
import com.onecommunity.property.repository.AiSummaryRecordRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

@Service
public class AdminAiService {

    private final AiProviderConfigRepository aiProviderConfigRepository;
    private final AiSummaryRecordRepository aiSummaryRecordRepository;
    private final AiSecretCipher aiSecretCipher;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();

    public AdminAiService(
        AiProviderConfigRepository aiProviderConfigRepository,
        AiSummaryRecordRepository aiSummaryRecordRepository,
        AiSecretCipher aiSecretCipher,
        ObjectMapper objectMapper
    ) {
        this.aiProviderConfigRepository = aiProviderConfigRepository;
        this.aiSummaryRecordRepository = aiSummaryRecordRepository;
        this.aiSecretCipher = aiSecretCipher;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> listProviderConfigs() {
        return aiProviderConfigRepository.findAllByOrderByIdAsc().stream().map(this::toProviderPayload).toList();
    }

    public Map<String, Object> activeProvider() {
        AiProviderConfigEntity config = aiProviderConfigRepository.findByActiveTrue()
            .orElseThrow(() -> new BizException("AI_PROVIDER_NOT_CONFIGURED", "active ai provider is not configured"));
        return toProviderPayload(config);
    }

    @Transactional
    public Map<String, Object> saveProviderConfig(AdminAiProviderConfigSaveRequest request) {
        String providerCode = normalizeProviderCode(request.getProviderCode());
        AiProviderConfigEntity config = aiProviderConfigRepository.findByProviderCode(providerCode)
            .orElseGet(AiProviderConfigEntity::new);
        if (config.getId() == null) {
            config.setProviderCode(providerCode);
            config.setCreatedAt(Instant.now());
        }

        config.setBaseUrl(normalizeBaseUrl(requireText(request.getBaseUrl(), "AI_BASE_URL_REQUIRED", "base url is required")));
        config.setModelName(requireText(request.getModelName(), "AI_MODEL_REQUIRED", "model name is required"));
        if (!isBlank(request.getApiKey())) {
            config.setApiKey(aiSecretCipher.encrypt(request.getApiKey().trim()));
        } else if (isBlank(config.getApiKey())) {
            throw new BizException("AI_API_KEY_REQUIRED", "api key is required");
        }
        config.setEnabled(request.getEnabled() == null || request.getEnabled());
        config.setRemark(trimToNull(request.getRemark()));

        boolean nextActive = Boolean.TRUE.equals(request.getActive());
        if (nextActive) {
            deactivateOthers(providerCode);
            config.setActive(true);
            config.setEnabled(true);
        } else if (request.getActive() != null) {
            config.setActive(false);
        }

        config.setUpdatedAt(Instant.now());
        return toProviderPayload(aiProviderConfigRepository.save(config));
    }

    @Transactional
    public Map<String, Object> activateProvider(String providerCodeRaw) {
        String providerCode = normalizeProviderCode(providerCodeRaw);
        AiProviderConfigEntity config = aiProviderConfigRepository.findByProviderCode(providerCode)
            .orElseThrow(() -> new BizException("AI_PROVIDER_NOT_FOUND", "ai provider config not found"));
        if (isBlank(config.getApiKey())) {
            throw new BizException("AI_API_KEY_REQUIRED", "api key is required before activation");
        }
        deactivateOthers(providerCode);
        config.setActive(true);
        config.setEnabled(true);
        config.setUpdatedAt(Instant.now());
        return toProviderPayload(aiProviderConfigRepository.save(config));
    }

    @Transactional
    public void deleteProvider(String providerCodeRaw) {
        String providerCode = normalizeProviderCode(providerCodeRaw);
        AiProviderConfigEntity config = aiProviderConfigRepository.findByProviderCode(providerCode)
            .orElseThrow(() -> new BizException("AI_PROVIDER_NOT_FOUND", "ai provider config not found"));
        if (config.isActive()) {
            throw new BizException("AI_PROVIDER_ACTIVE_DELETE_FORBIDDEN", "active ai provider cannot be deleted");
        }
        aiProviderConfigRepository.delete(config);
    }

    public Map<String, Object> chat(AdminAiChatRequest request) {
        AiProviderConfigEntity config = resolveProvider(request.getProviderCode());
        if (!config.isEnabled()) {
            throw new BizException("AI_PROVIDER_DISABLED", "ai provider is disabled");
        }
        if (isBlank(config.getApiKey())) {
            throw new BizException("AI_API_KEY_REQUIRED", "api key is required");
        }
        String prompt = requireText(request.getPrompt(), "AI_PROMPT_REQUIRED", "prompt is required");
        String content = invokeChatContent(config, prompt, request.getTemperature(), request.getMaxTokens());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("providerCode", config.getProviderCode());
        payload.put("modelName", config.getModelName());
        payload.put("content", content);
        payload.put("usedAt", Instant.now());
        return payload;
    }

    public Map<String, Object> summarizeOwnerImages(OwnerAiImageSummaryRequest request) {
        AiProviderConfigEntity config = resolveProvider(null);
        if (!config.isEnabled()) {
            throw new BizException("AI_PROVIDER_DISABLED", "ai provider is disabled");
        }
        if (isBlank(config.getApiKey())) {
            throw new BizException("AI_API_KEY_REQUIRED", "api key is required");
        }

        List<String> imageDataUrls = request.getImageDataUrls().stream()
            .filter(v -> !isBlank(v))
            .map(String::trim)
            .toList();
        if (imageDataUrls.isEmpty()) {
            throw new BizException("AI_IMAGE_REQUIRED", "at least one image is required");
        }

        String content = invokeVisionSummary(config, request, imageDataUrls);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("providerCode", config.getProviderCode());
        payload.put("modelName", config.getModelName());
        payload.put("content", content);
        payload.put("usedAt", Instant.now());
        return payload;
    }

    @Transactional
    public Map<String, Object> saveSummaryRecord(AdminAiSummaryRecordSaveRequest request) {
        AiSummaryRecordEntity entity = new AiSummaryRecordEntity();
        entity.setModuleCode(request.getModuleCode().trim().toUpperCase(Locale.ROOT));
        entity.setModuleName(request.getModuleName().trim());
        entity.setProviderCode(trimToNull(request.getProviderCode()));
        entity.setModelName(trimToNull(request.getModelName()));
        entity.setPromptText(trimToNull(request.getPrompt()));
        entity.setSummaryMarkdown(request.getContent().trim());
        entity.setFiltersJson(trimToNull(request.getFiltersJson()));
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        return toSummaryPayload(aiSummaryRecordRepository.save(entity));
    }

    public PagedResponse<Map<String, Object>> listSummaryRecords(String moduleCode, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(1, Math.min(size, 200));
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        Page<AiSummaryRecordEntity> result;
        if (isBlank(moduleCode)) {
            result = aiSummaryRecordRepository.findAllByOrderByCreatedAtDesc(pageable);
        } else {
            result = aiSummaryRecordRepository.findByModuleCodeOrderByCreatedAtDesc(
                moduleCode.trim().toUpperCase(Locale.ROOT),
                pageable
            );
        }
        List<Map<String, Object>> rows = result.getContent().stream().map(this::toSummaryPayload).toList();
        return new PagedResponse<>(rows, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    private AiProviderConfigEntity resolveProvider(String providerCodeRaw) {
        if (!isBlank(providerCodeRaw)) {
            String providerCode = normalizeProviderCode(providerCodeRaw);
            return aiProviderConfigRepository.findByProviderCode(providerCode)
                .orElseThrow(() -> new BizException("AI_PROVIDER_NOT_FOUND", "ai provider config not found"));
        }
        return aiProviderConfigRepository.findByActiveTrue()
            .orElseThrow(() -> new BizException("AI_PROVIDER_NOT_CONFIGURED", "active ai provider is not configured"));
    }

    private String invokeChatContent(AiProviderConfigEntity config, String promptText, Double temperature, Integer maxTokens) {
        try {
            OpenAiApi openAiApi = OpenAiApi.builder()
                .baseUrl(config.getBaseUrl())
                .apiKey(aiSecretCipher.decrypt(config.getApiKey()))
                .build();

            OpenAiChatOptions.Builder optionsBuilder = OpenAiChatOptions.builder().model(config.getModelName());
            if (temperature != null) {
                optionsBuilder.temperature(temperature);
            }
            if (maxTokens != null && maxTokens > 0) {
                optionsBuilder.maxTokens(maxTokens);
            }

            OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(optionsBuilder.build())
                .build();

            ChatResponse response = chatModel.call(new Prompt(promptText));
            String content = response == null || response.getResult() == null || response.getResult().getOutput() == null
                ? null
                : response.getResult().getOutput().getText();
            if (isBlank(content)) {
                throw new BizException("AI_EMPTY_RESPONSE", "empty ai response");
            }
            return content.trim();
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException("AI_CALL_FAILED", "ai invocation failed: " + ex.getMessage());
        }
    }

    private String invokeVisionSummary(AiProviderConfigEntity config, OwnerAiImageSummaryRequest request, List<String> imageDataUrls) {
        try {
            String prompt = buildOwnerVisionPrompt(request);
            List<Map<String, Object>> userContent = new ArrayList<>();
            userContent.add(Map.of("type", "text", "text", prompt));
            for (String imageDataUrl : imageDataUrls) {
                userContent.add(Map.of(
                    "type", "image_url",
                    "image_url", Map.of("url", imageDataUrl)
                ));
            }

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", config.getModelName());
            requestBody.put("messages", List.of(
                Map.of("role", "system", "content", "你是物业客服助手，擅长从图片中提取关键信息并生成报事描述。"),
                Map.of("role", "user", "content", userContent)
            ));
            requestBody.put("temperature", 0.2);
            requestBody.put("max_tokens", 700);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(aiSecretCipher.decrypt(config.getApiKey()));

            String endpoint = config.getBaseUrl() + "/v1/chat/completions";
            ResponseEntity<String> response = restTemplate.postForEntity(endpoint, new HttpEntity<>(requestBody, headers), String.class);
            String body = response.getBody();
            if (isBlank(body)) {
                throw new BizException("AI_EMPTY_RESPONSE", "empty ai response");
            }

            JsonNode root = objectMapper.readTree(body);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new BizException("AI_EMPTY_RESPONSE", "empty ai response");
            }
            JsonNode contentNode = choices.get(0).path("message").path("content");
            String content;
            if (contentNode.isTextual()) {
                content = contentNode.asText();
            } else if (contentNode.isArray()) {
                StringBuilder sb = new StringBuilder();
                for (JsonNode item : contentNode) {
                    String text = item.path("text").asText("");
                    if (!isBlank(text)) {
                        if (!sb.isEmpty()) {
                            sb.append('\n');
                        }
                        sb.append(text.trim());
                    }
                }
                content = sb.toString();
            } else {
                content = "";
            }
            if (isBlank(content)) {
                throw new BizException("AI_EMPTY_RESPONSE", "empty ai response");
            }
            return content.trim();
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException("AI_CALL_FAILED", "ai invocation failed: " + ex.getMessage());
        }
    }

    private String buildOwnerVisionPrompt(OwnerAiImageSummaryRequest request) {
        String category = isBlank(request.getCategory()) ? "未指定" : request.getCategory().trim();
        String location = isBlank(request.getLocationText()) ? "未填写" : request.getLocationText().trim();
        String userHint = isBlank(request.getUserHint()) ? "无" : request.getUserHint().trim();
        return "请阅读上传的报事图片，提取可见问题并生成可直接用于“问题描述”文本。要求：\n"
            + "1) 使用中文，80-180字。\n"
            + "2) 先描述现象，再给出可能影响，不要编造看不到的信息。\n"
            + "3) 若图片信息不足，明确写“图片信息不足，建议补充xxx”。\n"
            + "4) 不要输出Markdown，不要编号，只输出一段可提交文本。\n"
            + "附加信息：\n"
            + "- 报事类型: " + category + "\n"
            + "- 位置: " + location + "\n"
            + "- 业主补充: " + userHint;
    }

    private void deactivateOthers(String providerCode) {
        List<AiProviderConfigEntity> all = aiProviderConfigRepository.findAllByOrderByIdAsc();
        for (AiProviderConfigEntity item : all) {
            boolean shouldActive = providerCode.equals(item.getProviderCode());
            if (item.isActive() != shouldActive) {
                item.setActive(shouldActive);
                item.setUpdatedAt(Instant.now());
                aiProviderConfigRepository.save(item);
            }
        }
    }

    private Map<String, Object> toProviderPayload(AiProviderConfigEntity config) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", config.getId());
        payload.put("providerCode", config.getProviderCode());
        payload.put("baseUrl", config.getBaseUrl());
        payload.put("modelName", config.getModelName());
        payload.put("apiKeyConfigured", !isBlank(config.getApiKey()));
        payload.put("enabled", config.isEnabled());
        payload.put("active", config.isActive());
        payload.put("remark", config.getRemark());
        payload.put("createdAt", config.getCreatedAt());
        payload.put("updatedAt", config.getUpdatedAt());
        return payload;
    }

    private Map<String, Object> toSummaryPayload(AiSummaryRecordEntity entity) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", entity.getId());
        payload.put("moduleCode", entity.getModuleCode());
        payload.put("moduleName", entity.getModuleName());
        payload.put("providerCode", entity.getProviderCode());
        payload.put("modelName", entity.getModelName());
        payload.put("prompt", entity.getPromptText());
        payload.put("content", entity.getSummaryMarkdown());
        payload.put("filtersJson", entity.getFiltersJson());
        payload.put("createdAt", entity.getCreatedAt());
        payload.put("updatedAt", entity.getUpdatedAt());
        return payload;
    }

    private static String normalizeProviderCode(String providerCode) {
        if (isBlank(providerCode)) {
            throw new BizException("AI_PROVIDER_REQUIRED", "provider code is required");
        }
        String normalized = providerCode.trim().toUpperCase(Locale.ROOT);
        try {
            return AiProviderType.valueOf(normalized).name();
        } catch (Exception ignored) {
            throw new BizException("AI_PROVIDER_INVALID", "provider must be OPENAI or MINIMAX");
        }
    }

    private static String requireText(String value, String code, String message) {
        if (isBlank(value)) {
            throw new BizException(code, message);
        }
        return value.trim();
    }

    private static String normalizeBaseUrl(String baseUrl) {
        String v = baseUrl.trim();
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        if (v.toLowerCase(Locale.ROOT).endsWith("/v1")) {
            v = v.substring(0, v.length() - 3);
        }
        return v;
    }

    private static String trimToNull(String value) {
        if (isBlank(value)) {
            return null;
        }
        return value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
