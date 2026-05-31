#!/usr/bin/env python3
import json
import re
from pathlib import Path

# Only fix single-brace placeholders; leave existing {{var}} unchanged.
_VAR_BRACE = re.compile(r"(?<!\{)\{([a-zA-Z0-9_]+)\}(?!\})")

ROOT = Path(__file__).resolve().parent.parent


def _first_existing(*paths):
    for p in paths:
        if p.exists():
            return p
    return paths[0]


COL = _first_existing(
    ROOT / "postman" / "GamingLounge-All-Flows.postman_collection.json",
    Path(r"C:\Users\swwds\Desktop\GamingLounge-All-Flows.postman_collection.json"),
)
ENV = _first_existing(
    ROOT / "postman" / "GamingLounge-All-Flows.postman_environment.json",
    Path(r"C:\Users\swwds\Desktop\GamingLounge-All-Flows.postman_environment.json"),
)

# Fix single-brace Postman vars in URLs (not JSON body fields)
VARS = [
    "adminId", "customerId", "deviceId", "roomId", "staffUserId",
    "reservationBalanceId", "reservationCashId", "reservationRoomId",
    "reservationCancelId", "reservationCouponId",
    "reservationLoyalty1", "reservationLoyalty2", "reservationLoyalty3", "reservationLoyalty4",
    "couponCode", "couponCodeDesk", "snackVoucherCode",
]

def fix_url(url: str) -> str:
    if not isinstance(url, str):
        return url

    def repl(match: re.Match) -> str:
        name = match.group(1)
        if name in VARS:
            return "{{" + name + "}}"
        return match.group(0)

    return _VAR_BRACE.sub(repl, url)


def walk_items(items):
    for item in items:
        if "item" in item:
            walk_items(item["item"])
        req = item.get("request")
        if req and "url" in req:
            req["url"] = fix_url(req["url"])


LOYALTY_VISIT_4 = {
    "name": "10.4 — Loyalty visit 4 (free snack award)",
    "description": "After 3 visits you have 30 loyalty points. This end may award a free snack voucher on the invoice.",
    "item": [
        {
            "name": "Step 1 — Set times",
            "request": {"method": "GET", "url": "{{baseUrl}}/api/v1/device/availability"},
            "event": [{
                "listen": "prerequest",
                "script": {
                    "type": "text/javascript",
                    "exec": [
                        "const pad = n => String(n).padStart(2, '0');",
                        "const fmt = d => d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate())+'T'+pad(d.getHours())+':'+pad(d.getMinutes())+':'+pad(d.getSeconds());",
                        "const now = new Date();",
                        "pm.collectionVariables.set('startTime', fmt(new Date(now.getTime()-3600000)));",
                        "pm.collectionVariables.set('endTime', fmt(new Date(now.getTime()+7200000)));",
                    ],
                },
            }],
        },
        {
            "name": "Step 2 — Book & charge balance",
            "request": {
                "method": "POST",
                "url": (
                    "{{baseUrl}}/api/v1/reservation/user/{{customerId}}/device/{{deviceId}}"
                    "?startTime={{startTime}}&endTime={{endTime}}&paymentMethod=BALANCE_CREDIT"
                ),
            },
            "event": [{
                "listen": "test",
                "script": {
                    "type": "text/javascript",
                    "exec": [
                        "const j = pm.response.json();",
                        "if (j.reservation) pm.collectionVariables.set('reservationLoyalty4', String(j.reservation.id));",
                    ],
                },
            }],
        },
        {
            "name": "Step 3 — End session (free snack may appear on invoice)",
            "request": {
                "method": "PUT",
                "url": "{{baseUrl}}/api/v1/reservation/{{reservationLoyalty4}}/end/staff/{{staffUserId}}",
            },
            "event": [{
                "listen": "test",
                "script": {
                    "type": "text/javascript",
                    "exec": [
                        "const j = pm.response.json();",
                        "const rn = j.rewardNotifications || {};",
                        "if (rn.snackVoucherCode) {",
                        "  pm.collectionVariables.set('snackVoucherCode', rn.snackVoucherCode);",
                        "  console.log('snackVoucherCode saved:', rn.snackVoucherCode);",
                        "}",
                        "if (j.invoice && j.invoice.awardCouponCode) {",
                        "  pm.collectionVariables.set('snackVoucherCode', j.invoice.awardCouponCode);",
                        "}",
                        "console.log(JSON.stringify(rn, null, 2));",
                    ],
                },
            }],
        },
    ],
}

SNACK_REDEEM_FOLDER = {
    "name": "10b — FLOW: Redeem free snack voucher (counter)",
    "description": "Run after folder 10.4 when a *-SNACK-* code was saved. Staff redeems at snack counter — not on session billing.",
    "item": [
        {
            "name": "Step 1 — Lookup snack voucher",
            "request": {
                "method": "GET",
                "url": "{{baseUrl}}/api/v1/coupon/staff/{{staffUserId}}/lookup/{{snackVoucherCode}}",
            },
        },
        {
            "name": "Step 2 — Redeem snack at counter",
            "request": {
                "method": "PUT",
                "url": "{{baseUrl}}/api/v1/coupon/staff/{{staffUserId}}/redeem-snack/{{snackVoucherCode}}",
            },
            "event": [{
                "listen": "test",
                "script": {
                    "type": "text/javascript",
                    "exec": [
                        "const j = pm.response.json();",
                        "pm.test('Snack voucher USED', () => pm.expect(j.coupon.status).to.eql('USED'));",
                    ],
                },
            }],
        },
    ],
}


def main():
    col = json.loads(COL.read_text(encoding="utf-8"))
    walk_items(col["item"])

    keys = {v["key"] for v in col["variable"]}
    for k, val in [
        ("reservationLoyalty4", ""),
        ("snackVoucherCode", ""),
    ]:
        if k not in keys:
            col["variable"].append({"key": k, "value": val})

    # Update folder 10 description
    for i, folder in enumerate(col["item"]):
        if folder["name"].startswith("10 — FLOW: Loyalty"):
            folder["description"] = (
                "Run 10.1 → 10.2 → 10.3 → 10.4, then folder 10b. "
                "Visit 3 = milestone coupon email. Visit 4 = possible free snack voucher."
            )
            if not any(x.get("name", "").startswith("10.4") for x in folder["item"]):
                folder["item"].append(LOYALTY_VISIT_4)
            break

    # Insert 10b after folder 10
    if not any(f.get("name", "").startswith("10b —") for f in col["item"]):
        insert_at = next(
            (i + 1 for i, f in enumerate(col["item"]) if f["name"].startswith("10 — FLOW: Loyalty")),
            len(col["item"]),
        )
        col["item"].insert(insert_at, SNACK_REDEEM_FOLDER)

    # Add redeem-snack to folder 8 after apply coupon
    for folder in col["item"]:
        if folder["name"].startswith("8 — FLOW: Staff coupon"):
            names = [x["name"] for x in folder["item"]]
            if not any("redeem-snack" in x.get("request", {}).get("url", "") for x in folder["item"]):
                pass  # snack is separate folder
            break

    # Folder 12: add snack lookup step
    for folder in col["item"]:
        if folder["name"].startswith("12 — VERIFY"):
            if not any("snack" in x["name"].lower() for x in folder["item"]):
                folder["item"].append({
                    "name": "Step 5 — Lookup snack voucher (if any)",
                    "request": {
                        "method": "GET",
                        "url": "{{baseUrl}}/api/v1/coupon/staff/{{staffUserId}}/lookup/{{snackVoucherCode}}",
                    },
                })

    # Update collection info
    col["info"]["description"] = (
        col["info"].get("description", "")
        + "\n\n**Coupon endpoints:**\n"
        "- Session discount: `PUT .../redeem/{code}/reservation/{id}` (before end)\n"
        "- Free snack at counter: `PUT .../redeem-snack/{code}` (folder 10b)"
    )

    COL.write_text(json.dumps(col, indent=2, ensure_ascii=False), encoding="utf-8")

    env = json.loads(ENV.read_text(encoding="utf-8"))
    env_keys = {v["key"] for v in env["values"]}
    for entry in [
        {"key": "snackVoucherCode", "value": "", "enabled": True},
        {"key": "reservationLoyalty4", "value": "", "enabled": True},
        {"key": "couponCode", "value": "SAUD-VISIT-20", "enabled": True},
        {"key": "couponCodeDesk", "value": "SAUD-DESK-15", "enabled": True},
        {"key": "reservationBalanceId", "value": "", "enabled": True},
        {"key": "deviceId", "value": "1", "enabled": True},
        {"key": "roomId", "value": "1", "enabled": True},
        {"key": "adminId", "value": "1", "enabled": True},
    ]:
        if entry["key"] not in env_keys:
            env["values"].append(entry)
    ENV.write_text(json.dumps(env, indent=2, ensure_ascii=False), encoding="utf-8")
    print("Patched", COL)
    print("Patched", ENV)


if __name__ == "__main__":
    main()
