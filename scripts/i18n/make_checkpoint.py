#!/usr/bin/env python3
"""Build a verified work-in-progress checkpoint ZIP of IronPulse.

Usage:
    python scripts/i18n/make_checkpoint.py <output.zip> [--staging <dir>]

The archive is assembled from the *working tree*, not from the git object
store: every path reported by ``git ls-files -z`` is read from disk, so
uncommitted edits are captured. Untracked, non-ignored files below
``docs/i18n/``, ``scripts/i18n/`` and ``app/src/main/`` (assets included) are
added as well. Known build, scratch and secret-bearing paths are rejected.

The script is read-only with respect to git: no index, history, remote or
configuration is changed. It never deletes the ZIP and never prints file
contents. The only directory it may delete is the staging directory, and only
when that directory is strictly inside the approved temp root.

Standard library only. Exit codes: 0 success, 1 runtime error, 2 bad invocation.
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
import posixpath
import shutil
import subprocess
import sys
import zipfile

# Approved scratch area. Staging is cleared only when it is strictly inside
# this root, so a user-supplied staging path elsewhere is never destroyed.
TEMP_ROOT = os.path.normpath(r"A:\ToolCache\tmp\opencode")
DEFAULT_STAGING = os.path.normpath(
    r"A:\ToolCache\tmp\opencode\ironpulse-checkpoint-staging"
)

# Untracked content from these trees is added to the checkpoint.
EXTRA_TREES = ("docs/i18n", "scripts/i18n", "app/src/main")

# Exclusions, applied to every candidate as path segments / suffixes / names.
EXCLUDED_SEGMENTS = (
    ".git",
    "build",
    ".gradle",
    ".idea",
    ".kotlin",
    ".artifacts",
    ".androidforge",
    ".tmp",
    "__pycache__",
    "local.properties",
    ".env",
)
EXCLUDED_SUFFIXES = (
    ".apk",
    ".aab",
    ".jks",
    ".keystore",
    ".zip",
    ".log",
)
EXCLUDED_FILENAMES = (
    "resource-validation.json",
    "exercise-validation.json",
    "untranslated-report.txt",
)

READ_CHUNK = 1024 * 1024
ZIP_TIMESTAMP = (1980, 1, 1, 0, 0, 0)  # stable, fixed ZIP entry timestamp


class CheckpointError(Exception):
    """A fatal, user-facing error."""


# --------------------------------------------------------------------------- #
# Path helpers
# --------------------------------------------------------------------------- #

def _rel_key(rel: str) -> str:
    """Case/separator-normalised key for comparing repository-relative paths."""
    return os.path.normcase(rel.replace("\\", "/"))


def _real_key(path: str) -> str:
    return os.path.normcase(os.path.realpath(path))


def _within(path: str, parent: str, strict: bool = True) -> bool:
    """True when *path* is inside *parent* (optionally allowing equality)."""
    child_key = _real_key(path)
    parent_key = _real_key(parent)
    if strict and child_key == parent_key:
        return False
    try:
        return os.path.commonpath([child_key, parent_key]) == parent_key
    except ValueError:
        # Different drives on Windows, or a mixed relative/absolute pair.
        return False


def _safe_rel(rel: str) -> bool:
    rel = rel.replace("\\", "/")
    if not rel or rel.startswith("/") or ":" in rel.split("/")[0]:
        return False
    return all(part not in ("", ".", "..") for part in rel.split("/"))


def is_excluded(rel: str) -> bool:
    """Apply the backup safety exclusions to a POSIX relative path."""
    parts = [part.lower() for part in rel.replace("\\", "/").split("/") if part]
    for part in parts:
        if part in EXCLUDED_SEGMENTS:
            return True
        for suffix in EXCLUDED_SUFFIXES:
            if part.endswith(suffix):
                return True
    if posixpath.basename(rel.replace("\\", "/")).lower() in EXCLUDED_FILENAMES:
        return True
    return False


# --------------------------------------------------------------------------- #
# Read-only git helpers
# --------------------------------------------------------------------------- #

def discover_root() -> str:
    script_dir = os.path.dirname(os.path.abspath(__file__))
    try:
        proc = subprocess.run(
            ["git", "rev-parse", "--show-toplevel"],
            cwd=script_dir,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )
        if proc.returncode == 0:
            raw = proc.stdout.decode("utf-8", "surrogateescape").strip()
            if raw:
                return os.path.abspath(raw)
    except OSError:
        pass
    # Fallback: this file lives at <root>/scripts/i18n/make_checkpoint.py.
    candidate = os.path.abspath(os.path.join(script_dir, os.pardir, os.pardir))
    if os.path.isdir(os.path.join(candidate, ".git")):
        return candidate
    raise CheckpointError("could not locate the repository root")


def _git(root: str, *args: str) -> subprocess.CompletedProcess:
    try:
        proc = subprocess.run(
            ["git", *args],
            cwd=root,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )
    except OSError as exc:
        raise CheckpointError("cannot run git: {}".format(exc)) from exc
    if proc.returncode != 0:
        detail = proc.stderr.decode("utf-8", "replace").strip().splitlines()
        last = detail[-1] if detail else "no detail"
        raise CheckpointError(
            "git {} failed (exit {}): {}".format(args[0], proc.returncode, last)
        )
    return proc


def git_identity(root: str) -> tuple[str, str]:
    head = _git(root, "rev-parse", "HEAD").stdout.decode("utf-8", "replace").strip()
    branch = (
        _git(root, "rev-parse", "--abbrev-ref", "HEAD")
        .stdout.decode("utf-8", "replace")
        .strip()
    )
    return head, branch or "HEAD"


def tracked_paths(root: str) -> dict[str, str]:
    """Return {normalised key: POSIX relative path} for all git-tracked files."""
    proc = _git(root, "ls-files", "-z")
    result: dict[str, str] = {}
    for raw in proc.stdout.split(b"\0"):
        if not raw:
            continue
        rel = os.fsdecode(raw).replace("\\", "/")
        if not _safe_rel(rel) or is_excluded(rel):
            continue
        result.setdefault(_rel_key(rel), rel)
    return result


def filter_git_ignored(root: str, rels: list[str]) -> list[str]:
    """Drop git-ignored candidates; keep them all if the check is unavailable."""
    if not rels:
        return rels
    payload = b"\0".join(r.encode("utf-8", "surrogateescape") for r in rels) + b"\0"
    try:
        proc = subprocess.run(
            ["git", "check-ignore", "-z", "--stdin"],
            cwd=root,
            input=payload,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )
    except OSError:
        return rels  # git missing: exclusion rules still protect the archive
    if proc.returncode not in (0, 1):
        return rels  # unsupported/erring git: treat the check as unavailable
    ignored = {
        _rel_key(os.fsdecode(raw).replace("\\", "/"))
        for raw in proc.stdout.split(b"\0")
        if raw
    }
    if not ignored:
        return rels
    return [rel for rel in rels if _rel_key(rel) not in ignored]


# --------------------------------------------------------------------------- #
# Candidate collection and archive writing
# --------------------------------------------------------------------------- #

def untracked_candidates(root: str, tracked_keys: set[str]) -> list[str]:
    candidates: dict[str, str] = {}
    dir_segments = set(EXCLUDED_SEGMENTS)
    for tree in EXTRA_TREES:
        base = os.path.join(root, *tree.split("/"))
        if not os.path.isdir(base):
            continue
        for current, dirs, files in os.walk(base, topdown=True, followlinks=False):
            dirs[:] = sorted(
                name for name in dirs if name.lower() not in dir_segments
            )
            for name in sorted(files):
                full = os.path.join(current, name)
                if os.path.islink(full):
                    continue
                rel = os.path.relpath(full, root).replace(os.sep, "/")
                if not _safe_rel(rel) or is_excluded(rel):
                    continue
                key = _rel_key(rel)
                if key in tracked_keys or key in candidates:
                    continue
                candidates[key] = rel
    return filter_git_ignored(root, list(candidates.values()))


def collect_files(root: str) -> tuple[list[str], int, int]:
    """Return (sorted POSIX paths, missing-tracked count, skipped-link count)."""
    tracked = tracked_paths(root)
    entries: dict[str, str] = {}
    missing = 0
    links = 0
    for key, rel in tracked.items():
        full = os.path.join(root, *rel.split("/"))
        if os.path.islink(full):
            links += 1
            continue
        if not os.path.isfile(full):
            missing += 1
            continue
        entries.setdefault(key, rel)

    for rel in untracked_candidates(root, set(tracked)):
        entries.setdefault(_rel_key(rel), rel)

    ordered = sorted(entries.values(), key=lambda rel: rel.replace("\\", "/"))
    return ordered, missing, links


def write_zip(root: str, rels: list[str], output: str) -> None:
    parent = os.path.dirname(output)
    if parent and not os.path.isdir(parent):
        os.makedirs(parent, exist_ok=True)
    with zipfile.ZipFile(
        output, "w", compression=zipfile.ZIP_DEFLATED, allowZip64=True
    ) as archive:
        for rel in rels:
            full = os.path.join(root, *rel.split("/"))
            with open(full, "rb") as handle:
                data = handle.read()
            info = zipfile.ZipInfo(filename=rel, date_time=ZIP_TIMESTAMP)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o600 << 16
            archive.writestr(info, data)


def prepare_staging(staging: str, root: str) -> str:
    """Resolve the staging dir and clear it only when it is safely in TEMP_ROOT."""
    staging_abs = os.path.abspath(staging)
    if _within(staging_abs, root, strict=False):
        raise CheckpointError("staging directory must be outside the repository")
    if _within(staging_abs, TEMP_ROOT, strict=True):
        if os.path.islink(staging_abs):
            os.unlink(staging_abs)
        elif os.path.isdir(staging_abs):
            shutil.rmtree(staging_abs)
    os.makedirs(staging_abs, exist_ok=True)
    return staging_abs


def verify_zip(output: str, staging: str) -> tuple[str, int, int, int]:
    """Return (sha256, zip size, entry count, uncompressed bytes)."""
    digest = hashlib.sha256()
    with open(output, "rb") as handle:
        for chunk in iter(lambda: handle.read(READ_CHUNK), b""):
            digest.update(chunk)
    size = os.path.getsize(output)
    with zipfile.ZipFile(output, "r") as archive:
        bad_entry = archive.testzip()
        if bad_entry is not None:
            raise CheckpointError("ZIP failed CRC check at: {}".format(bad_entry))
        infos = archive.infolist()
        entry_count = len(infos)
        uncompressed = sum(info.file_size for info in infos)
        archive.extractall(staging)  # proves every entry can be read back
    return digest.hexdigest(), size, entry_count, uncompressed


# --------------------------------------------------------------------------- #
# Entry point
# --------------------------------------------------------------------------- #

def parse_args(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Create a verified, backup-safe WIP checkpoint ZIP of IronPulse."
    )
    parser.add_argument("output", help="path of the ZIP to create (must be outside the repo)")
    parser.add_argument(
        "--staging",
        default=DEFAULT_STAGING,
        help="verification extraction directory (default: %(default)s)",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(sys.argv[1:] if argv is None else argv)
    try:
        root = discover_root()
        output = os.path.abspath(args.output)
        if _within(output, root, strict=False):
            raise CheckpointError(
                "output path is inside the repository; choose a ZIP path outside {}".format(root)
            )
        if os.path.isdir(output):
            raise CheckpointError("output path is an existing directory: {}".format(output))

        staging = prepare_staging(args.staging, root)
        rels, missing, links = collect_files(root)
        if missing:
            print(
                "warning: skipped {} tracked path(s) absent from the working tree".format(missing),
                file=sys.stderr,
            )
        if links:
            print(
                "warning: skipped {} symlink path(s)".format(links),
                file=sys.stderr,
            )

        write_zip(root, rels, output)
        sha256, size, count, uncompressed = verify_zip(output, staging)
        head, branch = git_identity(root)

        manifest = {
            "tool": "make_checkpoint.py",
            "zip_path": output,
            "sha256": sha256,
            "size": size,
            "entry_count": count,
            "uncompressed_bytes": uncompressed,
            "created_at": dt.datetime.now(dt.timezone.utc).isoformat(),
            "git_head": head,
            "git_branch": branch,
            "head": head,
            "branch": branch,
            "git": {"head": head, "branch": branch},
            "staging_dir": staging,
            "included": ["<git ls-files -z, read from working tree>", *EXTRA_TREES],
            "exclusions": {
                "path_segments": list(EXCLUDED_SEGMENTS),
                "suffixes": list(EXCLUDED_SUFFIXES),
                "file_names": list(EXCLUDED_FILENAMES),
            },
            "exclusion_list": [
                *EXCLUDED_SEGMENTS,
                *EXCLUDED_SUFFIXES,
                *EXCLUDED_FILENAMES,
            ],
            "verification": {
                "crc_checked": True,
                "all_entries_extracted": True,
                "entry_count": count,
            },
        }
        manifest_path = output + ".manifest.json"
        with open(manifest_path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(manifest, handle, indent=2, sort_keys=True, ensure_ascii=True)
            handle.write("\n")

        print("checkpoint:", output)
        print("manifest:", manifest_path)
        print("entries:", count, "uncompressed_bytes:", uncompressed)
        print("zip_bytes:", size, "sha256:", sha256)
        print("git_head:", head, "git_branch:", branch)
        return 0
    except CheckpointError as exc:
        print("error: {}".format(exc), file=sys.stderr)
        return 1
    except (OSError, zipfile.BadZipFile, zipfile.LargeZipFile) as exc:
        print("error: {}".format(exc), file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
