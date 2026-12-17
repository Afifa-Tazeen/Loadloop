package com.loadloop.controller;

import com.loadloop.dto.LoadCardView;
import com.loadloop.dto.LoadFormDto;
import com.loadloop.entity.*;
import com.loadloop.exception.BusinessRuleException;
import com.loadloop.repository.TruckDetailsRepository;
import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.LoadMatchingService;
import com.loadloop.service.LoadService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Manages the Load Marketplace, Load Posting/Editing, Load Details,
 * Atomic Load Acceptance, and Trip Status Updates.
 */
@Controller
@RequestMapping("/loads")
public class LoadController {

    private final LoadService loadService;
    private final LoadMatchingService loadMatchingService;
    private final TruckDetailsRepository truckDetailsRepository;

    public LoadController(
            LoadService loadService,
            LoadMatchingService loadMatchingService,
            TruckDetailsRepository truckDetailsRepository) {
        this.loadService = loadService;
        this.loadMatchingService = loadMatchingService;
        this.truckDetailsRepository = truckDetailsRepository;
    }

    @GetMapping
    public String listLoads(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String pickup,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) VehicleType vehicleType,
            Model model) {

        List<Load> availableLoads = loadService.searchAvailableLoads(pickup, destination, vehicleType);
        List<LoadCardView> cards;

        if (principal != null && principal.getRole() == Role.TRUCK_OWNER) {
            TruckDetails truck = truckDetailsRepository.findByOwnerId(principal.getId()).orElse(null);
            cards = loadMatchingService.rankLoadsForTruckOwner(availableLoads, truck);
            model.addAttribute("truck", truck);
        } else {
            cards = availableLoads.stream()
                    .map(load -> new LoadCardView(load, 0, "Sign in as a Truck Owner for personalized match scores", true))
                    .toList();
        }

        model.addAttribute("loadCards", cards);
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("filterPickup", pickup);
        model.addAttribute("filterDestination", destination);
        model.addAttribute("filterVehicleType", vehicleType);
        return "loads";
    }

    @GetMapping("/post")
    public String postLoadPage(Model model) {
        if (!model.containsAttribute("loadForm")) {
            model.addAttribute("loadForm", new LoadFormDto());
        }
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("editMode", false);
        return "post-load";
    }

    @PostMapping("/post")
    public String createLoad(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("loadForm") LoadFormDto loadForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("vehicleTypes", VehicleType.values());
            model.addAttribute("editMode", false);
            return "post-load";
        }

        Load created = loadService.createLoad(principal.getId(), loadForm);
        redirectAttributes.addFlashAttribute("successMessage",
                "Load #" + created.getId() + " posted! Matching truck owners have been notified.");
        return "redirect:/loads/" + created.getId();
    }

    @GetMapping("/{id}/edit")
    public String editLoadPage(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Load load = loadService.getLoadDetails(id);
        if (!load.getBusinessOwner().getId().equals(principal.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You can only edit loads posted by your business.");
            return "redirect:/business/dashboard";
        }
        if (load.getStatus() != LoadStatus.AVAILABLE) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only AVAILABLE loads can be edited.");
            return "redirect:/loads/" + id;
        }
        if (!model.containsAttribute("loadForm")) {
            model.addAttribute("loadForm", loadService.toFormDto(load));
        }
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("editMode", true);
        return "post-load";
    }

    @PostMapping("/{id}/edit")
    public String updateLoad(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("loadForm") LoadFormDto loadForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            loadForm.setId(id);
            model.addAttribute("vehicleTypes", VehicleType.values());
            model.addAttribute("editMode", true);
            return "post-load";
        }

        try {
            loadService.updateLoad(id, principal.getId(), loadForm);
            redirectAttributes.addFlashAttribute("successMessage", "Load #" + id + " updated successfully.");
            return "redirect:/loads/" + id;
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/loads/" + id;
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteLoad(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            loadService.deleteLoad(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Load #" + id + " deleted.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/business/dashboard";
    }

    @PostMapping("/{id}/cancel")
    public String cancelLoad(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            loadService.cancelLoad(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Load #" + id + " cancelled.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/loads/" + id;
    }

    @GetMapping("/{id}")
    public String loadDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {

        Load load = loadService.getLoadDetails(id);
        model.addAttribute("load", load);
        model.addAttribute("tripHistory", loadService.getTripHistory(id));

        if (load.getAssignedTruckOwner() != null) {
            truckDetailsRepository.findByOwnerId(load.getAssignedTruckOwner().getId())
                    .ifPresent(assignedTruck -> model.addAttribute("assignedTruck", assignedTruck));
        }

        if (principal != null) {
            boolean isBusinessOwner = load.getBusinessOwner().getId().equals(principal.getId());
            boolean isAssignedDriver = load.getAssignedTruckOwner() != null
                    && load.getAssignedTruckOwner().getId().equals(principal.getId());
            model.addAttribute("isBusinessOwner", isBusinessOwner);
            model.addAttribute("isAssignedDriver", isAssignedDriver);

            if (principal.getRole() == Role.TRUCK_OWNER) {
                TruckDetails myTruck = truckDetailsRepository.findByOwnerId(principal.getId()).orElse(null);
                if (myTruck != null) {
                    model.addAttribute("matchEval", loadMatchingService.evaluateMatch(load, myTruck));
                    model.addAttribute("myTruck", myTruck);
                }
            }
        }
        return "load-details";
    }

    @PostMapping("/{id}/accept")
    public String acceptLoad(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            loadService.acceptLoad(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Load #" + id + " accepted! You can now manage trip milestones from this page or your dashboard.");
            return "redirect:/loads/" + id;
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/loads/" + id;
        }
    }

    @PostMapping("/{id}/status")
    public String updateTripStatus(
            @PathVariable Long id,
            @RequestParam LoadStatus status,
            @RequestParam(required = false) String locationNote,
            @RequestParam(required = false) String remarks,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            loadService.updateTripStatus(id, principal.getId(), status, locationNote, remarks);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Trip status updated to " + status.getDisplayName() + ".");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/loads/" + id;
    }
}
