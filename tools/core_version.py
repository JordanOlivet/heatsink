# /// script
# requires-python = ">=3.11"
# dependencies = []
# ///
"""Heatsink: Core's version against what was released (ADR-020), a step of tools/check.py and of the releases.

Render and Tick each embed the Core they were built with, and Fabric loads one of them: the newest version. Two
different Cores under one version would leave it to chance which one both mods run with, and a Core numbered below
a released one would lose to older code. So Core's version is the highest released one with the same content, or a
higher one. The released versions are read at the mods' tags; a clone without tags (CI's) has none to compare with,
and says so.
"""
from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[1]
PROPERTIES = "mods/core/gradle.properties"
# What makes Core's jar, with its properties, compared apart: their version is the one line allowed to change.
PACKED = ["mods/core/src/main", "mods/core/build.gradle"]
VERSION = re.compile(r"^version=(\d+)\.(\d+)\.(\d+)\s*$", re.MULTILINE)


def git(*arguments: str) -> subprocess.CompletedProcess[str]:
    # Each caller reads the exit code: a tag without Core, or a difference, is an answer.
    return subprocess.run(["git", *arguments], check=False, cwd=REPO, capture_output=True, text=True, encoding="utf-8")


def version_in(properties: str, where: str) -> tuple[int, ...]:
    found = VERSION.search(properties)
    if found is None:
        raise SystemExit(f"no version=X.Y.Z in {PROPERTIES} {where}")
    return tuple(int(part) for part in found.groups())


def settings(properties: str) -> list[str]:
    """The properties without the version and the comments."""
    return [line.strip() for line in VERSION.sub("", properties).splitlines() if line.strip() and not line.startswith("#")]


def changed_since(tag: str, released: str, current: str) -> bool:
    difference = git("diff", "--quiet", tag, "--", *PACKED)
    if difference.returncode not in (0, 1):
        raise SystemExit(f"git cannot compare Core with {tag}: {difference.stderr.strip()}")
    # git diff leaves out a file not added yet.
    added = git("ls-files", "--others", "--exclude-standard", "--", *PACKED).stdout.strip()
    return difference.returncode == 1 or bool(added) or settings(released) != settings(current)


def main() -> int:
    current = (REPO / PROPERTIES).read_text(encoding="utf-8")
    version = version_in(current, "here")
    name = ".".join(map(str, version))
    listed = git("tag", "--list", "*/v*")
    if listed.returncode != 0:
        raise SystemExit(f"git cannot list the release tags: {listed.stderr.strip()}")
    tags = listed.stdout.split()
    embedding = 0
    for tag in tags:
        released = git("show", f"{tag}:{PROPERTIES}")
        if released.returncode != 0:
            continue  # released before Core
        embedding += 1
        embedded = version_in(released.stdout, f"at {tag}")
        if version < embedded:
            raise SystemExit(f"Core {name} is below the {'.'.join(map(str, embedded))} that {tag} embeds: raise version= in {PROPERTIES}")
        if version == embedded and changed_since(tag, released.stdout, current):
            raise SystemExit(f"Core changed since {tag}, which embeds the same version {name}: raise version= in {PROPERTIES}")
    print(f"Core {name}: {len(tags)} release tags here, {embedding} of them with a Core")
    return 0


if __name__ == "__main__":
    sys.exit(main())
