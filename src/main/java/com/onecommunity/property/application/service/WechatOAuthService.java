package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.config.WechatOAuthProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class WechatOAuthService {

    private static final long STATE_TTL_SECONDS = 300L;

    private final WechatOAuthProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();
    private final Map<String, Instant> stateStore = new ConcurrentHashMap<>();

    public WechatOAuthService(WechatOAuthProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public Map<String, String> buildAuthorizeUrl(String state) {
        validateConfigured();
        String finalState = (state == null || state.trim().isEmpty())
            ? UUID.randomUUID().toString().replace("-", "")
            : state.trim();
        stateStore.put(finalState, Instant.now().plusSeconds(STATE_TTL_SECONDS));

        URI uri = UriComponentsBuilder.fromHttpUrl("https://open.weixin.qq.com/connect/qrconnect")
            .queryParam("appid", properties.getAppId())
            .queryParam("redirect_uri", properties.getRedirectUri())
            .queryParam("response_type", "code")
            .queryParam("scope", "snsapi_login")
            .queryParam("state", finalState)
            .build(true)
            .toUri();
        String authUrl = uri.toString() + "#wechat_redirect";
        return Map.of("authUrl", authUrl, "state", finalState);
    }

    public String exchangeCodeForOpenId(String code, String state) {
        validateConfigured();
        if (code == null || code.trim().isEmpty()) {
            throw new BizException("WECHAT_CODE_REQUIRED", "wechat code is required");
        }
        if (state == null || state.trim().isEmpty()) {
            throw new BizException("WECHAT_STATE_REQUIRED", "wechat state is required");
        }
        validateState(state.trim());
        return exchangeCodeByOauthApi(code.trim());
    }

    public String exchangeMiniProgramCodeForOpenId(String code) {
        validateConfigured();
        if (code == null || code.trim().isEmpty()) {
            throw new BizException("WECHAT_CODE_REQUIRED", "wechat code is required");
        }
        URI uri = UriComponentsBuilder.fromHttpUrl("https://api.weixin.qq.com/sns/jscode2session")
            .queryParam("appid", properties.getAppId())
            .queryParam("secret", properties.getAppSecret())
            .queryParam("js_code", code.trim())
            .queryParam("grant_type", "authorization_code")
            .build(true)
            .toUri();
        return parseOpenIdFromResponse(uri);
    }

    private String exchangeCodeByOauthApi(String code) {
        URI uri = UriComponentsBuilder.fromHttpUrl("https://api.weixin.qq.com/sns/oauth2/access_token")
            .queryParam("appid", properties.getAppId())
            .queryParam("secret", properties.getAppSecret())
            .queryParam("code", code)
            .queryParam("grant_type", "authorization_code")
            .build(true)
            .toUri();
        return parseOpenIdFromResponse(uri);
    }

    private String parseOpenIdFromResponse(URI uri) {
        String body = restTemplate.getForObject(uri, String.class);
        if (body == null || body.isBlank()) {
            throw new BizException("WECHAT_OAUTH_FAILED", "wechat oauth response is empty");
        }
        try {
            JsonNode json = objectMapper.readTree(body);
            if (json.has("errcode")) {
                String errMsg = json.has("errmsg") ? json.get("errmsg").asText() : "wechat oauth failed";
                throw new BizException("WECHAT_OAUTH_FAILED", errMsg);
            }
            String openId = json.has("openid") ? json.get("openid").asText() : null;
            if (openId == null || openId.isBlank()) {
                throw new BizException("WECHAT_OAUTH_FAILED", "wechat openId is missing");
            }
            return openId;
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BizException("WECHAT_OAUTH_FAILED", "failed to parse wechat oauth response");
        }
    }

    private void validateState(String state) {
        Instant expireAt = stateStore.remove(state);
        if (expireAt == null || Instant.now().isAfter(expireAt)) {
            throw new BizException("WECHAT_STATE_INVALID", "wechat state is invalid or expired");
        }
    }

    private void validateConfigured() {
        if (isBlank(properties.getAppId()) || isBlank(properties.getAppSecret()) || isBlank(properties.getRedirectUri())) {
            throw new BizException("WECHAT_CONFIG_MISSING", "wechat oauth config is missing");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
