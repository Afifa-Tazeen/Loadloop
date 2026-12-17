package com.loadloop.controller;

import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Populates shared header/sidebar attributes across all Thymeleaf views.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final NotificationService notificationService;

    public GlobalModelAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute
    public void populateCommonAttributes(
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpServletRequest request,
            Model model) {
        model.addAttribute("currentPath", request.getRequestURI());
        if (principal != null) {
            model.addAttribute("loggedUser", principal);
            model.addAttribute("unreadCount", notificationService.getUnreadCount(principal.getId()));
        } else {
            model.addAttribute("unreadCount", 0L);
        }
    }
}
