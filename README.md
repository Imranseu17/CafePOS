# Offline-First Café POS

An offline-first Android Point of Sale (POS) application built for reliable order creation, data-driven catalog validation, poisha-exact pricing, card terminal integration, Room persistence, and idempotent background synchronization.

---

## Technical Stack & Architecture

- **Language & Framework**: Kotlin 2.2.10, Android SDK (minSdk 24, targetSdk 37), Jetpack Compose
- **Architecture**: Clean Architecture + MVVM (Model-View-ViewModel)
- **Dependency Injection**: Dagger Hilt 2.61
- **Local Persistence**: Room 2.8.5 with single-transaction atomic inserts (`OrderEntity`, `OrderLineEntity`, `PaymentEntity`)
- **Background Synchronization**: WorkManager with network constraints and exponential backoff
- **Legacy Terminal**: `LegacyCardTerminal.java` (Appendix D unchanged) wrapped in coroutine-suspending `CardTerminalWrapper.kt`
- **Testing**: JUnit 4, MockK, KotlinX Coroutines Test (18 acceptance test cases covering TC-01 to TC-18)

---

## Package Organization

```
com.example.cafepos
├── CafePosApplication.kt          # @HiltAndroidApp application entry point
├── MainActivity.kt                # Main activity hosting Compose UI
├── data
│   ├── local                      # Room DB, Entities, DAOs, ServerTimeManager
│   ├── remote                     # FakeApiService, DTOs, network simulation
│   └── repository                 # PosRepository & seed data initialization
├── di                             # Hilt DI modules (DatabaseModule, NetworkModule, TerminalModule)
├── domain
│   ├── model                      # Core domain data models (Catalog, Product, Selection, PriceBreakdown)
│   ├── pricing                    # Pure Kotlin PricingEngine (priceOrder)
│   └── validation                 # Pure Kotlin CatalogValidator (validate)
├── payment
│   └── terminal                   # LegacyCardTerminal wrapper with timeout & queryStatus logic
├── presentation
│   ├── ui                         # Jetpack Compose screens (Catalog, Customization, Checkout, Summary, History)
│   └── viewmodel                  # MainViewModel
└── worker                         # OrderSyncWorker for idempotent background sync
```

---

## Setup & Verification

### Build & Run Tests
To execute all 18 acceptance test cases (TC-01 through TC-18):
```bash
./gradlew test
```

### Run Application
Launch the app on an Android Emulator or physical device (minSdk 24+). The app will automatically initialize and load Appendix A catalog and Appendix B seed orders for 20 November 2026.

---

## Architectural Decisions & Trade-Offs

- **Integer Poisha Math (`Long`)**: All monetary calculations use poisha (1 BDT = 100 poisha). `BigDecimal` half-up rounding is applied to intermediate percentage steps (P2 Happy Hour, C1 Coupon, VAT), preventing floating-point drift.
- **Server Clock Synchronization**: Server time is derived via stored offset (`offset = serverTime - deviceTime`). The app does not rely on device clock time, ensuring business days and happy hour slots remain resilient against device clock manipulation.
- **At-Most-Once Card Charge**: Card ref format `REF-<orderId>-<attempt>` ensures idempotent tracking. Lost callbacks (tail == 77) are resolved via `queryStatus(ref)` after 15 seconds without re-charging the card.
- **Idempotent Background Uploads**: WorkManager sync sends orders with client-generated UUIDs. `FakeApiService` deduplicates by `clientId`, avoiding duplicate order creation on network retries or process restarts.

---

## Artifact Files

- **`DECISIONS.md`**: Answers to decision points D1–D6 and checkpoints C1–C4.
- **`ANSWERS.md`**: Computed payable breakdown, cash/card totals, top item sold, and step-by-step calculations for Appendix B seed orders.

---

## Hours Spent

- **Architecture & Setup**: 2 hours
- **Validation Engine & Pricing Engine**: 3 hours
- **Card Terminal Integration & Timeout Handling**: 2 hours
- **Room Database & WorkManager Sync**: 3 hours
- **Jetpack Compose POS UI**: 2 hours
- **Testing & Verification (TC-01 to TC-18)**: 2 hours
- **Total Time**: ~14 hours
