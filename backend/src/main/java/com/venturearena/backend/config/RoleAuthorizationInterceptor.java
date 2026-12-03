package com.venturearena.backend.config;

import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.exception.UnauthorizedActionException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Locale;

@Component
public class RoleAuthorizationInterceptor implements HandlerInterceptor {

    public static final String ROLE_HEADER = "X-User-Role";

    @Value("${app.security.demo-mode:false}")
    private boolean demoMode;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole == null) {
            return true;
        }

        String roleHeader = request.getHeader(ROLE_HEADER);
        if (roleHeader == null || roleHeader.isBlank()) {
            if (demoMode) {
                return true;
            }
            throw new UnauthorizedActionException("Missing required authentication header: " + ROLE_HEADER);
        }

        UserRole callerRole;
        try {
            callerRole = UserRole.valueOf(roleHeader.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedActionException("Invalid role specified in " + ROLE_HEADER + ": " + roleHeader);
        }

        boolean allowed = Arrays.asList(requireRole.value()).contains(callerRole);
        if (!allowed) {
            throw new UnauthorizedActionException(
                    "Role " + callerRole + " is not authorized to access " + request.getRequestURI());
        }
        return true;
    }
}
