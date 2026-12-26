#!/usr/bin/env python3
"""Fetch the official Google Sans Flex Android font archive and verify its published SHA-256."""
from __future__ import annotations
import argparse
import hashlib
import io
import os
import sys
import urllib.request
import zipfile
from pathlib import Path

URL = "https://github.com/googlefonts/googlesans-flex/releases/download/v6.000/GoogleSansFlex-v6.000.Android.zip"
OFL_URL = "https://raw.githubusercontent.com/google/fonts/main/ofl/googlesansflex/OFL.txt"
EXPECTED_SHA256 = "f153366c94657ef1963d0a3a8852ba397f24e8b81f08a212acb342c6dff8f7e6"
MAX_ARCHIVE = 20 * 1024 * 1024


def prepare(output: Path, force: bool = False) -> Path:
    output.parent.mkdir(parents=True, exist_ok=True)
    license_path = output.parent.parent / "licenses" / "Google-Sans-Flex-OFL.txt"
    if output.is_file() and output.stat().st_size > 100_000 and license_path.is_file() and license_path.stat().st_size > 1000 and not force:
        return output
    request = urllib.request.Request(URL, headers={"User-Agent": "ACS-SSC27Official-font-preparer/1.0"})
    with urllib.request.urlopen(request, timeout=45) as response:
        archive = response.read(MAX_ARCHIVE + 1)
    if len(archive) > MAX_ARCHIVE:
        raise RuntimeError("The Google Sans Flex archive exceeded the safety size limit.")
    digest = hashlib.sha256(archive).hexdigest()
    if digest != EXPECTED_SHA256:
        raise RuntimeError(f"Google Sans Flex archive checksum mismatch: expected {EXPECTED_SHA256}, got {digest}")
    with zipfile.ZipFile(io.BytesIO(archive)) as zf:
        candidates = []
        for info in zf.infolist():
            name = info.filename.lower()
            if not info.is_dir() and "googlesansflex" in name and name.endswith(".ttf"):
                candidates.append(info)
        if not candidates:
            names = "\n".join(i.filename for i in zf.infolist()[:80])
            raise RuntimeError("The official Android archive did not contain a GoogleSansFlex TTF. Entries:\n" + names)
        candidates.sort(key=lambda item: ("variable" in item.filename.lower(), item.file_size), reverse=True)
        chosen = candidates[0]
        font_bytes = zf.read(chosen)
    if len(font_bytes) < 100_000:
        raise RuntimeError(f"Selected font looked unexpectedly small ({len(font_bytes)} bytes): {chosen.filename}")
    output.write_bytes(font_bytes)
    license_path.parent.mkdir(parents=True, exist_ok=True)
    if not license_path.is_file():
        request = urllib.request.Request(OFL_URL, headers={"User-Agent": "ACS-SSC27Official-font-license/1.0"})
        with urllib.request.urlopen(request, timeout=30) as response:
            license_text = response.read(64 * 1024 + 1)
        if len(license_text) > 64 * 1024 or b"SIL OPEN FONT LICENSE" not in license_text:
            raise RuntimeError("Could not verify the official Google Sans Flex OFL license text.")
        license_path.write_bytes(license_text)
    print(f"Prepared {output} from {chosen.filename} ({len(font_bytes)} bytes); archive SHA-256 verified.")
    print(f"License saved to {license_path}.")
    return output


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", default="web/fonts/google_sans_flex.ttf")
    parser.add_argument("--force", action="store_true")
    args = parser.parse_args()
    try:
        prepare(Path(args.output), args.force)
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
