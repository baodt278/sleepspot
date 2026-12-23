#!/usr/bin/env python3
"""Checks assets/lang against the code and against each other, see docs/TRANSLATING.md. Run by check.sh."""
import pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "src/vn/local/sleepspot"
LANG = ROOT / "assets/lang"
BASE = "en"                 # as Lang.BASE
FULL = {"en", "vi"}         # these must have every text; others may lack some and show English there
DEFAULTS = ROOT / "assets/defaults"

def ids(file, pattern):
    """The words in the first place in the code, or in assets/defaults, that fits; there must be one."""
    text = (DEFAULTS / file if file.endswith(".properties") else SRC / file).read_text(encoding="utf-8")
    return [w for part in re.findall(pattern, text, flags=re.S | re.M) for w in re.findall(r"\w+", part)]

# Keys put together while the app runs, by how they start: {} is each of the words found there.
LIST = r"= listOf\((.*?)\)"
BUILT = {"theme": (["{}"], ids("themes.properties", r"^all=([^\n]*)")),
         "ringback": (["{}"], ["match_the_app"] + ids("themes.properties", r"^ringbacks=([^\n]*)")),
         "sound": (["{}"], ids("lists.properties", r"^sounds=([^\n]*)")),
         "hello": (["{}", "{}_note"], ids("lists.properties", r"^greetings=([^\n]*)")),
         "motion": (["{}"], ids("ui/widget/Motion.kt", "IDS " + LIST)),
         "cover": (["{}"], ids("ui/widget/Cover.kt", "IDS " + LIST)),
         "clock": (["{}"], ids("ui/widget/ClockFace.kt", "NAMES " + LIST)),
         "press": (["{}"], ids("ui/widget/Press.kt", r"names\(\): List<String> " + LIST)),
         "picker": (["style_{}"], ids("ui/widget/TimeInput.kt", r"names\(\): List<String> " + LIST)),
         "stop": (["{}", "{}_note"], ids("ui/widget/StopView.kt", "WAYS " + LIST)),
         "sky": (["{}"], ids("core/Weather.kt", "SKIES " + LIST)),
         "advice": (["{}"], ids("core/Weather.kt", "ADVICE " + LIST)),
         "settings": (["{}", "{}_why"], ids("ui/SettingsTab.kt", r'PermissionRow\(R\.drawable\.\w+, "(\w+)"')),
         "welcome": (["{}_why"], ids("ui/Welcome.kt", r'Question\([^"]*"welcome\.(\w+)"'))}
HEAD = {"language", "hello"}      # a language about itself, read by data/Languages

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

all_ = {f.stem: read(f) for f in sorted(LANG.glob("*.properties"))}
base = all_[BASE]
groups = {k.partition(".")[0] for k in base}

used = {}
for f in sorted(SRC.rglob("*.kt")):
    code = re.sub(r"/\*.*?\*/", lambda m: "\n" * m[0].count("\n"), f.read_text(encoding="utf-8"), flags=re.S)
    for n, line in enumerate(code.split("\n"), 1):
        line = re.sub(r'("(?:\\.|[^"\\])*")|//.*', lambda m: m[1] or "", line)
        line = re.sub(r'(Defaults\.\w+\()"[^"]*"', r"\1", line)        # names in assets/defaults look like keys
        for s in re.findall(r'"((?:\\.|[^"\\])*)"', line):
            if re.search(r"[À-ÖØ-öø-ỹ]", s) and not s.startswith("(?"):     # a pattern is looked for, not shown
                errors.append(f"{f.name}:{n}: put this text in assets/lang: {s[:40]}")
            group = s.partition(".")[0]
            # Any key in quotes counts, as many go through a variable first. Names of files look alike.
            if re.fullmatch(r"[a-z]+\.\w+", s) and group in groups and not re.search(r"\.(apk|part|txt)$", s):
                used.setdefault(s, f"{f.name}:{n}")
            elif group in groups and re.match(r"[a-z]+\.(\w*\$|$)", s):
                if group not in BUILT:
                    errors.append(f"{f.name}:{n}: tell BUILT in {pathlib.Path(__file__).name} what \"{s}\" can become")
                    continue
                forms, words = BUILT[group]
                for i in words:
                    for form in forms:
                        used.setdefault(f"{group}.{form.format(i)}", f"{f.name}:{n}")
used.update({f"welcome.{BUILT['welcome'][0][0].format(i)}": "Welcome.kt" for i in BUILT["welcome"][1]})
for group, (_, words) in BUILT.items():
    if not words:
        errors.append(f"{pathlib.Path(__file__).name}: no words found for {group}, its pattern must fit the code")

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
