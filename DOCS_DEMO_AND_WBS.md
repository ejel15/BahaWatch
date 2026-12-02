# BahaWatch — Demo Script, API Guide & Work Breakdown Structure (WBS)

This document aligns directly with the **Final Project Instructions & Rubric** to help your group prepare the 10-minute video demo and Canvas submission.

---

## 1. Suggested 10-Minute Video Demo Script

| Timestamp | Section | What to Show & Say |
| :--- | :--- | :--- |
| **0:00 – 1:15** | **Introduction** | Introduce the group and **BahaWatch**: solving real-time street-level flood visibility in Metro Manila using crowdsourced photo proof, MMDA passability levels, live weather, and nearby evacuation centers. |
| **1:15 – 2:45** | **Architecture & APIs Used** | Briefly explain the 6 APIs/frameworks powering the app (see Section 2 below) and justify why the team chose an **open, zero-API-key production stack** (OpenStreetMap + Open-Meteo + Room SQLite + CameraX) instead of key-gated paid services so any device runs immediately without billing/key failures. |
| **2:45 – 3:45** | **Demo Part 1: Auth & Guest Mode** | Launch app → show **Continue as Guest** (map browsing works; reporting/Places/Profile prompt to log in) → Register a new account (or tap **Fill demo account** for `juan.dela.cruz@dlsu.edu.ph` / `password123`) → mention salted SHA-256 password hashing & persistent session in Room SQLite. |
| **3:45 – 5:30** | **Demo Part 2: OpenStreetMap, Filters & Evacuation Shelters** | On **Flood Dashboard**: pan/zoom real Metro Manila OpenStreetMap → tap colored depth pins to preview reports → search `"Sampaloc"` or `"Taft"` → open **Filter** bottom sheet (depth + posted within) → switch to **List** view → toggle **Shelters** chip and tap a green `+` evacuation center to show capacity & **Get Directions**. |
| **5:30 – 7:00** | **Demo Part 3: CameraX Report Submission + CRUD + Voting** | Tap **Report Flood** → capture a photo with **CameraX** (or pick from **Gallery**) → select MMDA flood depth → add note → point out auto-detected GPS location → **Submit**. On **Report Details**: demonstrate **Edit Report**, **Share Alert**, **Open in Maps**, and **Delete** (on a test report). Then open a nearby report (*Taft Ave cor. Vito Cruz*) to show **GPS proximity check passing** and vote **Still Flooded**, vs. a far report (*Araneta Ave QC*) where voting is blocked by distance. |
| **7:00 – 8:15** | **Demo Part 4: Live Weather & Emergency Safety Center** | Open **Weather** tab → pull to refresh live **Open-Meteo** temperature, rainfall mm/h, 6-hour forecast bars, and dynamic **PAGASA advisory banner**. Tap **Emergency Hotlines & Flood Safety Guide** (or the red **SOS** button on Home) → show one-tap rescue hotlines, MMDA passability guide, and check off items in the persistent **Go-Bag Checklist**. |
| **8:15 – 9:30** | **Demo Part 5: Saved Places & Flood Alert Notifications** | Open **Places** tab → tap **Add** → enter a real Manila address (e.g., `"UST España"`), pick alert radius, and save (geocoded onto the map!). Open **Profile** → show updated stats & **My Report History** → tap **Test Flood Alert Notification** → tap the Android notification to jump directly to the flood report. |
| **9:30 – 10:00** | **Wrap-up & Limitations** | Summarize fulfilled objectives + extra features. Honestly note that data is persisted locally on-device via Room SQLite (rather than a multi-device cloud backend like Firebase) so the app runs offline-capable with zero API key setup; future work would sync Room with a cloud Firestore/REST server. |

> **Tip for Android Studio Emulator GPS**: To test live GPS in Metro Manila, open Emulator **Extended Controls (`...`) → Location** and set coordinates to **DLSU Manila (`14.5648, 120.9932`)**. If left unconfigured, BahaWatch automatically uses DLSU Manila as a smart fallback so the demo never breaks!

---

## 2. Brief Description of APIs Used (Presentation Slide Reference)

1. **OpenStreetMap (`osmdroid`)**: Renders real interactive Metro Manila map tiles, custom color-coded flood depth markers, saved-place alert radius circles, and evacuation shelter pins without requiring a paid Google Maps key.
2. **Open-Meteo Forecast REST API**: Provides live Metro Manila temperature, hourly rainfall (`mm/h`), humidity, wind speed, rain probability, and a 6-hour forecast parsed from JSON and mapped to PAGASA rainfall advisory thresholds.
3. **Android LocationManager, Geocoder & OSM Nominatim API**: Acquires device GPS coordinates, reverse-geocodes coordinates into readable street/city names when submitting flood reports, and forward-geocodes saved place addresses onto the map.
4. **AndroidX CameraX API**: Powers the live camera viewfinder (`PreviewView`) and real JPEG flood photo capture (`ImageCapture`) stored in app-private storage, paired with an Android Gallery picker fallback.
5. **AndroidX Room Persistence Library (SQLite)**: Stores user accounts (with salted SHA-256 hashes), flood reports, per-user verification votes, and saved alert places persistently across app restarts.
6. **AndroidX WorkManager & NotificationCompat API**: Runs periodic background checks (`FloodAlertWorker`) and posts high-priority deep-linked Android flood notifications whenever active flood reports fall within a user's saved-place radius.

---

## 3. Work Breakdown Structure (WBS) Template

*(Fill in your group members' names under "Assigned Member" before submitting on Canvas.)*

| WBS ID | Phase / Work Package | Deliverable / Task | Assigned Member | Status |
| :--- | :--- | :--- | :--- | :--- |
| **1.0** | **Project Planning & UI Design** | | | |
| 1.1 | Requirements & Proposal | Define flood depth tiers (MMDA), user flows, and rubric alignment | *(Member Name)* | Completed |
| 1.2 | MCO1 Prototype & Dark Theme | Material 3 dark theme, XML layouts, navigation architecture | *(Member Name)* | Completed |
| **2.0** | **Database & Authentication** | | | |
| 2.1 | Room SQLite Schema | Entities (`User`, `FloodReport`, `ReportVote`, `SavedPlace`) & DAOs | *(Member Name)* | Completed |
| 2.2 | Auth & Session Management | Salted SHA-256 `PasswordHasher`, persistent `Session`, Login/Register & Guest flow | *(Member Name)* | Completed |
| **3.0** | **Map, Weather & Geolocation APIs** | | | |
| 3.1 | OpenStreetMap Integration | `osmdroid` map, custom markers (`MapMarkerFactory`), radius polygons, search & filter | *(Member Name)* | Completed |
| 3.2 | Live Weather Integration | `OpenMeteoService` REST client, 6-hr rainfall chart, dynamic PAGASA advisory banner | *(Member Name)* | Completed |
| 3.3 | GPS & Geocoding | `LocationService` (`LocationManager` + `Geocoder` + Nominatim) & Haversine proximity | *(Member Name)* | Completed |
| **4.0** | **Reporting, Verification & Alerts** | | | |
| 4.1 | CameraX & Photo Pipeline | Live CameraX capture, Gallery import, EXIF-aware `ImageLoader` | *(Member Name)* | Completed |
| 4.2 | Report Details & CRUD | Proximity-checked voting, owner Edit/Delete, Share Alert, external Maps intent | *(Member Name)* | Completed |
| 4.3 | Saved Places & Notifications | Geocoded saved places CRUD, `AlertNotifier`, `FloodAlertWorker` (WorkManager) | *(Member Name)* | Completed |
| **5.0** | **Value-Add Safety Features & QA** | | | |
| 5.1 | Evacuation Shelters | Curated Metro Manila shelter pins, toggle chip, capacity preview & navigation | *(Member Name)* | Completed |
| 5.2 | Emergency & Safety Center | `SafetyGuideActivity`: PH one-tap hotlines, MMDA passability guide, Go-Bag checklist | *(Member Name)* | Completed |
| 5.3 | Testing, Git & Demo Video | APK build verification, emulator/device testing, version control, 10-min presentation | *(All Members)* | Completed |
