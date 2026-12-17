package com.loadloop.config;

import com.loadloop.entity.*;
import com.loadloop.repository.*;
import com.loadloop.service.LoadMatchingService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seeds realistic initial users, trucks, loads, trip histories, and notifications
 * when the database starts empty (e.g., fresh MySQL schema or test database).
 */
@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner seedDemoData(
            UserRepository userRepository,
            TruckDetailsRepository truckDetailsRepository,
            LoadRepository loadRepository,
            TripHistoryRepository tripHistoryRepository,
            NotificationRepository notificationRepository,
            LoadMatchingService loadMatchingService,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            // 1. Business Owners
            User apex = createUser(
                    "Ananya Deshmukh",
                    "business@loadloop.io",
                    "+91 98201 44120",
                    Role.BUSINESS_OWNER,
                    "Apex Industrial Manufacturing",
                    "Pune",
                    "Precision automotive components & industrial tooling shipper across West & South India.",
                    passwordEncoder.encode("LoadLoop@123")
            );
            apex = userRepository.save(apex);

            User freshHarvest = createUser(
                    "Vikramaditya Nair",
                    "shipper@loadloop.io",
                    "+91 98450 77310",
                    Role.BUSINESS_OWNER,
                    "GreenGrid Cold Logistics",
                    "Bengaluru",
                    "Temperature-controlled agricultural produce and pharma distribution.",
                    passwordEncoder.encode("LoadLoop@123")
            );
            freshHarvest = userRepository.save(freshHarvest);

            // 2. Truck Owners + TruckDetails
            User arjun = createUser(
                    "Arjun Rathore",
                    "driver@loadloop.io",
                    "+91 98112 55901",
                    Role.TRUCK_OWNER,
                    "Rathore Freight Carriers",
                    "Pune",
                    "12 years highway container haulage across Mumbai-Pune-Bengaluru corridor.",
                    passwordEncoder.encode("LoadLoop@123")
            );
            arjun = userRepository.save(arjun);

            TruckDetails arjunTruck = new TruckDetails();
            arjunTruck.setOwner(arjun);
            arjunTruck.setRegistrationNumber("MH-12-TR-8420");
            arjunTruck.setVehicleType(VehicleType.CONTAINER_20FT);
            arjunTruck.setCapacityTons(new BigDecimal("12.00"));
            arjunTruck.setCurrentLocation("Pune");
            arjunTruck.setPreferredDestination("Bengaluru");
            arjunTruck.setAvailable(true);
            truckDetailsRepository.save(arjunTruck);

            User kabir = createUser(
                    "Kabir Gill",
                    "kabir@loadloop.io",
                    "+91 98765 33219",
                    Role.TRUCK_OWNER,
                    "Gill Express Fleet",
                    "Mumbai",
                    "Multi-axle container operator specializing in zero-empty-return runs.",
                    passwordEncoder.encode("LoadLoop@123")
            );
            kabir = userRepository.save(kabir);

            TruckDetails kabirTruck = new TruckDetails();
            kabirTruck.setOwner(kabir);
            kabirTruck.setRegistrationNumber("MH-04-LL-9912");
            kabirTruck.setVehicleType(VehicleType.CONTAINER_32FT);
            kabirTruck.setCapacityTons(new BigDecimal("18.50"));
            kabirTruck.setCurrentLocation("Mumbai");
            kabirTruck.setPreferredDestination("Delhi");
            kabirTruck.setAvailable(true);
            truckDetailsRepository.save(kabirTruck);

            User meera = createUser(
                    "Meera Krishnan",
                    "meera@loadloop.io",
                    "+91 94440 88210",
                    Role.TRUCK_OWNER,
                    "SouthLine Reefer Transports",
                    "Bengaluru",
                    "Dedicated refrigerated reefer logistics across Bengaluru-Chennai-Hyderabad.",
                    passwordEncoder.encode("LoadLoop@123")
            );
            meera = userRepository.save(meera);

            TruckDetails meeraTruck = new TruckDetails();
            meeraTruck.setOwner(meera);
            meeraTruck.setRegistrationNumber("KA-01-RF-5504");
            meeraTruck.setVehicleType(VehicleType.REFRIGERATED);
            meeraTruck.setCapacityTons(new BigDecimal("14.00"));
            meeraTruck.setCurrentLocation("Bengaluru");
            meeraTruck.setPreferredDestination("Chennai");
            meeraTruck.setAvailable(true);
            truckDetailsRepository.save(meeraTruck);

            // 3. Available Loads (for Marketplace & Matching)
            Load load1 = createLoad(
                    apex,
                    "CNC Machined Automotive Axles",
                    "Pune",
                    "Bengaluru",
                    new BigDecimal("840.00"),
                    "Palletized CNC-machined automotive axle assemblies wrapped in weatherproof shrink film.",
                    new BigDecimal("9.50"),
                    VehicleType.CONTAINER_20FT,
                    new BigDecimal("34500.00"),
                    LocalDate.now().plusDays(1),
                    "Forklift loading available at Chakan MIDC Gate 3. Seal verification required.",
                    LoadStatus.AVAILABLE,
                    null
            );
            load1 = loadRepository.save(load1);
            loadMatchingService.generateMatchesForLoad(load1);

            Load load2 = createLoad(
                    apex,
                    "Solar Inverter Cabinets & Switchgear",
                    "Mumbai",
                    "Delhi",
                    new BigDecimal("1415.00"),
                    "42 wooden crates of industrial solar inverter cabinets and high-voltage switchgear.",
                    new BigDecimal("16.00"),
                    VehicleType.CONTAINER_32FT,
                    new BigDecimal("62000.00"),
                    LocalDate.now().plusDays(2),
                    "Dry closed container mandatory. GPS check-in requested at Jaipur bypass.",
                    LoadStatus.AVAILABLE,
                    null
            );
            load2 = loadRepository.save(load2);
            loadMatchingService.generateMatchesForLoad(load2);

            Load load3 = createLoad(
                    freshHarvest,
                    "Chilled Organic Produce & Dairy",
                    "Bengaluru",
                    "Chennai",
                    new BigDecimal("345.00"),
                    "Cold-chain dairy crates and fresh hydroponic greens maintained at 4 degrees Celsius.",
                    new BigDecimal("10.20"),
                    VehicleType.REFRIGERATED,
                    new BigDecimal("22800.00"),
                    LocalDate.now().plusDays(1),
                    "Maintain 2C to 5C throughout transit. Unloading at Koyambedu Cold Hub.",
                    LoadStatus.AVAILABLE,
                    null
            );
            load3 = loadRepository.save(load3);
            loadMatchingService.generateMatchesForLoad(load3);

            Load load4 = createLoad(
                    apex,
                    "Industrial Steel Coils & Beams",
                    "Pune",
                    "Hyderabad",
                    new BigDecimal("560.00"),
                    "Strapped structural steel channels and coated coils for warehouse construction.",
                    new BigDecimal("18.00"),
                    VehicleType.FLATBED,
                    new BigDecimal("39000.00"),
                    LocalDate.now().plusDays(3),
                    "Heavy lashing chains and tarpaulin cover required.",
                    LoadStatus.AVAILABLE,
                    null
            );
            load4 = loadRepository.save(load4);
            loadMatchingService.generateMatchesForLoad(load4);

            Load load5 = createLoad(
                    freshHarvest,
                    "Packaged Retail Beverage Cartons",
                    "Ahmedabad",
                    "Mumbai",
                    new BigDecimal("525.00"),
                    "1,100 shrink-wrapped beverage cartons on Euro pallets ready for dock-to-dock transfer.",
                    new BigDecimal("8.40"),
                    VehicleType.LIGHT_COMMERCIAL,
                    new BigDecimal("21500.00"),
                    LocalDate.now().plusDays(2),
                    "Night entry permitted at Bhiwandi Logistics Park.",
                    LoadStatus.AVAILABLE,
                    null
            );
            load5 = loadRepository.save(load5);
            loadMatchingService.generateMatchesForLoad(load5);

            // 4. Active In-Transit Load & Completed Delivered Load (for rich dashboard analytics)
            Load activeLoad = createLoad(
                    apex,
                    "EV Battery Enclosures (Return Run)",
                    "Mumbai",
                    "Pune",
                    new BigDecimal("150.00"),
                    "Die-cast aluminum EV battery pack housings packed in returnable steel bins.",
                    new BigDecimal("7.50"),
                    VehicleType.CONTAINER_20FT,
                    new BigDecimal("14800.00"),
                    LocalDate.now(),
                    "Deliver to Talegaon EV Assembly Line Bay 7.",
                    LoadStatus.IN_TRANSIT,
                    arjun
            );
            activeLoad = loadRepository.save(activeLoad);
            recordSampleHistory(tripHistoryRepository, activeLoad, arjun, LoadStatus.AVAILABLE, LoadStatus.ACCEPTED, "Mumbai", "Accepted return load", arjun);
            recordSampleHistory(tripHistoryRepository, activeLoad, arjun, LoadStatus.ACCEPTED, LoadStatus.PICKED_UP, "Nhava Sheva Hub", "Cargo loaded & sealed", arjun);
            recordSampleHistory(tripHistoryRepository, activeLoad, arjun, LoadStatus.PICKED_UP, LoadStatus.IN_TRANSIT, "Lonavala Expressway", "Cruising toward Pune", arjun);

            Load deliveredLoad = createLoad(
                    freshHarvest,
                    "Pharmaceutical Cold-Pack Pallets",
                    "Hyderabad",
                    "Pune",
                    new BigDecimal("560.00"),
                    "18 insulated medical supply pallets delivered via return-trip match.",
                    new BigDecimal("9.00"),
                    VehicleType.CONTAINER_20FT,
                    new BigDecimal("31200.00"),
                    LocalDate.now().minusDays(3),
                    "POD signed at Hinjewadi Biotech Park.",
                    LoadStatus.DELIVERED,
                    arjun
            );
            deliveredLoad = loadRepository.save(deliveredLoad);
            recordSampleHistory(tripHistoryRepository, deliveredLoad, arjun, LoadStatus.IN_TRANSIT, LoadStatus.DELIVERED, "Pune", "Signed Proof of Delivery uploaded", arjun);

            // 5. Welcome Notifications
            saveNotification(notificationRepository, apex, activeLoad, "Trip In Transit",
                    "Arjun Rathore (MH-12-TR-8420) is in transit with EV Battery Enclosures near Lonavala.", NotificationType.STATUS_UPDATE);
            saveNotification(notificationRepository, arjun, load1, "Top Return Match (100%)",
                    "Pune -> Bengaluru (9.5T, ₹34,500) matches your 20ft Container.", NotificationType.NEW_MATCH);
        };
    }

    private User createUser(
            String fullName,
            String email,
            String phone,
            Role role,
            String companyName,
            String city,
            String bio,
            String encodedPassword) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPhone(phone);
        u.setRole(role);
        u.setCompanyName(companyName);
        u.setCity(city);
        u.setBio(bio);
        u.setPassword(encodedPassword);
        u.setActive(true);
        return u;
    }

    private Load createLoad(
            User businessOwner,
            String title,
            String pickup,
            String destination,
            BigDecimal distanceKm,
            String goodsDescription,
            BigDecimal weightTons,
            VehicleType vehicleType,
            BigDecimal expectedPayment,
            LocalDate pickupDate,
            String instructions,
            LoadStatus status,
            User assignedTruckOwner) {
        Load load = new Load();
        load.setBusinessOwner(businessOwner);
        load.setTitle(title);
        load.setPickupLocation(pickup);
        load.setDestination(destination);
        load.setDistanceKm(distanceKm);
        load.setGoodsDescription(goodsDescription);
        load.setGoodsWeightTons(weightTons);
        load.setRequiredVehicleType(vehicleType);
        load.setExpectedPayment(expectedPayment);
        load.setPickupDate(pickupDate);
        load.setAdditionalInstructions(instructions);
        load.setStatus(status);
        load.setAssignedTruckOwner(assignedTruckOwner);
        load.syncDerivedFields();
        return load;
    }

    private void recordSampleHistory(
            TripHistoryRepository repo,
            Load load,
            User truckOwner,
            LoadStatus prev,
            LoadStatus next,
            String location,
            String remarks,
            User updatedBy) {
        TripHistory h = new TripHistory();
        h.setLoad(load);
        h.setTruckOwner(truckOwner);
        h.setPreviousStatus(prev);
        h.setNewStatus(next);
        h.setLocationNote(location);
        h.setRemarks(remarks);
        h.setUpdatedBy(updatedBy);
        h.setCreatedAt(LocalDateTime.now());
        repo.save(h);
    }

    private void saveNotification(
            NotificationRepository repo,
            User user,
            Load load,
            String title,
            String message,
            NotificationType type) {
        Notification n = new Notification();
        n.setUser(user);
        n.setLoad(load);
        n.setTitle(title);
        n.setMessage(message);
        n.setNotificationType(type);
        n.setRead(false);
        repo.save(n);
    }
}
