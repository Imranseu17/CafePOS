# ANSWERS.md - Assessment Calculations & Outputs

## Q1. Payable of each Appendix B order (O1-O6) and the day's total
- **O1**: Payable = **347 BDT** (34,650 poisha -> 346.50 BDT, rounded half-up to 347 BDT)
- **O2**: Payable = **876 BDT** (87,570 poisha -> 875.70 BDT, rounded half-up to 876 BDT)
- **O3**: Payable = **988 BDT** (98,753 poisha -> 987.53 BDT, rounded half-up to 988 BDT)
- **O4**: Payable = **1,213 BDT** (121,275 poisha -> 1,212.75 BDT, rounded half-up to 1,213 BDT)
- **O5**: Payable = **520 BDT** (51,975 poisha -> 519.75 BDT, rounded half-up to 520 BDT)
- **O6**: Payable = **970 BDT** (97,020 poisha -> 970.20 BDT, rounded half-up to 970 BDT)

**Day's Total Payable (20 November 2026)**: **4,914 BDT** (491,243 poisha sum)

---

## Q2. Cash total and card total for 20 November 2026
- **Cash Total**: **2,325 BDT** (232,500 poisha)
  - O1: 347 BDT
  - O3 (Cash portion): 488 BDT
  - O5: 520 BDT
  - O6: 970 BDT
- **Card Total**: **2,589 BDT** (258,900 poisha)
  - O2: 876 BDT
  - O3 (Card portion): 500 BDT
  - O4: 1,213 BDT

---

## Q3. Top item by units sold and its count
- **Top Item**: **Croissant**
- **Count**: **9 units**
  - O1: 1 unit
  - O4: 2 units
  - O6: 6 units (free units counted as sold)

---

## Q4. Step-by-step working for O3, showing every rounding
- **Lines**:
  1. Iced Tea Large x3: unit price = 120 + 30 = 150 BDT (15,000 poisha). Line total = 450 BDT (45,000 poisha).
  2. Chicken Sandwich x2: unit price = 320 BDT (32,000 poisha). Line total = 640 BDT (64,000 poisha).
- **P1 Bakery 3-for-2**: 0 BAKERY units, P1 = 0 BDT.
- **P2 Happy hour**: Server time 16:59 (in 15:00-17:00 window). 10% off BEVERAGE line (Iced Tea 45,000 poisha). P2 = 4,500 poisha (45.00 BDT).
- **Subtotal**: (45,000 + 64,000) - 0 - 4,500 = 104,500 poisha (1,045.00 BDT).
- **Order Discount**:
  - T1 (Subtotal >= 100,000 poisha): 80 BDT = 8,000 poisha.
  - C1 (DEVS10): 10% of 104,500 = 10,450 poisha (104.50 BDT), capped at 12,000 poisha.
  - C1 (10,450 poisha) > T1 (8,000 poisha), so C1 wins.
- **Discounted Subtotal**: 104,500 - 10,450 = 94,050 poisha (940.50 BDT).
- **VAT (5%)**: 94,050 × 0.05 = 4,702.5 poisha. Rounded half-up = 4,703 poisha (47.03 BDT).
- **Payable**: 94,050 + 4,703 = 98,753 poisha = 987.53 BDT. Rounded half-up to whole BDT = **988 BDT** (98,800 poisha).

---

## Q5. Card payment of 1,077 BDT execution flow
1. Cashier initiates card payment of 1,077 BDT (107,700 poisha) with ref `REF-<orderId>-1`.
2. `LegacyCardTerminal.charge()` is called. Amount tail is `77` (1077 % 100 = 77).
3. The terminal records status `"APPROVED"` internally but drops the callback (`return` without invoking `onApproved`).
4. The app wrapper awaits callback with 15-second timeout.
5. At t = 15 seconds, timeout triggers. The wrapper immediately calls `queryStatus("REF-<orderId>-1")`.
6. Terminal returns `"APPROVED"`.
7. Wrapper receives `"APPROVED"` and returns `Approved` result to app. Order is marked paid.
8. Terminal attempts count for `REF-<orderId>-1` is exactly 1 (`attempts(ref) == 1`).

---

## Q6. Add one more Brownie to TC-06 order
Adding 1 Brownie brings total Brownies to 3 (Croissant x2 + Brownie x3 = 5 BAKERY items).
For every 3 BAKERY items, 1 cheapest is free. `floor(5 / 3) = 1` free item. The cheapest item is still Brownie (120 BDT).
Therefore, P1 discount remains 120 BDT (1 free Brownie). P1 did not change because 5 BAKERY items still yields only 1 free item (requires 6 items to get 2 free items).
- Gross total: 820 (X x2) + 300 (Croissant x2) + 360 (Brownie x3) = 1,480 BDT = 148,000 poisha.
- P1: 120 BDT (12,000 poisha).
- P2: 82 BDT (8,200 poisha).
- Subtotal: 148,000 - 12,000 - 8,200 = 127,800 poisha (1,278.00 BDT).
- C1 (DEVS10): 10% of 127,800 = 12,780 poisha -> capped at 12,000 poisha (120 BDT).
- Discounted subtotal: 127,800 - 12,000 = 115,800 poisha (1,158.00 BDT).
- VAT (5%): 115,800 * 0.05 = 5,790 poisha (57.90 BDT).
- Payable: 115,800 + 5,790 = 121,590 poisha = 1215.90 BDT -> rounded half-up to whole BDT = **1,216 BDT**.
