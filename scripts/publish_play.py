#!/usr/bin/env python3
"""Upload a signed AAB to Google Play via the Publishing API v3.

Runs locally. Needs a service-account JSON key with release permissions on the
app (Play Console -> Users and permissions).

    py -3 scripts/publish_play.py --track internal
    py -3 scripts/publish_play.py --track production --status draft

Deps:  py -3 -m pip install google-auth requests
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
DEFAULT_AAB = REPO_ROOT / "app/build/outputs/bundle/release/app-release.aab"
DEFAULT_PACKAGE = "be.wolf.metalfinds"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"
API = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications"
UPLOAD_API = "https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications"


def fail(msg: str) -> "NoReturn":  # type: ignore[valid-type]
    print(f"ERROR: {msg}", file=sys.stderr)
    raise SystemExit(1)


def load_token(sa_path: Path) -> str:
    try:
        from google.oauth2 import service_account
        from google.auth.transport.requests import Request
    except ImportError:
        fail("missing deps. Run:  py -3 -m pip install google-auth requests")

    creds = service_account.Credentials.from_service_account_file(
        str(sa_path), scopes=[SCOPE]
    )
    creds.refresh(Request())
    return creds.token


def main() -> None:
    p = argparse.ArgumentParser(description="Publish an AAB to Google Play.")
    p.add_argument("--track", default=None,
                   choices=["internal", "alpha", "beta", "production"])
    p.add_argument("--check", action="store_true",
                   help="verify credentials and Play permissions only; no AAB needed")
    p.add_argument("--status", default="draft",
                   choices=["draft", "completed", "inProgress"],
                   help="draft = created but not live until you confirm in the console")
    p.add_argument("--rollout", type=float, default=None,
                   help="user fraction 0-1, required when --status inProgress")
    p.add_argument("--aab", type=Path, default=DEFAULT_AAB)
    p.add_argument("--package", default=DEFAULT_PACKAGE)
    p.add_argument("--notes", default=None, help="release notes text")
    p.add_argument("--notes-file", type=Path, default=None)
    p.add_argument("--language", default="en-US")
    p.add_argument("--service-account", type=Path, default=None,
                   help="path to service-account JSON "
                        "(default: $PLAY_SERVICE_ACCOUNT_JSON, else play-service-account.json)")
    p.add_argument("--dry-run", action="store_true",
                   help="authenticate and validate, but do not commit the edit")
    args = p.parse_args()

    import requests

    if not args.check and not args.track:
        fail("--track is required (or use --check to test credentials only)")
    if args.status == "inProgress" and args.rollout is None:
        fail("--status inProgress requires --rollout (e.g. --rollout 0.2)")

    sa = args.service_account or Path(
        os.environ.get("PLAY_SERVICE_ACCOUNT_JSON",
                       REPO_ROOT / "play-service-account.json")
    )
    if not sa.is_file():
        fail(f"service-account JSON not found: {sa}\n"
             "       Create one in Play Console -> Setup -> API access.")

    if not args.check and not args.aab.is_file():
        fail(f"AAB not found: {args.aab}\n"
             "       Build it first:  ./gradlew :app:bundleRelease")

    notes = args.notes
    if args.notes_file:
        if not args.notes_file.is_file():
            fail(f"notes file not found: {args.notes_file}")
        notes = args.notes_file.read_text(encoding="utf-8").strip()

    if args.check:
        print(f"package : {args.package}")
        print("-> authenticating")
        token = load_token(sa)
        s_ = requests.Session()
        s_.headers["Authorization"] = f"Bearer {token}"
        print("   token acquired")
        print("-> opening a test edit")
        r = s_.post(f"{API}/{args.package}/edits")
        if not r.ok:
            fail("edits.insert failed [" + str(r.status_code) + "]: "
                 + r.text[:600]
                 + "  |  401/403 usually means the service account has not"
                 + " been granted access to this app in Play Console, or the"
                 + " grant has not propagated yet.")
        edit_id = r.json()["id"]
        s_.delete(f"{API}/{args.package}/edits/{edit_id}")
        print(f"   edit {edit_id} opened and discarded")
        print("")
        print("Credentials and permissions OK.")
        return

    size_mb = args.aab.stat().st_size / 1024 / 1024
    print(f"package : {args.package}")
    print(f"aab     : {args.aab.name} ({size_mb:.1f} MB)")
    print(f"track   : {args.track}")
    print(f"status  : {args.status}"
          + (f" @ {args.rollout:.0%}" if args.rollout is not None else ""))
    print()

    token = load_token(sa)
    s = requests.Session()
    s.headers["Authorization"] = f"Bearer {token}"

    def check(r, what: str):
        if not r.ok:
            fail(f"{what} failed [{r.status_code}]: {r.text[:600]}")
        return r.json() if r.content else {}

    base = f"{API}/{args.package}"

    print("-> opening edit")
    edit_id = check(s.post(f"{base}/edits"), "edits.insert")["id"]

    try:
        print("-> uploading bundle (this takes a moment)")
        with args.aab.open("rb") as fh:
            r = s.post(
                f"{UPLOAD_API}/{args.package}/edits/{edit_id}/bundles",
                params={"uploadType": "media"},
                headers={"Content-Type": "application/octet-stream"},
                data=fh,
            )
        version_code = check(r, "bundles.upload")["versionCode"]
        print(f"   uploaded versionCode {version_code}")

        release: dict = {"versionCodes": [str(version_code)], "status": args.status}
        if args.rollout is not None:
            release["userFraction"] = args.rollout
        if notes:
            release["releaseNotes"] = [{"language": args.language, "text": notes}]

        print(f"-> assigning to '{args.track}'")
        check(
            s.put(f"{base}/edits/{edit_id}/tracks/{args.track}",
                  json={"track": args.track, "releases": [release]}),
            "tracks.update",
        )

        if args.dry_run:
            print("-> dry run: deleting edit without committing")
            s.delete(f"{base}/edits/{edit_id}")
            print("\nDry run OK. Nothing was published.")
            return

        print("-> committing")
        check(s.post(f"{base}/edits/{edit_id}:commit"), "edits.commit")

    except SystemExit:
        s.delete(f"{base}/edits/{edit_id}")
        raise

    print()
    if args.status == "draft":
        print(f"Done. versionCode {version_code} is a DRAFT on '{args.track}'.")
        print("Open Play Console -> Test and release to review and roll it out.")
    else:
        print(f"Done. versionCode {version_code} released to '{args.track}'.")


if __name__ == "__main__":
    main()
