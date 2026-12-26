# AutoApp — Android Auto & Oppo Pad Air Car Mode

A standalone, **100% offline** Android Auto (Car App Library) and landscape Car Mode dashboard app designed for **Oppo Pad Air** tablets and Android Auto head units (including Headunit Reloaded).

Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **AndroidX Car App Library**, **Room (SQLite)**, **Hilt**, **DataStore**, **WorkManager**, and **Coroutines/Flow**. No cloud backend and **no `INTERNET` permission**.

It uses its own application ID (`com.indiamileage.autoapp` / `com.indiamileage.autoapp.debug`) so it installs side-by-side with `VehicleManager` without overwriting it.

---

## Features

- **Oppo Pad Air Landscape Cockpit (`CarModeScreen`)**:
  - Wide split navigation rail (`>= 700dp`) with clock, keep-screen-awake toggle, dark cockpit theme, and portrait fallback.
  - **Add & Switch Vehicles**: Create vehicles directly inside `AutoApp` (Car, SUV, Motorcycle, Scooter, Auto rickshaw, Commercial; Petrol, Diesel, CNG, LPG, Electric, Hybrid; opening odometer & optional tank capacity).
  - **Quick Fuel Entry**: Automatic `₹ ↔ L / Kg / kWh` calculator powered by `BigDecimal` (`FuelAmountCalculator`) with full-tank / partial refill toggle and payment method selection.
  - **Quick Odometer Update**: Standalone odometer tracking and confirmed correction entries.
  - **Reminders & Alerts**: Create date-based or KM-based reminders (Insurance, PUC, Service, Tyre, Battery, Custom) and mark them complete, with local WorkManager notifications.
- **Official Android Auto Support (`VehicleCarAppService`)**:
  - Car App Library templates (`CarDashboardScreen`, `CarQuickFuelScreen`, `CarQuickOdometerScreen`, `CarRemindersScreen`, `CarVehiclePickerScreen`).
  - Works with car head units and Android Auto receivers such as **Headunit Reloaded** on an Oppo Pad Air.
- **Full-Tank-to-Full-Tank Mileage Engine**:
  - Weighted actual mileage calculation with transactional Room recalculation on every fuel entry.

---

## Project Structure

```text
app/src/main/java/com/indiamileage/tracker/
├── car/                    # Android Auto Car App Library service & screens
├── presentation/
│   ├── carmode/            # Oppo Pad Air Car Mode dashboard, AddVehicle & AddReminder dialogs
│   └── theme/              # Material 3 theme & semantic colors
├── data/
│   ├── database/           # Room entities, DAOs, converters & migrations
│   ├── local/              # PreferencesManager (DataStore) & ReminderWorker
│   └── repository/         # Repository implementations
├── domain/
│   ├── mileage/            # MileageCalculationEngine, FuelAmountCalculator, TripCostCalculator
│   ├── model/              # Domain models & enums
│   ├── repository/         # Repository interfaces
│   └── usecase/            # AnalyticsUseCase
├── di/                     # Hilt DatabaseModule & RepositoryModule
├── utils/                  # Formatters (Indian locale ₹, KM, DD-MM-YYYY)
├── MainActivity.kt         # Launches CarModeScreen directly
└── MileageTrackerApp.kt    # Hilt & WorkManager bootstrap
```

---

## Building & Testing

Requires JDK 17+ and Android SDK 35 (`ANDROID_HOME`).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK (for direct sideloading to Oppo Pad Air)
./gradlew assembleDebug

# Build release APK (reads keystore.properties if present)
./gradlew assembleRelease
```

Minimum Android version: **Android 8.0 (API 26)**. Compile/Target SDK: **35**.

### Installing on Oppo Pad Air

1. Build the debug APK with `./gradlew assembleDebug` (outputs `app/build/outputs/apk/debug/app-debug.apk`).
2. Transfer and install the APK on your Oppo Pad Air (enable *Install unknown apps* if prompted).
3. Open **AutoApp**, tap **Add Your First Vehicle**, and mount the tablet in landscape mode.
4. For Android Auto head unit mode via **Headunit Reloaded** or a car display, `AutoApp` exposes `VehicleCarAppService` (`androidx.car.app.category.IOT`). Debug builds allow all Android Auto hosts for easy testing with Desktop Head Unit (DHU) / Headunit Reloaded.
