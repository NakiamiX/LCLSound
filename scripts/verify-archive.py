#!/usr/bin/env python3
"""Independent JSON + MAGI_ARCHIVE_V3 CRC32 verifier for LCL Sound.

This is a standalone Python reimplementation of the canonical string built by
MagiArchiveStore.verifyIntegrity() in the Android app. It uses only the Python
standard library (so it is independent of Android's org.json implementation).

Usage:
    python3 scripts/verify-archive.py [path/to/app-release.apk]
"""

from __future__ import annotations

import hashlib
import json
import re
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BUILD_GRADLE = ROOT / "app" / "build.gradle"
ARCHIVE_JSON = ROOT / "app" / "src" / "full" / "assets" / "magi_archive.json"


def norm(value):
    return "" if value is None else str(value)


def canonical_crc32(data):
    """Reproduce MagiArchiveStore.verifyIntegrity()'s MAGI_ARCHIVE_V3 string."""
    versions = data.get("versions") or []
    fixes = data.get("fixes") or []
    timeline = data.get("timeline") or []
    out = [
        "MAGI_ARCHIVE_V3|"
        f"{norm(data.get('currentVersion'))}|"
        f"{int(data.get('currentVersionCode') or 0)}|"
        f"{len(versions)}|{len(fixes)}|{len(timeline)}|"
    ]
    for v in versions:
        out.append(
            "V:{}|{}|{}|{}|{}|{}|".format(
                norm(v.get("version")),
                int(v.get("versionCode") or 0),
                norm(v.get("date")),
                norm(v.get("status")),
                norm(v.get("title")),
                norm(v.get("contributor")),
            )
        )
        for item in v.get("items") or []:
            out.append(norm(item) + ";")
        out.append("\n")
    for fx in fixes:
        out.append(
            "F:{}|{}|{}|{}|{}\n".format(
                norm(fx.get("id")),
                norm(fx.get("version")),
                norm(fx.get("status")),
                norm(fx.get("title")),
                norm(fx.get("detail")),
            )
        )
    for tl in timeline:
        out.append(
            "T:{}|{}|{}|{}\n".format(
                norm(tl.get("era")),
                norm(tl.get("actor")),
                norm(tl.get("summary")),
                norm(tl.get("decision")),
            )
        )
    status = data.get("systemStatus") or {}
    out.append("S:{}|".format(norm(status.get("targetDevice"))))
    for check in status.get("buildChecks") or []:
        out.append(norm(check.get("label")) + "=" + norm(check.get("state")) + ";")
    out.append("|")
    for item in status.get("knownIssues") or []:
        out.append(norm(item) + ";")
    out.append("|")
    for item in status.get("todos") or []:
        out.append(norm(item) + ";")
    canonical = "".join(out).encode("utf-8")
    return f"{zlib.crc32(canonical) & 0xFFFFFFFF:08X}", len(canonical)


def expected_build_values():
    text = BUILD_GRADLE.read_text(encoding="utf-8")

    def find(pattern):
        match = re.search(pattern, text, re.MULTILINE)
        if not match:
            raise RuntimeError(f"Cannot read build value from {BUILD_GRADLE}: {pattern}")
        return match.group(1)

    app_id = find(r"^\s*applicationId\s+'([^']+)'")
    version_name = find(r"^\s*versionName\s+'([^']+)'")
    version_code = int(find(r"^\s*versionCode\s+(\d+)"))
    return app_id, version_name, version_code


def verify_archive_bytes(raw, label):
    data = json.loads(raw.decode("utf-8"))
    app_id, version_name, version_code = expected_build_values()
    visible = data.get("systemStatus") or {}
    integrity = data.get("integrity") or {}
    actual_counts = {
        "versions": len(data.get("versions") or []),
        "fixes": len(data.get("fixes") or []),
        "timeline": len(data.get("timeline") or []),
    }
    computed, canon_bytes = canonical_crc32(data)
    expected_crc = str(integrity.get("crc32") or "").upper()

    errors = []
    if str(data.get("currentVersion")) != version_name:
        errors.append(f"currentVersion {data.get('currentVersion')} != {version_name}")
    if int(data.get("currentVersionCode") or 0) != version_code:
        errors.append(f"currentVersionCode {data.get('currentVersionCode')} != {version_code}")
    if str(visible.get("currentVersion")) != version_name:
        errors.append(f"systemStatus.currentVersion {visible.get('currentVersion')} != {version_name}")
    if int(visible.get("versionCode") or 0) != version_code:
        errors.append(f"systemStatus.versionCode {visible.get('versionCode')} != {version_code}")
    for key, field in (
        ("expectedVersions", "versions"),
        ("expectedFixes", "fixes"),
        ("expectedTimeline", "timeline"),
    ):
        expected_min = int(integrity.get(key) or 0)
        if actual_counts[field] < expected_min:
            errors.append(f"{field} count {actual_counts[field]} < baseline {expected_min}")
    for key, field in (
        ("versionCount", "versions"),
        ("fixCount", "fixes"),
        ("timelineCount", "timeline"),
    ):
        if key in integrity and int(integrity.get(key) or 0) != actual_counts[field]:
            errors.append(f"integrity.{key} {integrity.get(key)} != actual {actual_counts[field]}")
    version_names = [str(v.get("version")) for v in data.get("versions") or []]
    missing_anchors = [
        a for a in integrity.get("anchorVersions") or [] if a not in version_names
    ]
    if missing_anchors:
        errors.append(f"missing anchor versions: {missing_anchors}")
    if len(version_names) != len(set(version_names)):
        errors.append("duplicate version names found")
    fix_ids = [str(f.get("id")) for f in data.get("fixes") or []]
    if len(fix_ids) != len(set(fix_ids)):
        errors.append("duplicate fix IDs found")
    if expected_crc != computed:
        errors.append(f"CRC32 expected {expected_crc} != computed {computed}")

    print(f"[{label}] json_parse=OK bytes={len(raw)} sha256={hashlib.sha256(raw).hexdigest()}")
    print(f"[{label}] applicationId={app_id} versionName={version_name} versionCode={version_code}")
    print(
        f"[{label}] versions={actual_counts['versions']} fixes={actual_counts['fixes']} "
        f"timeline={actual_counts['timeline']} narrative_works="
        f"{len((data.get('narrativeArchive') or {}).get('works') or [])}"
    )
    print(f"[{label}] anchors={len(integrity.get('anchorVersions') or [])} missing=0")
    print(
        f"[{label}] canonical_bytes={canon_bytes} crc32_expected={expected_crc} "
        f"crc32_computed={computed}"
    )
    if errors:
        for err in errors:
            print(f"[{label}] ERROR: {err}", file=sys.stderr)
        raise SystemExit(1)
    print(f"[{label}] RESULT=OK")
    return data, raw


def verify_apk_asset(apk_path, source_raw):
    with zipfile.ZipFile(apk_path) as archive:
        bad = archive.testzip()
        if bad is not None:
            raise RuntimeError(f"ZIP CRC error in {apk_path}: {bad}")
        names = archive.namelist()
        if "assets/magi_archive.json" not in names:
            raise RuntimeError("APK is missing assets/magi_archive.json")
        embedded = archive.read("assets/magi_archive.json")
    if embedded != source_raw:
        raise RuntimeError("APK embedded magi_archive.json differs from source asset")
    verify_archive_bytes(embedded, f"APK:{apk_path.name}")
    print(f"[APK:{apk_path.name}] embedded archive bytes match source asset; ZIP CRC verified")


def main():
    source_raw = ARCHIVE_JSON.read_bytes()
    _, source_raw = verify_archive_bytes(source_raw, "SOURCE")
    if len(sys.argv) > 1:
        for arg in sys.argv[1:]:
            verify_apk_asset(Path(arg), source_raw)
    print("DEAD SEA SCROLLS ARCHIVE VERIFICATION PASSED")


if __name__ == "__main__":
    main()
