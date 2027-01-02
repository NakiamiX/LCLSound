#!/usr/bin/env python3
"""Zero-dependency static safety and consistency gate for LCL Sound CI."""

from __future__ import annotations

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def check_java_balance(path: Path) -> str | None:
    txt = path.read_text(encoding="utf-8")
    in_line = in_block = in_str = in_chr = esc = False
    br = pa = 0
    i = 0
    n = len(txt)
    while i < n:
        c = txt[i]
        nxt = txt[i + 1] if i + 1 < n else ""
        if in_line:
            if c == "\n":
                in_line = False
        elif in_block:
            if c == "*" and nxt == "/":
                in_block = False
                i += 1
        elif in_str:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
        elif in_chr:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == "'":
                in_chr = False
        else:
            if c == "/" and nxt == "/":
                in_line = True
                i += 1
            elif c == "/" and nxt == "*":
                in_block = True
                i += 1
            elif c == '"':
                in_str = True
            elif c == "'":
                in_chr = True
            elif c == "{":
                br += 1
            elif c == "}":
                br -= 1
            elif c == "(":
                pa += 1
            elif c == ")":
                pa -= 1
        i += 1
    if br != 0 or pa != 0:
        return f"Unbalanced syntax in {path.relative_to(ROOT)}: braces={br}, parens={pa}"
    return None


def main() -> int:
    errors: list[str] = []

    java_files = sorted((ROOT / "app/src").rglob("*.java"))
    for jf in java_files:
        err = check_java_balance(jf)
        if err:
            errors.append(err)

    manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
    manifest = manifest_path.read_text(encoding="utf-8")
    try:
        manifest_root = ET.parse(manifest_path).getroot()
    except ET.ParseError as exc:
        errors.append(f"AndroidManifest.xml is invalid: {exc}")
        manifest_root = None
    if 'android:process=":playback"' not in manifest:
        errors.append('AndroidManifest.xml is missing android:process=":playback" for PlayerService')
    if 'android:foregroundServiceType="mediaPlayback"' not in manifest:
        errors.append('AndroidManifest.xml is missing the mediaPlayback foreground-service type')
    if 'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK' not in manifest:
        errors.append('AndroidManifest.xml is missing FOREGROUND_SERVICE_MEDIA_PLAYBACK permission')
    if manifest_root is not None:
        app = manifest_root.find("application")
        if app is not None:
            for component in list(app):
                name = component.attrib.get("{http://schemas.android.com/apk/res/android}name", "")
                if name.startswith("."):
                    cls = name[1:]
                    if not list((ROOT / "app/src").rglob(cls + ".java")):
                        errors.append(f"Manifest component has no Java source: {name}")

    player_service = (ROOT / "app/src/main/java/com/lclsound/player/PlayerService.java").read_text(encoding="utf-8")
    playback_prefs = (ROOT / "app/src/main/java/com/lclsound/player/PlaybackPrefs.java").read_text(encoding="utf-8")
    lyrics_parser = (ROOT / "app/src/main/java/com/lclsound/player/LyricsParser.java").read_text(encoding="utf-8")
    if "private Object audioFocusRequest;" not in player_service or "private static final class Api26AudioFocus" not in player_service:
        errors.append("API-26 audio-focus types must remain isolated from the API-22 PlayerService class")
    if "return getSharedConfigBool(ctx, KEY_USER_PAUSED, false);" not in playback_prefs:
        errors.append("user_paused must use the cross-process SQLite config store")
    if "public static List<LyricLine> parseText(String text)" not in lyrics_parser:
        errors.append("LyricsParser must provide the in-memory parseText path")

    gradle = (ROOT / "app/build.gradle").read_text(encoding="utf-8")
    m_name = re.search(r"versionName\s+'([^']+)'", gradle)
    m_code = re.search(r"versionCode\s+(\d+)", gradle)
    archive = json.loads((ROOT / "app/src/full/assets/magi_archive.json").read_text(encoding="utf-8"))
    if not m_name or m_name.group(1) != archive.get("currentVersion"):
        errors.append(f"versionName mismatch: gradle={m_name.group(1) if m_name else None} archive={archive.get('currentVersion')}")
    if not m_code or int(m_code.group(1)) != int(archive.get("currentVersionCode") or 0):
        errors.append(f"versionCode mismatch: gradle={m_code.group(1) if m_code else None} archive={archive.get('currentVersionCode')}")

    for wf in sorted((ROOT / ".github/workflows").glob("*.yml")):
        for lineno, line in enumerate(wf.read_text(encoding="utf-8").splitlines(), 1):
            match = re.search(r"uses:\s*([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)@([^\s#]+)", line)
            if match and not re.fullmatch(r"[0-9a-fA-F]{40}", match.group(2)):
                errors.append(f"Action is not pinned to a full commit SHA in {wf.relative_to(ROOT)}:{lineno}: {line.strip()}")

    # Phase A (V275) refactor monitor: warn (do not fail) if MainActivity grows >50 lines above baseline.
    main_activity = ROOT / "app/src/main/java/com/lclsound/player/MainActivity.java"
    if main_activity.is_file():
        ma_lines = len(main_activity.read_text(encoding="utf-8").splitlines())
        baseline_lines = 3590
        if ma_lines > baseline_lines + 50:
            print(f"[STATIC-CHECK] WARN: MainActivity.java lines={ma_lines} exceeds baseline {baseline_lines} + 50", file=sys.stderr)
        else:
            print(f"[STATIC-CHECK] INFO: MainActivity.java lines={ma_lines} (baseline={baseline_lines})")

    if errors:
        for e in errors:
            print(f"[STATIC-CHECK] ERROR: {e}", file=sys.stderr)
        return 1

    print(f"[STATIC-CHECK] OK: {len(java_files)} Java files balanced, API-22 guards, manifest, cross-process state, lyric parser, version and pinned-workflow checks passed")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
