#!/usr/bin/env python3
"""Build and sign a versioned HTML content ZIP for GitHub Releases."""
from __future__ import annotations
import argparse
import base64
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile
import tempfile
from pathlib import Path
from prepare_google_sans_flex import prepare

REPO_ROOT = Path(__file__).resolve().parents[1]
WEB_DIR = REPO_ROOT / "web"
BENGALI_FONT = REPO_ROOT / "android/app/src/main/assets/fonts/acs_bengali.ttf"
PUBLIC_KEY_B64 = REPO_ROOT / "android/app/src/main/assets/update/content-public-key.der.b64"


def semver_tuple(value: str) -> tuple[int, int, int]:
    match = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)", value)
    if not match:
        raise ValueError(f"Invalid semantic version: {value}")
    return tuple(int(part) for part in match.groups())


def verify_private_key_matches_embedded_public_key(private_key: Path) -> None:
    if not PUBLIC_KEY_B64.is_file():
        raise SystemExit(f"Embedded public key is missing: {PUBLIC_KEY_B64}")
    expected = base64.b64decode(PUBLIC_KEY_B64.read_text(encoding="ascii").strip(), validate=True)
    with tempfile.TemporaryDirectory(prefix="acs-content-key-check-") as directory:
        public_der = Path(directory) / "derived-public.der"
        subprocess.run(
            ["openssl", "pkey", "-in", str(private_key), "-pubout", "-outform", "DER", "-out", str(public_der)],
            check=True,
        )
        actual = public_der.read_bytes()
    if actual != expected:
        raise SystemExit("The content-signing private key does not match the public key embedded in the Android app.")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--version", required=True)
    parser.add_argument("--channel", choices=["stable", "beta"], required=True)
    parser.add_argument("--repo", required=True, help="owner/repository")
    parser.add_argument("--notes", default="Updated course library")
    parser.add_argument("--private-key", required=True)
    parser.add_argument("--minimum-app-version-code", type=int, default=15)
    args = parser.parse_args()

    if not re.fullmatch(r"\d+\.\d+\.\d+", args.version):
        parser.error("--version must be semantic version format, e.g. 1.0.1")
    current_manifest = REPO_ROOT / "update" / f"{args.channel}.json"
    if current_manifest.is_file():
        current = json.loads(current_manifest.read_text(encoding="utf-8"))
        current_version = current.get("contentVersion", "0.0.0")
        if re.fullmatch(r"\d+\.\d+\.\d+", current_version) and semver_tuple(args.version) <= semver_tuple(current_version):
            raise SystemExit(f"New {args.channel} content version {args.version} must be greater than the currently published version {current_version}.")
    if not BENGALI_FONT.is_file():
        raise SystemExit("Bengali font is missing from android/app/src/main/assets/fonts/. Add the owner-approved Android font before publishing.")
    private_key = Path(args.private_key).resolve()
    if not private_key.is_file():
        raise SystemExit("Content-signing private key file does not exist.")
    verify_private_key_matches_embedded_public_key(private_key)
    prepare(WEB_DIR / "fonts/google_sans_flex.ttf")

    version_data = {
        "schemaVersion": 1,
        "contentVersion": args.version,
        "channel": args.channel,
        "releaseNotes": args.notes,
    }
    (WEB_DIR / "content-version.json").write_text(json.dumps(version_data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    # Package the canonical web source plus the Android-only Bengali face.
    required = [WEB_DIR / "index.html", WEB_DIR / "fonts/google_sans_flex.ttf", WEB_DIR / "licenses/Google-Sans-Flex-OFL.txt", BENGALI_FONT]
    missing = [str(path.relative_to(REPO_ROOT)) for path in required if not path.is_file()]
    if missing:
        raise SystemExit("Content package is missing required files: " + ", ".join(missing))
    dist = REPO_ROOT / "dist"
    dist.mkdir(exist_ok=True)
    asset_name = f"ACS-SSC27Official-content-{args.version}-{args.channel}.zip"
    package = dist / asset_name
    with zipfile.ZipFile(package, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=8) as zf:
        for path in sorted(WEB_DIR.rglob("*")):
            if path.is_file() and path.name not in {".DS_Store"}:
                zf.write(path, path.relative_to(WEB_DIR).as_posix())
        zf.write(BENGALI_FONT, "fonts/acs_bengali.ttf")

    package_bytes = package.read_bytes()
    sha = hashlib.sha256(package_bytes).hexdigest()
    tag = f"content-{args.channel}-v{args.version}"
    package_url = f"https://github.com/{args.repo}/releases/download/{tag}/{asset_name}"
    notes = " ".join(args.notes.replace("\r", " ").replace("\n", " ").split())
    fields = ["1", args.channel, args.version, str(args.minimum_app_version_code), package_url, sha, str(len(package_bytes)), notes]
    payload = "\n".join(fields).encode("utf-8")
    signature_file = dist / "manifest-signature.bin"
    with signature_file.open("wb") as output:
        subprocess.run(["openssl", "dgst", "-sha256", "-sign", str(private_key), "-out", str(signature_file)], input=payload, check=True)
    signature = base64.b64encode(signature_file.read_bytes()).decode("ascii")

    manifest = {
        "schemaVersion": 1,
        "channel": args.channel,
        "contentVersion": args.version,
        "minimumAppVersionCode": args.minimum_app_version_code,
        "packageUrl": package_url,
        "sha256": sha,
        "sizeBytes": len(package_bytes),
        "releaseNotes": notes,
        "signature": signature,
    }
    update_dir = REPO_ROOT / "update"
    update_dir.mkdir(exist_ok=True)
    manifest_file = update_dir / f"{args.channel}.json"
    manifest_file.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    signature_file.unlink(missing_ok=True)
    print(f"Built {package} ({len(package_bytes)} bytes)")
    print(f"SHA-256: {sha}")
    print(f"Wrote signed manifest: {manifest_file}")
    return 0

if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except subprocess.CalledProcessError as exc:
        print(f"Signing failed: {exc}", file=sys.stderr)
        raise SystemExit(1)
