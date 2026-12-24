package io.github.cregiskit.openplatform.service;

import io.github.cregiskit.openplatform.core.config.SdkConfig;
import io.github.cregiskit.openplatform.core.http.HttpClient;
import io.github.cregiskit.openplatform.core.sign.Signer;
import io.github.cregiskit.openplatform.dto.request.AddUnitCoinsRequest;
import io.github.cregiskit.openplatform.dto.request.CreateCustomUnitRequest;
import io.github.cregiskit.openplatform.dto.request.CreateTreasuryUnitRequest;
import io.github.cregiskit.openplatform.dto.request.CreateUnitAddressRequest;
import io.github.cregiskit.openplatform.dto.request.GetUnitAddressRequest;
import io.github.cregiskit.openplatform.dto.request.ListTreasuryUnitsRequest;
import io.github.cregiskit.openplatform.dto.request.PoolingRequest;
import io.github.cregiskit.openplatform.dto.response.AccountAddressResponse;
import io.github.cregiskit.openplatform.dto.response.AuditTaskResponse;
import io.github.cregiskit.openplatform.dto.response.PageResponse;
import io.github.cregiskit.openplatform.dto.response.PayoutResponse;
import io.github.cregiskit.openplatform.dto.response.TreasuryUnitResponse;
import io.github.cregiskit.openplatform.dto.response.UnitAccountResponse;
import io.github.cregiskit.openplatform.dto.response.UnitAddressResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Treasury service - uses Resource signature (with authorizationId).
 * Handles treasury unit operations including creation, listing, and address management.
 */
@Slf4j
public class TreasuryService {

    private final SdkConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public TreasuryService(SdkConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Create a treasury unit (创建财务单元).
     * POST /api/thirdparty/treasury/create
     */
    public TreasuryUnitResponse createTreasuryUnit(String authorizationId, CreateTreasuryUnitRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, TreasuryUnitResponse.class);
    }

    public CompletableFuture<TreasuryUnitResponse> createTreasuryUnitAsync(String authorizationId, CreateTreasuryUnitRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create";
        return httpClient.postAsync(url, jsonBody, TreasuryUnitResponse.class);
    }

    /**
     * Create a custom treasury unit (创建自定义结构财务单元).
     * POST /api/thirdparty/treasury/create-custom
     */
    public TreasuryUnitResponse createCustomUnit(String authorizationId, CreateCustomUnitRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-custom";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, TreasuryUnitResponse.class);
    }

    public CompletableFuture<TreasuryUnitResponse> createCustomUnitAsync(String authorizationId, CreateCustomUnitRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-custom";
        return httpClient.postAsync(url, jsonBody, TreasuryUnitResponse.class);
    }

    /**
     * List treasury units (查询财务单元列表).
     * POST /api/thirdparty/treasury/list
     */
    public List<TreasuryUnitResponse> listTreasuryUnits(String authorizationId, ListTreasuryUnitsRequest request) {
        Map<String, Object> business = new LinkedHashMap<>();
        if (request != null) {
            if (request.getPageNum() != null) business.put("pageNum", request.getPageNum());
            if (request.getPageSize() != null) business.put("pageSize", request.getPageSize());
            if (request.getSortFields() != null) business.put("sortFields", request.getSortFields());
        }

        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/list";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<List<TreasuryUnitResponse>>() {});
    }

    public CompletableFuture<List<TreasuryUnitResponse>> listTreasuryUnitsAsync(String authorizationId, ListTreasuryUnitsRequest request) {
        Map<String, Object> business = new LinkedHashMap<>();
        if (request != null) {
            if (request.getPageNum() != null) business.put("pageNum", request.getPageNum());
            if (request.getPageSize() != null) business.put("pageSize", request.getPageSize());
            if (request.getSortFields() != null) business.put("sortFields", request.getSortFields());
        }

        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/list";
        return httpClient.postAsync(url, jsonBody, new TypeReference<List<TreasuryUnitResponse>>() {});
    }

    /**
     * List unit accounts (查询账户列表).
     * POST /api/thirdparty/treasury/list-unit-account/{unitId}
     */
    public List<UnitAccountResponse> listUnitAccount(String authorizationId, Long unitId) {
        Map<String, Object> business = new LinkedHashMap<>();
        business.put("unitId", unitId);

        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/list-unit-account/" + unitId;
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<List<UnitAccountResponse>>() {});
    }

    public CompletableFuture<List<UnitAccountResponse>> listUnitAccountAsync(String authorizationId, Long unitId) {
        Map<String, Object> business = new LinkedHashMap<>();
        business.put("unitId", unitId);

        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/list-unit-account/" + unitId;
        return httpClient.postAsync(url, jsonBody, new TypeReference<List<UnitAccountResponse>>() {});
    }

    /**
     * Create unit address by account type (创建地址).
     * POST /api/thirdparty/treasury/create-unit-address/{unitId}/{accountType}/{network}/{coinId}/{number}
     */
    public AccountAddressResponse[] createUnitAddress(String authorizationId, CreateUnitAddressRequest request) {
        Map<String, Object> business = new LinkedHashMap<>();
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-unit-address/"
                + request.getUnitId() + "/" + request.getAccountType() + "/"
                + request.getNetwork() + "/" + request.getCoinId() + "/" + request.getNumber();
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, AccountAddressResponse[].class);
    }

    public CompletableFuture<AccountAddressResponse[]> createUnitAddressAsync(String authorizationId, CreateUnitAddressRequest request) {
        Map<String, Object> business = new LinkedHashMap<>();
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-unit-address/"
                + request.getUnitId() + "/" + request.getAccountType() + "/"
                + request.getNetwork() + "/" + request.getCoinId() + "/" + request.getNumber();
        return httpClient.postAsync(url, jsonBody, AccountAddressResponse[].class);
    }

    /**
     * Create unit address by account id (根据账户id创建地址).
     * POST /api/thirdparty/treasury/create-unit-address-by-account/{cusAccountId}/{number}
     */
    public List<AccountAddressResponse> createUnitAddressByAccount(String authorizationId, Long cusAccountId, Integer number) {
        Map<String, Object> business = new LinkedHashMap<>();
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-unit-address-by-account/"
                + cusAccountId + "/" + number;
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<List<AccountAddressResponse>>() {});
    }

    public CompletableFuture<List<AccountAddressResponse>> createUnitAddressByAccountAsync(String authorizationId, Long cusAccountId, Integer number) {
        Map<String, Object> business = new LinkedHashMap<>();
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/create-unit-address-by-account/"
                + cusAccountId + "/" + number;

        return httpClient.postAsync(url, jsonBody, new TypeReference<List<AccountAddressResponse>>() {});
    }

    /**
     * Get unit addresses (查询单位地址).
     * POST /api/thirdparty/treasury/address
     *
     * @deprecated 上游已删除按 accountType 的旧接口（/api/third-party/get-unit-address/{key}）。
     *     请改用 {@link #getUnitAddressByAccount(String, Long, GetUnitAddressRequest)}——
     *     按账户（cusAccountId）查询，币种/网络由账户决定，并返回含 {@code balance} 的 VO。
     */
    @Deprecated
    public PageResponse<UnitAddressResponse> getUnitAddress(String authorizationId, GetUnitAddressRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/address";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<PageResponse<UnitAddressResponse>>() {});
    }

    /** @deprecated 同 {@link #getUnitAddress(String, GetUnitAddressRequest)}，改用 getUnitAddressByAccountAsync。 */
    @Deprecated
    public CompletableFuture<PageResponse<UnitAddressResponse>> getUnitAddressAsync(String authorizationId, GetUnitAddressRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/address";
        return httpClient.postAsync(url, jsonBody, new TypeReference<PageResponse<UnitAddressResponse>>() {});
    }

    /**
     * Get unit addresses by account id (按账户查询可用地址，含链上余额).
     * POST /api/thirdparty/treasury/address-by-account/{cusAccountId}
     *
     * <p>币种/网络由账户决定，无需也不应在 {@link GetUnitAddressRequest} 上传 coinId/network。
     * 传入 {@code balanceGt} 时按余额过滤（严格大于、余额降序）；否则按创建时间倒序并回填本页余额。
     */
    public PageResponse<UnitAddressResponse> getUnitAddressByAccount(String authorizationId, Long cusAccountId, GetUnitAddressRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/address-by-account/" + cusAccountId;
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<PageResponse<UnitAddressResponse>>() {});
    }

    /** 异步版 {@link #getUnitAddressByAccount(String, Long, GetUnitAddressRequest)}。 */
    public CompletableFuture<PageResponse<UnitAddressResponse>> getUnitAddressByAccountAsync(String authorizationId, Long cusAccountId, GetUnitAddressRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/address-by-account/" + cusAccountId;
        return httpClient.postAsync(url, jsonBody, new TypeReference<PageResponse<UnitAddressResponse>>() {});
    }

    /**
     * Pooling request (发起归集).
     * POST /api/thirdparty/treasury/pooling
     */
    public PayoutResponse pooling(String authorizationId, PoolingRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/pooling";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, PayoutResponse.class);
    }

    /**
     * Add coins to unit (给财务单元添加币种/网络).
     * POST /api/thirdparty/treasury/add-coins
     */
    public List<AuditTaskResponse> addCoins(String authorizationId, AddUnitCoinsRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/add-coins";
        log.debug("POST {}", url);

        return httpClient.post(url, jsonBody, new TypeReference<List<AuditTaskResponse>>() {});
    }

    public CompletableFuture<List<AuditTaskResponse>> addCoinsAsync(String authorizationId, AddUnitCoinsRequest request) {
        Map<String, Object> business = objectMapper.convertValue(request, Map.class);
        Map<String, Object> basic = Signer.buildBasicInfoWithAuthorization(
                config.getAppId(), config.getAppSecret(), authorizationId, business);
        String jsonBody = Signer.buildSignatureBody(basic, business);

        String url = config.getBaseUrl() + "/api/thirdparty/treasury/add-coins";
        return httpClient.postAsync(url, jsonBody, new TypeReference<List<AuditTaskResponse>>() {});
    }
}
