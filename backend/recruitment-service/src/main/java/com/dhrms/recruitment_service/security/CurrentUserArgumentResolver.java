package com.dhrms.recruitment_service.security;

import com.dhrms.recruitment_service.exception.UnauthorizedException;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * TEMPORAIRE (développement) : lit l'identité dans les en-têtes X-User-Id et X-User-Roles.
 * À remplacer par la lecture du JWT Keycloak en Phase 5.
 */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return CurrentUser.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String id = webRequest.getHeader("X-User-Id");
        if (id == null || id.isBlank()) {
            throw new UnauthorizedException("Authentication required (temporary header X-User-Id is missing)");
        }
        String rolesHeader = webRequest.getHeader("X-User-Roles");
        Set<String> roles = (rolesHeader == null || rolesHeader.isBlank())
                ? Set.of()
                : Arrays.stream(rolesHeader.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.toSet());
        return new CurrentUser(id.trim(), roles);
    }
}