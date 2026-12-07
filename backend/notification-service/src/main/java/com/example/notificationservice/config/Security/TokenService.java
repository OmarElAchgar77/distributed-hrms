package com.example.notificationservice.config.Security;

import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private final OAuth2AuthorizedClientManager authorizedClientManager;

    private static final String REGISTRATION_ID = "keycloak";

    public TokenService(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    public String getAccessToken() {
        OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest
                .withClientRegistrationId(REGISTRATION_ID)
                .principal("notification-service")
                .build();

        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(request);

        if (authorizedClient == null) {
            throw new IllegalStateException("you are not authorized to access the notification-service");
        }

        return authorizedClient.getAccessToken().getTokenValue();
    }
}