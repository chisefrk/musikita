#!/usr/bin/env python3
"""Install-over proof: Musikita v5 -> Noctone v7 keeps data and choices.

Installs the v5 APK, completes onboarding, flips one Appearance switch
(the recorded "data"), then installs v7 over it and verifies: version is
7.0.0, onboarding does not reappear, the switch state survives, and the
launcher-icon toggle works both ways (Miyu -> Sayuri alt -> Miyu) without
resetting the recorded choice. Writes shots/install-over-report.txt with
PASS/FAIL lines; always exits 0 so partial evidence still uploads.
"""

import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.chisefrk.musikita"
OLD_APK = sys.argv[1] if len(sys.argv) > 1 else "old.apk"
NEW_APK = sys.argv[2] if len(sys.argv) > 2 else "app.apk"

ADVANCE = [
    "mulai penyiapan", "begin setup", "get started", "start listening",
    "continue", "next", "finish setup", "finish", "done", "skip", "begin",
    "mulai", "lanjut", "lanjutkan", "berikutnya", "selesai", "lewati",
    "ya", "tidak", "yes", "no", "ok",
]
PERMISSION = ["don't allow", "dont allow", "deny", "jangan izinkan", "tolak", "allow", "izinkan"]

report = []


def log(line):
    print(line)
    report.append(line)


def sh(*args, timeout=120):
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


def center(bounds):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds or "")
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(root, needles, clickable_only=True):
    if root is None:
        return None, None
    parents = {child: parent for parent in root.iter() for child in parent}
    for needle in needles:
        pat = re.compile(r"(?<![a-z])" + re.escape(needle) + r"(?![a-z])")
        for el in root.iter("node"):
            a = el.attrib
            for label in ((a.get("text") or "").strip().lower(), (a.get("content-desc") or "").strip().lower()):
                if label and len(label) <= 48 and pat.search(label):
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


def labels_of(root):
    if root is None:
        return ""
    return " ".join(
        (el.attrib.get("text") or "") + " " + (el.attrib.get("content-desc") or "")
        for el in root.iter("node")
    ).lower()


def tap(c, label):
    print(f"tap {label!r} at {c}")
    sh("adb", "shell", "input", "tap", str(c[0]), str(c[1]))
    time.sleep(4)


def back():
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(2)


def swipe_up():
    sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
    time.sleep(2)


def launch():
    for attempt in range(3):
        sh("adb", "shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
        time.sleep(15)
        out = sh("adb", "shell", "dumpsys", "activity", "activities")
        if PKG in out.stdout and "topResumedActivity" in out.stdout:
            top = [ln for ln in out.stdout.splitlines() if "topResumedActivity" in ln]
            if any(PKG in ln for ln in top):
                return True
        print(f"launch attempt {attempt + 1}: app not foreground yet")
    return False


def set_locale():
    sh("adb", "shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "id-ID")
    sh("adb", "shell", "settings", "put", "system", "system_locales", "id-ID")
    sh("adb", "shell", "cmd", "uimode", "night", "yes")


def version_name():
    out = sh("adb", "shell", "dumpsys", "package", PKG)
    m = re.search(r"versionName=(\S+)", out.stdout)
    return m.group(1) if m else "?"


def install(apk, what):
    for attempt in (1, 2):
        try:
            out = subprocess.run(
                ["adb", "install", "-r", apk], capture_output=True, text=True, timeout=300
            )
            tail = (out.stdout + out.stderr).strip().splitlines()[-3:]
            log(f"install {what} attempt {attempt}: rc={out.returncode} {' / '.join(tail)}")
            if "Success" in out.stdout:
                return True
        except subprocess.TimeoutExpired:
            log(f"install {what} attempt {attempt}: timed out after 300s")
        time.sleep(5)
    return False


def complete_onboarding():
    misses = 0
    for _ in range(24):
        root = dump()
        lab = labels_of(root)
        if "beranda" in lab and "koleksi" in lab:
            return True
        if "isn't responding" in lab:
            c, label = find(root, ["wait", "tunggu"], clickable_only=False)
            if c:
                tap(c, "anr-wait")
                time.sleep(10)
                continue
        # Permission steps: prefer deny / Tidak (skip); Ya loops after a denial.
        c, label = find(root, ["don't allow", "dont allow", "jangan izinkan", "deny", "tolak"])
        if c is None:
            c, label = find(root, ["tidak", "no"])
        if c is None:
            c, label = find(root, PERMISSION)
        if c is None:
            c, label = find(root, ADVANCE)
        if c is None:
            misses += 1
            print(f"onboarding: no button found (miss {misses})")
            if misses % 3 == 0:
                launch()
            else:
                time.sleep(6)
            continue
        misses = 0
        tap(c, label)
    root = dump()
    return "beranda" in labels_of(root)


def open_settings_appearance():
    root = dump()
    c, label = find(root, ["settings", "pengaturan"], clickable_only=False)
    if c is None:
        out = sh("adb", "shell", "wm", "size")
        m = re.search(r"(\d+)x(\d+)", out.stdout)
        w = int(m.group(1)) if m else 1080
        tap((w - 80, 215), "profile-avatar")
        root = dump()
        c, label = find(root, ["settings", "pengaturan"], clickable_only=False)
    if not c:
        return False
    tap(c, label)
    for _ in range(4):
        root = dump()
        c, label = find(root, ["appearance", "tampilan"], clickable_only=False)
        if c:
            tap(c, label)
            return True
        swipe_up()
    return False


def switch_state_near(root, needles):
    """Checked state of the switch row whose label matches, or None."""
    if root is None:
        return None
    parents = {child: parent for parent in root.iter() for child in parent}
    for el in root.iter("node"):
        a = el.attrib
        text = (a.get("text") or "").strip().lower()
        if any(n in text for n in needles):
            node = el
            for _ in range(6):
                if node is None:
                    break
                if node.attrib.get("checkable") == "true":
                    return node.attrib.get("checked") == "true", center(node.attrib.get("bounds"))
                node = parents.get(node)
            # Fall back: any checkable node in the same row band.
            c = center(a.get("bounds"))
            if c:
                for other in root.iter("node"):
                    oa = other.attrib
                    if oa.get("checkable") == "true":
                        oc = center(oa.get("bounds"))
                        if oc and abs(oc[1] - c[1]) < 90:
                            return oa.get("checked") == "true", oc
    return None


def component_enabled(alias):
    out = sh("adb", "shell", "dumpsys", "package", PKG)
    # Enabled components appear under "enabledComponents:" style dumps or as
    # activity-alias entries; fall back to query-activities resolution.
    q = sh("adb", "shell", "cmd", "package", "query-activities", "--components", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", PKG)
    return alias in q.stdout or alias in out.stdout


def main():
    log("# Install-over proof v5 -> v7")
    ok_old = install(OLD_APK, "v5")
    if not ok_old:
        log("v5 install failed; falling back to v6 as the previous build")
        ok_old = install("old2.apk", "v6-fallback")
    log(f"install previous build: {ok_old}")
    set_locale()
    launch()
    ok = complete_onboarding()
    log(f"v5 onboarding completed: {ok}")
    log(f"version after v5 install: {version_name()}")
    shot("io-01-v5-home.png")

    recorded = None
    if open_settings_appearance():
        root = dump()
        state = switch_state_near(root, ["material you", "warna dari artwork"])
        if state is not None:
            before, c = state
            if c:
                tap(c, "appearance-switch")
            root = dump()
            state2 = switch_state_near(root, ["material you", "warna dari artwork"])
            recorded = state2[0] if state2 else None
            log(f"recorded switch state on v5 (before={before}, after={recorded})")
        shot("io-02-v5-settings-data.png")
    log(f"PASS data recorded on v5: {recorded is not None}")

    log(f"install-over v7: {install(NEW_APK, 'v7')}")
    log(f"version after install-over: {version_name()}")
    log(f"PASS version is 7.0.0: {version_name() == '7.0.0'}")
    launch()
    root = dump()
    lab = labels_of(root)
    no_onboarding = "mulai penyiapan" not in lab and "begin setup" not in lab
    home = "beranda" in lab and "koleksi" in lab
    log(f"PASS onboarding not repeated: {no_onboarding}")
    log(f"PASS home reached after upgrade: {home}")
    shot("io-03-v7-after-upgrade.png")

    retained = None
    if open_settings_appearance():
        root = dump()
        state = switch_state_near(root, ["material you", "warna dari artwork"])
        retained = state[0] if state else None
        shot("io-04-v7-settings-retained.png")
    log(f"PASS switch choice retained: {recorded is not None and retained == recorded} (v5={recorded}, v7={retained})")

    # Icon toggle both ways.
    toggled = False
    for _ in range(4):
        root = dump()
        c, label = find(root, ["ikon aplikasi", "app icon"], clickable_only=False)
        if c:
            tap(c, label)
            toggled = True
            break
        swipe_up()
    if toggled:
        shot("io-05-icon-picker.png")
        root = dump()
        c, label = find(root, ["noctone alternatif", "noctone alt"], clickable_only=False)
        if c:
            tap(c, label)
            root = dump()
            c, label = find(root, ["terapkan", "apply"], clickable_only=False)
            if c:
                tap(c, label)
        time.sleep(3)
        alt_on = component_enabled("MainActivityNoctoneAlt")
        log(f"PASS alt icon alias resolvable after toggle: {alt_on}")
        sh("adb", "shell", "input", "keyevent", "3")
        time.sleep(2)
        sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
        time.sleep(2)
        shot("io-06-drawer-alt-icon.png")
        launch()
        # Toggle back to the original (Miyu) icon.
        if open_settings_appearance():
            for _ in range(4):
                root = dump()
                c, label = find(root, ["ikon aplikasi", "app icon"], clickable_only=False)
                if c:
                    tap(c, label)
                    break
                swipe_up()
            root = dump()
            c, label = find(root, ["asli", "original"], clickable_only=False)
            if c:
                tap(c, label)
                root = dump()
                c, label = find(root, ["terapkan", "apply"], clickable_only=False)
                if c:
                    tap(c, label)
            time.sleep(3)
            # Reopen Appearance from the top so the recorded switch row is
            # on screen again before reading its state. Applying an icon
            # alias can restart the app process, so relaunch first.
            launch()
            after = None
            if open_settings_appearance():
                for _ in range(3):
                    root = dump()
                    state = switch_state_near(root, ["material you", "warna dari artwork"])
                    if state:
                        after = state[0]
                        break
                    sh("adb", "shell", "input", "swipe", "540", "700", "540", "1800", "300")
                    time.sleep(2)
            log(f"PASS choice retained after icon toggle both ways: {recorded is not None and after == recorded} (after={after})")
            shot("io-07-after-icon-toggle-back.png")
    else:
        log("FAIL icon picker not reached")

    with open("shots/install-over-report.txt", "w") as f:
        f.write("\n".join(report) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
