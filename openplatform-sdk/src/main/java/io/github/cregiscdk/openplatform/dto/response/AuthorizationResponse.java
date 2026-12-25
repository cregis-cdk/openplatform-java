package io.github.cregiscdk.openplatform.dto.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * Authorization response.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuthorizationResponse {
    @JsonAlias("authorizeId")
    private String authorizationId;
    private String authorizeUrl;
    private Long expiresIn;
}
