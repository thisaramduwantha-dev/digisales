# DigiSales | Premium Digital Assets Storefront & License Key Manager

DigiSales is a complete, lightweight, and modern digital asset storefront portal built on Spring Boot and Vanilla CSS/JS. It handles product listings, simulated and real Stripe checkout intents, secure unique license generation, on-demand/automated license expiration checking via cron tasks, secure digital bundle downloading, and a full-featured Admin Dashboard with real-time statistics.

---

## ✨ Features

- **Storefront Catalog**: A responsive, glassmorphic layout displaying digital products dynamically loaded from the database.
- **Interactive Stripe Checkout**: Integrated Stripe Elements checkout wizard supporting secure credit card input and server-side PaymentIntent processing.
- **Graceful Mock Fallback**: Runs in **Simulated Mode** by default. If real Stripe credentials or SMTP settings are missing, the backend auto-generates simulated secrets and prints license emails to the console so the app works out-of-the-box.
- **Unique License Key Delivery**: Generates cryptographically secure formatting codes (e.g. `LIC-XXXX-XXXX-XXXX`) linked to purchaser emails.
- **Secure File Portal**: Prevents piracy by verifying license key active status before redirecting and downloading the product files. Includes a visual decrypt progress loader.
- **Automatic Cron Expirations**: A background daemon checks the database (configured for every minute for demonstration purposes) and marks expired licenses as inactive automatically.
- **Admin Analytics Dashboard**:
  - Metrics Cards: Live calculation of total revenue, sales count, active keys, and expired keys.
  - Key Registry: Real-time logs of all sold keys with purchase email and status.
  - Manual Trigger: Forces execution of the expiration cron on-demand.
  - Product Creator: Instantly registers new digital items into the storefront.

---

## 🛠️ Technology Stack

- **Backend Framework**: Spring Boot 3.x
- **Build Tool**: Maven
- **Java Platform**: Java 17+
- **Database**: H2 (In-memory SQL Database)
- **Persistence Layer**: Spring Data JPA / Hibernate
- **Payment Processing**: Stripe Java SDK (v28.3.0)
- **Mailing**: Spring Boot Starter Mail (JavaMailSender)
- **Frontend Core**: HTML5, Vanilla CSS3 (Custom Glassmorphism Design Tokens), ES6 JavaScript
- **Testing**: JUnit 5 & Spring Boot MockMvc Integration Tests

---

## 🚀 Getting Started

### 📋 Prerequisites

Ensure you have the following installed on your system:
- **Java Development Kit (JDK)**: Version 17 or higher
- **Maven**: (Standard Maven wrapper included in project)

### 💻 Installation & Local Run

1. Clone or download the repository to your local machine.
2. Open a terminal/shell inside the project root directory.
3. Build and compile the project to verify dependencies download:
   ```bash
   # On Windows PowerShell
   .\mvnw.cmd clean compile
   
   # On Linux/macOS
   ./mvnw clean compile
   ```
4. Run the automated test suites:
   ```bash
   .\mvnw.cmd test
   ```
5. Launch the local Spring Boot development server:
   ```bash
   .\mvnw.cmd spring-boot:run
   ```
6. Open your web browser and navigate to:
   **[http://localhost:8080/index.html](http://localhost:8080/index.html)**

---

## ⚙️ Configuration (`application.properties`)

By default, the application is self-contained. If you wish to hook it up to a real Stripe account and an actual SMTP server, update `src/main/resources/application.properties`:

```properties
# Stripe API Key Configuration
stripe.api.key=sk_test_51P...your_key_here

# SMTP Mail Server Configuration
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

---

## 🔌 API Endpoints Specification

### 📦 Products Catalog
- `GET /api/v1/products` - Returns a JSON list of all products in the storefront database catalog.
- `POST /api/v1/products` - Registers a new product. (Request payload: `{"name": "Name", "price": 29.99}`).

### 💳 Checkout & License Management
- `POST /api/v1/orders/create-payment-intent` - Fetches product and generates a client secret (`clientSecret`) via Stripe or Mock fallback.
- `POST /api/v1/orders/confirm-order` - Completes order checkout, saves license details, triggers confirmation email, and returns the generated key. (Payload: `{"productId": 1, "email": "user@example.com", "paymentIntentId": "pi_..."}`).
- `GET /api/v1/orders/validate?key=LIC-...` - Verifies license validation (returns `{"key": "...", "valid": true/false}`).
- `GET /api/v1/orders/download?key=LIC-...` - Generates a secure product download URL redirection link.
- `GET /api/v1/orders/download-file?key=LIC-...` - Validates the key and streams the actual premium asset text/zip file bundle to the client's browser.

### 🛡️ Admin Dashboard Operations
- `GET /api/v1/orders/admin/analytics` - Fetches revenue totals, count statistics, and the full license log history.
- `POST /api/v1/orders/admin/trigger-expiry` - Manually triggers execution of the automatic scheduler expiration check.
