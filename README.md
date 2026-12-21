# KeebHub – Custom Keyboard Marketplace

KeebHub is a multi-vendor e-commerce web application for mechanical keyboards. Customers can buy ready-made keyboards and parts, or build a custom keyboard step by step and order it from a workshop. Sellers run their own shops, and administrators moderate users, shops and products.

The project was built by a team of four students at Nong Lam University (Ho Chi Minh City) as a course project, using classic Java web technology: **Servlet/JSP**, **JDBC** and **MySQL**, deployed on **Apache Tomcat 10**.

---

## Table of contents

1. [Features](#features)
2. [Tech stack](#tech-stack)
3. [Architecture](#architecture)
4. [Project structure](#project-structure)
5. [Database](#database)
6. [Security](#security)
7. [Getting started](#getting-started)
8. [Configuration](#configuration)
9. [Main routes](#main-routes)
10. [Git workflow](#git-workflow)
11. [Roadmap and known limitations](#roadmap-and-known-limitations)
12. [Team](#team)

---

## Features

### Customers
- **Account**: register with email OTP verification, log in with email or phone, log in with Google (OAuth 2.0), reset a forgotten password by OTP, and edit the profile.
- **Browse and search**: home page, product categories, keyword search, and a shop directory with filters (rating, verified shops, workshops) and sorting (popular, newest, rating, followers).
- **Product detail**: images, options, technical specifications, compatibility information and related products.
- **Reviews**: 1–5 star ratings with image attachments, filter by star count, paginated review lists, "helpful" votes and replies from sellers or administrators (shown with a role badge).
- **Custom keyboard builder**: choose a kit, switches, keycaps, stabilizers and an assembly service; the builder checks part compatibility, can save a draft and places a custom order with a workshop.
- **Cart and checkout**: cart management, "buy now", coupon codes, and payment by cash on delivery, **VietQR** or the **VNPay** sandbox.
- **Orders**: order history, order detail and order progress tracking.
- **AI shopping assistant**: a chatbox powered by the **Google Gemini API** that answers questions using the current product catalogue as context.

### Sellers
- Post products that go to the administrator for approval, and turn products on or off.
- Manage custom assembly services offered by the shop.
- Receive custom orders, send quotations, confirm orders and update their progress step by step.
- Every seller action is limited to the seller's own shop.

### Administrators
- Dashboard with statistics over a chosen date range.
- Approve or delete users; approve, reject or lock shops.
- Moderate products and update order status.

---

## Tech stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Web | Jakarta Servlet 6.0, JSP 3.1, JSTL 3.0 |
| Server | Apache Tomcat 10.1 |
| Database | MySQL 8, JDBC (MySQL Connector/J 8.3) |
| Build | Maven (WAR packaging) |
| Email | Jakarta Mail 2.0 (Gmail SMTP) |
| JSON | Gson 2.11 |
| External services | Google Gemini API, Google OAuth 2.0, VNPay sandbox, VietQR |
| Front-end | JSP, HTML, CSS, vanilla JavaScript |
| Tools | IntelliJ IDEA, Git/GitHub |

---

## Architecture

KeebHub follows the classic **MVC** pattern for Java web applications:

```
Browser ──HTTP──▶ Servlet (controller) ──▶ DAO ──JDBC──▶ MySQL
                        │
                        └──forward──▶ JSP (view) ──HTML──▶ Browser
```

- **Controllers** (`controller/`): one servlet per feature. Each servlet reads request parameters, checks the session, calls the DAO layer and forwards to a JSP.
- **DAO layer** (`dao/`): all SQL lives here. Every query uses `PreparedStatement` with bound parameters.
- **Models** (`model/`): plain Java objects (User, Product, Order, Shop, ...).
- **Views** (`webapp/*.jsp`): JSP pages with JSTL, sharing a common header, footer and seller sidebar from `includes/`.
- **Utilities** (`util/`): email sending, OTP generation, Google OAuth, VNPay signing and configuration loading.

---

## Project structure

```
TMDT-Custom-KeyBoard-Marketplace/
├── database/
│   └── keebhub_db.sql            # Schema and sample data
├── src/main/java/
│   ├── context/DBContext.java    # MySQL connection
│   ├── controller/               # 25 servlets (auth, shop, cart, checkout, seller, admin, AI chat, ...)
│   ├── dao/                      # Data access objects (ProductDAO, OrderDAO, UserDAO, ...)
│   ├── model/                    # Domain objects
│   └── util/                     # AppConfig, EmailUtils, GoogleUtils, VNPayConfig
├── src/main/resources/
│   ├── config.properties.example # Template for API keys and mail credentials
│   └── vnpay.properties.example  # Template for VNPay sandbox settings
├── src/main/webapp/
│   ├── includes/                 # header.jsp, footer.jsp, seller-sidebar.jsp
│   ├── assets/css/               # Page stylesheets
│   ├── WEB-INF/web.xml
│   └── *.jsp                     # Views
└── pom.xml
```

---

## Database

The schema is in `database/keebhub_db.sql` and contains 14 tables:

| Area | Tables |
|---|---|
| Users and shops | `users`, `shops` |
| Catalogue | `categories`, `products`, `product_options`, `product_specs`, `product_compatibilities` |
| Reviews | `reviews` |
| Custom building | `custom_services` |
| Shopping | `cart_items`, `coupons` |
| Orders | `orders`, `order_items`, `order_progress` |

Users have one of three roles: `CUSTOMER`, `SELLER` or `ADMIN`. The script also loads sample categories, shops, products and workshops so the site can be explored right after setup.

---

## Security

- **SQL injection**: all database access goes through `PreparedStatement` with bound parameters; user input is never concatenated into SQL.
- **OTP verification**: one-time codes for registration and password reset are stored in the server-side session, expire after 5 minutes and are removed after a successful check, so a code cannot be reused.
- **Access control**: customer, seller and admin pages check the logged-in session; seller queries are scoped by the seller's own shop (`shop_id`), so one seller cannot change another shop's products or orders.
- **Secrets management**: API keys, the mail app password, the OAuth client secret and VNPay keys are read from `config.properties` / `vnpay.properties` (or environment variables) and are excluded from Git by `.gitignore`. Values that were committed earlier have been removed from the repository history.
- **Payment integrity**: VNPay return requests are verified with an HMAC-SHA512 signature before an order is marked as paid.
- **External API resilience**: the AI chat has connection and request timeouts, retries on HTTP 500/503 and falls back to another Gemini model when one is unavailable.

---

## Getting started

### Prerequisites
- **JDK 21**
- **Apache Tomcat 10.1** (uses the `jakarta.servlet` namespace)
- **MySQL 8** (for example through WampServer or XAMPP) and a MySQL client (Navicat, MySQL Workbench, ...)
- **IntelliJ IDEA** (Ultimate recommended for Tomcat integration) or another Java IDE
- Maven (bundled with IntelliJ)

### 1. Clone the repository
```bash
git clone https://github.com/hl-205/TMDT-Custom-KeyBoard-Marketplace.git
cd TMDT-Custom-KeyBoard-Marketplace
```

### 2. Create the database
1. Start MySQL on `localhost:3306`.
2. Open your MySQL client and run the whole script `database/keebhub_db.sql`. It creates the `keebhub_db` database with all tables and sample data.
3. The default connection is user `root` with an empty password. If yours is different, change it in `src/main/java/context/DBContext.java` and `src/main/java/dao/DBContext.java`.

### 3. Add the configuration files
Copy the templates and fill in your own values (see [Configuration](#configuration)):
```bash
cp src/main/resources/config.properties.example src/main/resources/config.properties
cp src/main/resources/vnpay.properties.example  src/main/resources/vnpay.properties
```
The application still runs without these values: OTP codes are printed to the server console instead of being emailed, and the AI chat, Google login and VNPay are disabled.

### 4. Configure IntelliJ IDEA and Tomcat
1. **File › Project Structure**: set the SDK and language level to **21**.
2. Load the Maven project when IntelliJ asks.
3. **Run › Edit Configurations › + › Tomcat Server › Local**:
   - Application server: your Tomcat 10 folder.
   - Deployment tab: **+ › Artifact › `KeebHub:war exploded`**.
   - Application context: `/`.
4. Run the configuration and open `http://localhost:8080/`.

---

## Configuration

`src/main/resources/config.properties`

| Key | Description |
|---|---|
| `GEMINI_API_KEY` | API key from Google AI Studio for the AI chat |
| `GEMINI_MODEL` | One model, or a comma-separated list tried in order |
| `MAIL_USER` | Gmail address used to send OTP emails |
| `MAIL_APP_PASSWORD` | Gmail app password (not the account password) |
| `GOOGLE_CLIENT_SECRET` | OAuth client secret for "Log in with Google" |

`src/main/resources/vnpay.properties`

| Key | Description |
|---|---|
| `vnp_TmnCode` | VNPay sandbox terminal code |
| `vnp_HashSecret` | VNPay sandbox hash secret |
| `vnp_PayUrl`, `vnp_ReturnUrl`, `vnp_ApiUrl` | Sandbox endpoints (defaults in the template) |

Every key can also be supplied as an environment variable with the same name. **Never commit the real files**; they are listed in `.gitignore`.

---

## Main routes

| Route | Description |
|---|---|
| `/` | Home page |
| `/login`, `/register`, `/forgot-password`, `/login-google`, `/logout` | Authentication |
| `/category`, `/search`, `/shop`, `/shops` | Browsing and search |
| `/product-detail?id=` | Product page with reviews |
| `/custom-builder` | Custom keyboard builder |
| `/cart`, `/checkout`, `/apply-coupon` | Cart and checkout |
| `/vnpay-payment`, `/vnpay-return`, `/payment-qr` | Payments |
| `/order-history`, `/my-orders`, `/order-detail` | Customer orders |
| `/review`, `/my-reviews` | Reviews |
| `/profile` | Customer profile |
| `/seller-products`, `/seller-services`, `/seller-orders`, `/seller-confirm-custom`, `/seller-progress` | Seller centre |
| `/admin` | Admin dashboard |
| `/api/chat` | AI chat endpoint (JSON) |

---

## Git workflow

- `main` always holds working code; nobody commits to it directly.
- Each feature or fix is developed on its own branch (`feature/...`, `fix/...`), then merged into `main` through a pull request after review.
- Pull before starting new work and resolve conflicts on the feature branch, not on `main`.

---

## Roadmap and known limitations

- Hash stored passwords with BCrypt.
- Generate OTP codes with `SecureRandom` and limit the number of attempts.
- Add role checks (`SELLER`, `ADMIN`) through a servlet filter instead of per-servlet checks.
- Add CSRF tokens to state-changing forms.
- Move the database connection settings into the configuration file.

---

## Team

| Member | Main contributions |
|---|---|
| Lương Hoàng Long ([@hl-205](https://github.com/hl-205)) | Registration, OTP and password recovery; product detail and review system; seller module; AI chatbox; secrets management |
| Nguyễn Văn Thanh ([@Thanh1298](https://github.com/Thanh1298)) | Admin dashboard and charts, cart, ordering and order history |
| [@huynhduytam11425](https://github.com/huynhduytam11425) | Google login, VNPay payment, coupons and checkout |
| [@QuocNam-313](https://github.com/QuocNam-313) | Custom keyboard builder, shop search and sorting, statistics by date range |

*Built for an e-commerce course at Nong Lam University, Ho Chi Minh City, 2026.*
