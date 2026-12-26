package io.github.cregiscdk.openplatform;

import io.github.cregiscdk.openplatform.core.config.SdkConfig;
import io.github.cregiscdk.openplatform.core.config.SdkConfigValidator;
import io.github.cregiscdk.openplatform.core.http.HttpClient;
import io.github.cregiscdk.openplatform.core.http.OkHttpClientAdapter;
import io.github.cregiscdk.openplatform.core.callback.CallbackService;
import io.github.cregiscdk.openplatform.core.callback.CallbackHandler;
import io.github.cregiscdk.openplatform.core.error.CregisSdkException;
import io.github.cregiscdk.openplatform.core.error.SdkErrorCode;
import io.github.cregiscdk.openplatform.service.BoardService;
import io.github.cregiscdk.openplatform.service.FundControlService;
import io.github.cregiscdk.openplatform.service.MerchantService;
import io.github.cregiscdk.openplatform.service.OAuthService;
import io.github.cregiscdk.openplatform.service.PayoutService;
import io.github.cregiscdk.openplatform.service.TransactionService;
import io.github.cregiscdk.openplatform.service.TreasuryService;
import io.github.cregiscdk.openplatform.service.UserService;
import io.github.cregiscdk.openplatform.service.WhitelistService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import lombok.ToString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Cregis SDK facade - unified entry point for all API operations.
 *
 * Usage:
 * <pre>
 *   SdkConfig config = SdkConfig.builder()
 *       .appId("your-app-id")
 *       .appSecret("your-app-secret")
 *       .baseUrl("https://api.cregis.com")
 *       .build();
 *
 *   CregisCdkClient client = new CregisCdkClient(config);
 *   TreasuryUnitResponse unit = client.treasury().createTreasuryUnit("resource-access-key", request);
 * </pre>
 */
@Getter
@ToString(exclude = "appSecret")
public class CregisCdkClient {

    private static final Logger log = LoggerFactory.getLogger(CregisCdkClient.class);

    private final SdkConfig config;
    private final String appId;
    private final String appSecret;
    private final HttpClient httpClient;

    private final OAuthService oauthService;
    private final TreasuryService treasuryService;
    private final PayoutService payoutService;
    private final TransactionService transactionService;
    private final MerchantService merchantService;
    private final UserService userService;
    private final BoardService boardService;
    private final FundControlService fundControlService;
    private final WhitelistService whitelistService;
    private final CallbackService callbackService;

    /**
     * Create a new CregisCdkClient with default OkHttp implementation.
     */
    public CregisCdkClient(SdkConfig config) {
        this(config, null);
    }

    /**
     * Create a new CregisCdkClient with a custom HttpClient.
     * If httpClient is null, uses OkHttpClientAdapter.
     */
    public CregisCdkClient(SdkConfig config, HttpClient httpClient) {
        SdkConfigValidator.validate(config);

        this.config = config;
        this.appId = config.getAppId();
        this.appSecret = config.getAppSecret();
        this.httpClient = httpClient != null ? httpClient : new OkHttpClientAdapter(
                config.getConnectTimeout(),
                config.getReadTimeout(),
                50,
                300
        );

        this.oauthService = new OAuthService(config, this.httpClient);
        this.treasuryService = new TreasuryService(config, this.httpClient);
        this.payoutService = new PayoutService(config, this.httpClient);
        this.transactionService = new TransactionService(config, this.httpClient);
        this.merchantService = new MerchantService(config, this.httpClient);
        this.userService = new UserService(config, this.httpClient);
        this.boardService = new BoardService(config, this.httpClient);
        this.fundControlService = new FundControlService(config, this.httpClient);
        this.whitelistService = new WhitelistService(config, this.httpClient);
        this.callbackService = new CallbackService();

        log.info("Cregis SDK initialized for appId={}", maskAuthorizationId(appId));
    }

    /** OAuth / Authorization service. */
    public OAuthService oauth() {
        return oauthService;
    }

    /** Treasury Unit service. */
    public TreasuryService treasury() {
        return treasuryService;
    }

    /** Payout service. */
    public PayoutService payout() {
        return payoutService;
    }

    /** Transaction service. */
    public TransactionService transaction() {
        return transactionService;
    }

    /** Merchant service — enterprise registration (no resourceAccessKey needed). */
    public MerchantService merchant() {
        return merchantService;
    }

    /** User service — user management for third-party platforms. */
    public UserService user() {
        return userService;
    }

    /** Board service — guardian board (护卫队) initialization. */
    public BoardService board() {
        return boardService;
    }

    /** Fund control service — fund control rule updates. */
    public FundControlService fundControl() {
        return fundControlService;
    }

    /** Whitelist service — whitelist management. */
    public WhitelistService whitelist() {
        return whitelistService;
    }

    /** Callback service — HMAC-SHA256 signature verification for pushed callbacks. */
    public CallbackService callback() {
        return callbackService;
    }

    /**
     * Verify a callback and dispatch to the business handler.
     *
     * <p>Metadata is read directly from the incoming HTTP request headers, mirroring
     * the Node.js SDK where the raw {@code req} object is passed in:
     * <pre>{@code
     * @PostMapping("/cregis/callback")
     * public void callback(@RequestBody Map<String, Object> body, HttpServletRequest request) {
     *     client.onCallback(request, body, (payload, event) -> {
     *         // business logic
     *     });
     * }
     * }</pre>
     *
     * <p>Defences applied before the handler runs:
     * <ul>
     *   <li>{@code X-App-Id} must match the configured {@code appId}</li>
     *   <li>{@code X-Timestamp} must be within {@code callbackTimestampToleranceMs}
     *       (default 5 minutes)</li>
     *   <li>the HMAC-SHA256 signature must verify over the parsed body</li>
     * </ul>
     *
     * <p>Signature verification requires the body exactly as sent by the
     * platform; do not mutate the map before calling this method.
     *
     * @param request the raw HTTP request carrying the metadata headers
     * @param data    the callback body (business data)
     * @param handler the business handler invoked with the verified data and
     *                the event name ({@code null} when {@code X-Event} is absent)
     */
    public void onCallback(HttpServletRequest request, Map<String, Object> data,
                           CallbackHandler handler) {
        if (request == null) {
            throw new CregisSdkException(
                    SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                    "Missing callback request"
            );
        }

        String appId = request.getHeader("X-App-Id");
        String timestamp = request.getHeader("X-Timestamp");
        String signature = request.getHeader("X-Signature");
        String event = request.getHeader("X-Event");

        if (appId == null || timestamp == null || signature == null) {
            throw new CregisSdkException(
                    SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                    "Missing required callback metadata (appId, timestamp, signature)"
            );
        }

        // The signature header must belong to this application.
        if (!this.appId.equals(appId)) {
            throw new CregisSdkException(
                    SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                    "Callback appId does not match the configured appId"
            );
        }

        // Replay protection: X-Timestamp carries epoch milliseconds.
        long tolerance = config.getCallbackTimestampToleranceMs();
        if (tolerance > 0) {
            long ts;
            try {
                ts = Long.parseLong(timestamp);
            } catch (NumberFormatException e) {
                throw new CregisSdkException(
                        SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                        "Callback timestamp is not a valid millisecond value"
                );
            }
            if (Math.abs(System.currentTimeMillis() - ts) > tolerance) {
                throw new CregisSdkException(
                        SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                        "Callback timestamp outside the allowed window"
                );
            }
        }

        boolean valid = callbackService.verifySignature(
                appSecret,
                appId,
                event,
                timestamp,
                signature.replaceFirst("^sha256=", ""),
                data
        );

        if (!valid) {
            throw new CregisSdkException(
                    SdkErrorCode.WEBHOOK_VERIFY_FAILED,
                    "Invalid callback signature"
            );
        }

        handler.handle(data, event);
    }

    /**
     * Mask sensitive ID for logging — show only first 8 characters.
     */
    private String maskAuthorizationId(String id) {
        if (id == null || id.length() <= 8) {
            return id;
        }
        return id.substring(0, 8) + "****";
    }
}
