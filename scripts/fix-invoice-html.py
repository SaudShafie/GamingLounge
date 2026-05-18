from pathlib import Path

p = Path(r"c:\Users\swwds\IdeaProjects\GamingLounge\src\main\resources\templates\invoice.html")
d = "motion"
d = "div"
text = p.read_text(encoding="utf-8")
marker = f"    </{d}>\n\n        <{d} class=\"section-title\">Reservation</{d}>"
replacement = (
    f"    </{d}>\n\n"
    f"    <{d} class=\"billing-section\">\n"
    f"        <{d} class=\"section-title\">Reservation</{d}>"
)
if marker not in text:
    raise SystemExit("marker not found")
p.write_text(text.replace(marker, replacement, 1), encoding="utf-8")
print("invoice.html fixed")
