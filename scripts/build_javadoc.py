#!/usr/bin/env python3
"""Generates browsable HTML Javadoc for BarelyTinkered's public API packages (com.itmecasey.barelytinkered.api.*).

Usage:
    python scripts/build_javadoc.py [--version 26.3] [--out build/docs/javadoc]
"""
import argparse
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def find_javadoc():
    home = os.environ.get("JAVA_HOME")
    if home:
        found = shutil.which("javadoc", path=str(Path(home) / "bin"))
        if found:
            return found
    found = shutil.which("javadoc")
    if not found:
        sys.exit("javadoc not found; set JAVA_HOME")
    return found


def main():
    parser = argparse.ArgumentParser(description="Build BarelyTinkered public API Javadoc.")
    parser.add_argument("--version", default="26.3", help="Version module to pair with common/ (default: 26.3)")
    parser.add_argument("--out", default=str(ROOT / "build" / "docs" / "javadoc"), help="Output directory")
    args = parser.parse_args()

    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    source_roots = [
        ROOT / "common" / "src" / "main" / "java",
        ROOT / f"version-{args.version}" / "src" / "main" / "java",
    ]
    sources = sorted(
        str(p)
        for src in source_roots
        if src.is_dir()
        for p in (src / "com" / "itmecasey" / "barelytinkered" / "api").rglob("*.java")
    )
    if not sources:
        sys.exit(f"No API source files found for version {args.version}.")

    cmd = [
        find_javadoc(),
        "-d", str(out_dir),
        "-windowtitle", f"BarelyTinkered API ({args.version})",
        "-doctitle", f"BarelyTinkered Public API ({args.version})",
        "-Xdoclint:none",
        "--ignore-source-errors",
        "-quiet",
        *sources,
    ]
    print(f"Generating Javadoc for {len(sources)} common/version-{args.version} API files -> {out_dir}")
    res = subprocess.run(cmd, text=True)
    if res.returncode != 0:
        sys.exit(res.returncode)
    print(f"Done: {out_dir / 'index.html'}")


if __name__ == "__main__":
    main()
