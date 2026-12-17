package com.loadloop;

import com.loadloop.dto.LoadFormDto;
import com.loadloop.dto.RegistrationDto;
import com.loadloop.entity.*;
import com.loadloop.exception.BusinessRuleException;
import com.loadloop.exception.UnauthorizedActionException;
import com.loadloop.repository.*;
import com.loadloop.service.LoadService;
import com.loadloop.service.NotificationService;
import com.loadloop.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoadLoopIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TruckDetailsRepository truckDetailsRepository;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private TripHistoryRepository tripHistoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void landingAndMarketplacePagesRenderWithSeededData() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Every Return Trip")))
                .andExpect(content().string(containsString("Available Trucks")));

        mockMvc.perform(get("/loads").param("pickup", "Pune"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pune")));
    }

    @Test
    void registrationCreatesBcryptUserAndRoleSpecificProfile() throws Exception {
        RegistrationDto truckReg = new RegistrationDto();
        truckReg.setFullName("Vikram Singh");
        truckReg.setEmail("vikram.test@loadloop.io");
        truckReg.setPhone("+91 99887 76655");
        truckReg.setPassword("Secret@123");
        truckReg.setConfirmPassword("Secret@123");
        truckReg.setRole(Role.TRUCK_OWNER);
        truckReg.setCity("Jaipur");
        truckReg.setRegistrationNumber("RJ-14-LL-7721");
        truckReg.setVehicleType(VehicleType.CONTAINER_20FT);
        truckReg.setCapacityTons(new BigDecimal("12.0"));
        truckReg.setCurrentLocation("Jaipur");
        truckReg.setPreferredDestination("Delhi");

        User saved = userService.registerUser(truckReg);
        assertNotNull(saved.getId());
        assertNotEquals("Secret@123", saved.getPassword());
        assertTrue(passwordEncoder.matches("Secret@123", saved.getPassword()));

        TruckDetails truck = truckDetailsRepository.findByOwnerId(saved.getId()).orElseThrow();
        assertEquals("RJ-14-LL-7721", truck.getRegistrationNumber());
        assertEquals("jaipur", truck.getNormalizedCurrentLocation());
    }

    @Test
    void roleBasedAccessControlEnforcedAcrossDashboardsAndEndpoints() throws Exception {
        User driver = userRepository.findByEmailIgnoreCase("driver@loadloop.io").orElseThrow();
        User business = userRepository.findByEmailIgnoreCase("business@loadloop.io").orElseThrow();

        var driverPrincipal = new com.loadloop.security.CustomUserDetails(driver);
        var businessPrincipal = new com.loadloop.security.CustomUserDetails(business);

        mockMvc.perform(get("/owner/dashboard").with(user(driverPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Welcome back")));

        mockMvc.perform(get("/business/dashboard").with(user(driverPrincipal)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/business/dashboard").with(user(businessPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Business Shipper Hub")));

        mockMvc.perform(get("/owner/dashboard").with(user(businessPrincipal)))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullLoadLifecycleMatchingAcceptanceConcurrencyGuardAndTripProgression() {
        User business = userRepository.findByEmailIgnoreCase("business@loadloop.io").orElseThrow();
        User driver = userRepository.findByEmailIgnoreCase("driver@loadloop.io").orElseThrow();
        User otherDriver = userRepository.findByEmailIgnoreCase("kabir@loadloop.io").orElseThrow();

        // 1. Business posts a load
        LoadFormDto form = new LoadFormDto();
        form.setTitle("Precision Gearboxes");
        form.setPickupLocation("Pune");
        form.setDestination("Bengaluru");
        form.setGoodsDescription("12 crated industrial gearboxes");
        form.setGoodsWeightTons(new BigDecimal("8.5"));
        form.setRequiredVehicleType(VehicleType.CONTAINER_20FT);
        form.setExpectedPayment(new BigDecimal("36000"));
        form.setPickupDate(LocalDate.now().plusDays(1));

        Load posted = loadService.createLoad(business.getId(), form);
        assertEquals(LoadStatus.AVAILABLE, posted.getStatus());
        assertNotNull(posted.getEstimatedFuelSavedLiters());

        // 2. First truck owner accepts
        Load accepted = loadService.acceptLoad(posted.getId(), driver.getId());
        assertEquals(LoadStatus.ACCEPTED, accepted.getStatus());
        assertEquals(driver.getId(), accepted.getAssignedTruckOwner().getId());

        // 3. Duplicate acceptance by another truck owner must fail
        assertThrows(BusinessRuleException.class,
                () -> loadService.acceptLoad(posted.getId(), otherDriver.getId()));

        // 4. Accepted load must not appear in AVAILABLE search results
        List<Load> openLoads = loadService.searchAvailableLoads("Pune", "Bengaluru", null);
        assertTrue(openLoads.stream().noneMatch(l -> l.getId().equals(posted.getId())));

        // 5. Unauthorized business owner cannot edit or delete
        User anotherBusiness = userRepository.findByEmailIgnoreCase("shipper@loadloop.io").orElseThrow();
        assertThrows(UnauthorizedActionException.class,
                () -> loadService.deleteLoad(posted.getId(), anotherBusiness.getId()));

        // 6. Trip lifecycle progression
        loadService.updateTripStatus(posted.getId(), driver.getId(), LoadStatus.PICKED_UP, "Chakan MIDC", "Loaded");
        loadService.updateTripStatus(posted.getId(), driver.getId(), LoadStatus.IN_TRANSIT, "Belagavi Highway", "On schedule");
        Load delivered = loadService.updateTripStatus(posted.getId(), driver.getId(), LoadStatus.DELIVERED, "Bengaluru Hub", "POD signed");

        assertEquals(LoadStatus.DELIVERED, delivered.getStatus());

        // Truck availability restored and current location updated to destination
        TruckDetails updatedTruck = truckDetailsRepository.findByOwnerId(driver.getId()).orElseThrow();
        assertTrue(updatedTruck.isAvailable());
        assertEquals("bengaluru", updatedTruck.getNormalizedCurrentLocation());

        // Trip history recorded all milestones
        assertTrue(tripHistoryRepository.findByLoadIdOrderByCreatedAtDesc(posted.getId()).size() >= 4);

        // Business owner received notifications
        assertTrue(notificationService.getUnreadCount(business.getId()) > 0);
    }

    @Test
    void editAndDeleteAvailableLoadWorksForOwner() throws Exception {
        User business = userRepository.findByEmailIgnoreCase("business@loadloop.io").orElseThrow();
        var businessPrincipal = new com.loadloop.security.CustomUserDetails(business);

        LoadFormDto form = new LoadFormDto();
        form.setTitle("Temp Load");
        form.setPickupLocation("Nashik");
        form.setDestination("Surat");
        form.setGoodsDescription("Packaged cartons");
        form.setGoodsWeightTons(new BigDecimal("4.0"));
        form.setRequiredVehicleType(VehicleType.LIGHT_COMMERCIAL);
        form.setExpectedPayment(new BigDecimal("12000"));
        form.setPickupDate(LocalDate.now().plusDays(2));

        Load created = loadService.createLoad(business.getId(), form);

        form.setExpectedPayment(new BigDecimal("14500"));
        loadService.updateLoad(created.getId(), business.getId(), form);
        assertEquals(0, new BigDecimal("14500").compareTo(loadService.getLoadDetails(created.getId()).getExpectedPayment()));

        mockMvc.perform(post("/loads/" + created.getId() + "/delete")
                        .with(user(businessPrincipal))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/business/dashboard"));

        assertTrue(loadRepository.findById(created.getId()).isEmpty());
    }

    @Test
    void allRemainingThymeleafPagesAndMvcPostFlowsWorkCleanly() throws Exception {
        User driver = userRepository.findByEmailIgnoreCase("driver@loadloop.io").orElseThrow();
        User business = userRepository.findByEmailIgnoreCase("business@loadloop.io").orElseThrow();
        var driverPrincipal = new com.loadloop.security.CustomUserDetails(driver);
        var businessPrincipal = new com.loadloop.security.CustomUserDetails(business);

        // Login & Register GET
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Welcome Back")));
        mockMvc.perform(get("/register")).andExpect(status().isOk()).andExpect(content().string(containsString("Create Your Account")));

        // Registration POST flow
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("role", "BUSINESS_OWNER")
                        .param("fullName", "Megha Patel")
                        .param("email", "megha.mvc@loadloop.io")
                        .param("phone", "+91 98220 11223")
                        .param("city", "Ahmedabad")
                        .param("password", "Pass@1234")
                        .param("confirmPassword", "Pass@1234")
                        .param("companyName", "Patel Textiles Freight"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        // Post-Load GET & POST flow
        mockMvc.perform(get("/loads/post").with(user(businessPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Post a Transportation Load")));

        mockMvc.perform(post("/loads/post")
                        .with(user(businessPrincipal))
                        .with(csrf())
                        .param("title", "Cotton Yarn Pallets")
                        .param("pickupLocation", "Surat")
                        .param("destination", "Mumbai")
                        .param("distanceKm", "285")
                        .param("goodsDescription", "28 moisture-sealed yarn pallets")
                        .param("goodsWeightTons", "10.0")
                        .param("requiredVehicleType", "CONTAINER_20FT")
                        .param("expectedPayment", "19500")
                        .param("pickupDate", LocalDate.now().plusDays(2).toString()))
                .andExpect(status().is3xxRedirection());

        // Load Details GET
        Load anyLoad = loadRepository.findAll().get(0);
        mockMvc.perform(get("/loads/" + anyLoad.getId()).with(user(driverPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Trip Activity")));

        // Profile GET & POST
        mockMvc.perform(get("/profile").with(user(driverPrincipal)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Truck Specifications")));

        mockMvc.perform(post("/profile")
                        .with(user(driverPrincipal))
                        .with(csrf())
                        .param("fullName", "Arjun Rathore")
                        .param("email", "driver@loadloop.io")
                        .param("phone", "+91 98112 55901")
                        .param("city", "Pune")
                        .param("companyName", "Rathore Freight Carriers")
                        .param("registrationNumber", "MH-12-TR-8420")
                        .param("vehicleType", "CONTAINER_20FT")
                        .param("capacityTons", "12.0")
                        .param("currentLocation", "Pune")
                        .param("preferredDestination", "Bengaluru")
                        .param("available", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Distance API & Notifications API
        mockMvc.perform(get("/api/loads/estimate-distance")
                        .with(user(businessPrincipal))
                        .param("pickup", "Pune")
                        .param("destination", "Mumbai"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("150")));

        mockMvc.perform(post("/api/notifications/read-all")
                        .with(user(driverPrincipal))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"unreadCount\":0")));
    }
}
