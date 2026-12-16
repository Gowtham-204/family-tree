# KinLeaf — Family Tree

**KinLeaf** is a secure, elder-friendly, multi-lingual family tree web application built with **Java 21 + Spring Boot 3**, **MySQL 8**, and **React (Vite) + Tailwind CSS**.

Relatives can create private accounts, build interactive multi-generational family trees, upload sanitized family photos, view relations in **12 Indian languages**, and collaborate via cryptographically random, expiring, revocable invite links with role-based approvals.

---

## Core Features

- **Authentication & Privacy First**
  - Sign up, sign in, sign out, and forgot/reset password with expiring SHA-256 hashed tokens.
  - Nothing in the application is accessible until authenticated; the public landing page shows only a short introduction and Sign In / Register actions.
- **Interactive Family Tree**
  - Create and manage multiple family trees.
  - Add, edit, and remove people (`originalName`, optional per-language localized names, gender, date of birth, optional photo, optional family notes).
  - Rich relationship modeling: Father, Mother, Spouse, Son, Daughter, Brother, Sister, Grandfather, Grandmother, Uncle, Aunt, Cousin, Grandson, Granddaughter, Nephew, Niece.
  - Interactive zoomable, pannable tree diagram with couple grouping, generation alignment, perspective relation labels ("View relations from"), and search highlight.
  - Strict genealogy integrity validation: blocks self-links, circular ancestry (2-step, 3-step, and sibling-descendant cycles), duplicate links, and more than 2 direct parents.
- **Share Links & Family Collaboration**
  - Owners generate unique invite links choosing the permission role (**Editor** or **Viewer**) and expiry (`24 Hours`, `7 Days`, `30 Days`).
  - Invite tokens are stored SHA-256 hashed in the database and can be revoked or regenerated anytime.
  - Owners can view joined members, change roles (`Owner` / `Editor` / `Viewer`), remove members, inspect the security audit log, and **approve or reject** edits proposed by Editors to existing entries.
- **12 Indian Languages (Display Only)**
  - Header language switcher supporting **English, Hindi (हिन्दी), Telugu (తెలుగు), Tamil (தமிழ்), Kannada (ಕನ್ನಡ), Malayalam (മലയാളം), Marathi (मराठी), Bengali (বাংলা), Gujarati (ગુજરાતી), Punjabi (ਪੰਜਾਬੀ), Odia (ଓଡ଼ିଆ), and Urdu (اردو)** with Noto Sans / Noto Nastaliq Urdu script fonts.
  - Translates all UI labels and relation badges without modifying stored records. Per-person localized names fall back cleanly to the primary name when omitted.
- **Bright, Elder-Friendly & Responsive Design**
  - Light, warm ivory/cream, pastel green, soft sky blue, and warm peach palette with WCAG AA contrast, large tap targets (`44px–52px`), zero dark mode, responsive across `360px`, `768px`, and `1280px` viewports, plus PWA manifest & icons.

---

## Security Architecture

- **Password Policy & Hashing**: BCrypt (`cost=12`), enforcing 10–128 characters with uppercase, lowercase, digit, and special character.
- **Cookie-Based Sessions**: Short-lived HMAC-SHA256 JWT (`ft_access`, 15 min) and rotating opaque refresh token (`ft_refresh`, 7 days, stored SHA-256 hashed with reuse detection) issued as `HttpOnly`, `SameSite=Lax`, `Secure` (HTTPS) cookies. Zero tokens in `localStorage`.
- **CSRF & Headers**: `CookieCsrfTokenRepository` + `X-XSRF-TOKEN` SPA handler, strict CORS origin allowlist, CSP (`default-src 'self'`), HSTS, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `Permissions-Policy`.
- **OWASP Top 10 Defenses**:
  - Parameterized JPA/JPQL queries only (SQLi prevention).
  - Input sanitization & React output escaping (XSS prevention).
  - Central `TreeAccessService` RBAC & membership check on every tree, person, relationship, photo, invite, member, proposal, and audit endpoint (IDOR prevention).
  - Strict Java `record` DTOs everywhere (mass assignment prevention).
  - No server-side URL fetching (`SSRF` prevention) and relative-only redirect sanitization (open-redirect prevention).
- **Brute-Force & Enumeration Protection**: Per-IP rate limiting on login, register, reset, and invite endpoints; 5-attempt login account lockout (15 min); identical responses on forgot-password for existing and unknown emails.
- **Safe Image Uploads**: Magic-byte verification (`JPEG`/`PNG`), `2 MB` size limit, `ImageIO` decode + re-encoding to strip embedded payloads/EXIF, random UUID filenames stored outside webroot, served only to authorized tree members.
- **Audit Logging**: Tracks logins, lockouts, password resets, tree creation, invite creation/revocation/regeneration/acceptance, role changes, member removals, and edit approvals/rejections.

---

## Running Locally

### Option 1: Docker Compose (Recommended — includes MySQL 8.0)

1. Copy `.env.example` to `.env` and set a strong `JWT_SECRET` (at least 32 characters).
2. Run:
   ```bash
   docker compose up --build
   ```
3. Open `http://localhost:8080`.

### Option 2: Run Backend + Frontend Separately

**Prerequisites:** Java 21+, Maven 3.9+, Node.js 22+, MySQL 8.0 (or compatible MySQL database).

1. Start MySQL and create database `family_tree`:
   ```sql
   CREATE DATABASE family_tree CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Configure environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`).
3. Start the Spring Boot backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
4. Start the React frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
5. Open `http://localhost:5173`.

---

## Environment Variables

See [`.env.example`](.env.example) for all configuration options:

| Variable | Description |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` (in `prod`, `COOKIE_SECURE=true` and weak `JWT_SECRET` is rejected) |
| `DB_URL` | JDBC MySQL connection string (e.g., MySQL 8 or TiDB Cloud Serverless SSL URL) |
| `DB_USER` / `DB_PASSWORD` | Database credentials |
| `JWT_SECRET` | Random secret >= 32 bytes (256 bits) for signing access tokens |
| `COOKIE_SECURE` | `true` on HTTPS production deployments |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origin(s), e.g., `https://your-app.onrender.com` |
| `APP_BASE_URL` | Public HTTPS URL used in password reset & share invite links |
| `UPLOAD_DIR` | Directory outside webroot for sanitized uploaded photos |
| `MAIL_HOST` / `MAIL_PORT` / `MAIL_USERNAME` / `MAIL_PASSWORD` / `MAIL_FROM` | Optional SMTP settings for password reset emails |
| `APP_SEED_DEMO` / `DEMO_USER_PASSWORD` | Optional initial demo family tree seed |

---

## Testing & Security Scans

Run backend unit & security/access-control integration tests:
```bash
cd backend
mvn test
```

Run frontend audit & production build:
```bash
cd frontend
npm audit --audit-level=high
npm run build
```

---

## Deployment (Render + Free Managed MySQL)

1. Provision a free MySQL-compatible cluster (e.g. **TiDB Cloud Serverless** or managed MySQL 8).
2. Connect this GitHub repository to **Render** using the included [`render.yaml`](render.yaml) Blueprint (Docker runtime, auto-deploy on push to `main`).
3. Set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `APP_BASE_URL`, `CORS_ALLOWED_ORIGINS`, and optional SMTP variables in Render's Environment dashboard.
