# BahaWatch — Crowdsourced Flood Reporting App for Metro Manila

**BahaWatch** is a full-featured Android application (Java + XML, Material 3 dark theme) built for **ITISMOB** that empowers Metro Manila commuters and residents to report real-time street floods, verify road passability using the MMDA flood gauge, monitor live rainfall advisories, receive automated alerts near saved places, and locate nearby evacuation centers.

---

## Opening & Running in Android Studio
1. Open **Android Studio** → **File → Open** → select `D:\Desktop\Coding projects\BahaWatch`.
2. Let Gradle sync (uses Android SDK 35, Java 11, AGP 8.10.1).
3. Run on an Android Emulator or physical device (Android 8.0 / API 26+).
4. **Demo Account** (pre-seeded in Room SQLite with salted SHA-256 hash, or tap *"Fill demo account"* on the login screen):
   - Email: `juan.dela.cruz@dlsu.edu.ph`
   - Password: `password123`
   - You can also register any new account or browse in **Guest Mode**.

---

## Core & Value-Add Features

### Core Functionalities
- **Authentication & Persistent Sessions** (`LoginActivity`, `RegisterActivity`, `Session`, `UserDao`):
  - Full account registration and login stored persistently in **Room SQLite** with **salted SHA-256** password hashing (`PasswordHasher`).
  - Automatic session persistence via `SharedPreferences` plus read-only **Guest Mode**.
- **Interactive Flood Map & List Dashboard** (`HomeFragment`):
  - Real interactive **OpenStreetMap (`osmdroid`)** centered on Metro Manila with smooth pan/zoom, color-coded flood depth pins, user GPS location marker, and dashed alert-radius circles for saved places.
  - Real-time search by street/city and bottom-sheet filters by **MMDA flood depth** and **recency** (last 1 hour / 3 hours / any time).
  - Seamless toggle between **Map View** and **List View**.
- **Submit Flood Report with Real Camera & GPS** (`SubmitReportActivity`):
  - Live **CameraX** preview and JPEG photo capture saved to app internal storage, plus a **Gallery photo picker** and graceful fallback when running on camera-less emulators.
  - Automatic **GPS coordinate capture & reverse geocoding** to populate street and city/barangay names.
  - Four MMDA flood depth tiers (*Ankle-deep, Knee-deep, Waist-deep, Impassable*) plus optional notes.
- **Report Details & Proximity-Verified Community Voting** (`ReportDetailsActivity`):
  - Displays full captured photo, MMDA vehicle passability guidance, distance from user (Haversine formula), confirmation/cleared vote counts, and 3-hour auto-expiry countdown for unconfirmed reports.
  - Enforces a **1.5 km GPS proximity check** before allowing logged-in users to vote **Still Flooded** or **Cleared** (persisted per user in Room SQLite).
- **Live Weather Center & Dynamic PAGASA Advisories** (`WeatherFragment`):
  - Pulls live temperature, rainfall (`mm/h`), humidity, wind speed, rain probability, and a **6-hour rainfall bar chart** from the **Open-Meteo REST API** with pull-to-refresh and offline fallback cache.
  - Automatically classifies rainfall into official **PAGASA thresholds** (Normal, Yellow 7.5–15 mm/h, Orange 15–30 mm/h, Red ≥30 mm/h).
- **Saved Places & Automated Flood Alerts** (`PlacesFragment`, `AlertNotifier`, `FloodAlertWorker`):
  - Add, forward-geocode, edit, delete, and toggle alert radii (0.5–5.0 km) for frequent places (Home, School, Office).
  - Immediate notification check upon submitting a nearby flood report plus **WorkManager** periodic background monitoring every 15 minutes.
- **User Profile & Report History** (`ProfileFragment`):
  - Displays account info, contribution counts (Reports, Confirmations, Saved Places), complete personal report history (including expired reports), instant notification test button, and logout.

### Value-Add Extra Features (Exceeding Baseline Brief)
1. **Anti-Fake-News & Community Trust Shield**:
   - **Live Camera Provenance**: Tracks whether proof was captured live via CameraX vs. uploaded from Gallery.
   - **Live Weather Cross-Check**: Warns and requires confirmation if someone submits a flood report during dry weather (`< 0.5 mm/h` from Open-Meteo), and flags weather mismatches on the report card.
   - **Community Trust Badges & Verified-Only Filter**: Every report shows `✓ Verified` (2+ nearby confirms), `Unverified`, or `⚠ Disputed`; commuters can toggle **Verified Reports Only** in the Filter sheet.
   - **Flag as Fake / Misleading & Auto-Hide**: Logged-in users can flag suspicious reports with structured reasons (no flood, recycled photo, exaggerated depth, spam). At **3 flags** (or overwhelming "Cleared" consensus), the report is automatically hidden from the map and list.
   - **Anti-Spam Cooldown & Reporter Credibility Badge**: Enforces a 30-second cooldown between submissions per user and displays a dynamic trust badge on Profile.
2. **Metro Manila Evacuation Shelters on Map**: Toggleable safe-zone pins (`EvacuationShelter`) with capacity, amenities, real-time distance, and one-tap **Get Directions** via external Maps intent.
3. **Emergency Hotlines & Flood Safety Center (`SafetyGuideActivity`)**: One-tap dial buttons for Philippine rescue hotlines (911, NDRRMC, MMDA 136, Red Cross 143, PAGASA, Manila DRRMO), full **MMDA Road Passability Guide**, and a persistent **Emergency Go-Bag Checklist** with progress bar.
4. **Owner Report Management (Edit & Delete) + Share Flood Alert**: Report authors can edit flood depth/notes or delete their own reports directly from `ReportDetailsActivity`; any user can share a formatted flood alert summary (including map link and passability advice) via Android ShareSheet or open coordinates in external Maps.

---

## APIs & Libraries Used

| API / Library | Purpose in BahaWatch |
| :--- | :--- |
| **OpenStreetMap (`osmdroid` 6.1.20)** | Interactive real-world map tiles, zoom/pan controls, custom markers, and geographic radius polygons (no API key required). |
| **Open-Meteo Forecast REST API** | Free, zero-key live weather & 6-hour hourly rainfall forecast (`api.open-meteo.com/v1/forecast`). |
| **Android `LocationManager` + `Geocoder` + OSM Nominatim API** | Live GPS coordinates, reverse geocoding for flood report street names, and forward geocoding for saved places. |
| **AndroidX CameraX (`1.4.1`)** | Live camera viewfinder (`PreviewView`) and real JPEG photo capture (`ImageCapture`). |
| **AndroidX Room (`2.6.1`)** | Local SQLite ORM persisting users, flood reports, per-user votes, and saved places across app launches. |
| **AndroidX WorkManager (`2.10.0`) & `NotificationCompat`** | Periodic background monitoring and deep-linked high-priority Android notifications for saved places. |
| **Material Components for Android (`1.12.0`)** | Material 3 dark theme, bottom navigation, chips, sliders, bottom sheets, and cards. |

---

## Package Structure
```text
app/src/main/java/com/dlsu/bahawatch/
  BahaWatchApp.java             Application startup (osmdroid, Room, Session, WorkManager)
  LoginActivity.java            Persistent Room-backed authentication + guest access
  RegisterActivity.java         New account registration with salted SHA-256 hashing
  MainActivity.java             4-tab BottomNavigationView + Report Flood FAB
  SubmitReportActivity.java     CameraX capture, Gallery picker, GPS + Geocoder, report submit
  ReportDetailsActivity.java    Photo proof, proximity voting, Share, Maps, owner Edit/Delete
  SafetyGuideActivity.java      PH emergency hotlines, MMDA passability guide, Go-Bag checklist
  api/
    OpenMeteoService.java       Live weather + 6-hour rainfall forecast REST client
    LocationService.java        GPS acquisition + Android Geocoder / Nominatim fallback
  data/
    BahaWatchRepository.java    Central repository coordinating Room DAOs, GPS cache & shelters
    Session.java                Salted SHA-256 auth + SharedPreferences session persistence
    FilterState.java            Active depth/recency/view-mode filter state
    db/                         Room database, 4 Entities, and 4 DAOs
  fragments/
    HomeFragment.java           OpenStreetMap dashboard, shelters, search, filter, list toggle
    WeatherFragment.java        Live Open-Meteo weather + dynamic PAGASA warning banner
    PlacesFragment.java         Saved places CRUD + forward geocoding + alert toggles
    ProfileFragment.java        User stats, report history, alert test, safety guide, logout
    GuestViews.java             Reusable sign-in prompt view for guest tabs
  adapters/
    ReportAdapter.java          Flood report card adapter (supports real + fallback photos)
    PlaceAdapter.java           Saved place card adapter with live nearby flood count
  model/
    Depth.java, FloodReport.java, SavedPlace.java, EvacuationShelter.java, WeatherData.java
  util/
    AlertNotifier.java, GeoUtils.java, GuestPrompt.java, ImageLoader.java,
    MapMarkerFactory.java, PasswordHasher.java
  views/
    FloodPhotoView.java         Procedural rainy-street depth fallback illustration
  worker/
    FloodAlertWorker.java       Periodic WorkManager task alerting on nearby active floods
```
