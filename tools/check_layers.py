#!/usr/bin/env python3
"""Checks the rules of docs/ARCHITECTURE.md: which layer may use which, and the names Android knows. Run by check.sh."""
import pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "src/vn/local/sleepspot"
APP = "vn.local.sleepspot"
# Each layer may use itself and the layers named here. "" is the top package with the parts Android knows by name.
ALLOWED = {
    "core": [],
    "data": ["core"],
    "spotify": ["core", "data"],
    "weather": ["core", "data"],
    "alarm": ["core", "data", "spotify", "weather"],
    "update": ["core", "data"],
    "ui.widget": ["core", "data"],
    "ui": ["core", "data", "spotify", "alarm", "update", "weather", "ui.widget"],
    "": ["core", "data", "spotify", "alarm", "update", "weather", "ui.widget", "ui"],
}
# Android ties permissions, pending alarms and the home screen icon to these. Add to the list, never take away.
PARTS = {"MainActivity", "RingActivity", "AlarmService", "MediaAccess", "PrepareReceiver", "BootReceiver", "UpdateJob", "ApkProvider", "ReportProvider", "TestReceiver"}

errors = []
for f in sorted(SRC.rglob("*.java")):
    layer = ".".join(f.relative_to(SRC).parts[:-1])
    where = f.relative_to(ROOT)
    if layer not in ALLOWED:
        errors.append(f"{where}: unknown layer '{layer}'")
        continue
    code = re.sub(r'"(?:\\.|[^"\\])*"|//[^\n]*|/\*.*?\*/', lambda m: '""' if m[0][0] == '"' else " ", f.read_text(), flags=re.S)
    code = re.sub(r"^package .*$", "", code, count=1, flags=re.M)
    for used in set(re.findall(re.escape(APP) + r"((?:\.[a-z]+)*)\.(\*|[A-Z]\w*)", code)):
        target = used[0].lstrip(".")
        if used[1] != "R" and target != layer and target not in ALLOWED[layer]:
            errors.append(f"{where}: {layer or 'top'} may not use {target or 'top'}.{used[1]}")
    if layer == "core" and re.search(r"\bandroidx?\.", code):
        errors.append(f"{where}: core must stay plain Java")
    if "getSharedPreferences" in code and f.name != "Prefs.java":
        errors.append(f"{where}: settings are read and written through Prefs")

manifest = (ROOT / "AndroidManifest.xml").read_text()
named = set(re.findall(r'<(?:activity|service|receiver|provider) android:name="\.(\w+)"', manifest))
for n in sorted(PARTS - named):
    errors.append(f"AndroidManifest.xml: {n} is missing, updates would break")
for n in sorted(named - PARTS):
    errors.append(f"AndroidManifest.xml: {n} is new, add it to PARTS in {pathlib.Path(__file__).name}")
if 'targetSdkVersion="28"' not in manifest:
    errors.append("AndroidManifest.xml: targetSdkVersion must stay 28, or Wi-Fi cannot be turned on")

print("\n".join(errors) if errors else "layers ok")
sys.exit(bool(errors))
