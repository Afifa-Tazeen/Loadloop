-- ============================================================================
-- LOADLOOP — MySQL Relational Database Creation & Seed Script
-- Database: loadloop_db
-- Engine: InnoDB | Charset: utf8mb4
-- ============================================================================

CREATE DATABASE IF NOT EXISTS loadloop_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE loadloop_db;

-- Drop in reverse dependency order when resetting cleanly
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS trip_history;
DROP TABLE IF EXISTS load_matches;
DROP TABLE IF EXISTS loads;
DROP TABLE IF EXISTS truck_details;
DROP TABLE IF EXISTS users;

-- 1. USERS TABLE
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    role VARCHAR(30) NOT NULL,
    company_name VARCHAR(150) NULL,
    city VARCHAR(100) NULL,
    bio VARCHAR(500) NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role),
    INDEX idx_users_city (city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. TRUCK_DETAILS TABLE
CREATE TABLE truck_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    registration_number VARCHAR(50) NOT NULL,
    vehicle_type VARCHAR(40) NOT NULL,
    capacity_tons DECIMAL(8,2) NOT NULL,
    current_location VARCHAR(120) NOT NULL,
    normalized_current_location VARCHAR(120) NOT NULL,
    preferred_destination VARCHAR(120) NULL,
    normalized_preferred_destination VARCHAR(120) NULL,
    available TINYINT(1) NOT NULL DEFAULT 1,
    fuel_efficiency_kmpl DECIMAL(5,2) NULL DEFAULT 4.50,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_truck_owner UNIQUE (owner_id),
    CONSTRAINT uk_truck_reg_number UNIQUE (registration_number),
    CONSTRAINT fk_truck_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_truck_vehicle_type (vehicle_type),
    INDEX idx_truck_norm_location (normalized_current_location),
    INDEX idx_truck_available (available)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. LOADS TABLE
CREATE TABLE loads (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_owner_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    pickup_location VARCHAR(120) NOT NULL,
    normalized_pickup_location VARCHAR(120) NOT NULL,
    destination VARCHAR(120) NOT NULL,
    normalized_destination VARCHAR(120) NOT NULL,
    distance_km DECIMAL(8,2) NOT NULL,
    goods_description TEXT NOT NULL,
    goods_weight_tons DECIMAL(8,2) NOT NULL,
    required_vehicle_type VARCHAR(40) NOT NULL,
    expected_payment DECIMAL(12,2) NOT NULL,
    pickup_date DATE NOT NULL,
    additional_instructions TEXT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    assigned_truck_owner_id BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    estimated_fuel_saved_liters DECIMAL(8,2) NULL,
    estimated_co2_saved_kg DECIMAL(8,2) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_loads_business_owner FOREIGN KEY (business_owner_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_loads_assigned_truck FOREIGN KEY (assigned_truck_owner_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_loads_status (status),
    INDEX idx_loads_norm_pickup (normalized_pickup_location),
    INDEX idx_loads_norm_dest (normalized_destination),
    INDEX idx_loads_vehicle_type (required_vehicle_type),
    INDEX idx_loads_pickup_date (pickup_date),
    INDEX idx_loads_business_owner (business_owner_id),
    INDEX idx_loads_truck_owner (assigned_truck_owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. LOAD_MATCHES TABLE
CREATE TABLE load_matches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    load_id BIGINT NOT NULL,
    truck_owner_id BIGINT NOT NULL,
    truck_details_id BIGINT NULL,
    match_score INT NOT NULL,
    match_reason VARCHAR(255) NULL,
    match_status VARCHAR(30) NOT NULL DEFAULT 'SUGGESTED',
    matched_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at TIMESTAMP NULL,
    CONSTRAINT uk_load_match_load_truck UNIQUE (load_id, truck_owner_id),
    CONSTRAINT fk_match_load FOREIGN KEY (load_id) REFERENCES loads(id) ON DELETE CASCADE,
    CONSTRAINT fk_match_truck_owner FOREIGN KEY (truck_owner_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_match_truck_details FOREIGN KEY (truck_details_id) REFERENCES truck_details(id) ON DELETE SET NULL,
    INDEX idx_load_matches_owner_status (truck_owner_id, match_status),
    INDEX idx_load_matches_score (match_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. TRIP_HISTORY TABLE
CREATE TABLE trip_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    load_id BIGINT NOT NULL,
    truck_owner_id BIGINT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NOT NULL,
    location_note VARCHAR(160) NULL,
    remarks VARCHAR(255) NULL,
    updated_by_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_load FOREIGN KEY (load_id) REFERENCES loads(id) ON DELETE CASCADE,
    CONSTRAINT fk_history_truck_owner FOREIGN KEY (truck_owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_history_updated_by FOREIGN KEY (updated_by_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_trip_history_load_time (load_id, created_at),
    INDEX idx_trip_history_truck_owner (truck_owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. NOTIFICATIONS TABLE
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    load_id BIGINT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_load FOREIGN KEY (load_id) REFERENCES loads(id) ON DELETE SET NULL,
    INDEX idx_notifications_user_read (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SAMPLE SEED DATA (Password for all demo accounts: LoadLoop@123)
-- BCrypt hash generated with cost 10
-- ============================================================================

INSERT INTO users (id, full_name, email, password, phone, role, company_name, city, bio, active) VALUES
(1, 'Ananya Deshmukh', 'business@loadloop.io', '$2a$10$9QKY3ND/42U1eIrZa4dPN.OrZCeaIqe3.c7sDz6OIJVdZBT8ZpjKi', '+91 98201 44120', 'BUSINESS_OWNER', 'Apex Industrial Manufacturing', 'Pune', 'Precision automotive components & industrial tooling shipper.', 1),
(2, 'Vikramaditya Nair', 'shipper@loadloop.io', '$2a$10$9QKY3ND/42U1eIrZa4dPN.OrZCeaIqe3.c7sDz6OIJVdZBT8ZpjKi', '+91 98450 77310', 'BUSINESS_OWNER', 'GreenGrid Cold Logistics', 'Bengaluru', 'Cold-chain produce and pharmaceutical distribution.', 1),
(3, 'Arjun Rathore', 'driver@loadloop.io', '$2a$10$9QKY3ND/42U1eIrZa4dPN.OrZCeaIqe3.c7sDz6OIJVdZBT8ZpjKi', '+91 98112 55901', 'TRUCK_OWNER', 'Rathore Freight Carriers', 'Pune', 'Highway container operator on Mumbai-Pune-Bengaluru corridor.', 1),
(4, 'Kabir Gill', 'kabir@loadloop.io', '$2a$10$9QKY3ND/42U1eIrZa4dPN.OrZCeaIqe3.c7sDz6OIJVdZBT8ZpjKi', '+91 98765 33219', 'TRUCK_OWNER', 'Gill Express Fleet', 'Mumbai', 'Multi-axle container haulage.', 1),
(5, 'Meera Krishnan', 'meera@loadloop.io', '$2a$10$9QKY3ND/42U1eIrZa4dPN.OrZCeaIqe3.c7sDz6OIJVdZBT8ZpjKi', '+91 94440 88210', 'TRUCK_OWNER', 'SouthLine Reefer Transports', 'Bengaluru', 'Dedicated refrigerated freight across South India.', 1);

INSERT INTO truck_details (id, owner_id, registration_number, vehicle_type, capacity_tons, current_location, normalized_current_location, preferred_destination, normalized_preferred_destination, available, fuel_efficiency_kmpl) VALUES
(1, 3, 'MH-12-TR-8420', 'CONTAINER_20FT', 12.00, 'Pune', 'pune', 'Bengaluru', 'bengaluru', 1, 4.50),
(2, 4, 'MH-04-LL-9912', 'CONTAINER_32FT', 18.50, 'Mumbai', 'mumbai', 'Delhi', 'delhi', 1, 4.10),
(3, 5, 'KA-01-RF-5504', 'REFRIGERATED', 14.00, 'Bengaluru', 'bengaluru', 'Chennai', 'chennai', 1, 4.20);

INSERT INTO loads (id, business_owner_id, title, pickup_location, normalized_pickup_location, destination, normalized_destination, distance_km, goods_description, goods_weight_tons, required_vehicle_type, expected_payment, pickup_date, additional_instructions, status, assigned_truck_owner_id, estimated_fuel_saved_liters, estimated_co2_saved_kg) VALUES
(1, 1, 'CNC Machined Automotive Axles', 'Pune', 'pune', 'Bengaluru', 'bengaluru', 840.00, 'Palletized CNC-machined automotive axle assemblies wrapped in weatherproof shrink film.', 9.50, 'CONTAINER_20FT', 34500.00, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'Forklift loading at Chakan MIDC Gate 3.', 'AVAILABLE', NULL, 235.20, 630.34),
(2, 1, 'Solar Inverter Cabinets & Switchgear', 'Mumbai', 'mumbai', 'Delhi', 'delhi', 1415.00, '42 wooden crates of industrial solar inverter cabinets and switchgear.', 16.00, 'CONTAINER_32FT', 62000.00, DATE_ADD(CURDATE(), INTERVAL 2 DAY), 'Dry closed container mandatory.', 'AVAILABLE', NULL, 396.20, 1061.82),
(3, 2, 'Chilled Organic Produce & Dairy', 'Bengaluru', 'bengaluru', 'Chennai', 'chennai', 345.00, 'Cold-chain dairy crates and fresh produce maintained at 4C.', 10.20, 'REFRIGERATED', 22800.00, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'Maintain 2C to 5C throughout transit.', 'AVAILABLE', NULL, 96.60, 258.89),
(4, 1, 'EV Battery Enclosures (Return Run)', 'Mumbai', 'mumbai', 'Pune', 'pune', 150.00, 'Die-cast aluminum EV battery pack housings in steel bins.', 7.50, 'CONTAINER_20FT', 14800.00, CURDATE(), 'Deliver to Talegaon EV Assembly Line Bay 7.', 'IN_TRANSIT', 3, 42.00, 112.56),
(5, 2, 'Pharmaceutical Cold-Pack Pallets', 'Hyderabad', 'hyderabad', 'Pune', 'pune', 560.00, '18 insulated medical supply pallets delivered via return match.', 9.00, 'CONTAINER_20FT', 31200.00, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'POD signed at Hinjewadi Biotech Park.', 'DELIVERED', 3, 156.80, 420.22);

INSERT INTO load_matches (load_id, truck_owner_id, truck_details_id, match_score, match_reason, match_status) VALUES
(1, 3, 1, 100, 'Exact vehicle match • Pickup at current city • Matches return corridor', 'SUGGESTED'),
(2, 4, 2, 100, 'Exact vehicle match • Pickup at current city • Matches return corridor', 'SUGGESTED'),
(3, 5, 3, 100, 'Exact vehicle match • Pickup at current city • Matches return corridor', 'SUGGESTED');

INSERT INTO trip_history (load_id, truck_owner_id, previous_status, new_status, location_note, remarks, updated_by_id) VALUES
(4, 3, 'AVAILABLE', 'ACCEPTED', 'Mumbai', 'Accepted return load', 3),
(4, 3, 'ACCEPTED', 'PICKED_UP', 'Nhava Sheva Hub', 'Cargo loaded & sealed', 3),
(4, 3, 'PICKED_UP', 'IN_TRANSIT', 'Lonavala Expressway', 'Cruising toward Pune', 3),
(5, 3, 'IN_TRANSIT', 'DELIVERED', 'Pune', 'Signed Proof of Delivery uploaded', 3);

INSERT INTO notifications (user_id, load_id, title, message, notification_type, is_read) VALUES
(1, 4, 'Trip In Transit', 'Arjun Rathore (MH-12-TR-8420) is in transit with EV Battery Enclosures near Lonavala.', 'STATUS_UPDATE', 0),
(3, 1, 'Top Return Match (100%)', 'Pune -> Bengaluru (9.5T, ₹34,500) matches your 20ft Container.', 'NEW_MATCH', 0);
