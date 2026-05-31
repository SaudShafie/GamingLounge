from pathlib import Path
import json

ROOT = Path(__file__).resolve().parent.parent
p = ROOT / "postman" / "GamingLounge-All-Flows.postman_collection.json"
if not p.exists():
    p = Path(r"C:\Users\swwds\Desktop\GamingLounge-All-Flows.postman_collection.json")
col = json.loads(p.read_text(encoding="utf-8"))

PREREQ = {
    "reservationBalanceId": "Run folder 3 step 2 (POST /reservation/user/.../device/...) first.",
    "reservationCashId": "Run folder 4 step 2 (POST /reservation/user/.../device/... cash) first.",
    "reservationRoomId": "Run folder 5 step 2 first.",
    "reservationCouponId": "Run folder 8 step 4 first.",
    "reservationLoyalty1": "Run folder 10.1 step 2 first.",
    "reservationLoyalty2": "Run folder 10.2 step 2 first.",
    "reservationLoyalty3": "Run folder 10.3 step 2 first.",
    "reservationLoyalty4": "Run folder 10.4 step 2 first.",
}


def prereq_for(var, hint):
    return [
        f"const id = pm.collectionVariables.get('{var}');",
        "if (!id) {",
        f"  throw new Error('{var} is empty. {hint}');",
        "}",
    ]


def walk(items):
    for item in items:
        if "item" in item:
            walk(item["item"])
            continue
        req = item.get("request")
        if not req or req.get("method") != "PUT":
            continue
        url = req.get("url", "")
        if "/end/staff/" not in url:
            continue
        for var, hint in PREREQ.items():
            if "{{" + var + "}}" in url:
                item["event"] = [e for e in item.get("event", []) if e.get("listen") != "prerequest"]
                item.setdefault("event", []).insert(
                    0,
                    {
                        "listen": "prerequest",
                        "script": {"type": "text/javascript", "exec": prereq_for(var, hint)},
                    },
                )
                break


walk(col["item"])
p.write_text(json.dumps(col, indent=2, ensure_ascii=False), encoding="utf-8")
print("done")
