#!/usr/bin/env python3
"""Fails if a library inside the app has a known vulnerability.

Reads the output of `gradlew :app:dependencies` on stdin and looks up every
library in OSV (https://osv.dev), a free public database that needs no key.
"""

import json
import re
import sys
import urllib.request

LINE = re.compile(r"--- ([\w.-]+):([\w.-]+)(?::(\{[^}]*\}|[^\s:]+))?(?: -> ([^\s:]+))?")
# An old release with published advisories, to prove that the lookup works.
CONTROL = ("org.json:json", "20180813")


def shipped_libraries(text):
    found = set()
    for group, name, declared, resolved in LINE.findall(text):
        found.add((f"{group}:{name}", resolved or declared.strip("{}").split()[-1]))
    return sorted(found)


def main():
    libraries = shipped_libraries(sys.stdin.read())
    if not libraries:
        sys.exit("No libraries found in the Gradle output")
    queries = [
        {"package": {"ecosystem": "Maven", "name": name}, "version": version}
        for name, version in [CONTROL, *libraries]
    ]
    request = urllib.request.Request(
        "https://api.osv.dev/v1/querybatch",
        data=json.dumps({"queries": queries}).encode(),
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        control, *results = json.load(response)["results"]
    if not control.get("vulns"):
        sys.exit("The vulnerability lookup is not working")

    vulnerable = False
    for (name, version), result in zip(libraries, results, strict=True):
        ids = [v["id"] for v in result.get("vulns", [])]
        print(f"{name}:{version}", *(ids or ["ok"]))
        vulnerable = vulnerable or bool(ids)
    if vulnerable:
        sys.exit("A library in the app has a known vulnerability")
    print(f"{len(libraries)} libraries checked, none with a known vulnerability")


if __name__ == "__main__":
    main()
