#!/usr/bin/env python3
"""Checks assets/lang against the code and against each other, see docs/TRANSLATING.md. Run by check.sh."""
import pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "src/vn/local/sleepspot"
LANG = ROOT / "assets/lang"
BASE = "en"                 # as Lang.BASE
FULL = {"en", "vi"}         # these must have every text; others may lack some and show English there
# Keys put together while the app runs: the start of the key, and where the rest comes from.
BUILT = {"theme.": ("ui/widget/Theme.java", r'new Theme\("(\w+)"'), "sound.": ("ui/widget/Clicks.java", r'BUILT_IN = \{(.*?)\}'),
         "hello.": ("core/Greeting.java", r'IDS = \{(.*?)\}'), "motion.": ("ui/widget/Motion.java", r'IDS = \{(.*?)\}'),
         "cover.": ("ui/widget/Cover.java", r'IDS = \{(.*?)\}'),
         "sky.": ("core/Weather.java", r'SKIES = \{(.*?)\}'), "advice.": ("core/Weather.java", r'ADVICE = \{(.*?)\}')}
HEAD = {"language", "hello"}      # a language about itself, read by data/Languages
# Names of playlists are data, not texts.
NOT_TEXT = {"Playlists.java"}

errors, notes = [], []

def read(f):
    out = {}
    for n, line in enumerate(f.read_text(encoding="utf-8").split("\n"), 1):
        if not line.strip() or line.startswith("#"):
            continue
        key, eq, value = line.partition("=")
        if not eq or not re.fullmatch(r"language|hello|[a-z]+\.\w+(\.one)?", key):
            errors.append(f"{f.name}:{n}: not key=text: {line[:40]}")
        elif key in out:
            errors.append(f"{f.name}:{n}: {key} is there twice")
        elif not value.strip():
            errors.append(f"{f.name}:{n}: {key} is empty")
        elif re.search(r"\\(?!n)", value):
            errors.append(f"{f.name}:{n}: {key}: only \\n may follow a backslash")
        out[key] = value
    return out

used = {}
for f in sorted(SRC.rglob("*.java")):
    code = re.sub(r"/\*.*?\*/", lambda m: "\n" * m[0].count("\n"), f.read_text(encoding="utf-8"), flags=re.S)
    for n, line in enumerate(code.split("\n"), 1):
        line = re.sub(r'("(?:\\.|[^"\\])*")|//.*', lambda m: m[1] or "", line)
        for key in re.findall(r'\btr\("([^"]*)"', line):
            used.setdefault(key, f"{f.name}:{n}")
        if f.name not in NOT_TEXT:
            for s in re.findall(r'"((?:\\.|[^"\\])*)"', line):
                if re.search(r"[À-ÖØ-öø-ỹ]", s) and not s.startswith("(?"):     # a pattern is looked for, not shown
                    errors.append(f"{f.name}:{n}: put this text in assets/lang: {s[:40]}")

for start, (name, pattern) in BUILT.items():
    if used.pop(start, None):
        found = re.findall(pattern, (SRC / name).read_text(encoding="utf-8"), flags=re.S)
        for i in re.findall(r"\w+", " ".join(found)):
            used[start + i] = name
            if start == "hello.":
                used[start + i + "_note"] = name

all_ = {f.stem: read(f) for f in sorted(LANG.glob("*.properties"))}
base = all_[BASE]
for key, where in used.items():
    if key not in base:
        errors.append(f"{where}: {key} is not in {BASE}.properties")
for key in base:
    if key not in HEAD and key.removesuffix(".one") not in used:
        errors.append(f"{BASE}.properties: {key} is not used")
marks = lambda s: set(re.findall(r"\{\d\}", s))
for id_, texts in all_.items():
    if not re.fullmatch(r"[a-z]{2,3}(-[A-Z]{2}|-[A-Z][a-z]{3})?", id_):
        errors.append(f"{id_}.properties: the name must be a language code such as fr or pt-BR")
    for h in sorted(HEAD - set(texts)):
        errors.append(f"{id_}.properties: {h}= is missing, it is shown where the language is chosen")
    missing = [k for k in base if k not in texts and not k.endswith(".one")]
    (errors if id_ in FULL else notes).extend([f"{id_}.properties: {len(missing)} texts missing: {', '.join(missing[:5])}{'…' if len(missing) > 5 else ''}"] if missing else [])
    for key, text in texts.items():
        plain = key.removesuffix(".one")
        if plain not in base:
            errors.append(f"{id_}.properties: {key} is unknown")
        elif marks(text) != marks(base[plain]) and not (key != plain and marks(text) <= marks(base[plain])):
            errors.append(f"{id_}.properties: {key} must have the same {{0}}, {{1}}… as in {BASE}")

print("\n".join(notes + errors) if errors else "\n".join(notes + [f"languages ok: {', '.join(all_)} ({len(base) - len(HEAD)} texts)"]))
sys.exit(bool(errors))
