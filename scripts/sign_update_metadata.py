#!/usr/bin/env python3
"""
Generate and Ed25519-sign update-metadata-<channel>.json for HD Player GitHub Releases.
Reads base64-encoded 32-byte raw Ed25519 private seed from env METADATA_ED25519_PRIVATE_KEY_BASE64.
Requires 'cryptography' package on the CI runner (pip install cryptography).
"""
import argparse
import base64
import datetime
import hashlib
import json
import os
import pathlib
import sys


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True)
    parser.add_argument("--channel", choices=["stable", "beta"], required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--key-id", required=True)
    parser.add_argument("--owner", required=True)
    parser.add_argument("--repo", required=True)
    parser.add_argument("--package-id", default="com.hdplayer.video")
    parser.add_argument("--min-supported-version", type=int, default=1)
    parser.add_argument("--release-notes", default="See GitHub Release notes.")
    parser.add_argument("--known-issues", default="")
    parser.add_argument("--out-dir", required=True)
    args = parser.parse_args()

    apk_path = pathlib.Path(args.apk)
    if not apk_path.is_file():
        print(f"APK not found: {apk_path}", file=sys.stderr)
        return 1

    priv_b64 = os.environ.get("METADATA_ED25519_PRIVATE_KEY_BASE64", "").strip()
    if not priv_b64:
        print("METADATA_ED25519_PRIVATE_KEY_BASE64 is required", file=sys.stderr)
        return 1

    from cryptography.hazmat.primitives.asymmetric.ed25519 import Ed25519PrivateKey

    seed = base64.b64decode(priv_b64)
    if len(seed) != 32:
        print(f"Expected 32-byte raw Ed25519 seed, got {len(seed)}", file=sys.stderr)
        return 1
    priv_key = Ed25519PrivateKey.from_private_bytes(seed)

    digest = sha256_file(apk_path)
    size = apk_path.stat().st_size
    tag = f"v{args.version_name}"
    url = f"https://github.com/{args.owner}/{args.repo}/releases/download/{tag}/{apk_path.name}"
    now_iso = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    metadata = {
        "schemaVersion": 1,
        "keyId": args.key_id,
        "packageId": args.package_id,
        "channel": args.channel,
        "versionName": args.version_name,
        "versionCode": args.version_code,
        "releaseDate": now_iso,
        "minimumSupportedVersion": args.min_supported_version,
        "releaseNotes": args.release_notes,
        "knownIssues": args.known_issues,
        "apkAssetName": apk_path.name,
        "apkDownloadUrl": url,
        "apkSha256": digest,
        "apkSizeBytes": size,
        "assets": [
            {
                "abi": "universal",
                "apkAssetName": apk_path.name,
                "apkDownloadUrl": url,
                "apkSha256": digest,
                "apkSizeBytes": size,
            }
        ],
    }

    raw_bytes = json.dumps(metadata, ensure_ascii=False, indent=2).encode("utf-8")
    sig_bytes = priv_key.sign(raw_bytes)
    assert len(sig_bytes) == 64
    priv_key.public_key().verify(sig_bytes, raw_bytes)

    out_dir = pathlib.Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    meta_file = out_dir / f"update-metadata-{args.channel}.json"
    sig_file = out_dir / f"update-metadata-{args.channel}.json.sig"
    meta_file.write_bytes(raw_bytes)
    sig_file.write_text(base64.b64encode(sig_bytes).decode("ascii"), encoding="ascii")
    print(f"Wrote {meta_file} and verified {sig_file}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
