package io.github.cregiscdk.openplatform.service;

import io.github.cregiscdk.openplatform.core.config.SdkConfig;
import io.github.cregiscdk.openplatform.core.http.HttpClient;
import io.github.cregiscdk.openplatform.core.sign.Signer;
import io.github.cregiscdk.openplatform.dto.request.WhitelistUpdateRequest;
import io.github.cregiscdk.openplatform.dto.response.AuditTaskResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Whitelist service - handles whitelist management.
 */
@Slf4j
public class WhitelistService {

    private final SdkConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public WhitelistService(SdkConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Update whitelist (白名单设置).
     * POST /api/thirdparty/treasury/whitelist-update
     */
    public AuditTaskResponse updateWhitelist(String authorizationId, WhitelistUpdateRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/whitelist-update";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, AuditTaskResponse.class);
    }

    public CompletableFuture<AuditTaskResponse> updateWhitelistAsync(String authorizationId, WhitelistUpdateRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/whitelist-update";
        return httpClient.postAsync(url, jsonBody, AuditTaskResponse.class);
    }
}
