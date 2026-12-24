package io.github.cregiskit.openplatform.service;

import io.github.cregiskit.openplatform.core.config.SdkConfig;
import io.github.cregiskit.openplatform.core.http.HttpClient;
import io.github.cregiskit.openplatform.core.sign.Signer;
import io.github.cregiskit.openplatform.dto.request.MerchantRegisterRequest;
import io.github.cregiskit.openplatform.dto.response.MerchantRegisterResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Merchant service - handles enterprise registration.
 * Does NOT require resourceAccessKey; returns one on success.
 * An optional authorizationId may be passed: when present it is sent in
 * {@code basic.authorizationId}, signed with the resource signature, and the
 * gateway derives belongToResourceKey from the authorization record.
 * 典型场景：开发者要把客户企业的金库托管到该企业已开通的 DEDICATED 企业 TEE 环境，
 * 只需传入该企业对应的授权 authorizationId，无需也不能自行指定资源 key 或环境参数。
 */
@Slf4j
public class MerchantService {

    private static final String REGISTER_PATH = "/api/thirdparty/merchant/register";

    private final SdkConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public MerchantService(SdkConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Register merchant enterprise (三方平台注册企业).
     * POST /api/thirdparty/merchant/register
     */
    public MerchantRegisterResponse registerMerchant(MerchantRegisterRequest request) {
        return registerMerchant(request, null);
    }

    /**
     * Register merchant enterprise with an optional authorizationId.
     * When authorizationId is non-blank the request carries it in {@code basic}
     * and is signed with the resource signature; otherwise Basic signature.
     *
     * <p>把客户企业金库托管到已有 DEDICATED 企业 TEE 环境时，传入该企业对应的
     * authorizationId 即可：网关校验授权记录后解析出 resourceKey 并作为
     * {@code business.belongToResourceKey} 转发，由 custody 决定落到的托管环境。</p>
     */
    public MerchantRegisterResponse registerMerchant(MerchantRegisterRequest request, String authorizationId) {
        String url = config.getBaseUrl() + REGISTER_PATH;
        log.debug("POST {}", url);

        return httpClient.post(url, buildJsonBody(request, authorizationId), MerchantRegisterResponse.class);
    }

    public CompletableFuture<MerchantRegisterResponse> registerMerchantAsync(MerchantRegisterRequest request) {
        return registerMerchantAsync(request, null);
    }

    public CompletableFuture<MerchantRegisterResponse> registerMerchantAsync(MerchantRegisterRequest request,
                                                                              String authorizationId) {
        String url = config.getBaseUrl() + REGISTER_PATH;
        log.debug("POST {}", url);

        return httpClient.postAsync(url, buildJsonBody(request, authorizationId), MerchantRegisterResponse.class);
    }

    private String buildJsonBody(MerchantRegisterRequest request, String authorizationId) {
        Map<String, Object> business = objectMapper.convertValue(request, new TypeReference<Map<String, Object>>() {});
        Map<String, Object> basic = hasText(authorizationId)
                ? Signer.buildBasicInfoWithAuthorization(config.getAppId(), config.getAppSecret(),
                        authorizationId, business)
                : Signer.buildBasicInfo(config.getAppId(), config.getAppSecret(), business);
        return Signer.buildSignatureBody(basic, business);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
