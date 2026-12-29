#!/usr/bin/env python3
"""Resolve + download Android library deps (AAR/JAR) from Google Maven + Maven Central.

Usage: python3 resolve-deps.py <out-dir>
Reads the hard-coded root list (mirrors app/build.gradle.kts), walks POMs
recursively (compile scope only), downloads each artifact once, and writes
manifest.json (group:name:version -> file) plus a flat list of files.
Only stdlib is used. No secrets involved.
"""
import os, re, sys, urllib.request, xml.etree.ElementTree as ET

GOOGLE = "https://maven.google.com/"
CENTRAL = "https://repo1.maven.org/maven2/"
ROOTS = [
    ("androidx.core", "core-ktx", "1.12.0"),
    ("androidx.appcompat", "appcompat", "1.6.1"),
    ("com.google.android.material", "material", "1.11.0"),
    ("androidx.constraintlayout", "constraintlayout", "2.1.4"),
    ("androidx.recyclerview", "recyclerview", "1.3.2"),
    ("androidx.work", "work-runtime-ktx", "2.9.0"),
    ("androidx.lifecycle", "lifecycle-runtime-ktx", "2.7.0"),
]

def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()

def try_fetch(path):
    for base in (GOOGLE, CENTRAL):
        try:
            return fetch(base + path), base
        except Exception:
            continue
    return None, None

def gpath(g, a, v, ext):
    return f"{g.replace('.', '/')}/{a}/{v}/{a}-{v}.{ext}"

NS = "{http://maven.apache.org/POM/4.0.0}"

def parse_pom(data):
    root = ET.fromstring(data)
    props = {}
    for p in root.findall(f"{NS}properties/*"):
        props[p.tag.replace(NS, "")] = p.text or ""
    parent = root.find(f"{NS}parent")
    if parent is not None:
        pg = parent.findtext(f"{NS}groupId")
        pa = parent.findtext(f"{NS}artifactId")
        pv = parent.findtext(f"{NS}version")
        if pg and pa and pv:
            pdata, _ = try_fetch(gpath(pg, pa, pv, "pom"))
            if pdata:
                pprops, _ = parse_pom(pdata)
                props = {**pprops, **props}
    deps = []
    for d in root.findall(f"{NS}dependencies/{NS}dependency"):
        scope = d.findtext(f"{NS}scope") or "compile"
        opt = d.findtext(f"{NS}optional") == "true"
        if scope not in ("compile", "runtime") or opt:
            continue
        g = d.findtext(f"{NS}groupId")
        a = d.findtext(f"{NS}artifactId")
        v = d.findtext(f"{NS}version")
        t = d.findtext(f"{NS}type") or "jar"
        if not (g and a and v):
            continue
        for k, val in list(props.items()):
            v = v.replace("${" + k + "}", val)
        v = re.sub(r"\$\{[^}]+\}", "", v)
        # Maven version ranges: [1.6.1] means exactly 1.6.1; [1.0,2.0) -> lower bound
        m = re.match(r"\[([^,\]]+)", v)
        if m:
            v = m.group(1)
        if not v:
            continue
        deps.append((g, a, v, t))
    return props, deps

def verkey(v):
    """Comparable key for Maven versions: numeric segments, then suffix.
    A plain release (1.1.0) sorts above its pre-releases (1.1.0-beta01)."""
    base, _, suffix = v.partition("-")
    nums = tuple(int(x) if x.isdigit() else 0 for x in base.split("."))
    return (nums, 0 if suffix else 1, suffix)


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    extracted = os.path.join(os.path.dirname(out.rstrip("/")), "build-deps-extracted")
    seen = {}
    queue = [(g, a, v, "aar") for g, a, v in ROOTS]
    order = {}
    while queue:
        g, a, v, t = queue.pop(0)
        key = (g, a)
        if key in seen:
            if verkey(v) <= verkey(seen[key]):
                continue
            # upgrade: drop the older artifact and its extraction
            old = seen[key]
            print(f"UPGRADE {g}:{a} {old} -> {v}")
            for ext in ("aar", "jar"):
                p = os.path.join(out, f"{a}-{old}.{ext}")
                if os.path.exists(p):
                    os.remove(p)
            import shutil
            d = os.path.join(extracted, f"{a}-{old}")
            if os.path.isdir(d):
                shutil.rmtree(d)
            order.pop(key, None)
        seen[key] = v
        # Android POMs usually omit <type> (defaults to jar) even for AARs,
        # so always try the .aar first and fall back to .jar.
        data, base, ext, fn, fpath = None, None, None, None, None
        for cand in ("aar", "jar"):
            fn = f"{a}-{v}.{cand}"
            fpath = os.path.join(out, fn)
            if os.path.exists(fpath):
                data, base, ext = b"cached", "local", cand
                break
            data, base = try_fetch(gpath(g, a, v, cand))
            if data is not None:
                ext = cand
                break
        if data is None:
            print(f"WARN: could not fetch {g}:{a}:{v}")
            continue
        fn = f"{a}-{v}.{ext}"
        fpath = os.path.join(out, fn)
        if not os.path.exists(fpath):
            open(fpath, "wb").write(data)
        order[key] = (g, a, v, fn, base)
        print(f"OK {g}:{a}:{v} ({ext}, {len(data)//1024} KB) from {base}")
        pom, _ = try_fetch(gpath(g, a, v, "pom"))
        if pom:
            _, deps = parse_pom(pom)
            for dg, da, dv, dt in deps:
                queue.append((dg, da, dv, dt))
    import json
    order_list = list(order.values())
    json.dump(order_list, open(os.path.join(out, "manifest.json"), "w"), indent=1)
    # self-cleaning: drop stale files/extractions from earlier runs
    keep = {fn for _, _, _, fn, _ in order_list}
    for f in os.listdir(out):
        if f != "manifest.json" and f not in keep and os.path.isfile(os.path.join(out, f)):
            os.remove(os.path.join(out, f))
            print(f"REMOVED stale {f}")
    import shutil
    keep_dirs = {fn.rsplit(".", 1)[0] for _, _, _, fn, _ in order_list}
    if os.path.isdir(extracted):
        for d in os.listdir(extracted):
            if d not in keep_dirs:
                shutil.rmtree(os.path.join(extracted, d))
                print(f"REMOVED stale dir {d}")
    print(f"TOTAL {len(order_list)} artifacts in {out}")

if __name__ == "__main__":
    main()
