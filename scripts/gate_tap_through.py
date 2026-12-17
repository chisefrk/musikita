#!/usr/bin/env python3
"""Tap through Musikita onboarding on an emulator and screenshot each stage.

Reads uiautomator dumps, taps clickable nodes by visible text/content-desc,
and saves a screenshot after every tap. Best-effort: any failure is logged
and the script moves on so partial evidence still uploads.
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.chisefrk.musikita"

# Buttons that advance onboarding, in priority order (EN + ID).
ADVANCE = [
    "mulai penyiapan", "begin setup", "get started", "start listening",
    "continue", "next", "finish setup", "finish", "done", "skip", "begin",
    "mulai", "lanjut", "lanjutkan", "berikutnya", "selesai", "lewati",
    "ya", "tidak", "yes", "no", "ok",
]
# Permission dialogs: decline is enough to proceed.
PERMISSION = ["don't allow", "dont allow", "deny", "jangan izinkan", "tolak", "allow", "izinkan"]
SETTINGS = ["settings", "pengaturan"]
APPEARANCE = ["appearance", "tampilan", "theme", "tema"]


def sh(*args, timeout=60):
    return subprocess.run(args, capture_output=True, text=True, timeout=timeout)


def dump():
    sh("adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml")
    out = sh("adb", "pull", "/sdcard/ui.xml", "/tmp/ui.xml")
    if out.returncode != 0:
        return None
    try:
        return ET.parse("/tmp/ui.xml").getroot()
    except Exception as e:  # noqa: BLE001
        print(f"dump parse failed: {e}")
        return None


def shot(name):
    with open(f"shots/{name}", "wb") as f:
        subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f, timeout=60)
    print(f"screenshot: shots/{name}")


def nodes(root):
    for el in root.iter("node"):
        yield el.attrib


def center(bounds):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(root, needles, clickable_only=True):
    """Return tap center of first short-labelled node matching a needle.

    Matching is whole-word based so 'ok' never matches inside 'cookie',
    and long body text never counts as a button label.
    """
    parents = {child: parent for parent in root.iter() for child in parent}
    for needle in needles:
        pat = re.compile(r"(?<![a-z])" + re.escape(needle) + r"(?![a-z])")
        for el in root.iter("node"):
            a = el.attrib
            text = (a.get("text") or "").strip().lower()
            desc = (a.get("content-desc") or "").strip().lower()
            for label in (text, desc):
                if label and len(label) <= 40 and pat.search(label):
                    target = el
                    if clickable_only:
                        while target is not None and target.attrib.get("clickable") != "true":
                            target = parents.get(target)
                    if target is None:
                        continue
                    c = center(target.attrib.get("bounds"))
                    if c:
                        return c, (a.get("text") or a.get("content-desc") or needle)
    return None, None


def fallback_cta(root):
    """Bottom-most wide clickable node: the primary CTA when labels miss."""
    best = None
    for el in root.iter("node"):
        a = el.attrib
        if a.get("clickable") != "true":
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", a.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        if x2 - x1 > 600 and y1 > 1500:
            if best is None or y1 > best[1]:
                best = ((x1 + x2) // 2, y1, (y1 + y2) // 2)
    if best:
        return (best[0], best[2]), "primary-cta"
    return None, None


def tap(c, label):
    print(f"tap {label!r} at {c}")
    sh("adb", "shell", "input", "tap", str(c[0]), str(c[1]))
    time.sleep(4)


def main():
    step = 2
    for _ in range(10):
        root = dump()
        if root is None:
            break
        labels = " ".join(
            (el.attrib.get("text") or "") + " " + (el.attrib.get("content-desc") or "")
            for el in root.iter("node")
        ).lower()
        if "beranda" in labels and "koleksi" in labels:
            print("home reached (bottom nav visible)")
            break
        if "isn't responding" in labels or "isnt responding" in labels:
            c, label = find(root, ["wait", "tunggu"], clickable_only=False)
            if c:
                tap(c, "anr-wait")
                time.sleep(10)
                continue
        c, label = find(root, PERMISSION)
        if c is None:
            c, label = find(root, ADVANCE)
        if c is None:
            c, label = fallback_cta(root)
        if c is None:
            print("no advance button found; onboarding likely done")
            break
        tap(c, label)
        shot(f"{step:02d}-after-{re.sub(r'[^a-z0-9]+', '-', label.lower())[:24]}.png")
        step += 1

    # Home screen evidence.
    time.sleep(3)
    shot(f"{step:02d}-home.png")
    step += 1

    # Settings, then Appearance, when reachable by label.
    root = dump()
    if root is not None:
        c, label = find(root, SETTINGS, clickable_only=False)
        if c is None:
            # Profile avatar top-right opens the account/settings menu.
            out = sh("adb", "shell", "wm", "size")
            m = re.search(r"(\d+)x(\d+)", out.stdout)
            w = int(m.group(1)) if m else 1080
            tap((w - 80, 215), "profile-avatar")
            shot(f"{step:02d}-profile-menu.png")
            step += 1
            root = dump()
            if root is not None:
                c, label = find(root, SETTINGS, clickable_only=False)
        if c:
            tap(c, label)
            shot(f"{step:02d}-settings.png")
            step += 1
            root = dump()
            if root is not None:
                c, label = find(root, APPEARANCE, clickable_only=False)
                if c:
                    tap(c, label)
                    shot(f"{step:02d}-appearance.png")
                    step += 1
                    # One scroll to show toggle rows below the fold.
                    sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
                    time.sleep(2)
                    shot(f"{step:02d}-appearance-scrolled.png")
                else:
                    print("appearance entry not found on settings screen")
        else:
            print("settings entry not found on home screen")

    # Foreground package sanity check.
    out = sh("adb", "shell", "dumpsys", "activity", "activities")
    print("musikita in foreground stack:", PKG in out.stdout)
    return 0


if __name__ == "__main__":
    sys.exit(main())
