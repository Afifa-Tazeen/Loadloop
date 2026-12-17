package com.loadloop.controller;

import com.loadloop.dto.RegistrationDto;
import com.loadloop.entity.Role;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles user login and dual-role registration (Truck Owner / Business Owner).
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal != null) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal != null) {
            return "redirect:/dashboard";
        }
        if (!model.containsAttribute("registration")) {
            model.addAttribute("registration", new RegistrationDto());
        }
        populateRegistrationChoices(model);
        return "register";
    }

    @PostMapping("/register")
    public String processRegistration(
            @Valid @ModelAttribute("registration") RegistrationDto registration,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (registration.getPassword() != null
                && !registration.getPassword().equals(registration.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }

        if (registration.getRole() == Role.BUSINESS_OWNER
                && (registration.getCompanyName() == null || registration.getCompanyName().isBlank())) {
            bindingResult.rejectValue("companyName", "company.required", "Company name is required for Business Owners");
        }

        if (registration.getRole() == Role.TRUCK_OWNER) {
            if (registration.getRegistrationNumber() == null || registration.getRegistrationNumber().isBlank()) {
                bindingResult.rejectValue("registrationNumber", "reg.required", "Truck registration number is required");
            }
            if (registration.getVehicleType() == null) {
                bindingResult.rejectValue("vehicleType", "vehicle.required", "Please select your vehicle type");
            }
        }

        if (bindingResult.hasErrors()) {
            populateRegistrationChoices(model);
            return "register";
        }

        try {
            userService.registerUser(registration);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created successfully! Sign in with your email and password.");
            return "redirect:/login";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateRegistrationChoices(model);
            return "register";
        }
    }

    private void populateRegistrationChoices(Model model) {
        model.addAttribute("roles", Role.values());
        model.addAttribute("vehicleTypes", VehicleType.values());
    }
}
