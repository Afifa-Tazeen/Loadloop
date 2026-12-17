package com.loadloop.controller;

import com.loadloop.entity.Role;
import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.LoadService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Handles landing page, role-based dashboard redirect, and access denied views.
 */
@Controller
public class HomeController {

    private final LoadService loadService;

    public HomeController(LoadService loadService) {
        this.loadService = loadService;
    }

    @GetMapping("/")
    public String landingPage(Model model) {
        model.addAttribute("stats", loadService.getPlatformStats());
        model.addAttribute("featuredLoads", loadService.getFeaturedAvailableLoads());
        return "index";
    }

    @GetMapping("/dashboard")
    public String redirectDashboard(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return "redirect:/login";
        }
        return principal.getRole() == Role.TRUCK_OWNER
                ? "redirect:/owner/dashboard"
                : "redirect:/business/dashboard";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Restricted");
        model.addAttribute("errorMessage", "Your current account role does not have permission to access this route.");
        return "error";
    }
}
