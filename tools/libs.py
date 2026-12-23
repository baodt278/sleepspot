#!/usr/bin/env python3
"""The libraries the app is built with. tools/libs.lock names each file with its exact version and SHA-256.

libs.py          downloads what is missing into sdk/libs (from Google and Maven Central), checks and unpacks it:
                 jars/ to compile against, res/ with a folder for each library that has resources, rules/ for R8,
                 lib/ with code for each kind of chip, as it goes into the app
libs.py resolve  after a version in ROOTS was changed: works out everything they need and writes a new libs.lock"""
import concurrent.futures as cf, hashlib, pathlib, re, shutil, sys, urllib.error, urllib.request, zipfile, xml.etree.ElementTree as ET

ROOTS = ["androidx.compose.foundation:foundation:1.13.1", "androidx.compose.ui:ui:1.13.1", "androidx.activity:activity-compose:1.13.1"]
# Comes with the compiler, is empty nowadays, or is there twice
SKIP = re.compile(r"org\.jetbrains\.kotlin:|org\.jetbrains:annotations|com\.google\.guava:listenablefuture|androidx\.compose\.runtime:runtime-annotation-jvm")
HERE = pathlib.Path(__file__).resolve().parent
LOCK, DIR = HERE / "libs.lock", HERE.parent / "sdk/libs"

def get(url, tries=3):
    for left in range(tries, 0, -1):
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "libs.py"}), timeout=60).read()
        except urllib.error.HTTPError:
            raise
        except OSError:
            if left == 1: raise

def url(g, a, v, ext):
    host = "https://dl.google.com/dl/android/maven2/" if g.startswith("androidx.") else "https://repo1.maven.org/maven2/"
    return f"{host}{g.replace('.', '/')}/{a}/{v}/{a}-{v}.{ext}"

def number(v): return [int(x) for x in re.findall(r"\d+", v)]

def describe(lib):
    """Its kind, and what it needs."""
    text = re.sub(r'\s(xmlns|xsi:\w+)(:\w+)?="[^"]+"', "", get(url(*lib, "pom")).decode())
    root = ET.fromstring(text)
    needs = [(d.findtext("groupId"), d.findtext("artifactId"), d.findtext("version").strip("[]")) for d in root.findall("./dependencies/dependency")
             if d.findtext("scope") in ("compile", "runtime") and d.findtext("version")]
    return "aar" if root.findtext("packaging") == "aar" else "jar", [n for n in needs if not SKIP.match(":".join(n))]

def resolve():
    want, seen = {}, {}
    todo = [tuple(r.split(":")) for r in ROOTS]
    with cf.ThreadPoolExecutor(16) as ex:
        while todo:
            for g, a, v in todo:
                want[g, a] = max(want.get((g, a), "0"), v, key=number)
            now = [(*k, v) for k, v in want.items() if (*k, v) not in seen]
            seen.update(zip(now, ex.map(describe, now)))
            todo = [n for lib in now for n in seen[lib][1] if number(n[2]) > number(want.get(n[:2], "0"))]
            if not todo:             # parts of one family belong together: all take the newest version of it that exists
                newest = {}
                for (g, _), v in want.items():
                    newest[g] = max(newest.get(g, "0"), v, key=number)
                def older(k):
                    if want[k] == newest[k[0]]: return None
                    try: describe((*k, newest[k[0]])); return (*k, newest[k[0]])
                    except urllib.error.HTTPError: return None
                todo = [x for x in ex.map(older, list(want)) if x]
        # only what is still wanted, seen from the roots with the final versions
        keep, queue = {}, [tuple(r.split(":"))[:2] for r in ROOTS]
        while queue:
            k = queue.pop()
            if k in keep: continue
            keep[k] = want[k]
            queue += [n[:2] for n in seen[(*k, want[k])][1]]
        def lock(k):
            ext = seen[(*k, keep[k])][0]
            data = get(url(*k, keep[k], ext))
            sha1 = get(url(*k, keep[k], ext) + ".sha1").decode().split()[0]
            if hashlib.sha1(data).hexdigest() != sha1: sys.exit(f"{k}: does not match the checksum of its server")
            return f"{k[0]}:{k[1]}:{keep[k]}.{ext} {hashlib.sha256(data).hexdigest()}\n"
        LOCK.write_text("".join(sorted(ex.map(lock, keep))))

def fetch(line):
    name, sha = line.split()
    g, a, rest = name.split(":")
    v, ext = rest.rsplit(".", 1)
    to = DIR / f"{g}.{a}-{v}.{ext}"
    if not to.exists() or hashlib.sha256(to.read_bytes()).hexdigest() != sha:
        data = get(url(g, a, v, ext))
        if hashlib.sha256(data).hexdigest() != sha: sys.exit(f"{name}: not the file that was locked")
        to.write_bytes(data)
    return to

if sys.argv[1:] == ["resolve"]:
    resolve()
DIR.mkdir(parents=True, exist_ok=True)
with cf.ThreadPoolExecutor(8) as ex:
    files = list(ex.map(fetch, LOCK.read_text().splitlines()))
for f in DIR.glob("*.?ar"):
    if f not in files: f.unlink()                    # an older version

done, want = DIR / "unpacked", LOCK.read_text() + str(pathlib.Path(__file__).stat().st_size)
if not done.exists() or done.read_text() != want:
    for d in ("jars", "res", "rules", "lib"):
        shutil.rmtree(DIR / d, ignore_errors=True)
        (DIR / d).mkdir()
    packages = []
    for f in files:
        if f.suffix == ".jar":
            shutil.copy(f, DIR / "jars")
            continue
        with zipfile.ZipFile(f) as z:
            for n in z.namelist():
                if n == "classes.jar":
                    (DIR / "jars" / f"{f.stem}.jar").write_bytes(z.read(n))
                elif n == "proguard.txt":
                    (DIR / "rules" / f"{f.stem}.pro").write_bytes(z.read(n))
                elif re.match(r"(res|jni)/.*[^/]$", n):
                    to = DIR / "res" / f.stem / n[4:] if n[:3] == "res" else DIR / "lib" / n[4:]
                    to.parent.mkdir(parents=True, exist_ok=True)
                    to.write_bytes(z.read(n))
            if (DIR / "res" / f.stem).exists():      # the name under which its code looks for its resources
                packages.append(re.search(r'package="([^"]+)"', z.read("AndroidManifest.xml").decode())[1])
    (DIR / "packages").write_text(":".join(packages))
    done.write_text(want)
print(f"{len(files)} libraries, {sum(f.stat().st_size for f in files) / 1e6:.1f} MB")
