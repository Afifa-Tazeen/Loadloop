# LOADLOOP — *Don't Return Empty. Keep Business Moving.*

LoadLoop is an intelligent truck-load matching and logistics management platform built with **Java**, **Spring Boot**, **Spring Security**, **Spring Data JPA**, **Thymeleaf**, **HTML5/CSS3/JavaScript**, and **MySQL**. It connects returning commercial truck owners with nearby businesses that need cargo transported, turning empty return journeys into profitable, eco-friendly trips.

---

## 1. Key Features

- **MIDNIGHT CARGO × ELECTRIC LIME UI**: Dark-mode logistics startup aesthetic (`#101411` canvas, `#191F1B` surfaces, `#202923` cards, `#C6FF4D` electric lime accents, `Space Grotesk` + `Inter` typography, Lucide icons, and custom responsive layouts).
- **Dual-Role Authentication (Spring Security + BCrypt)**:
  - **Truck Owner**: Registers with truck registration number, vehicle type, payload capacity, current city, and preferred return corridor.
  - **Business Owner**: Registers with company details to post, edit, delete, and track cargo loads.
- **Intelligent Load Matching Engine**:
  - Normalizes city aliases (`BLR -> bengaluru`, `BOM -> mumbai`, `New Delhi -> delhi`, etc.) via `LocationNormalizer`.
  - Scores each open load (`0–100%`) based on exact/compatible vehicle class, weight capacity fit, pickup location match, return destination corridor alignment, and truck availability.
- **Concurrency-Safe Load Acceptance**:
  - Uses database pessimistic write locking (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) and JPA optimistic locking (`@Version`) inside `@Transactional` to prevent multiple truck owners from accepting the same load simultaneously.
- **5-Stage Trip Lifecycle & Audit Trail**:
  - `AVAILABLE -> ACCEPTED -> PICKED_UP -> IN_TRANSIT -> DELIVERED` (plus `CANCELLED`), with live 5-step progress indicators and `trip_history` logging.
- **In-App Notification System**:
  - Automatic notifications for high-score load matches, load acceptances, trip status transitions, and delivery completions, with one-click Read / Mark All Read actions.
- **Sustainability Analytics**:
  - Automatically computes estimated diesel saved (liters) and CO₂ prevented (kg) per matched load and across the entire platform.

---

## 2. Project Structure

```text
loadloop/
├── database/
│   └── loadloop_db.sql                         # Complete MySQL schema + sample seed data
├── src/main/java/com/loadloop/
│   ├── LoadLoopApplication.java                # Spring Boot entry point
│   ├── config/
│   │   ├── DataInitializer.java                # Seeds demo data when database is empty
│   │   └── SecurityConfig.java                 # BCrypt + Role-based Spring Security rules
│   ├── controller/
│   │   ├── ApiController.java                  # JSON endpoints (notifications & distance estimator)
│   │   ├── AuthController.java                 # Login & dual-role registration
│   │   ├── DashboardController.java            # Truck Owner & Business Owner dashboards
│   │   ├── GlobalModelAdvice.java              # Shared navbar user & unread notification count
│   │   ├── HomeController.java                 # Landing page & role dashboard redirect
│   │   ├── LoadController.java                 # Marketplace, Post/Edit/Delete, Accept, Status
│   │   └── ProfileController.java              # Profile & truck specification management
│   ├── dto/                                    # Validated form DTOs and view models
│   ├── entity/                                 # JPA entities (6 tables) & enums
│   ├── exception/                              # Custom exceptions & Midnight Cargo error handler
│   ├── repository/                             # Spring Data JPA repositories
│   ├── security/                               # CustomUserDetails & role-based login handler
│   ├── service/                                # LoadService, LoadMatchingService, UserService, NotificationService
│   └── util/                                   # LocationNormalizer
├── src/main/resources/
│   ├── application.properties                  # MySQL, JPA, Thymeleaf, and sustainability config
│   ├── static/
│   │   ├── css/loadloop.css                    # Complete responsive design system
│   │   ├── js/loadloop.js                      # Counters, validation, distance preview, notifications
│   │   └── images/                             # Hero truck, warehouse ops, sustainability corridor images
│   └── templates/                              # All Thymeleaf pages + fragments/layout.html
├── src/test/java/com/loadloop/
│   └── LoadLoopIntegrationTest.java            # Full-stack integration & security tests
└── pom.xml
```

---

## 3. MySQL Database Configuration

### Option A: Automatic Schema Creation (Recommended for Quick Start)
Spring Boot is configured with `createDatabaseIfNotExist=true` and `spring.jpa.hibernate.ddl-auto=update`. On first launch, `loadloop_db` and all 6 tables (`users`, `truck_details`, `loads`, `load_matches`, `trip_history`, `notifications`) are created automatically and seeded with demo data via `DataInitializer`.

### Option B: Manual SQL Import via MySQL Client or MySQL Workbench
1. Open **MySQL Workbench** or terminal `mysql`:
   ```sql
   SOURCE database/loadloop_db.sql;
   ```
   Or via PowerShell:
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\loadloop_db.sql
   ```
2. Set your MySQL credentials using environment variables (recommended) or in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.username=${DB_USERNAME:root}
   spring.datasource.password=${DB_PASSWORD:root}
   ```

---

## 4. Visual Studio Code Setup Instructions

1. Open the `loadloop` folder in **Visual Studio Code**.
2. Install the recommended extensions (if not already installed):
   - **Extension Pack for Java** (`vscjava.vscode-java-pack`)
   - **Spring Boot Extension Pack** (`vmware.vscode-boot-extension-pack`) *(optional, helpful for Spring Boot Dashboard)*
3. Ensure `JAVA_HOME` points to your JDK (e.g., `C:\Program Files\Java\jdk-27.0.1.1` or JDK 21+).
4. Open `.vscode/launch.json` and update `"DB_PASSWORD"` to your actual MySQL root password.
5. Press **F5** (or click **Run > Start Debugging** -> `Run LoadLoopApplication`) or run via the built-in Maven Wrapper in the VS Code terminal.

---

## 5. Step-by-Step Execution Instructions (PowerShell / Terminal)

1. **Set `JAVA_HOME` and MySQL credentials** in your terminal session:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-27.0.1.1"
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
   ```
2. **Run automated integration tests** (uses in-memory H2 in MySQL compatibility mode):
   ```powershell
   .\mvnw.cmd test
   ```
3. **Start the LoadLoop Spring Boot server** (connects to MySQL `loadloop_db`):
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. **Open in your browser**:
   - Landing Page: [http://localhost:8080/](http://localhost:8080/)
   - Load Marketplace: [http://localhost:8080/loads](http://localhost:8080/loads)
   - Login Page: [http://localhost:8080/login](http://localhost:8080/login)
   - Registration Page: [http://localhost:8080/register](http://localhost:8080/register)

---

## 6. Demo Accounts for Presentation

The Login page includes one-click **Demo Account** autofill buttons:

| Role | Email | Password | Highlights |
| :--- | :--- | :--- | :--- |
| **Truck Owner** | `driver@loadloop.io` | `LoadLoop@123` | Active rig `MH-12-TR-8420`, 1 active in-transit trip, 1 delivered trip, 100% matched return load in Pune |
| **Business Owner** | `business@loadloop.io` | `LoadLoop@123` | Company *Apex Industrial Manufacturing*, multiple posted loads (`AVAILABLE` & `IN_TRANSIT`) |
| **Truck Owner 2** | `kabir@loadloop.io` | `LoadLoop@123` | `MH-04-LL-9912` (32ft Container, Mumbai -> Delhi) |
| **Business Owner 2** | `shipper@loadloop.io` | `LoadLoop@123` | *GreenGrid Cold Logistics* (Refrigerated & Cold-Pack loads) |
