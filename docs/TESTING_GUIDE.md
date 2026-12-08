# EventSphere — Complete Testing Guide

This guide covers end-to-end manual and HTTP testing for every feature, user role, and error page in **EventSphere** (v1.3.2).

---

## 1. Prerequisites & Setup

1. **PostgreSQL Database (`eventsphere`):**
   ```powershell
   createdb -U postgres eventsphere
   psql -U postgres -d eventsphere -f database.sql
   psql -U postgres -d eventsphere -f sql/migrations/V1__auth_security_events.sql
   psql -U postgres -d eventsphere -f sql/migrations/V2__extra_features.sql
   ```
2. **Build & Deploy to Tomcat 11:**
   ```powershell
   mvn clean package
   Copy-Item target\EventSphere.war "$env:CATALINA_HOME\webapps\EventSphere.war" -Force
   ```
   Start/restart Tomcat and open `http://localhost:8080/EventSphere/`.
3. **Seeded Test Accounts (`database.sql`):**
   * **Admin:** `admin@eventsphere.com` / `Admin@141#233`
   * **Customer:** `john@example.com` / `password` (and `jane@example.com` / `password`)
   * **Host:** `host@eventsphere.com` / `Host@1234`

---

## 2. Public Pages & Venue Discovery

### 2.1 Home Page (`GET /`)
* Verify hero section, branding logo, popular venues cards, About section, and stats bar (`4.8 ★`, venue count, bookings count) render with no garbled characters (`★`, `₹`).
* **Hero Search:** Enter Event Type, Location, Guests, Budget, and Date -> submits to `/venues` with matching filters.
* **Contact Form (`POST /contact`):** Submit name, email, and message -> verify confirmation toast/alert and in-app notification for admins (plus email if SMTP is configured).
* **Role-Aware Links:** While logged in as Customer, Host, or Admin, confirm the Hero CTA and Footer links route to that role's own dashboard (`/customer/dashboard.jsp`, `/host/dashboard.jsp`, or `/admin/dashboard.jsp`) and never produce `403`.

### 2.2 Browse & Filter Venues (`GET /venues`)
* Verify venue cards, ratings, capacity, hourly rate (`₹`), and pagination (`?page=2`) render cleanly.
* Test filters individually and combined:
  * **Event Type** (`WEDDING`, `CONFERENCE`, `PARTY`, `CORPORATE`)
  * **Location** (e.g., `Pune`)
  * **Min Capacity** and **Max Price/Hour**
* Click **Clear Filters** -> resets to full paginated list.

### 2.3 Side-by-Side Venue Comparison (`GET /venues/compare?ids=...`)
* On `/venues`, check 2 or 3 venues using the selection checkboxes -> click **Compare Selected**.
* Verify `/venues/compare?ids=...` displays Location, Event Type, Hourly Rate, Max Capacity, Rating, Amenities, and **Book Now** links side-by-side.
* Verify selecting `< 2` or `> 3` venues shows a validation message.

### 2.4 Venue Details, Availability Calendar & Waitlist (`GET /venues?action=details&id=<id>`)
* Verify venue image, description, amenities, reviews/photos, and the 2-month **Availability** calendar render.
* Confirm booked dates and admin/host **blackout dates** appear marked as unavailable on the calendar.
* **Waitlist (`POST /waitlist`):** While logged in as Customer, pick a booked date in **Join waitlist** and submit -> verify `"Joined waitlist..."` confirmation.

---

## 3. Authentication, Profile & Security

### 3.1 Registration (`GET / POST /register`)
* Submit empty/invalid email, mismatched passwords, or password `< 6` chars -> verify inline/server validation errors.
* Submit an already-registered email -> verify `"Email already registered."`.
* Register a new customer -> verify `"Registration successful!"` and that the new account can log in (role is always `CUSTOMER`).

### 3.2 Login & Remember Me (`GET / POST /login`)
* Test wrong password and unknown email -> both must return the same generic `"Invalid email or password."` (no account enumeration).
* Log in via each of the three role forms:
  * **Customer** -> redirects to `/customer/dashboard.jsp`
  * **Host** -> redirects to `/host/dashboard.jsp`
  * **Admin** -> redirects to `/admin/dashboard.jsp`
* Check **Remember me for 30 days** -> verify `remember_me` HttpOnly cookie is set; restart browser or clear `JSESSIONID` and revisit `/customer/dashboard.jsp` -> session restores automatically.

### 3.3 Password Reset (`GET / POST /forgot-password`, `/reset-password`)
* Submit `/forgot-password` -> verify generic message (`"If an account exists..."`) and that no raw token appears in the HTML response.
* Open the generated `/reset-password?token=...` link (from email or Tomcat log when SMTP is disabled) -> set a new password -> verify login succeeds with the new password and the token cannot be reused a second time.

### 3.4 Self-Service Profile & Password Change (`GET / POST /profile`)
* Log in as any role (`CUSTOMER`, `HOST`, `ADMIN`) -> open `/profile`.
* Update **Full Name** -> verify navbar greeting updates immediately.
* Change password with wrong current password -> rejected; with valid current password -> succeeds and invalidates older sessions via `CredentialVersionService`.

### 3.5 Logout (`POST /logout`)
* Click **Logout** in the navbar -> redirects to `/`, destroys `HttpSession`, and clears the `remember_me` cookie.
* Revisit a protected URL (`/customer/dashboard.jsp`) -> redirects to `/login`.

### 3.6 CSRF, Rate Limiting & Security Events
* Submit a `POST` to `/login`, `/booking`, `/customer/favorites`, `/profile`, etc. without `_csrf` -> verify **HTTP 403 Forbidden**.
* Send rapid repeated `POST` requests (> 5 in 1 hour) to `/forgot-password` from one IP -> verify **HTTP 429** renders `/error/429.jsp`.
* Confirm `auth_security_events` records events (viewable in `/admin/security-events.jsp`).

---

## 4. Customer Workflows

1. **Single-Venue Booking (`GET / POST /booking?venueId=<id>`):**
   * Verify live price calculation updates when changing start/end times.
   * Test invalid date (past date), end time before start time, guest count `> max_capacity`, or a **blacked-out date** -> rejected with clear error.
   * Apply a valid promo code (`WELCOME10`) -> verify discount is applied and booking is created as `PENDING`.
2. **Multi-Venue Booking (`GET / POST /booking?venueIds=1,2`):**
   * Select 2+ venues on `/venues` -> click **Book Selected Together**.
   * Verify bookings are created and a limited-use promo code is not over-redeemed beyond `max_uses`.
3. **Edit Pending Booking (`GET / POST /bookings/edit?id=<id>`):**
   * On `/customer/dashboard.jsp`, click **Edit** on a `PENDING` booking -> change event date, times, or guests -> save.
   * Verify both `events.event_date` and `bookings.booking_date` update on the dashboard and bill amounts recalculate.
   * Attempt to edit an `APPROVED` booking or another customer's booking -> **HTTP 403**.
4. **Cancel Pending Booking (`POST /bookings` with `action=cancel`):**
   * Cancel a `PENDING` booking -> status becomes `CANCELLED`, bill becomes `CANCELLED`, promo use is released, and any waitlisted customers for that venue/date receive a notification.
5. **Bills, PDF & Calendar Export:**
   * Click **Bill** (`/bill?id=<id>`) -> verify HTML invoice shows subtotal, discount, and balance due.
   * Click **Download PDF** (`/bill.pdf?id=<id>`) -> downloads valid `.pdf` invoice.
   * On an `APPROVED` booking, click **Calendar (.ics)** (`/bookings/ics?id=<id>`) -> downloads valid iCalendar `.ics` file.
6. **Favorites / Wishlist (`GET / POST /customer/favorites`):**
   * On `/venues?action=details&id=<id>`, click **Save to Favorites** -> venue appears on `/customer/favorites`; click **Remove** -> removed from list.
7. **Reviews & Notifications:**
   * Submit a review (with optional image upload) on an `APPROVED` booking (`/feedback`) -> verify it renders on `venue-details.jsp` and `/customer/feedback.jsp`.
   * Delete your review (`/feedback/delete`) -> verify removed.
   * Open `/customer/notifications.jsp` -> verify booking/waitlist notifications appear and mark-as-read works.

---

## 5. Host Workflows

1. **Host Dashboard (`/host/dashboard.jsp`):**
   * Verify stats (venues, total bookings, pending count, approved revenue), **My venues** list, and **Bookings for my venues** table render.
2. **Venue Management (`/host/venues`):**
   * Create a new venue with photo upload (`< 5 MB`) -> verify it appears on `/host/dashboard.jsp` and `/venues`.
   * Edit an existing venue (`/host/venues?id=<id>`) -> verify updates save.
   * Attempt to edit/delete another host's or admin's venue -> **HTTP 403** / **404**.
3. **Host Blackout Dates (`/venue-blackouts`):**
   * On `/host/venues?id=<id>`, add a **Blackout Date** -> verify it appears in the list, shows as booked on `venue-details.jsp`, and blocks new bookings for that date.
   * Click **Unblock** -> removes the blackout.
4. **Host Analytics & Notifications:**
   * Open `/host/analytics.jsp` -> verify venue-by-venue revenue breakdown and booking status counts.
   * Open `/host/notifications.jsp` -> verify host notifications render.

---

## 6. Admin Workflows

1. **Admin Dashboard (`/admin/dashboard.jsp`):**
   * Verify KPIs (available venues, total bookings, pending/approved/rejected/cancelled counts, revenue) and Quick Actions links.
   * Click **Edit** on a venue -> opens `/admin/venues?id=<id>` pre-populated with that venue's details.
2. **Booking Approvals (`/admin/bookings.jsp` & `POST /admin/bookings`):**
   * Approve a `PENDING` booking -> status becomes `APPROVED`, audit log records `BOOKING_APPROVE`, customer receives notification.
   * Reject a `PENDING` booking -> status becomes `REJECTED`, bill is cancelled, promo is released, waitlisted customers are notified.
3. **Venue & Blackout Management (`/admin/venues.jsp`, `/admin/venues?id=<id>`):**
   * Add, edit, upload photo, block/unblock blackout dates, and delete a venue.
   * Verify invalid numeric input on edit returns `400 Bad Request` cleanly instead of creating a duplicate.
4. **Customers, Hosts, Admins & Promos:**
   * `/admin/customers.jsp`: view customer list and delete a test customer.
   * `/admin/hosts.jsp`: create and delete host accounts (verify deleting multiple hosts does not trigger the 5/hour creation rate limit).
   * `/admin/admins.jsp`: create a second admin; verify you cannot delete your own active admin account or the last remaining admin.
   * `/admin/promos.jsp`: create, toggle active/inactive, and verify usage counts.
5. **Analytics, CSV Exports & Security Events:**
   * `/admin/analytics.jsp`: verify charts/tables and click **Export Bookings CSV** (`/admin/export?type=bookings`) and **Export Bills CSV** (`/admin/export?type=bills`) -> valid `.csv` downloads.
   * `/admin/security-events.jsp`: verify recent authentication security events from `auth_security_events` render.

---

## 7. Error Pages & Access Control Checks

| Scenario | How to Trigger | Expected Result |
|---|---|---|
| **404 Not Found** | Visit `/non-existent-page` or `/venues?action=details&id=99999` | Renders `/error/404.jsp` with HTTP `404` |
| **403 Forbidden (Role Isolation)** | Customer visits `/admin/dashboard.jsp` or `/host/dashboard.jsp`; Host visits `/customer/dashboard.jsp` or `/admin/dashboard.jsp`; POST without `_csrf` | HTTP `403 Forbidden` |
| **429 Too Many Requests** | Send `> 5` POSTs/hour to `/forgot-password` or `/register` (or `> 10` in 5 min to `/login`) | Renders `/error/429.jsp` with HTTP `429` and `Retry-After` header |
| **500 Internal Server Error** | Configured in `WEB-INF/web.xml` (`<error-code>500</error-code>`) | Renders `/error/500.jsp` without exposing stack traces or SQL errors |
| **400 Bad Request** | Visit `/bill?id=abc`, `/bill.pdf?id=abc`, `/bookings/edit?id=abc`, or `/bookings/ics?id=abc` | HTTP `400 Bad Request` |

---

## 8. Master Testing Checklist

### Public & Discovery
- [ ] Home page (`/`) loads with clean `★` / `₹` rendering and no mojibake
- [ ] Hero search submits filters to `/venues`
- [ ] Contact form (`POST /contact`) submits and notifies admins
- [ ] Venue listing (`/venues`) filters by type, location, capacity, and max price
- [ ] Venue pagination (`?page=2`) and Clear Filters work
- [ ] Side-by-side comparison (`/venues/compare?ids=...`) works for 2–3 venues
- [ ] Venue details (`/venues?action=details&id=...`) shows availability calendar, blackout dates, and reviews

### Authentication, Profile & Security
- [ ] Registration (`/register`) validates inputs, rejects duplicate emails, creates `CUSTOMER`
- [ ] Login (`/login`) works for Customer, Host, and Admin and shows generic error on bad credentials
- [ ] Remember Me restores session after `JSESSIONID` is cleared
- [ ] Forgot/Reset password (`/forgot-password`, `/reset-password`) issues single-use token without leaking it in HTTP response
- [ ] Self-service profile (`/profile`) updates name and changes password across all roles
- [ ] Logout (`POST /logout`) invalidates session and deletes `remember_me` cookie
- [ ] Missing `_csrf` token on any protected `POST` returns `403 Forbidden`
- [ ] Rapid repeated auth requests trigger `429` (`/error/429.jsp`)

### Customer Workflows
- [ ] Single-venue booking (`/booking?venueId=...`) calculates price, applies promo code, creates `PENDING` booking
- [ ] Multi-venue booking (`/booking?venueIds=...`) creates bookings without over-redeeming promo codes
- [ ] Edit pending booking (`/bookings/edit`) updates `events.event_date` and `bookings.booking_date`
- [ ] Cancel pending booking (`/bookings`) cancels bill, releases promo, and notifies waitlisted customers
- [ ] HTML bill (`/bill?id=...`) and PDF bill (`/bill.pdf?id=...`) load/download cleanly
- [ ] Calendar export (`/bookings/ics?id=...`) downloads valid `.ics` file for approved bookings
- [ ] Favorites (`/customer/favorites`) add/remove works from venue details and favorites page
- [ ] Waitlist (`/waitlist`) joins customer for booked date and notifies on cancellation/rejection
- [ ] Reviews (`/feedback`, `/feedback/delete`) and notifications (`/customer/notifications.jsp`) work

### Host Workflows
- [ ] Host dashboard (`/host/dashboard.jsp`) displays venues, bookings, and approved revenue
- [ ] Host venue CRUD (`/host/venues`) creates, edits, uploads photos, and enforces ownership
- [ ] Host blackout dates (`/venue-blackouts`) block/unblock dates and prevent bookings on those dates
- [ ] Host analytics (`/host/analytics.jsp`) and notifications (`/host/notifications.jsp`) load cleanly

### Admin Workflows
- [ ] Admin dashboard (`/admin/dashboard.jsp`) KPIs match available venues and booking counts
- [ ] Admin venue edit links (`/admin/venues?id=...` and `/admin/venue-form.jsp?id=...`) load selected venue
- [ ] Admin booking approve/reject (`/admin/bookings`) updates status, audit log, and notifications
- [ ] Admin blackout dates (`/venue-blackouts`) block/unblock dates on any venue
- [ ] Admin management pages (`/admin/customers.jsp`, `/admin/hosts.jsp`, `/admin/admins.jsp`, `/admin/promos.jsp`) work without 429 on deletes
- [ ] Admin analytics (`/admin/analytics.jsp`), CSV exports (`/admin/export?type=bookings|bills`), and security events (`/admin/security-events.jsp`) work

### Error Pages & Access Control
- [ ] Non-existent URL or missing venue ID renders `/error/404.jsp` (`404`)
- [ ] Cross-role access (e.g. Host -> `/customer/dashboard.jsp`, Customer -> `/admin/dashboard.jsp`) returns `403`
- [ ] Rate-limit exceeded renders `/error/429.jsp` (`429`)
- [ ] Invalid numeric IDs (e.g. `/bill?id=abc`) return `400 Bad Request`
- [ ] Unhandled server error renders `/error/500.jsp` (`500`) without stack trace exposure
