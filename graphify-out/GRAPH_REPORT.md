# Graph Report - EventSphere  (2026-12-16)

## Corpus Check
- 119 files · ~62,684 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 59 file(s) not represented in the graph (top: .jsp 34, .glb 18, .jspf 3)
- WARNING: 59 of 197 files seen (30%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 1268 nodes · 3635 edges · 53 communities (26 shown, 27 thin omitted)
- Extraction: 79% EXTRACTED · 21% INFERRED · 0% AMBIGUOUS · INFERRED: 779 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `30e20fac`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- jakarta.servlet.http.HttpServletRequest
- RateLimitPolicy
- Venue
- RememberMeFilter.java
- BookingServlet.java
- EventSphere - Complete Setup Guide
- .contextInitialized
- Event
- EventSphere - Project Implementation Summary
- AuthSecurityConfig
- Bill
- Booking
- EventSphere - Complete File Manifest
- script.js
- .doFilter
- VenueHotspot
- TurnstileVerificationService
- .doGet
- EventSphere — Complete Testing Guide
- BookingDAO
- .getConnection
- Feedback
- PromoCode
- AuthSecurityFilter.java
- User
- Notification
- EventSphere - Event & Venue Booking Platform
- AuditLog
- .doPost
- UserDAO
- IdentifierNormalizer
- MailUtil.java
- .handleMultiBooking
- .logEvent
- LoginTokenDAO
- ClientIpResolver
- AuthSecurityException
- CaptchaFailure
- User Roles
- VenueBlackoutDAO
- venue-3d.js
- PasswordResetDAO
- .authenticate
- MailUtil
- Installation & Setup
- Frontend Features
- auth-security.js
- API Endpoints
- Troubleshooting
- Configuration Files
- com.eventsphere:event-sphere

## God Nodes (most connected - your core abstractions)
1. `AuthSecurityConfig` - 77 edges
2. `Venue` - 73 edges
3. `User` - 71 edges
4. `Booking` - 65 edges
5. `BookingDAO` - 52 edges
6. `UserDAO` - 52 edges
7. `Event` - 52 edges
8. `VenueDAO` - 45 edges
9. `Bill` - 31 edges
10. `Feedback` - 29 edges

## Surprising Connections (you probably didn't know these)
- `Auth Data Model` --references--> `LoginServlet`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/servlet/LoginServlet.java
- `Issue: All database pages show HTTP 500 (`No suitable driver`)` --references--> `DBUtil`  [INFERRED]
  SETUP_GUIDE.md → src/main/java/com/eventsphere/util/DBUtil.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `BookingEditServlet`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/controller/BookingEditServlet.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `BookingServlet`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/controller/BookingServlet.java
- `Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf)` --references--> `BookingDAO`  [INFERRED]
  FILE_MANIFEST.md → src/main/java/com/eventsphere/dao/BookingDAO.java

## Import Cycles
- None detected.

## Communities (53 total, 27 thin omitted)

### Community 0 - "jakarta.servlet.http.HttpServletRequest"
Cohesion: 0.06
Nodes (32): Filters (`com.eventsphere.filter`: Authentication, Admin, Customer, Host, RememberMe, AuthSecurity, Csrf), AdminBookingServlet, AdminCustomerServlet, AdminFeedbackServlet, AdminPromoServlet, AdminVenueServlet, BillServlet, BlackoutServlet (+24 more)

### Community 1 - "RateLimitPolicy"
Cohesion: 0.05
Nodes (9): FailoverRateLimitService, JedisRedisCommands, LocalRateLimitFallback, Window, RateLimitPolicy, RateLimitResult, RateLimitService, RedisCommands (+1 more)

### Community 2 - "Venue"
Cohesion: 0.10
Nodes (3): HostVenueServlet, VenueDAO, Venue

### Community 3 - "RememberMeFilter.java"
Cohesion: 0.10
Nodes (8): AdminFilter, AuthenticationFilter, CsrfFilter, CustomerFilter, HostFilter, RememberMeFilter, CsrfTokenService, SessionSecurity

### Community 5 - "EventSphere - Complete Setup Guide"
Cohesion: 0.04
Nodes (46): 1.1 Install Java 25+, 1.2 Install Maven 3.8+, 1.3 Install PostgreSQL 12+, 1.4 Install Apache Tomcat 11, 2.1 Create EventSphere Database, 2.2 Execute Database Script, 2.3 Verify Database Creation, 3.1 Update DBUtil.java (if needed) (+38 more)

### Community 6 - ".contextInitialized"
Cohesion: 0.08
Nodes (5): AuthSecurityEventDAO, EventRow, SecurityEvent, SecurityEventLogger, SecurityInitializer

### Community 8 - "EventSphere - Project Implementation Summary"
Cohesion: 0.06
Nodes (35): ✅ Architecture Requirements, Build & Deployment, Code Quality, Common Issues & Solutions, Current Limitations, ✅ DAO Pattern, Database Configuration, ✅ Database Design (+27 more)

### Community 9 - "AuthSecurityConfig"
Cohesion: 0.10
Nodes (5): AuthRiskEngine, AuthSecurityConfig, Profile, DEV, PROD

### Community 10 - "Bill"
Cohesion: 0.13
Nodes (3): AdminExportServlet, BillDAO, Bill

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
Cohesion: 0.11
Nodes (4): CaptchaResult, CaptchaVerificationService, TurnstileClient, TurnstileVerificationService

### Community 18 - "EventSphere — Complete Testing Guide"
Cohesion: 0.08
Nodes (25): 1. Prerequisites & Setup, 2.1 Home Page (`GET /`), 2.2 Browse & Filter Venues (`GET /venues`), 2.3 Side-by-Side Venue Comparison (`GET /venues/compare?ids=...`), 2.4 Venue Details, Availability Calendar & Waitlist (`GET /venues?action=details&id=<id>`), 2. Public Pages & Venue Discovery, 3.1 Registration (`GET / POST /register`), 3.2 Login & Remember Me (`GET / POST /login`) (+17 more)

### Community 23 - "AuthSecurityFilter.java"
Cohesion: 0.10
Nodes (8): RiskAction, CHALLENGE, CONTINUE, DENY, MONITOR, THROTTLE, RiskSignals, TurnstileHttpClient

### Community 27 - "EventSphere - Event & Venue Booking Platform"
Cohesion: 0.11
Nodes (18): Authentication Flow, DAO Pattern Implementation, Database Schema, Deployment Checklist, Development Notes, Error Handling, EventSphere - Event & Venue Booking Platform, Future Enhancements (+10 more)

### Community 35 - ".logEvent"
Cohesion: 0.20
Nodes (5): RiskLevel, HIGH, LOW, MODERATE, VERY_HIGH

### Community 38 - "AuthSecurityException"
Cohesion: 0.22
Nodes (4): AuthSecurityException, ChallengeRequiredException, RateLimitException, VerificationUnavailableException

### Community 39 - "CaptchaFailure"
Cohesion: 0.22
Nodes (8): CaptchaFailure, INVALID_TOKEN, MISSING_TOKEN, NONE, REUSED_TOKEN, UNAVAILABLE, WRONG_ACTION, WRONG_HOSTNAME

### Community 40 - "User Roles"
Cohesion: 0.29
Nodes (7): Admin Account, Admin Account, Customer Account, Developer Convention: Flash Messages, Email (SMTP) Configuration, Host Account, User Roles

### Community 46 - "Installation & Setup"
Cohesion: 0.40
Nodes (5): 1. Database Setup, 2. Build the Project, 3. Deploy to Tomcat, 4. Run the Application, Installation & Setup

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

## Knowledge Gaps
- **19 isolated node(s):** `com.eventsphere:event-sphere`, `DEV`, `PROD`, `NONE`, `MISSING_TOKEN` (+14 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 309 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **27 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `DBUtil` connect `BookingServlet.java` to `.getConnection`, `EventSphere - Complete Setup Guide`?**
  _High betweenness centrality (0.076) - this node is a cross-community bridge._
- **What connects `com.eventsphere:event-sphere`, `DEV`, `PROD` to the rest of the system?**
  _19 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `jakarta.servlet.http.HttpServletRequest` be split into smaller, more focused modules?**
  _Cohesion score 0.055058043117744614 - nodes in this community are weakly interconnected._
- **Why does `Issue: All database pages show HTTP 500 (`No suitable driver`)` connect `EventSphere - Complete Setup Guide` to `BookingServlet.java`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Should `RateLimitPolicy` be split into smaller, more focused modules?**
  _Cohesion score 0.05300207039337474 - nodes in this community are weakly interconnected._
- **Should `Venue` be split into smaller, more focused modules?**
  _Cohesion score 0.09994711792702274 - nodes in this community are weakly interconnected._
- **Should `RememberMeFilter.java` be split into smaller, more focused modules?**
  _Cohesion score 0.10180995475113122 - nodes in this community are weakly interconnected._