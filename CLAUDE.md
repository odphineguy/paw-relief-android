# Paw Relief — Android (Native Kotlin)

## Identity
- **App Name**: Paw Relief (currently branded as "AllergyPaws" / "AgonApp" — NEEDS REBRAND)
- **Package**: Must be renamed from `com.agon.app` → `com.abemedia.pawrelief`
- **Domain**: pawrelief.app
- **Developer**: AbeMedia (Abraham Perez)
- **Target Store**: Google Play Store

## Branding Rename Checklist (PRIORITY 1)
All references to "Agon", "AgonApp", "AllergyPaws" must be replaced:
- `app/build.gradle.kts` → `namespace` and `applicationId` → `com.abemedia.pawrelief`
- `settings.gradle.kts` → `rootProject.name` = `"PawRelief"`
- `app/src/main/res/values/strings.xml` → `app_name` = `"Paw Relief"`
- `AndroidManifest.xml` → no hardcoded package refs (uses namespace)
- Move source tree: `app/src/main/java/com/agon/app/` → `app/src/main/java/com/abemedia/pawrelief/`
- Update ALL `package` declarations in every `.kt` file from `com.agon.app` → `com.abemedia.pawrelief`
- Update ALL imports referencing `com.agon.app` across the entire codebase
- `HomeScreen.kt` → remove "Welcome to Agon Native" and "Kotlin + Compose Arena POC" text
- Theme function: rename `AgonAppTheme` → `PawReliefTheme` in `Theme.kt` and `MainActivity.kt`
- App icon: replace default launcher icons in all `mipmap-*` folders with Paw Relief branding

## Tech Stack
- **Language**: Kotlin 2.2
- **UI**: Jetpack Compose + Material 3 (Material Design 3)
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 36
- **Compile SDK**: 36
- **Build System**: Gradle Kotlin DSL (AGP 8.10.1)
- **Navigation**: Navigation Compose 2.9.7
- **State**: ViewModel + StateFlow + collectAsState()
- **Image Loading**: Coil 3.3.0
- **Serialization**: kotlinx-serialization-json 1.9.0
- **Local Preferences**: DataStore Preferences 1.2.0
- **Compose BOM**: 2026.01.01

## Architecture
- **Pattern**: MVVM (Model-View-ViewModel)
- **Single Activity**: `MainActivity.kt` hosts the NavHost
- **Single ViewModel**: `AppViewModel.kt` manages all state (will need splitting as features grow)
- **Data flow**: Unidirectional — ViewModel exposes StateFlow, Composables collect via `collectAsState()`
- **Navigation**: Compose Navigation with string routes

### Directory Structure
```
com/abemedia/pawrelief/          (currently com/agon/app/)
├── MainActivity.kt              # Single activity, NavHost, bottom nav, FAB
├── data/
│   └── Models.kt                # DogProfile, SymptomLog, TriggerLog, Medication
├── ui/
│   ├── screens/
│   │   ├── DashboardScreen.kt   # Main screen — pet selector, patterns, charts, reminders
│   │   ├── LogsScreen.kt        # Symptom history list with severity badges
│   │   ├── LogEntryScreen.kt    # Tabbed: Log Symptom + Log Trigger
│   │   ├── MedsScreen.kt        # Medication list with toggle switches
│   │   ├── ProfileScreen.kt     # Pet profile, vet tools, settings links
│   │   ├── TriggerDetectiveScreen.kt   # STUB — needs implementation
│   │   ├── TriggerAnalysisScreen.kt    # Static mockup — needs real data
│   │   ├── AllergenAlertsScreen.kt     # Map placeholder + hardcoded alert
│   │   ├── CreateDogProfileScreen.kt   # Add pet form (name, breed, age, photo placeholder)
│   │   ├── VetReportScreen.kt          # Report config — date range, section toggles
│   │   ├── HomeScreen.kt               # Unused splash/welcome — can be removed or repurposed
│   │   └── SettingsScreen.kt           # STUB — placeholder text only
│   └── theme/
│       ├── Color.kt             # Brand colors (PrimaryBlue #4A90E2, SecondaryGreen #50E3C2)
│       └── Theme.kt             # Light/dark schemes, dynamic color support
└── viewmodel/
    └── AppViewModel.kt          # All state — dogs, symptoms, triggers, meds (IN-MEMORY ONLY)
```

## Data Models (current)
```kotlin
DogProfile(id, name, breed, age, photoUrl?)
SymptomLog(id, dogId, date, symptom, severity: Int, notes)
TriggerLog(id, dogId, date, trigger, category, notes)
Medication(id, dogId, name, dosage, time, isCompleted)
```

## Current State — What Works
- ✅ Bottom navigation (Dashboard, Logs, Meds, Profile)
- ✅ Pet selector on dashboard with multi-pet support
- ✅ Symptom logging with severity slider (1-5)
- ✅ Trigger logging with category chips (Environment, Food, Contact, Other)
- ✅ Medication list with completion toggles
- ✅ Pet profile creation form
- ✅ Vet report configuration screen
- ✅ Trigger analysis display (static/mockup data)
- ✅ Allergen alerts display (static/mockup data)
- ✅ Light/dark theme support
- ✅ FAB for quick log entry from any screen
- ✅ Compiles and runs on Android Emulator

## What Needs Building (PRIORITY ORDER)

### Phase 1 — Branding & Identity
- [ ] Package rename (see checklist above)
- [ ] App icon design (paw print, matches iOS version)
- [ ] Splash screen
- [ ] Update theme colors to match Paw Relief iOS branding if desired

### Phase 2 — Persistence (Supabase)
The iOS version uses Supabase as the backend. The Android app should connect to the SAME Supabase project so users share data cross-platform.
- [ ] Add Supabase Android SDK (io.github.jan-tennert.supabase)
- [ ] Add Ktor client dependency (Supabase Android uses Ktor)
- [ ] Create a `data/remote/SupabaseClient.kt` singleton
- [ ] Create Repository layer between ViewModel and Supabase
- [ ] Migrate AppViewModel from in-memory MutableStateFlow to Supabase-backed data
- [ ] Environment config: store Supabase URL and anon key in `local.properties` or BuildConfig

### Phase 3 — Authentication
- [ ] Supabase Auth (email/password, Google Sign-In, Apple Sign-In)
- [ ] Auth state management in ViewModel
- [ ] Login/Signup screens
- [ ] Protected navigation (redirect to login if not authenticated)

### Phase 4 — Real Features
- [ ] Trigger Detective: actual correlation logic between symptoms and triggers
- [ ] Allergen Alerts: integrate a pollen/allergen API + Google Maps SDK for map view
- [ ] Vet Report: actual PDF generation (use Android's PdfDocument API or iText)
- [ ] Date pickers for vet report (currently buttons that do nothing)
- [ ] Push notifications for medication reminders (WorkManager + NotificationChannel)
- [ ] Camera integration for pet photos (CameraX or photo picker)
- [ ] Barcode scanning for product/food identification (ML Kit Barcode)

### Phase 5 — Polish & Play Store
- [ ] Release keystore generation (NOT the debug.keystore in the project)
- [ ] ProGuard/R8 minification for release builds
- [ ] App screenshots for Play Store listing
- [ ] Privacy policy (exists at pawrelief.app)
- [ ] Data safety form for Play Console
- [ ] Content rating questionnaire
- [ ] Signed .aab bundle upload

## Conventions — Follow These
1. **Kotlin only** — no Java
2. **Jetpack Compose only** — no XML layouts
3. **Material 3** — use MaterialTheme.colorScheme, not hardcoded colors (except where intentional for category badges)
4. **StateFlow** — no LiveData
5. **Composable functions** are stateless where possible, state hoisted to ViewModel
6. **Navigation** uses string routes (consider migrating to type-safe routes later)
7. **No deprecated APIs** — use `ExperimentalMaterial3Api` opt-in where needed
8. **File naming**: PascalCase for screens (e.g., `DashboardScreen.kt`), lowercase for packages
9. **One screen per file** — except LogEntryScreen which contains its sub-tabs

## DO NOT
- Do not add XML layout files — this is 100% Compose
- Do not use LiveData — use StateFlow everywhere
- Do not use Hilt/Dagger yet — current DI is manual via `viewModel()`. Add Hilt only when complexity demands it
- Do not change minSdk below 24
- Do not delete or modify the `debug.keystore` — it's used for debug builds only
- Do not use `com.agon.app` package name in any new code — use `com.abemedia.pawrelief`

## Related Projects
- **Paw Relief iOS**: Expo/React Native app (separate codebase) using same Supabase backend
- **Supabase project**: shared backend with iOS — tables for dogs, symptoms, triggers, medications, users
- **Domain**: pawrelief.app
