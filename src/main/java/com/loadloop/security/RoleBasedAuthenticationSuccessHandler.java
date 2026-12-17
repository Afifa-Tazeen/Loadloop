package com.loadloop.security;

import com.loadloop.entity.Role;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Directs authenticated users straight to their role-specific LoadLoop dashboard.
 */
@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails userDetails) {
            if (userDetails.getRole() == Role.TRUCK_OWNER) {
                response.sendRedirect(request.getContextPath() + "/owner/dashboard");
                return;
            }
            if (userDetails.getRole() == Role.BUSINESS_OWNER) {
                response.sendRedirect(request.getContextPath() + "/business/dashboard");
                return;
            }
        }
        response.sendRedirect(request.getContextPath() + "/");
    }
}
