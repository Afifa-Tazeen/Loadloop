package com.loadloop.service;

import com.loadloop.dto.ProfileUpdateDto;
import com.loadloop.dto.RegistrationDto;
import com.loadloop.entity.*;
import com.loadloop.exception.BusinessRuleException;
import com.loadloop.exception.ResourceNotFoundException;
import com.loadloop.repository.TruckDetailsRepository;
import com.loadloop.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Handles user registration, lookup, and profile/truck management.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final TruckDetailsRepository truckDetailsRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public UserService(
            UserRepository userRepository,
            TruckDetailsRepository truckDetailsRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService) {
        this.userRepository = userRepository;
        this.truckDetailsRepository = truckDetailsRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public User registerUser(RegistrationDto dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessRuleException("Passwords do not match.");
        }

        String normalizedEmail = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("An account with this email already exists.");
        }

        if (dto.getRole() == Role.BUSINESS_OWNER) {
            if (dto.getCompanyName() == null || dto.getCompanyName().isBlank()) {
                throw new BusinessRuleException("Company name is required for Business Owner accounts.");
            }
        } else if (dto.getRole() == Role.TRUCK_OWNER) {
            if (dto.getRegistrationNumber() == null || dto.getRegistrationNumber().isBlank()) {
                throw new BusinessRuleException("Truck registration number is required for Truck Owner accounts.");
            }
            String cleanReg = dto.getRegistrationNumber().trim().toUpperCase(Locale.ROOT);
            if (truckDetailsRepository.existsByRegistrationNumberIgnoreCase(cleanReg)) {
                throw new BusinessRuleException("A truck with registration number " + cleanReg + " is already registered.");
            }
            if (dto.getVehicleType() == null) {
                throw new BusinessRuleException("Please select your truck's vehicle type.");
            }
        }

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(dto.getPhone().trim());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(dto.getRole());
        user.setCity(dto.getCity() != null ? dto.getCity().trim() : null);
        user.setActive(true);

        if (dto.getRole() == Role.BUSINESS_OWNER) {
            user.setCompanyName(dto.getCompanyName().trim());
        } else {
            user.setCompanyName(dto.getCompanyName() != null && !dto.getCompanyName().isBlank()
                    ? dto.getCompanyName().trim()
                    : dto.getFullName().trim() + " Transport");
        }

        User savedUser = userRepository.save(user);

        if (savedUser.getRole() == Role.TRUCK_OWNER) {
            TruckDetails truck = new TruckDetails();
            truck.setOwner(savedUser);
            truck.setRegistrationNumber(dto.getRegistrationNumber().trim().toUpperCase(Locale.ROOT));
            truck.setVehicleType(dto.getVehicleType());
            truck.setCapacityTons(dto.getCapacityTons() != null
                    ? dto.getCapacityTons()
                    : BigDecimal.valueOf(dto.getVehicleType().getTypicalMaxTons()));
            String loc = dto.getCurrentLocation() != null && !dto.getCurrentLocation().isBlank()
                    ? dto.getCurrentLocation().trim()
                    : (savedUser.getCity() != null && !savedUser.getCity().isBlank() ? savedUser.getCity() : "Mumbai");
            truck.setCurrentLocation(loc);
            truck.setPreferredDestination(dto.getPreferredDestination() != null
                    ? dto.getPreferredDestination().trim()
                    : null);
            truck.setAvailable(true);
            truckDetailsRepository.save(truck);
            savedUser.setTruckDetails(truck);
        }

        notificationService.sendNotification(
                savedUser,
                null,
                "Welcome to LoadLoop",
                savedUser.getRole() == Role.TRUCK_OWNER
                        ? "Your fleet profile is live. Browse available return loads matched to your route."
                        : "Your business shipper account is ready. Post your first cargo requirement to get matched.",
                NotificationType.SYSTEM
        );

        return savedUser;
    }

    @Transactional(readOnly = true)
    public User getById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional(readOnly = true)
    public ProfileUpdateDto buildProfileDto(Long userId) {
        User user = getById(userId);
        ProfileUpdateDto dto = new ProfileUpdateDto();
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setCity(user.getCity());
        dto.setBio(user.getBio());
        dto.setCompanyName(user.getCompanyName());

        if (user.getRole() == Role.TRUCK_OWNER) {
            truckDetailsRepository.findByOwnerId(user.getId()).ifPresent(truck -> {
                dto.setRegistrationNumber(truck.getRegistrationNumber());
                dto.setVehicleType(truck.getVehicleType());
                dto.setCapacityTons(truck.getCapacityTons());
                dto.setCurrentLocation(truck.getCurrentLocation());
                dto.setPreferredDestination(truck.getPreferredDestination());
                dto.setAvailable(truck.isAvailable());
            });
        }
        return dto;
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateDto dto) {
        User user = getById(userId);
        user.setFullName(dto.getFullName().trim());
        user.setPhone(dto.getPhone().trim());
        user.setCity(dto.getCity() != null ? dto.getCity().trim() : null);
        user.setBio(dto.getBio() != null ? dto.getBio().trim() : null);

        if (user.getRole() == Role.BUSINESS_OWNER) {
            if (dto.getCompanyName() == null || dto.getCompanyName().isBlank()) {
                throw new BusinessRuleException("Company name cannot be empty for a Business Owner.");
            }
            user.setCompanyName(dto.getCompanyName().trim());
        } else if (user.getRole() == Role.TRUCK_OWNER) {
            if (dto.getCompanyName() != null && !dto.getCompanyName().isBlank()) {
                user.setCompanyName(dto.getCompanyName().trim());
            }
            if (dto.getRegistrationNumber() == null || dto.getRegistrationNumber().isBlank()) {
                throw new BusinessRuleException("Truck registration number is required.");
            }
            String cleanReg = dto.getRegistrationNumber().trim().toUpperCase(Locale.ROOT);
            if (truckDetailsRepository.existsByRegistrationNumberIgnoreCaseAndOwnerIdNot(cleanReg, userId)) {
                throw new BusinessRuleException("Another truck already uses registration number " + cleanReg + ".");
            }
            if (dto.getVehicleType() == null) {
                throw new BusinessRuleException("Vehicle type is required.");
            }

            TruckDetails truck = truckDetailsRepository.findByOwnerId(userId).orElseGet(() -> {
                TruckDetails fresh = new TruckDetails();
                fresh.setOwner(user);
                return fresh;
            });
            truck.setRegistrationNumber(cleanReg);
            truck.setVehicleType(dto.getVehicleType());
            truck.setCapacityTons(dto.getCapacityTons() != null
                    ? dto.getCapacityTons()
                    : BigDecimal.valueOf(dto.getVehicleType().getTypicalMaxTons()));
            truck.setCurrentLocation(dto.getCurrentLocation() != null && !dto.getCurrentLocation().isBlank()
                    ? dto.getCurrentLocation().trim()
                    : (dto.getCity() != null && !dto.getCity().isBlank() ? dto.getCity().trim() : "Mumbai"));
            truck.setPreferredDestination(dto.getPreferredDestination() != null
                    ? dto.getPreferredDestination().trim()
                    : null);
            truck.setAvailable(dto.isAvailable());
            truckDetailsRepository.save(truck);
        }

        return userRepository.save(user);
    }
}
