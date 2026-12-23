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
for f in sorted(SRC.rglob("*.kt")):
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
        errors.append(f"{where}: core must stay plain Kotlin, without Android")
    if "getSharedPreferences" in code and f.name != "Prefs.kt":
        errors.append(f"{where}: settings are read and written through Prefs")

for f in sorted([*(ROOT / "src").rglob("*.java"), *(ROOT / "test").rglob("*.java")]):
    errors.append(f"{f.relative_to(ROOT)}: the app is written in Kotlin")

# What the app starts with stands in assets/defaults, so that it can be changed without touching code.
for f in sorted(SRC.rglob("*.kt")):
    for n, line in enumerate(f.read_text().split("\n"), 1):
        if "spotify:playlist:" in line and f.name not in ("Defaults.kt", "SpotifyLink.kt") or re.search(r"37i9dQZ\w{10}", line):
            errors.append(f"{f.relative_to(ROOT)}:{n}: playlists belong in assets/defaults/playlists.properties")
prefs = (SRC / "data/Prefs.kt").read_text()
kept = set(re.findall(r'= (?:flag|int|long|text)\("(\w+)"\)', prefs))
given = set(re.findall(r"^(\w+)=", (ROOT / "assets/defaults/settings.properties").read_text(), flags=re.M))
for n in sorted(kept ^ given):
    errors.append(f"assets/defaults/settings.properties: {n} is {'missing' if n in kept else 'not a setting in Prefs'}")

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
