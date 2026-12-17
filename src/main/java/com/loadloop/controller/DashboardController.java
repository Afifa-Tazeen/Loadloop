package com.loadloop.controller;

import com.loadloop.dto.LoadCardView;
import com.loadloop.entity.Load;
import com.loadloop.entity.TruckDetails;
import com.loadloop.entity.User;
import com.loadloop.entity.VehicleType;
import com.loadloop.repository.TruckDetailsRepository;
import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.LoadMatchingService;
import com.loadloop.service.LoadService;
import com.loadloop.service.NotificationService;
import com.loadloop.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Role-specific dashboards for Truck Owners and Business Owners.
 */
@Controller
public class DashboardController {

    private final LoadService loadService;
    private final LoadMatchingService loadMatchingService;
    private final UserService userService;
    private final TruckDetailsRepository truckDetailsRepository;
    private final NotificationService notificationService;

    public DashboardController(
            LoadService loadService,
            LoadMatchingService loadMatchingService,
            UserService userService,
            TruckDetailsRepository truckDetailsRepository,
            NotificationService notificationService) {
        this.loadService = loadService;
        this.loadMatchingService = loadMatchingService;
        this.userService = userService;
        this.truckDetailsRepository = truckDetailsRepository;
        this.notificationService = notificationService;
    }

    @GetMapping("/owner/dashboard")
    public String ownerDashboard(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String pickup,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) VehicleType vehicleType,
            Model model) {

        User owner = userService.getById(principal.getId());
        TruckDetails truck = truckDetailsRepository.findByOwnerId(owner.getId()).orElse(null);

        List<Load> rawAvailable = loadService.searchAvailableLoads(pickup, destination, vehicleType);
        List<LoadCardView> rankedAvailable = loadMatchingService.rankLoadsForTruckOwner(rawAvailable, truck);

        model.addAttribute("user", owner);
        model.addAttribute("truck", truck);
        model.addAttribute("stats", loadService.getTruckOwnerStats(owner.getId()));
        model.addAttribute("availableLoads", rankedAvailable);
        model.addAttribute("activeTrips", loadService.getActiveTripsForTruckOwner(owner.getId()));
        model.addAttribute("completedTrips", loadService.getCompletedTripsForTruckOwner(owner.getId()));
        model.addAttribute("notifications", notificationService.getRecentNotifications(owner.getId()));
        model.addAttribute("vehicleTypes", VehicleType.values());
        model.addAttribute("filterPickup", pickup);
        model.addAttribute("filterDestination", destination);
        model.addAttribute("filterVehicleType", vehicleType);

        return "owner-dashboard";
    }

    @GetMapping("/business/dashboard")
    public String businessDashboard(
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {

        User businessOwner = userService.getById(principal.getId());
        List<Load> postedLoads = loadService.getLoadsForBusinessOwner(businessOwner.getId());

        model.addAttribute("user", businessOwner);
        model.addAttribute("stats", loadService.getBusinessOwnerStats(businessOwner.getId()));
        model.addAttribute("postedLoads", postedLoads);
        model.addAttribute("recentActivities", loadService.getRecentBusinessActivity(businessOwner.getId()));
        model.addAttribute("notifications", notificationService.getRecentNotifications(businessOwner.getId()));

        return "business-dashboard";
    }
}
