#!/usr/bin/env python3
"""Tap through Noctone onboarding on an emulator and screenshot each stage.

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
LIBRARY = ["koleksi", "library"]
SEARCH = ["cari", "search"]
ABOUT = ["tentang noctone", "about noctone"]
APP_ICON = ["ikon aplikasi", "app icon"]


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


def back():
    sh("adb", "shell", "input", "keyevent", "4")
    time.sleep(2)


def swipe_up():
    sh("adb", "shell", "input", "swipe", "540", "1800", "540", "700", "300")
    time.sleep(2)


def find_mini_player(root):
    """Tap center of the mini-player bar: the widest clickable node in the
    bottom band that carries track text. Returns None when absent."""
    best = None
    for el in root.iter("node"):
        a = el.attrib
        if a.get("clickable") != "true":
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", a.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        # Mini-player sits above the bottom navigation, roughly y 1850-2250
        # on the 1080x2400 gate emulator, and spans most of the width.
        if x2 - x1 > 700 and 1800 < y1 < 2300 and y2 - y1 < 260:
            if best is None or (x2 - x1) > best[1]:
                best = (((x1 + x2) // 2, (y1 + y2) // 2), x2 - x1)
    return best[0] if best else None


def player_is_open(root):
    """Full player surface: transport controls plus a seek bar are visible."""
    if root is None:
        return False
    lab = labels_of(root)
    has_transport = any(w in lab for w in ("berikutnya", "next", "sebelumnya", "previous"))
    has_seek = any(
        "seekbar" in (el.attrib.get("class") or "").lower()
        or "progress" in (el.attrib.get("content-desc") or "").lower()
        for el in root.iter("node")
    )
    return has_transport and has_seek


def media_session_dump():
    """Honest playback evidence when the shade shows no media controls."""
    out = sh("adb", "shell", "dumpsys", "media_session")
    with open("shots/media-session-dump.txt", "w") as f:
        f.write(out.stdout or "")
    print("media session dump: shots/media-session-dump.txt")
    return out.stdout or ""


def labels_of(root):
    if root is None:
        return ""
    return " ".join(
        (el.attrib.get("text") or "") + " " + (el.attrib.get("content-desc") or "")
        for el in root.iter("node")
    ).lower()


def find_scrolling(needles, tries=4):
    """Find a label, scrolling down between attempts."""
    for i in range(tries):
        root = dump()
        if root is not None:
            c, label = find(root, needles, clickable_only=False)
            if c:
                return c, label
        if i < tries - 1:
            swipe_up()
    return None, None


def open_settings():
    root = dump()
    if root is not None:
        c, label = find(root, SETTINGS, clickable_only=False)
        if c:
            tap(c, label)
            return True
    out = sh("adb", "shell", "wm", "size")
    m = re.search(r"(\d+)x(\d+)", out.stdout)
    w = int(m.group(1)) if m else 1080
    tap((w - 80, 215), "profile-avatar")
    root = dump()
    if root is not None:
        c, label = find(root, SETTINGS, clickable_only=False)
        if c:
            tap(c, label)
            return True
    return False


def first_card(root):
    """First large clickable card in the home content area."""
    best = None
    for el in root.iter("node"):
        a = el.attrib
        if a.get("clickable") != "true":
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", a.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        if x2 - x1 > 280 and y2 - y1 > 200 and 500 < y1 < 1700:
            if best is None or y1 < best[1]:
                best = ((x1 + x2) // 2, y1, (y1 + y2) // 2)
    if best:
        return (best[0], best[2])
    # Fallback: a wide song row.
    for el in root.iter("node"):
        a = el.attrib
        if a.get("clickable") != "true":
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", a.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        if x2 - x1 > 600 and 70 < y2 - y1 < 220 and 450 < y1 < 1750:
            return ((x1 + x2) // 2, (y1 + y2) // 2)
    return None


def write_smoke_report(note):
    lines = ["# Smoke test playback (emulator)", "", note, ""]
    out = sh("adb", "shell", "dumpsys", "media_session")
    session = [ln.strip() for ln in out.stdout.splitlines() if "state=" in ln or "PlaybackState" in ln][:12]
    lines.append("## media_session (state lines)")
    lines.extend(session or ["(no media session state lines found)"])
    lines.append("")
    log = sh("adb", "logcat", "-d", "-t", "600")
    hits = [
        ln.strip()
        for ln in log.stdout.splitlines()
        if re.search(r"exoplayer|playback.*error|source error|decoder|opus", ln, re.I)
    ][:20]
    lines.append("## logcat playback lines")
    lines.extend(hits or ["(none matched)"])
    lines.extend(
        [
            "",
            "## Limits (honest)",
            "Emulator is x86_64; libopus ships ARM-only, so opus streams cannot",
            "decode here and a playback failure on the emulator does not prove",
            "failure on an ARM phone. Network/InnerTube availability on the",
            "runner also bounds what this smoke test can show.",
        ]
    )
    with open("shots/smoke-report.txt", "w") as f:
        f.write("\n".join(lines) + "\n")
    print("smoke report written")


def onboarding_step(root):
    """One onboarding tap. Permission steps offer Ya/Tidak: Ya opens the
    system dialog and, once denied, loops forever, so prefer Tidak (skip)
    whenever both are present."""
    lab = labels_of(root)
    if "isn't responding" in lab or "isnt responding" in lab:
        c, label = find(root, ["wait", "tunggu"], clickable_only=False)
        if c:
            tap(c, "anr-wait")
            time.sleep(10)
            return "anr-wait"
    c, label = find(root, ["don't allow", "dont allow", "jangan izinkan", "deny", "tolak"])
    if c:
        tap(c, label)
        return label
    c, label = find(root, ["tidak", "no"])
    if c:
        tap(c, label)
        return label
    c, label = find(root, PERMISSION)
    if c is None:
        c, label = find(root, ADVANCE)
    if c is None:
        c, label = fallback_cta(root)
    if c is None:
        return None
    tap(c, label)
    return label


def at_home(lab):
    """Bottom nav visible and not inside a settings subpage."""
    if "beranda" not in lab or "koleksi" not in lab:
        return False
    return "ikon aplikasi" not in lab and "warna tema" not in lab and "pengaturan" not in lab


def ensure_home():
    """Back out of subpages, relaunch if needed, finish onboarding."""
    for _ in range(20):
        root = dump()
        lab = labels_of(root)
        if at_home(lab):
            return True
        if "langkah" in lab or "mulai penyiapan" in lab:
            if onboarding_step(root) is None:
                time.sleep(5)
            continue
        in_app = root is not None and any(
            el.attrib.get("package") == PKG for el in root.iter("node")
        )
        if in_app or "tampilan" in lab or "pengaturan" in lab:
            back()
            continue
        sh("adb", "shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
        time.sleep(12)
    root = dump()
    return at_home(labels_of(root))


def main():
    step = 2
    for _ in range(16):
        root = dump()
        if root is None:
            break
        labels = labels_of(root)
        if "beranda" in labels and "koleksi" in labels:
            print("home reached (bottom nav visible)")
            break
        label = onboarding_step(root)
        if label is None:
            print("no advance button found; onboarding likely done")
            break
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
                    step += 1
                else:
                    print("appearance entry not found on settings screen")
        else:
            print("settings entry not found on home screen")

    # --- Expanded gate surfaces (v7) ---
    # Return home reliably (backs from home would exit the app).
    ensure_home()
    root = dump()
    if root is not None:
        c, label = find(root, LIBRARY, clickable_only=False)
        if c:
            tap(c, label)
            shot(f"{step:02d}-library-empty.png")
            step += 1
    # Search empty state + no-results surface.
    root = dump()
    if root is not None:
        c, label = find(root, SEARCH, clickable_only=False)
        if c:
            tap(c, label)
            shot(f"{step:02d}-search-empty.png")
            step += 1
            sh("adb", "shell", "input", "text", "zzqqxxyy")
            time.sleep(6)
            shot(f"{step:02d}-search-noresults.png")
            step += 1
            back()
            back()
    # Player / mini-player smoke attempt from home.
    ensure_home()
    time.sleep(12)
    root = dump()
    played = False
    if root is not None:
        card = first_card(root)
        if card is None:
            swipe_up()
            time.sleep(8)
            root = dump()
            card = first_card(root) if root is not None else None
        if card:
            tap(card, "home-card")
            time.sleep(8)
            # Album/playlist page: start playback via its play control or
            # the first song row, then capture player + mini-player.
            root = dump()
            c, label = find(root, ["putar semua", "play all", "putar", "play"], clickable_only=False)
            if c is None and root is not None:
                c = first_card(root)
                label = "song-row"
            if c:
                tap(c, label)
                time.sleep(12)
            shot(f"{step:02d}-after-play-tap.png")
            step += 1
            played = True
            # Expand the mini-player into the full player. Tap the bar found
            # in the UI dump (not fixed coordinates) and verify the player
            # surface actually opened before labelling the screenshot.
            opened = False
            for _ in range(3):
                root = dump()
                if player_is_open(root):
                    opened = True
                    break
                bar = find_mini_player(root) if root is not None else None
                if bar is None:
                    break
                tap(bar, "mini-player-bar")
                time.sleep(5)
            if player_is_open(dump()):
                opened = True
            if opened:
                shot(f"{step:02d}-player-full.png")
                step += 1
                back()
                time.sleep(3)
                shot(f"{step:02d}-mini-player.png")
                step += 1
            else:
                shot(f"{step:02d}-player-not-opened.png")
                step += 1
            # Media notification: screenshot the shade, but label it by what
            # it actually shows. When playback errored the media controls
            # never appear; the media_session dump is the honest evidence.
            sh("adb", "shell", "input", "swipe", "540", "0", "540", "1200", "300")
            time.sleep(2)
            shade = dump()
            shade_lab = labels_of(shade)
            has_media_controls = any(
                w in shade_lab for w in ("jeda", "pause", "berikutnya", "next track")
            )
            if has_media_controls:
                shot(f"{step:02d}-notification-media-controls.png")
            else:
                shot(f"{step:02d}-notification-shade-no-media-controls.png")
            step += 1
            media_session_dump()
            back()
    write_smoke_report(
        "Tapped the first home card and waited 10s; screenshots "
        f"{'captured' if played else 'not captured (no card found)'}."
    )
    # About / license surface.
    ensure_home()
    if open_settings() or (ensure_home() and open_settings()):
        c, label = find_scrolling(ABOUT, tries=9)
        if c and c[1] > 1850:
            # Entry sits under the mini-player overlay; scroll it clear.
            swipe_up()
            c, label = find_scrolling(ABOUT, tries=3)
        if c:
            tap(c, label)
            shot(f"{step:02d}-about.png")
            step += 1
            swipe_up()
            shot(f"{step:02d}-about-license.png")
            step += 1
            back()
        # Icon picker surface. The settings list is scrolled to About at
        # the bottom; return to its top before looking for Appearance.
        for _ in range(3):
            sh("adb", "shell", "input", "swipe", "540", "700", "540", "1800", "300")
            time.sleep(1)
        c, label = find_scrolling(APPEARANCE)
        if c:
            tap(c, label)
            c, label = find_scrolling(APP_ICON)
            if c:
                tap(c, label)
                shot(f"{step:02d}-icon-picker.png")
                step += 1
                back()
        back()

    # Foreground package sanity check.
    out = sh("adb", "shell", "dumpsys", "activity", "activities")
    print("musikita in foreground stack:", PKG in out.stdout)
    return 0


if __name__ == "__main__":
    sys.exit(main())
