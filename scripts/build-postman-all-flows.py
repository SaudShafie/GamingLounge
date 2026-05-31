#!/usr/bin/env python3
"""Build comprehensive Postman collection (repo + Desktop)."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_REPO = ROOT / "postman" / "GamingLounge-All-Flows.postman_collection.json"
OUT_DESKTOP = Path(r"C:\Users\swwds\Desktop\GamingLounge-All-Flows.postman_collection.json")
ENV_REPO = ROOT / "postman" / "GamingLounge-All-Flows.postman_environment.json"
ENV_DESKTOP = Path(r"C:\Users\swwds\Desktop\GamingLounge-All-Flows.postman_environment.json")

B = "{{baseUrl}}/api/v1"
S = "{{staffUserId}}"
A = "{{adminId}}"

AUTH_DOC = (
    "\n\n**Auth (staffUserId in URLs):**\n"
    "- **Customer** → `users` table; `customerId` = `users.id`\n"
    "- **Employee** → `employee` table; `staffUserId` = `employee.id` (set in SETUP step 2)\n"
    "- **Admin** → `admins` table; `adminId` = `admins.id` (set in SETUP step 1)\n"
    "- Desk routes accept either `employee.id` or `admins.id` as `staffUserId` (same number allowed in both tables)\n"
)


def req(name, method, url, body=None, tests=None, prerequest=None, desc=""):
    item = {
        "name": name,
        "request": {"method": method, "url": url},
    }
    if desc:
        item["description"] = desc
    if body is not None:
        item["request"]["header"] = [{"key": "Content-Type", "value": "application/json"}]
        item["request"]["body"] = {"mode": "raw", "raw": body}
    events = []
    if prerequest:
        events.append({"listen": "prerequest", "script": {"type": "text/javascript", "exec": prerequest}})
    if tests:
        events.append({"listen": "test", "script": {"type": "text/javascript", "exec": tests}})
    if events:
        item["event"] = events
    return item


def folder(name, desc, items):
    return {"name": name, "description": desc, "item": items}


SET_TIMES = [
    "const pad = n => String(n).padStart(2, '0');",
    "const fmt = d => d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate())+'T'+pad(d.getHours())+':'+pad(d.getMinutes())+':'+pad(d.getSeconds());",
    "const now = new Date();",
    "pm.collectionVariables.set('startTime', fmt(new Date(now.getTime()-3600000)));",
    "pm.collectionVariables.set('endTime', fmt(new Date(now.getTime()+7200000)));",
]

SET_MEMBERSHIP_DATES = [
    "const pad = n => String(n).padStart(2, '0');",
    "const fmt = x => x.getFullYear()+'-'+pad(x.getMonth()+1)+'-'+pad(x.getDate());",
    "const d = new Date(); const e = new Date(); e.setDate(e.getDate()+30);",
    "pm.collectionVariables.set('membershipStart', fmt(d));",
    "pm.collectionVariables.set('membershipEnd', fmt(e));",
]

SAVE_CUSTOMER = [
    "const users = pm.response.json();",
    "const me = users.find(u => u.email === pm.collectionVariables.get('customerEmail'));",
    "pm.test('Customer found', () => pm.expect(me).to.be.an('object'));",
    "if (me) pm.collectionVariables.set('customerId', String(me.id));",
]

SAVE_RES_BALANCE = [
    "const j = pm.response.json();",
    "if (j.reservation && j.reservation.id) pm.collectionVariables.set('reservationBalanceId', String(j.reservation.id));",
]

SAVE_RES_CASH = [
    "const j = pm.response.json();",
    "if (j.reservation && j.reservation.id) pm.collectionVariables.set('reservationCashId', String(j.reservation.id));",
]

SAVE_RES_ROOM = [
    "const j = pm.response.json();",
    "if (j.reservation && j.reservation.id) pm.collectionVariables.set('reservationRoomId', String(j.reservation.id));",
]

SAVE_RES_CANCEL = [
    "const j = pm.response.json();",
    "if (j.reservation && j.reservation.id) pm.collectionVariables.set('reservationCancelId', String(j.reservation.id));",
]

SAVE_RES_COUPON = [
    "const j = pm.response.json();",
    "if (j.reservation && j.reservation.id) pm.collectionVariables.set('reservationCouponId', String(j.reservation.id));",
]

SAVE_COUPON = [
    "const j = pm.response.json();",
    "if (j.coupon && j.coupon.couponCode) pm.collectionVariables.set('couponCode', j.coupon.couponCode);",
]

SAVE_SNACK_ORDER = [
    "const j = pm.response.json();",
    "if (j.snackOrder && j.snackOrder.id) pm.collectionVariables.set('snackOrderId', String(j.snackOrder.id));",
]

BOOK_URL_DEVICE_BALANCE = (
    B + "/reservation/user/{{customerId}}/device/{{deviceId}}"
    + "?startTime={{startTime}}&endTime={{endTime}}&paymentMethod=BALANCE_CREDIT"
)
BOOK_URL_DEVICE_CASH = (
    B + "/reservation/user/{{customerId}}/device/{{deviceId}}"
    + "?startTime={{startTime}}&endTime={{endTime}}&paymentMethod=CASH"
)
BOOK_URL_ROOM_BALANCE = (
    B + "/reservation/user/{{customerId}}/room/{{roomId}}"
    + "?startTime={{startTime}}&endTime={{endTime}}&paymentMethod=BALANCE_CREDIT"
)

REGISTER_SAUD = """{
  "username": "{{customerUsername}}",
  "email": "{{customerEmail}}",
  "phoneNumber": "{{customerPhone}}",
  "password": "{{customerPassword}}",
  "totalSpent": 0,
  "balance": 750.00,
  "createdAt": "2026-02-10T14:30:00"
}"""

MEMBERSHIP_BODY = """{
  "membershipName": "GG Gold Monthly",
  "price": 49.99,
  "durationInDays": 30,
  "discountPercentage": 15,
  "rewardPoints": 100,
  "startDate": "{{membershipStart}}",
  "endDate": "{{membershipEnd}}"
}"""

COUPON_BODY = """{
  "couponCode": "SAUD-VISIT-20",
  "discountPercentage": 20,
  "minimumPurchase": 25.00,
  "expirationDate": "2026-12-31"
}"""

collection = {
    "info": {
        "_postman_id": "gg-all-flows-2026",
        "name": "GG Gaming Lounge — All Flows (Saud Shafie)",
        "description": (
            "Complete API flows for GG Gaming Lounge.\n\n"
            "**Customer:** Saud Shafie | swwdswwd124@gmail.com | +966544110844\n\n"
            "**Start:** Run folder `0 — SETUP` once, then any flow folder (numbered steps).\n\n"
            "**App:** `mvnw spring-boot:run` + optional `application-local.properties` for email/WhatsApp/AI."
            + AUTH_DOC
        ),
        "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    },
    "variable": [
        {"key": "baseUrl", "value": "http://localhost:8080"},
        {"key": "customerEmail", "value": "swwdswwd124@gmail.com"},
        {"key": "customerPhone", "value": "+966544110844"},
        {"key": "customerUsername", "value": "saud_shafie"},
        {"key": "customerPassword", "value": "Saud@Gaming2026"},
        {"key": "adminId", "value": "1"},
        {"key": "staffUserId", "value": "1"},
        {"key": "customerId", "value": ""},
        {"key": "deviceId", "value": "1"},
        {"key": "roomId", "value": "1"},
        {"key": "snackIdCoke", "value": "1"},
        {"key": "snackIdFries", "value": "2"},
        {"key": "snackIdChips", "value": "3"},
        {"key": "membershipId", "value": ""},
        {"key": "membershipStart", "value": ""},
        {"key": "membershipEnd", "value": ""},
        {"key": "reservationBalanceId", "value": ""},
        {"key": "reservationCashId", "value": ""},
        {"key": "reservationRoomId", "value": ""},
        {"key": "reservationCancelId", "value": ""},
        {"key": "reservationCouponId", "value": ""},
        {"key": "reservationLoyalty1", "value": ""},
        {"key": "reservationLoyalty2", "value": ""},
        {"key": "reservationLoyalty3", "value": ""},
        {"key": "couponCode", "value": "SAUD-VISIT-20"},
        {"key": "couponCodeDesk", "value": "SAUD-DESK-15"},
        {"key": "snackOrderId", "value": ""},
        {"key": "startTime", "value": ""},
        {"key": "endTime", "value": ""},
    ],
    "item": [],
}

items = collection["item"]

# --- 0 SETUP ---
items.append(
    folder(
        "0 — SETUP (run once on fresh DB)",
        "Admin, staff, 1 PC, 1 VIP room, 3 snacks. Required before other folders.",
        [
            req(
                "Step 1 — Create first admin (single admins row)",
                "POST",
                f"{B}/admin/add-admin/gg_admin/Admin@GG2026",
                '{\n  "fullName": "Gaming Lounge Admin",\n  "email": "admin@gaminglounge.sa",\n  "phoneNumber": "+966500000001",\n  "createdAt": "2026-01-15T08:00:00"\n}',
                [
                    "if (pm.response.code === 200) {",
                    "  const j = pm.response.json();",
                    "  const id = j.adminId || (j.admin && j.admin.id);",
                    "  if (id) pm.collectionVariables.set('adminId', String(id));",
                    "}",
                ],
            ),
            req(
                "Step 2 — Verify admin session",
                "GET",
                f"{B}/admin/staff/{A}/verify-session",
                tests=[
                    "const j = pm.response.json();",
                    "pm.test('Admin authorized', () => pm.expect(j.authorized).to.eql(true));",
                    "pm.test('accountType ADMIN', () => pm.expect(j.accountType).to.eql('ADMIN'));",
                ],
            ),
            req(
                "Step 3 — Hire front-desk staff (employee table only)",
                "POST",
                f"{B}/employee/staff/{A}/add-employee/desk_faisal/Desk@GG2026",
                '{\n  "fullName": "Faisal Al-Harbi",\n  "email": "desk@gaminglounge.sa",\n  "phoneNumber": "+966501112233",\n  "salary": 6500.00,\n  "shiftStart": "14:00:00",\n  "shiftEnd": "22:00:00",\n  "hireDate": "2025-11-01"\n}',
                [
                    "if (pm.response.code === 200) {",
                    "  const j = pm.response.json();",
                    "  const eid = j.employeeId || (j.employee && j.employee.id);",
                    "  if (eid) pm.collectionVariables.set('staffUserId', String(eid));",
                    "}",
                ],
            ),
            req(
                "Step 4 — Verify employee session",
                "GET",
                f"{B}/employee/staff/{S}/verify-session",
                tests=[
                    "const j = pm.response.json();",
                    "pm.test('Employee authorized', () => pm.expect(j.authorized).to.eql(true));",
                    "pm.test('accountType EMPLOYEE', () => pm.expect(j.accountType).to.eql('EMPLOYEE'));",
                ],
            ),
            req(
                "Step 5 — Add gaming PC",
                "POST",
                f"{B}/device/staff/{S}/add-device",
                '{\n  "deviceName": "Arena Station 04 — RTX 4080",\n  "deviceType": "PC",\n  "specs": "Intel i7-13700K, 32GB DDR5, RTX 4080, 240Hz",\n  "hourlyPrice": 35.00\n}',
            ),
            req(
                "Step 6 — List devices → save deviceId",
                "GET",
                f"{B}/device/get-devices",
                tests=[
                    "const l = pm.response.json();",
                    "const d = l.find(x => x.status === 'AVAILABLE') || l[0];",
                    "if (d) pm.collectionVariables.set('deviceId', String(d.id));",
                ],
            ),
            req(
                "Step 7 — Add VIP room",
                "POST",
                f"{B}/room/staff/{S}/add-room",
                '{\n  "roomName": "VIP Squad Room A",\n  "roomType": "VIP",\n  "capacity": 6,\n  "hourlyPrice": 120.00\n}',
            ),
            req(
                "Step 8 — List rooms → save roomId",
                "GET",
                f"{B}/room/get-rooms",
                tests=[
                    "const l = pm.response.json();",
                    "const r = l.find(x => x.status === 'AVAILABLE') || l[0];",
                    "if (r) pm.collectionVariables.set('roomId', String(r.id));",
                ],
            ),
            req(
                "Step 9 — Add Coca-Cola",
                "POST",
                f"{B}/snack/staff/{S}/add-snack",
                '{\n  "snackName": "Coca-Cola",\n  "category": "DRINKS",\n  "price": 3.50,\n  "quantity": 120\n}',
            ),
            req(
                "Step 10 — Add Loaded Fries",
                "POST",
                f"{B}/snack/staff/{S}/add-snack",
                '{\n  "snackName": "Loaded Fries",\n  "category": "MEALS",\n  "price": 8.50,\n  "quantity": 60\n}',
            ),
            req(
                "Step 11 — Add Nacho Chips",
                "POST",
                f"{B}/snack/staff/{S}/add-snack",
                '{\n  "snackName": "Nacho Chips",\n  "category": "CHIPS",\n  "price": 5.00,\n  "quantity": 80\n}',
            ),
            req(
                "Step 12 — List snacks → save snack IDs",
                "GET",
                f"{B}/snack/get-snacks",
                tests=[
                    "const s = pm.response.json();",
                    "const c = s.find(x => x.snackName && x.snackName.includes('Coke'));",
                    "const f = s.find(x => x.snackName && x.snackName.includes('Fries'));",
                    "const h = s.find(x => x.snackName && x.snackName.includes('Nacho'));",
                    "if (c) pm.collectionVariables.set('snackIdCoke', String(c.id));",
                    "if (f) pm.collectionVariables.set('snackIdFries', String(f.id));",
                    "if (h) pm.collectionVariables.set('snackIdChips', String(h.id));",
                ],
            ),
        ],
    )
)

# --- 1 Registration ---
items.append(
    folder(
        "1 — FLOW: Register customer (Saud Shafie)",
        "Creates your customer account with wallet balance.",
        [
            req("Step 1 — Register Saud Shafie", "POST", f"{B}/user/register", REGISTER_SAUD),
            req(
                "Step 2 — Find customer id (staff)",
                "GET",
                f"{B}/user/staff/{S}/get-users",
                tests=SAVE_CUSTOMER,
            ),
            req("Step 3 — Check wallet balance", "GET", f"{B}/user/{{customerId}}/balance"),
        ],
    )
)

# --- 2 Membership ---
items.append(
    folder(
        "2 — FLOW: Membership for Saud",
        "GG Gold 15% off while active. Run after folder 1.",
        [
            req(
                "Step 1 — Set membership dates (today + 30 days)",
                "GET",
                f"{B}/device/availability",
                prerequest=SET_MEMBERSHIP_DATES,
            ),
            req(
                "Step 2 — Staff assign GG Gold membership",
                "POST",
                f"{B}/membership/staff/{S}/user/{{customerId}}/add-membership",
                MEMBERSHIP_BODY,
            ),
            req(
                "Step 3 — Verify active membership",
                "GET",
                f"{B}/membership/active/user/{{customerId}}",
            ),
        ],
    )
)

# --- 3 Balance device full ---
items.append(
    folder(
        "3 — FLOW: Balance + PC (book → snack → coupon → end)",
        "Full visit: wallet payment, membership discount, coupon before end, invoice PDF on end.",
        [
            req("Step 1 — Set session times", "GET", f"{B}/device/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Book PC (balance)",
                "POST",
                BOOK_URL_DEVICE_BALANCE,
                tests=SAVE_RES_BALANCE,
            ),
            req(
                "Step 3 — Order snacks on reservation",
                "POST",
                f"{B}/snack-order/reservation/{{reservationBalanceId}}/snack/{{snackIdCoke}}/quantity/2",
            ),
            req(
                "Step 4 — Create coupon for Saud",
                "POST",
                f"{B}/coupon/staff/{S}/user/{{customerId}}/add-coupon/message/Enjoy-your-session",
                COUPON_BODY,
                SAVE_COUPON,
            ),
            req(
                "Step 5 — Apply coupon (before end)",
                "PUT",
                f"{B}/coupon/staff/{S}/redeem/{{couponCode}}/reservation/{{reservationBalanceId}}",
                tests=[
                    "const j = pm.response.json();",
                    "pm.test('Coupon USED', () => pm.expect(j.coupon.status).to.eql('USED'));",
                ],
            ),
            req(
                "Step 6 — End session",
                "PUT",
                f"{B}/reservation/{{reservationBalanceId}}/end/staff/{S}",
            ),
            req(
                "Step 7 — AI preview",
                "GET",
                f"{B}/ai-recommendation/preview/{{customerId}}",
            ),
            req(
                "Step 8 — View invoice",
                "GET",
                f"{B}/invoice/by-reservation/{{reservationBalanceId}}",
            ),
        ],
    )
)

# --- 4 Cash ---
items.append(
    folder(
        "4 — FLOW: Cash + PC (book → confirm → snack → end)",
        "Walk-in pays cash at desk before playing.",
        [
            req("Step 1 — Set session times", "GET", f"{B}/room/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Book PC (cash, pending)",
                "POST",
                BOOK_URL_DEVICE_CASH,
                tests=SAVE_RES_CASH,
            ),
            req(
                "Step 3 — Confirm cash payment at desk",
                "PUT",
                f"{B}/reservation/{{reservationCashId}}/confirm-cash-payment/staff/{S}",
            ),
            req(
                "Step 4 — Order snack",
                "POST",
                f"{B}/snack-order/reservation/{{reservationCashId}}/snack/{{snackIdFries}}/quantity/1",
            ),
            req(
                "Step 5 — End session",
                "PUT",
                f"{B}/reservation/{{reservationCashId}}/end/staff/{S}",
            ),
            req(
                "Step 6 — View invoice",
                "GET",
                f"{B}/invoice/by-reservation/{{reservationCashId}}",
            ),
        ],
    )
)

# --- 5 Room ---
items.append(
    folder(
        "5 — FLOW: Balance + VIP room",
        "Books VIP room with membership discount.",
        [
            req("Step 1 — Set session times", "GET", f"{B}/room/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Book VIP room (balance)",
                "POST",
                BOOK_URL_ROOM_BALANCE,
                tests=SAVE_RES_ROOM,
            ),
            req(
                "Step 3 — End session",
                "PUT",
                f"{B}/reservation/{{reservationRoomId}}/end/staff/{S}",
            ),
            req(
                "Step 4 — View invoice",
                "GET",
                f"{B}/invoice/by-reservation/{{reservationRoomId}}",
            ),
        ],
    )
)

# --- 6 Walk-in snack ---
items.append(
    folder(
        "6 — FLOW: Walk-in snack (no gaming session)",
        "Snack only, charged to wallet.",
        [
            req(
                "Step 1 — Order snack (no reservation)",
                "POST",
                f"{B}/snack-order/user/{{customerId}}/snack/{{snackIdChips}}/quantity/1",
                tests=SAVE_SNACK_ORDER,
            ),
            req("Step 2 — Check balance after snack", "GET", f"{B}/user/{{customerId}}/balance"),
        ],
    )
)

# --- 7 Cancel ---
items.append(
    folder(
        "7 — FLOW: Cancel cash booking",
        "Book cash session then cancel before playing.",
        [
            req("Step 1 — Set session times", "GET", f"{B}/device/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Book PC (cash)",
                "POST",
                BOOK_URL_DEVICE_CASH,
                tests=SAVE_RES_CANCEL,
            ),
            req(
                "Step 3 — Cancel reservation",
                "PUT",
                f"{B}/reservation/{{reservationCancelId}}/cancel/staff/{S}",
            ),
            req(
                "Step 4 — Verify not active",
                "GET",
                f"{B}/reservation/{{reservationCancelId}}",
            ),
        ],
    )
)

# --- 8 Coupon standalone ---
items.append(
    folder(
        "8 — FLOW: Staff coupon (create → mini session → apply → end)",
        "Dedicated coupon test on a short balance session.",
        [
            req("Step 1 — Set session times", "GET", f"{B}/device/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Staff create coupon",
                "POST",
                f"{B}/coupon/staff/{S}/user/{{customerId}}/add-coupon/message/Welcome-back-Saud",
                '{\n  "couponCode": "SAUD-DESK-15",\n  "discountPercentage": 15,\n  "minimumPurchase": 20.00,\n  "expirationDate": "2026-12-31"\n}',
                [
                    "const j = pm.response.json();",
                    "if (j.coupon) pm.collectionVariables.set('couponCodeDesk', j.coupon.couponCode);",
                ],
            ),
            req(
                "Step 3 — Lookup coupon",
                "GET",
                f"{B}/coupon/staff/{S}/lookup/SAUD-DESK-15",
            ),
            req(
                "Step 4 — Book short session",
                "POST",
                BOOK_URL_DEVICE_BALANCE,
                tests=SAVE_RES_COUPON,
            ),
            req(
                "Step 5 — Apply coupon on active session",
                "PUT",
                f"{B}/coupon/staff/{S}/redeem/SAUD-DESK-15/reservation/{{reservationCouponId}}",
            ),
            req(
                "Step 6 — End session",
                "PUT",
                f"{B}/reservation/{{reservationCouponId}}/end/staff/{S}",
            ),
        ],
    )
)

# --- 9 AI ---
items.append(
    folder(
        "9 — FLOW: AI recommendations",
        "Preview and staff-generated AI snack picks.",
        [
            req(
                "Step 1 — Preview (no save)",
                "GET",
                f"{B}/ai-recommendation/preview/{{customerId}}",
            ),
            req(
                "Step 2 — Staff generate & save",
                "POST",
                f"{B}/ai-recommendation/generate/{{customerId}}/staff/{S}",
            ),
            req(
                "Step 3 — Latest recommendation",
                "GET",
                f"{B}/ai-recommendation/user/{{customerId}}/latest",
            ),
            req(
                "Step 4 — History",
                "GET",
                f"{B}/ai-recommendation/user/{{customerId}}/history",
            ),
        ],
    )
)

# --- 10 Loyalty 3 visits ---
def loyalty_visit(n, var):
    return folder(
        f"10.{n} — Loyalty visit {n} of 3",
        "Short balance session to trigger milestone coupon on 3rd end (if no AI free snack).",
        [
            req("Step 1 — Set times", "GET", f"{B}/device/availability", prerequest=SET_TIMES),
            req(
                "Step 2 — Book & charge balance",
                "POST",
                BOOK_URL_DEVICE_BALANCE,
                tests=[
                    "const j = pm.response.json();",
                    f"if (j.reservation) pm.collectionVariables.set('reservationLoyalty{n}', String(j.reservation.id));",
                ],
            ),
            req(
                "Step 3 — End session (rewards run here)",
                "PUT",
                f"{B}/reservation/{{reservationLoyalty{n}}}/end/staff/{S}",
                tests=[
                    "const j = pm.response.json();",
                    "if (j.rewardNotifications) console.log(JSON.stringify(j.rewardNotifications, null, 2));",
                ],
            ),
        ],
    )


items.append(
    folder(
        "10 — FLOW: Loyalty rewards (3 short visits)",
        "Run 10.1 → 10.2 → 10.3 in order. 3rd end may email 10% milestone coupon.",
        [loyalty_visit(1, "reservationLoyalty1"), loyalty_visit(2, "reservationLoyalty2"), loyalty_visit(3, "reservationLoyalty3")],
    )
)

# --- 11 Staff queries ---
items.append(
    folder(
        "11 — FLOW: Staff & catalog queries",
        "Read-only desk operations. Uses employee.id as staffUserId; adminId works too on staff routes.",
        [
            req("Step 1 — All customers (users table)", "GET", f"{B}/user/staff/{S}/get-users"),
            req("Step 2 — Desk lookup Saud", "GET", f"{B}/user/staff/{S}/desk-lookup/{{customerId}}"),
            req("Step 3 — All employees", "GET", f"{B}/employee/staff/{S}/get-employees"),
            req("Step 4 — List admins (admin auth)", "GET", f"{B}/admin/staff/{A}/get-admins"),
            req("Step 5 — On-shift staff", "GET", f"{B}/employee/staff/{S}/on-shift"),
            req("Step 6 — Device availability summary", "GET", f"{B}/device/availability/summary"),
            req("Step 7 — Room availability summary", "GET", f"{B}/room/availability/summary"),
            req("Step 8 — Active reservations", "GET", f"{B}/reservation/active"),
            req("Step 9 — Saud active reservations", "GET", f"{B}/reservation/active/user/{{customerId}}"),
            req("Step 10 — All reservations", "GET", f"{B}/reservation/staff/{S}/get-reservations"),
            req("Step 11 — Desk check (balance visit)", "GET", f"{B}/reservation/staff/{S}/desk-check/{{reservationBalanceId}}"),
            req("Step 12 — All coupons", "GET", f"{B}/coupon/staff/{S}/get-coupons"),
            req("Step 13 — All memberships", "GET", f"{B}/membership/staff/{S}/get-memberships"),
            req("Step 14 — All invoices", "GET", f"{B}/invoice/staff/{S}/get-invoices"),
        ],
    )
)

# --- 12 Verify ---
items.append(
    folder(
        "12 — VERIFY: Saud account summary",
        "Run after any flows to inspect final state.",
        [
            req("Step 1 — Wallet balance", "GET", f"{B}/user/{{customerId}}/balance"),
            req("Step 2 — Active membership", "GET", f"{B}/membership/active/user/{{customerId}}"),
            req("Step 3 — Payment history", "GET", f"{B}/payment/by-user/{{customerId}}"),
            req("Step 4 — Latest balance visit invoice", "GET", f"{B}/invoice/by-reservation/{{reservationBalanceId}}"),
        ],
    )
)

def write_outputs():
    payload = json.dumps(collection, indent=2, ensure_ascii=False)
    environment = {
        "id": "gg-all-flows-env",
        "name": "GG Gaming Lounge — All Flows (Local)",
        "values": [
            {"key": "baseUrl", "value": "http://localhost:8080", "enabled": True},
            {"key": "customerEmail", "value": "swwdswwd124@gmail.com", "enabled": True},
            {"key": "customerPhone", "value": "+966544110844", "enabled": True},
            {"key": "customerUsername", "value": "saud_shafie", "enabled": True},
            {"key": "customerPassword", "value": "Saud@Gaming2026", "enabled": True},
            {"key": "adminId", "value": "1", "enabled": True},
            {"key": "staffUserId", "value": "1", "enabled": True},
            {"key": "customerId", "value": "", "enabled": True},
        ],
        "_postman_variable_scope": "environment",
    }
    env_payload = json.dumps(environment, indent=2)
    for out in (OUT_REPO, OUT_DESKTOP):
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(payload, encoding="utf-8")
        print(f"Wrote {out}")
    for env in (ENV_REPO, ENV_DESKTOP):
        env.parent.mkdir(parents=True, exist_ok=True)
        env.write_text(env_payload, encoding="utf-8")
        print(f"Wrote {env}")


write_outputs()
