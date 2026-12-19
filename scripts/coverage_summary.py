"""Runs the unit tests with coverage and updates the coverage table in docs/guides/testing.md.

Usage:  python scripts/coverage_summary.py             run the tests, then update the guide
        python scripts/coverage_summary.py --no-run    reuse the last report, then update the guide
        python scripts/coverage_summary.py --print     only print the table, leave the guide alone

The guide holds the table between the two marker comments below. Everything between them is rewritten.
"""
import datetime
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPORT = os.path.join(ROOT, "app/build/reports/coverage/test/debug/report.xml")
GUIDE = os.path.join(ROOT, "docs/guides/testing.md")
BUILD_FILE = os.path.join(ROOT, "app/build.gradle.kts")
GRADLE = os.path.join(ROOT, "gradlew.bat" if os.name == "nt" else "gradlew")
PREFIX = "dev/blacktea/videoplayer"
START, END = "<!-- coverage:start -->", "<!-- coverage:end -->"

# The table rows, in order. "view" also takes in view.components and view.theme.
GROUPS = [
    ("controller", "`controller`"),
    ("util", "`util`"),
    ("model", "`model`"),
    ("view", "`view` (all)"),
    ("", "`(root)` (`MainActivity`)"),
]


def line_counts(element):
    for counter in element.findall("counter"):
        if counter.get("type") == "LINE":
            covered = int(counter.get("covered"))
            return covered, covered + int(counter.get("missed"))
    return 0, 0


def percent(covered, total):
    return "-" if total == 0 else f"{round(100 * covered / total)}%"


def group_totals(root):
    """Lines covered and total per group, summed over the packages in each."""
    totals = {key: [0, 0] for key, _ in GROUPS}
    for package in root.findall("package"):
        top = package.get("name").removeprefix(PREFIX).strip("/").split("/")[0]
        covered, total = line_counts(package)
        totals[top][0] += covered
        totals[top][1] += total
    return totals


def version_name():
    with open(BUILD_FILE, encoding="utf-8-sig") as file:
        return re.search(r'versionName\s*=\s*"([^"]+)"', file.read()).group(1)


def build_block(root):
    totals = group_totals(root)
    lines = [
        f"Line coverage of the unit tests, measured with JaCoCo. These numbers are from "
        f"{datetime.date.today().isoformat()}, at version {version_name()}.",
        "",
        "| Package | Lines covered | Coverage |",
        "|---|---|---|",
    ]
    for key, label in GROUPS:
        covered, total = totals[key]
        lines.append(f"| {label} | {covered} / {total} | {percent(covered, total)} |")
    covered, total = line_counts(root)
    lines.append(f"| **All** | **{covered} / {total}** | **{percent(covered, total)}** |")
    logic = totals["controller"][0] + totals["util"][0], totals["controller"][1] + totals["util"][1]
    lines += ["", f"The business logic in `controller` and `util` is covered {percent(*logic)} together."]
    return "\n".join(lines)


def update_guide(block):
    with open(GUIDE, encoding="utf-8", newline="") as file:
        text = file.read()
    pattern = re.compile(re.escape(START) + r".*?" + re.escape(END), re.DOTALL)
    if not pattern.search(text):
        sys.exit(f"Markers {START} and {END} not found in {GUIDE}")
    newline = "\r\n" if "\r\n" in text else "\n"
    replacement = START + newline + block.replace("\n", newline) + newline + END
    with open(GUIDE, "w", encoding="utf-8", newline="") as file:
        file.write(pattern.sub(lambda _: replacement, text))


def main():
    args = sys.argv[1:]
    if "--no-run" not in args:
        # Fails on a red test, so the guide never gets numbers from a broken build.
        subprocess.run([GRADLE, "createDebugUnitTestCoverageReport", "--console=plain", "-q"], cwd=ROOT, check=True)
    block = build_block(ET.parse(REPORT).getroot())
    if "--print" in args:
        print(block)
    else:
        update_guide(block)
        print(block)
        print(f"\nUpdated {os.path.relpath(GUIDE, ROOT)}")


if __name__ == "__main__":
    main()
