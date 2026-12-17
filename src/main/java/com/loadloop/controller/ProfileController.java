package com.loadloop.controller;

import com.loadloop.dto.ProfileUpdateDto;
import com.loadloop.entity.Role;
import com.loadloop.entity.User;
import com.loadloop.entity.VehicleType;
import com.loadloop.exception.BusinessRuleException;
import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Manages user profile and vehicle/company settings.
 */
@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getById(principal.getId());
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", userService.buildProfileDto(principal.getId()));
        }
        model.addAttribute("user", user);
        model.addAttribute("vehicleTypes", VehicleType.values());
        return "profile";
    }

    @PostMapping
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("profileForm") ProfileUpdateDto profileForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        User user = userService.getById(principal.getId());
        if (user.getRole() == Role.BUSINESS_OWNER
                && (profileForm.getCompanyName() == null || profileForm.getCompanyName().isBlank())) {
            bindingResult.rejectValue("companyName", "company.required", "Company name is required");
        }
        if (user.getRole() == Role.TRUCK_OWNER) {
            if (profileForm.getRegistrationNumber() == null || profileForm.getRegistrationNumber().isBlank()) {
                bindingResult.rejectValue("registrationNumber", "reg.required", "Truck registration number is required");
            }
            if (profileForm.getVehicleType() == null) {
                bindingResult.rejectValue("vehicleType", "vehicle.required", "Vehicle type is required");
            }
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", user);
            model.addAttribute("vehicleTypes", VehicleType.values());
            return "profile";
        }

        try {
            userService.updateProfile(principal.getId(), profileForm);
            redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
            return "redirect:/profile";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("user", user);
            model.addAttribute("vehicleTypes", VehicleType.values());
            return "profile";
        }
    }
}
