"""Prints the unit test line coverage per package as a Markdown table.

Run after: gradlew createDebugUnitTestCoverageReport
Usage:     python scripts/coverage_summary.py [path/to/report.xml]
"""
import sys
import xml.etree.ElementTree as ET

DEFAULT_REPORT = "app/build/reports/coverage/test/debug/report.xml"
PREFIX = "dev/blacktea/videoplayer"


def line_counts(element):
    for counter in element.findall("counter"):
        if counter.get("type") == "LINE":
            covered = int(counter.get("covered"))
            return covered, covered + int(counter.get("missed"))
    return 0, 0


def percent(covered, total):
    return "-" if total == 0 else f"{round(100 * covered / total)}%"


def main():
    root = ET.parse(sys.argv[1] if len(sys.argv) > 1 else DEFAULT_REPORT).getroot()
    print("| Package | Lines covered | Coverage |")
    print("|---|---|---|")
    for package in sorted(root.findall("package"), key=lambda p: p.get("name")):
        covered, total = line_counts(package)
        name = package.get("name").removeprefix(PREFIX).strip("/").replace("/", ".") or "(root)"
        print(f"| `{name}` | {covered} / {total} | {percent(covered, total)} |")
    covered, total = line_counts(root)
    print(f"| **All** | **{covered} / {total}** | **{percent(covered, total)}** |")


if __name__ == "__main__":
    main()
