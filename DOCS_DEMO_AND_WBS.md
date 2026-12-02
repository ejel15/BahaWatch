# Baha Watch — Proposal Compliance, API Justification, Demo Script & WBS

Course: **ITISMOB: Mobile Development** · Professor: **Joel Andrew B. Cruz Jr., MSIT**

---

## 1. Proposal Scope of Work Compliance (All 11 Functions Fulfilled)

| # | Proposal Function | Implementation in Final App | Status |
| :--- | :--- | :--- | :--- |
| 1 | **Register** (full name, email, password) | `RegisterActivity` + `Session.register()` storing salted SHA-256 credentials in Room SQLite (`UserEntity`). | Completed |
| 2 | **Log-in** (email/password + Guest view-only mode) | `LoginActivity` validates credentials against Room SQLite with persistent session; **Continue as Guest** lets users view the Flood Map & Weather while blocking reporting/voting/saving places. | Completed |
| 3 | **Submit Flood Report** (photo, depth, optional note, auto location & time) | `SubmitReportActivity` captures real photos via **CameraX** (or Gallery), selects MMDA depth (Ankle/Knee/Waist/Impassable), attaches optional note, GPS coordinates, reverse-geocoded street, and timestamp. | Completed |
| 4 | **View Flood Map** (color-coded pins by depth) | `HomeFragment` displays live **OpenStreetMap (`osmdroid`)** with color-coded depth pins, legend, user GPS marker, saved-place alert circles, search, and List toggle. | Completed |
| 5 | **View Report Details** (photo, depth, time, note, confirmations) | `ReportDetailsActivity` shows full captured photo, MMDA depth & passability guide, timestamp, reporter, Haversine distance, note, and Still Flooded / Cleared counts. | Completed |
| 6 | **Filter Reports** (by flood depth & recency: last hour, last 3 hours) | Bottom sheet in `HomeFragment` filters by 4 flood depths, recency (`Any time`, `Last hour`, `Last 3 hours`), plus **Verified Reports Only**. | Completed |
| 7 | **Confirm / Dispute Report** (proximity check + auto-expiry) | `ReportDetailsActivity` enforces real GPS Haversine distance (`≤ 1.5 km`) before allowing **Still Flooded** / **Cleared** votes; unconfirmed reports expire automatically after 3 hours. | Completed |
| 8 | **Save Places** (frequent locations + alert radius + map picker) | `PlacesFragment` + `dialog_place.xml` include an **interactive mini OpenStreetMap pin picker** (tap map to pin + live radius circle preview + reverse geocoding) AND address forward geocoding, with 0.5–5.0 km radius slider & alert toggle. | Completed |
| 9 | **Flood Alert Notification** (alert when report posted within saved place radius) | `AlertNotifier` fires real Android notifications immediately when a new report falls inside any alert-enabled saved place, backed by 15-minute `FloodAlertWorker` (WorkManager) + Profile test button. | Completed |
| 10 | **View Weather** (current rainfall & advisories for user's area) | `WeatherFragment` + `OpenMeteoService` fetch live rainfall (`mm/h`), temperature, humidity, wind, rain chance, 6-hour rainfall bars, and dynamic **PAGASA** warning banners. | Completed |
| 11 | **My Reports** (history of submitted reports & confirmations) | `ProfileFragment` lists the user's complete report history (including expired reports), confirmation counts, contribution totals, and reporter credibility badge. | Completed |

---

## 2. Value-Add Extra Features ("Add-Ons" for Full 18/18 Rubric Credit)

1. **6-Layer Anti-Fake-News & Verification Shield**:
   - **Live Weather Cross-Check**: Warns and requires confirmation if a user submits a flood report during dry weather (`< 0.5 mm/h` from Open-Meteo).
   - **Live Camera Provenance**: Distinguishes live **CameraX** captures from Gallery uploads on `ReportDetailsActivity`.
   - **Community Trust Badges**: Labels every report as `✓ Verified` (2+ nearby confirms), `Unverified`, or `⚠ Disputed`.
   - **Flag as Fake / Misleading + Auto-Hide**: Logged-in users can flag suspicious reports with structured reasons; at **3 flags** (or overwhelming "Cleared" votes), reports auto-hide from the public map.
   - **Verified Reports Only Filter**: One-tap switch in the Filter sheet to hide unverified/disputed pins.
   - **Anti-Spam Cooldown (30s) & Reporter Credibility Badge**: Deters troll spam and displays reporter trust status on Profile.
2. **Metro Manila Evacuation Shelters on Map**: Toggleable teal `+` shelter pins (`EvacuationShelter`) showing capacity, amenities, distance, and one-tap **Get Directions** via external Maps intent.
3. **Emergency Hotlines & Flood Safety Center (`SafetyGuideActivity`)**: One-tap dial hotlines (`911`, NDRRMC, MMDA `136`, Red Cross `143`, PAGASA, Manila DRRMO), full MMDA vehicle passability reference, and a persistent **Emergency Go-Bag Checklist** with progress bar.
4. **Owner Report CRUD (Edit / Delete) + Share Flood Alert**: Report authors can edit depth/notes or delete their own reports; any user can share a formatted flood alert message with OpenStreetMap coordinates via Android ShareSheet or open the spot in external Maps.

---

## 3. APIs Used & Proposal Justification (For Presentation & Canvas Comment)

| Proposal Service | Actual API / Library Implemented | Justification (Why This Upgrade Was Made) |
| :--- | :--- | :--- |
| **Google Maps SDK** | **OpenStreetMap (`osmdroid` 6.1.20)** + **OSM Nominatim API** | Provides real interactive Metro Manila map tiles, custom pins, radius polygons, and map-picking for Saved Places with **zero billing/API-key lockouts**, ensuring the grader can compile and run immediately. |
| **OpenWeatherMap API** | **Open-Meteo Forecast REST API** (`api.open-meteo.com/v1/forecast`) | Free, open-source, real-time hourly rainfall (`mm/h`) and 6-hour forecast with **no API key expiration**, paired with official PAGASA mm/h advisory thresholds. |
| **Firebase (Auth, Firestore, Storage, FCM)** | **AndroidX Room SQLite (`2.6.1`)** + **Salted SHA-256** + **Internal File Storage** + **WorkManager (`2.10.0`) & `NotificationCompat`** | Guarantees full offline-capable persistence across app restarts, real photo storage, and working Android flood notifications without requiring external `google-services.json` credentials or Blaze billing. *(Trade-off noted transparently: data is stored on-device rather than synced across multiple phones.)* |
| **Camera** | **AndroidX CameraX (`1.4.1`)** (`PreviewView` + `ImageCapture`) + Gallery fallback | Modern Jetpack Camera API supporting real JPEG capture plus seamless fallback on camera-less emulators. |
| **Geolocation** | **Android `LocationManager` + `Geocoder`** + **OSM Nominatim Fallback** | Real GPS coordinate capture, Haversine proximity verification (`≤ 1.5 km`), and dual reverse/forward geocoding with smart DLSU Manila fallback for unconfigured emulators. |

---

## 4. Suggested 10-Minute Video Demo Script

| Time | Section | Walkthrough Points |
| :--- | :--- | :--- |
| **0:00 – 1:00** | **Introduction** | Problem (Metro Manila sudden street flooding & misinformation) and how **Baha Watch** solves it. |
| **1:00 – 2:30** | **APIs & Architecture Justification** | Cover the 6 APIs in Section 3 and briefly justify choosing the zero-key open stack (osmdroid, Open-Meteo, Room, CameraX, WorkManager) so the app runs reliably out of the box. |
| **2:30 – 3:30** | **Auth & Guest Mode** | Show Guest Mode restriction → Log in using demo account (`juan.dela.cruz@dlsu.edu.ph` / `password123`) or register a new user (salted SHA-256 in Room). |
| **3:30 – 5:00** | **Flood Map, Filters & Evacuation Shelters** | Scroll/pan OpenStreetMap → tap colored pins → search `"Sampaloc"` → open **Filter** (depth, recency, **Verified Reports Only**) → switch to **List** → toggle **Shelters** and tap a green `+` evacuation center. |
| **5:00 – 7:00** | **Submit Report, Anti-Fake-News Shield & Voting** | Tap **+ Report Flood** → capture via **CameraX** / **Gallery** → pick depth → trigger **Dry Weather Cross-Check** → submit (triggers auto notification for nearby saved place!) → demo **Edit/Delete** & **Share Alert** → open **Dagonoy St** to show **Disputed** status & **Flag as Fake**, plus GPS proximity voting on nearby vs. far reports. |
| **7:00 – 8:15** | **Live Weather & Emergency Safety Center** | Open **Weather** tab (pull to refresh live Open-Meteo data & PAGASA banner) → open **SOS / Safety Guide** (one-tap PH hotlines, MMDA passability guide, Go-Bag checklist). |
| **8:15 – 9:30** | **Save Places (Map Picker) & Profile** | Open **Places → Add** → tap directly on the **mini OpenStreetMap** to drop a pin, drag radius slider to watch the circle resize live, and save → open **Profile** to show credibility badge, stats, **My Report History**, and notification test. |
| **9:30 – 10:00** | **Summary & Honest Trade-offs** | Recap fulfilled proposal + add-ons, and clearly state the local Room SQLite vs. cloud Firebase trade-off. |

---

## 5. Work Breakdown Structure (WBS) Template

*(Fill in your group members' names under "Assigned Member" before submitting on Canvas.)*

| WBS ID | Phase / Work Package | Deliverable / Task | Assigned Member | Status |
| :--- | :--- | :--- | :--- | :--- |
| **1.0** | **Planning & Prototype** | | | |
| 1.1 | Proposal & Specs | Define 11 Baha Watch functions, MMDA depth tiers, and wireframes | *(Member Name)* | Completed |
| 1.2 | UI/UX Dark Theme | Material 3 dark theme, XML layouts, bottom navigation | *(Member Name)* | Completed |
| **2.0** | **Persistence & Auth** | | | |
| 2.1 | Room SQLite Schema | Entities (`User`, `FloodReport`, `ReportVote`, `ReportFlag`, `SavedPlace`) & DAOs | *(Member Name)* | Completed |
| 2.2 | Auth & Session | Salted SHA-256 `PasswordHasher`, persistent `Session`, Login/Register & Guest mode | *(Member Name)* | Completed |
| **3.0** | **Maps, Weather & GPS APIs** | | | |
| 3.1 | OpenStreetMap Dashboard | `osmdroid` flood map, custom markers, radius circles, shelters, search & filters | *(Member Name)* | Completed |
| 3.2 | Live Weather Integration | `OpenMeteoService` REST API, 6-hr rainfall chart, dynamic PAGASA advisories | *(Member Name)* | Completed |
| 3.3 | GPS & Geocoding | `LocationService` (`LocationManager` + `Geocoder` + Nominatim), Haversine proximity | *(Member Name)* | Completed |
| **4.0** | **Reporting, Verification & Alerts** | | | |
| 4.1 | CameraX & Submission | Live CameraX capture, Gallery picker, weather cross-check, anti-spam cooldown | *(Member Name)* | Completed |
| 4.2 | Verification & Anti-Fake-News | Proximity voting, trust badges, Flag as Fake (auto-hide at 3), owner Edit/Delete, Share | *(Member Name)* | Completed |
| 4.3 | Saved Places & Alerts | Interactive map picker dialog, `AlertNotifier`, `FloodAlertWorker` (WorkManager) | *(Member Name)* | Completed |
| **5.0** | **Safety Add-Ons, QA & Demo** | | | |
| 5.1 | Emergency Safety Center | `SafetyGuideActivity` (PH hotlines, MMDA guide, persistent Go-Bag checklist) | *(Member Name)* | Completed |
| 5.2 | Build, Git & Presentation | Gradle APK verification, Git commit history, 10-min demo video & WBS submission | *(All Members)* | Completed |
