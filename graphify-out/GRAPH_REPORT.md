# Graph Report - EventSphere  (2026-12-25)

## Corpus Check
- 125 files · ~65,429 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 62 file(s) not represented in the graph (top: .jsp 34, .glb 18, (none) 3)
- WARNING: 62 of 206 files seen (30%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1410 nodes · 3894 edges · 59 communities (36 shown, 23 thin omitted)
- Extraction: 79% EXTRACTED · 21% INFERRED · 0% AMBIGUOUS · INFERRED: 831 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `5f716680`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- jakarta.servlet.http.HttpServletRequest
- RateLimitPolicy
- Venue
- RememberMeFilter.java
- BookingServlet.java
- EventSphere - Complete Setup Guide
- AuthSecurityEventDAO
- Event
- EventSphere - Project Implementation Summary
- AuthSecurityConfig
- Bill
- .getConnection
- EventSphere - Complete File Manifest
- script.js
- .doFilter
- VenueHotspot
- TurnstileVerificationService
- .doGet
- EventSphere — Complete Testing Guide
- BookingServlet.java
- FavoriteDAO
- Feedback
- PromoCode
- .init
- User
- .getId
- Notification
- EventSphere - Event & Venue Booking Platform
- AuditLog
- environment
- jakarta.servlet.annotation.WebServlet
- org.junit.jupiter.api.Test
- IdentifierNormalizer
- MailUtil.java
- .handleMultiBooking
- .logEvent
- steps
- ClientIpResolver
- AuthSecurityException
- User Roles
- VenueBlackoutDAO
- venue-3d.js
- LoginServlet.java
- .evaluate
- MailUtil
- Installation & Setup
- Frontend Features
- auth-security.js
- API Endpoints
- Troubleshooting
- Configuration Files
- com.eventsphere:event-sphere
- BookingDAOTest
- SecurityInitializer.java
- FormatUtil.java
- .setCustomerId
- Profile
- init-db.sh

## God Nodes (most connected - your core abstractions)
1. `AuthSecurityConfig` - 75 edges
2. `BookingDAO` - 62 edges
3. `Venue` - 60 edges
4. `User` - 58 edges
5. `UserDAO` - 48 edges
6. `Booking` - 41 edges
7. `VenueDAO` - 38 edges
8. `Event` - 37 edges
9. `BillDAO` - 26 edges
10. `DBUtil` - 26 edges

## Surprising Connections (you probably didn't know these)
- `Auth Data Model` --references--> `LoginServlet`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/servlet/LoginServlet.java
- `Issue: All database pages show HTTP 500 (`No suitable driver`)` --references--> `DBUtil`  [INFERRED]
  SETUP_GUIDE.md → src/main/java/com/eventsphere/util/DBUtil.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `BookingServlet`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/controller/BookingServlet.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `BookingDAO`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/dao/BookingDAO.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `FeedbackDAO`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/dao/FeedbackDAO.java

## Import Cycles
- None detected.

## Communities (59 total, 23 thin omitted)

### Community 0 - "jakarta.servlet.http.HttpServletRequest"
Cohesion: 0.09
Nodes (12): AdminBookingServlet, AdminPromoServlet, AdminVenueServlet, FavoriteServlet, HostVenueServlet, AuditDAO, NotificationDAO, ContactServlet (+4 more)

### Community 1 - "RateLimitPolicy"
Cohesion: 0.06
Nodes (9): FailoverRateLimitService, JedisRedisCommands, LocalRateLimitFallback, Window, RateLimitPolicy, RateLimitResult, RateLimitService, RedisCommands (+1 more)

### Community 3 - "RememberMeFilter.java"
Cohesion: 0.11
Nodes (13): AdminFilter, CsrfFilter, CustomerFilter, HostFilter, RememberMeFilter, RiskAction, CHALLENGE, CONTINUE (+5 more)

### Community 5 - "EventSphere - Complete Setup Guide"
Cohesion: 0.04
Nodes (46): 1.1 Install Java 25+, 1.2 Install Maven 3.8+, 1.3 Install PostgreSQL 12+, 1.4 Install Apache Tomcat 11, 2.1 Create EventSphere Database, 2.2 Execute Database Script, 2.3 Verify Database Creation, 3.1 Update DBUtil.java (if needed) (+38 more)

### Community 6 - "AuthSecurityEventDAO"
Cohesion: 0.09
Nodes (4): AuthSecurityEventDAO, EventRow, SecurityEvent, SecurityEventLogger

### Community 8 - "EventSphere - Project Implementation Summary"
Cohesion: 0.06
Nodes (35): ✅ Architecture Requirements, Build & Deployment, Code Quality, Common Issues & Solutions, Current Limitations, ✅ DAO Pattern, Database Configuration, ✅ Database Design (+27 more)

### Community 10 - "Bill"
Cohesion: 0.11
Nodes (4): AdminExportServlet, BillDAO, BillExportRow, Bill

### Community 11 - ".getConnection"
Cohesion: 0.11
Nodes (3): BookingDAO, ConnectionSupplier, WaitlistDAO

### Community 12 - "EventSphere - Complete File Manifest"
Cohesion: 0.06
Nodes (31): Auth Data Model, Build Configuration, 📦 Build Output Notes, Business Controllers (`com.eventsphere.controller`: Booking, BookingEdit, BookingCalendar, Bill, PdfBill, AdminBooking, AdminVenue, AdminCustomer, AdminHost, AdminPromo, AdminFeedback, AdminAdmin, AdminExport, HostVenue, Favorite, Blackout, Waitlist), Code Metrics, Configuration & Build, ⚙️ Configuration Files, CSS (+23 more)

### Community 13 - "script.js"
Cohesion: 0.11
Nodes (25): clearFilters(), compareSelectedVenues(), confirmAction(), confirmDelete(), esAjaxVenueSearch(), esClearFieldError(), esEnsureConfirmModal(), esInterceptConfirm() (+17 more)

### Community 15 - "VenueHotspot"
Cohesion: 0.16
Nodes (3): VenueHotspotManageServlet, VenueHotspotDAO, VenueHotspot

### Community 16 - "TurnstileVerificationService"
Cohesion: 0.09
Nodes (11): CaptchaFailure, INVALID_TOKEN, MISSING_TOKEN, NONE, REUSED_TOKEN, UNAVAILABLE, WRONG_ACTION, WRONG_HOSTNAME (+3 more)

### Community 18 - "EventSphere — Complete Testing Guide"
Cohesion: 0.08
Nodes (25): 1. Prerequisites & Setup, 2.1 Home Page (`GET /`), 2.2 Browse & Filter Venues (`GET /venues`), 2.3 Side-by-Side Venue Comparison (`GET /venues/compare?ids=...`), 2.4 Venue Details, Availability Calendar & Waitlist (`GET /venues?action=details&id=<id>`), 2. Public Pages & Venue Discovery, 3.1 Registration (`GET / POST /register`), 3.2 Login & Remember Me (`GET / POST /login`) (+17 more)

### Community 19 - "BookingServlet.java"
Cohesion: 0.10
Nodes (5): Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf), BillServlet, BookingEditServlet, PdfBillServlet, VenueServlet

### Community 21 - "Feedback"
Cohesion: 0.08
Nodes (3): AdminFeedbackServlet, FeedbackDAO, Feedback

### Community 22 - "PromoCode"
Cohesion: 0.10
Nodes (3): PromoDAO, PromoCode, EscapeUtil

### Community 24 - "User"
Cohesion: 0.10
Nodes (5): AdminAdminServlet, AdminHostServlet, UserDAO, User, RegisterServlet

### Community 25 - ".getId"
Cohesion: 0.06
Nodes (7): LoginTokenDAO, RememberedLogin, ResetTicket, AuthenticationService, Result, CredentialVersionService, PasswordVerifier

### Community 27 - "EventSphere - Event & Venue Booking Platform"
Cohesion: 0.10
Nodes (19): Architecture, Authentication Flow, DAO Pattern Implementation, Database Schema, Deployment Checklist, Development Notes, Error Handling, EventSphere - Event & Venue Booking Platform (+11 more)

### Community 29 - "environment"
Cohesion: 0.05
Nodes (41): build, depends_on, environment, ports, volumes, condition, environment, healthcheck (+33 more)

### Community 30 - "jakarta.servlet.annotation.WebServlet"
Cohesion: 0.18
Nodes (7): AdminCustomerServlet, BlackoutServlet, CustomerBookingServlet, WaitlistServlet, CompareServlet, ProfileServlet, VenueHotspotServlet

### Community 31 - "org.junit.jupiter.api.Test"
Cohesion: 0.19
Nodes (4): UploadUtil, BillOwnershipTest, BookingDAO, SecurityAndUploadTest

### Community 35 - ".logEvent"
Cohesion: 0.29
Nodes (5): RiskLevel, HIGH, LOW, MODERATE, VERY_HIGH

### Community 36 - "steps"
Cohesion: 0.11
Nodes (17): runs-on, steps, jobs, build-and-test, name, on, pull_request, push (+9 more)

### Community 37 - "ClientIpResolver"
Cohesion: 0.13
Nodes (3): ClientIpResolver, CsrfTokenService, TokenUtil

### Community 38 - "AuthSecurityException"
Cohesion: 0.22
Nodes (4): AuthSecurityException, ChallengeRequiredException, RateLimitException, VerificationUnavailableException

### Community 40 - "User Roles"
Cohesion: 0.29
Nodes (7): Admin Account, Admin Account, Customer Account, Developer Convention: Flash Messages, Email (SMTP) Configuration, Host Account, User Roles

### Community 41 - "VenueBlackoutDAO"
Cohesion: 0.15
Nodes (3): BookingExportRow, VenueBlackoutDAO, Blackout

### Community 43 - "LoginServlet.java"
Cohesion: 0.18
Nodes (4): PasswordResetDAO, ForgotPasswordServlet, LoginServlet, ResetPasswordServlet

### Community 46 - "Installation & Setup"
Cohesion: 0.33
Nodes (6): 1. Database Setup, 2. Build, Test, and Static Analysis, 3. Deploy to Tomcat, 4. Run the Application, Installation & Setup, Quick Start with Docker Compose

### Community 47 - "Frontend Features"
Cohesion: 0.40
Nodes (5): Branding, CSS Framework, Frontend Features, JavaScript, Pages

### Community 48 - "auth-security.js"
Cohesion: 0.70
Nodes (3): buttonsOf(), init(), setBlocked()

### Community 49 - "API Endpoints"
Cohesion: 0.50
Nodes (4): API Endpoints, Authentication, Dashboards, Venues

### Community 50 - "Troubleshooting"
Cohesion: 0.50
Nodes (4): Application Not Displaying, Database Connection Issues, Maven Build Issues, Troubleshooting

### Community 51 - "Configuration Files"
Cohesion: 0.50
Nodes (4): Configuration Files, database.sql, pom.xml, web.xml

### Community 57 - "Profile"
Cohesion: 0.67
Nodes (3): Profile, DEV, PROD

## Knowledge Gaps
- **19 isolated node(s):** `com.eventsphere:event-sphere`, `CHALLENGE`, `CONTINUE`, `DENY`, `MONITOR` (+14 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 350 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **23 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `DBUtil` connect `BookingServlet.java` to `.getConnection`, `EventSphere - Complete Setup Guide`?**
  _High betweenness centrality (0.073) - this node is a cross-community bridge._
- **What connects `com.eventsphere:event-sphere`, `CHALLENGE`, `CONTINUE` to the rest of the system?**
  _19 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `jakarta.servlet.http.HttpServletRequest` be split into smaller, more focused modules?**
  _Cohesion score 0.09308510638297872 - nodes in this community are weakly interconnected._
- **Why does `AuthSecurityConfig` connect `AuthSecurityConfig` to `RateLimitPolicy`, `RememberMeFilter.java`, `BookingServlet.java`, `LoginServlet.java`, `.evaluate`, `.doFilter`, `TurnstileVerificationService`, `.init`, `Profile`, `jakarta.servlet.annotation.WebServlet`?**
  _High betweenness centrality (0.061) - this node is a cross-community bridge._
- **Should `RateLimitPolicy` be split into smaller, more focused modules?**
  _Cohesion score 0.056535504296698326 - nodes in this community are weakly interconnected._
- **Why does `Issue: All database pages show HTTP 500 (`No suitable driver`)` connect `EventSphere - Complete Setup Guide` to `BookingServlet.java`?**
  _High betweenness centrality (0.058) - this node is a cross-community bridge._
- **Should `Venue` be split into smaller, more focused modules?**
  _Cohesion score 0.10621468926553672 - nodes in this community are weakly interconnected._