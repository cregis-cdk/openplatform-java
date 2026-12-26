package io.github.cregiscdk.openplatform;

import io.github.cregiscdk.openplatform.core.config.SdkConfig;
import io.github.cregiscdk.openplatform.core.http.HttpClient;

/**
 * Deprecated alias for {@link CregisCdkClient}.
 *
 * @deprecated use {@link CregisCdkClient} instead.
 */
@Deprecated
public class CregisClient extends CregisCdkClient {

    public CregisClient(SdkConfig config) {
        super(config);
    }

    public CregisClient(SdkConfig config, HttpClient httpClient) {
        super(config, httpClient);
    }
}
