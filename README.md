# Baha Watch — UI Prototype (ITISMOB MCO1)

Interactive UI prototype in **Java + XML**. Every screen from the proposal is clickable and
runs on **fake data**, so no Firebase project, Maps key, or OpenWeatherMap key is needed yet.

## Open it
1. Unzip, then in Android Studio: **File → Open →** the `BahaWatch` folder.
2. Let Gradle sync (Studio may offer to update the Gradle plugin; accepting is fine).
3. Run on an emulator or phone (Android 8.0 / API 26 or newer).

## Demo walkthrough (good order for presenting)
1. **Log in** with any valid-looking email + 6-character password (e.g. `juan.atacador@dlsu.edu.ph` / `123456`),
   or **Create an account**, or **Continue as guest**.
2. **Floods tab (map):** colored pins by depth, your blue location dot, and dashed circles for saved places.
   Tap a pin → preview card → tap it for details. Tap empty map to dismiss.
3. **Search** (try `Sampaloc` or `Taft`) and **Filter** (depth + posted within). Switch to **List** view.
4. **Report flood** button → tap the shutter (fake camera) → pick depth → optional note → Submit.
   You land on the new report's details page.
5. **Report details → Still flooded / Cleared.** Location check is simulated:
   - *Taft Ave cor. Vito Cruz* and *Dagonoy St* are close to you → voting works.
   - Sampaloc / Quezon City reports are too far → buttons disabled with an explanation.
   - Your own reports can't be voted on.
   - Unconfirmed reports show an expiry countdown (3 hours).
6. **Weather tab:** sample rainfall, advisory banner, next-6-hours rainfall bars.
7. **Places tab:** toggle alerts, tap a place to edit radius / delete, **Add** a new place.
8. **Me tab:** My Reports (includes one expired report), stats, **Preview a flood alert**
   (posts a real Android notification; tapping it opens the report), Log out.
9. As a **guest**, Places/Me show a log-in screen, and reporting or voting shows a log-in prompt.

## Project map
```
app/src/main/java/com/dlsu/bahawatch/
  LoginActivity, RegisterActivity     Log-in / Register
  MainActivity                        Bottom tabs + "Report flood" button
  SubmitReportActivity                Submit Flood Report
  ReportDetailsActivity               View Report Details + Confirm / Dispute
  fragments/HomeFragment              View Flood Map, alert list, search, Filter Reports
  fragments/WeatherFragment           View Weather
  fragments/PlacesFragment            Save Places (+ alert radius)
  fragments/ProfileFragment           My Reports, alert preview, log out
  views/FloodMapView                  Hand-drawn stand-in for Google Maps
  views/FloodPhotoView                Placeholder "photo" with water drawn at the report's depth
  data/MockData                       ALL fake data lives here — swap for Firebase later
  data/Session, data/FilterState      Logged-in user; current filters
  util/AlertNotifier                  Local notification (FCM later)
```
Search the code for `TODO (Firebase)`, `TODO (Camera)`, `TODO (Geolocation)` and
`TODO (OpenWeatherMap)` to see exactly where each real service plugs in.

## Things that are made up (replace or verify before the final)
- All reports, reporter names, saved places, and weather numbers are invented sample data.
- The map is a simplified drawing, not real geography; distances are approximate.
- Depth descriptions ("about 8 in / 19 in / 37 in") are loosely based on the MMDA flood gauge — double-check the wording.
- The "Orange Rainfall Warning" banner is a sample, not a live PAGASA advisory.
