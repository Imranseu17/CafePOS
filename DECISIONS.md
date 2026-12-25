# DECISIONS.md - Offline-First Café POS Architecture & Design Choices

## Decision Points (D1–D6)

### D1. Server Time & Offline Persistence
We maintain an in-memory and `SharedPreferences`-backed time offset (`offsetMs = serverTimeMs - deviceTimeMs`). Whenever the app syncs or fetches catalog metadata, it updates this offset. When offline or restarted, `currentServerTime()` returns `System.currentTimeMillis() + storedOffsetMs`. If no sync has ever occurred, it defaults to +150,000 ms (+150 seconds).

### D2. Order States & Cashier UI Visibility
Orders transition through: `DRAFT` (in cart/customization), `PENDING_PAYMENT` (card terminal processing), `PAID_UNSYNCED` (locally saved in Room, receipt `T1-yyyyMMdd-0001` issued), `SYNCING` (WorkManager sending payload), `SYNCED` (confirmed by fake API), and `FAILED` (after 5 failed upload attempts). The cashier sees "Done" and receipt upon reaching `PAID_UNSYNCED`. `FAILED` orders remain in history with a prominent "Retry" action.

### D3. Order Client ID & Card Ref Generation
The order's `clientId` (`UUID.randomUUID().toString()`) is generated once before starting payment. Each card payment attempt creates a unique `cardRef` formatted as `REF-<clientId>-<attempt>`. Both IDs are generated and stored in memory/saved state before calling `LegacyCardTerminal.charge()`. The order and payment entities are committed to Room in a single atomic transaction only after payment succeeds.

### D4. Split Payment Tender Order & Failure Handling
In split payments, card processing MUST happen first. If the card is declined, no cash is collected, the order remains unpaid, and the cashier can try another payment method without refunding cash. Cash is tendered only after card authorization succeeds.

### D5. Catalog Changes vs. Unsynced Orders
Orders store historical snapshots of product base prices, size surcharges, modifier option prices, and the catalog version at the time of purchase in Room. Sync payloads and printed receipts send these historical prices, ensuring catalog updates on the server do not alter historical sale records.

### D6. Room Schema & JSON Serialization
The database has three entities: `OrderEntity` (id, receiptNo, subtotalPoisha, discounts, vat, payable, status, createdAtServerTime, catalogVersion, syncAttempts), `OrderLineEntity` (foreign key orderId, product/size info, base/unit/line prices, optionsJson string), and `PaymentEntity` (foreign key orderId, method, amountPoisha, tenderedPoisha, changePoisha, cardRef, authCode). Options JSON is serialized via Gson.

---

## Checkpoints (C1–C4)

### C1. Financial Floating-Point Risk & VAT Calculation by Hand
Floating-point numbers (`Double`) use IEEE 754 binary floating-point representation, causing rounding artifacts (e.g., `1094.31` can become `1094.3099999999999`). All calculations use integer poisha (`Long`, 1 BDT = 100 poisha).
For VAT calculation by hand:
Discounted subtotal = 940.50 BDT = 94,050 poisha.
5% VAT = 94,050 × 0.05 = 4,702.5 poisha = 47.025 BDT.
Half-up rounding at poisha level: 4,702.5 poisha rounds up to 4,703 poisha = 47.03 BDT.
Final payable: 94,050 + 4,703 = 98,753 poisha = 987.53 BDT, which rounds half-up to 988 BDT.

### C2. Card Terminal Wrapper Callback Scenarios
- **(a) Once**: Callback completes coroutine with `Approved` or `Declined`.
- **(b) Twice (tail == 55)**: First callback completes result. Second duplicate callback is ignored (atomic guard / debounced state).
- **(c) Never (tail == 77)**: Coroutine times out after 15 seconds, invokes `queryStatus(ref)`. If status is `"APPROVED"`, returns `Approved` with 1 charge attempt.
- **(d) After Cancellation (Rotation/Process Death)**: Charge operation runs in an application-scoped coroutine worker so `queryStatus(ref)` check completes regardless of UI lifecycle, keeping payment state persistent.

### C3. App Killed After Server Saved Order but Before Response
Upon relaunch, WorkManager retries uploading the `PAID_UNSYNCED` order carrying the original `clientId`. The fake server recognizes the idempotent `clientId`, returns `duplicate = true` along with existing `serverOrderNo`. The app updates the local order state to `SYNCED`. Exactly one order exists on the server.

### C4. Offline Device Clock Mismatch
The app calculates server time using `System.currentTimeMillis() + storedOffsetMs`. If the phone's clock reads 19 Nov 09:00 but server offset is +150 seconds from 20 Nov 00:00, `currentServerTime()` resolves to 20 Nov server date. The order is tagged with 20 Nov server date and belongs to 20 Nov sales summary.
