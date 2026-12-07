package com.example.notificationservice.Interceptor;

import com.example.notificationservice.config.Security.TokenService;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;

@Component
public class FeignServiceTokenInterceptor implements RequestInterceptor {

    private final TokenService tokenService;

    public FeignServiceTokenInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public void apply(RequestTemplate template) {
        String token = tokenService.getAccessToken();
        template.header("Authorization", "Bearer " + token);
    }
}