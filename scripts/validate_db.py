#!/usr/bin/env python3
"""Перевіряє reference_headphones.json: ті самі межі, що й у застосунку (ReferenceMerge.isValid)."""
import json
import re
import sys
from pathlib import Path

PATH = Path(__file__).resolve().parent.parent / "androidApp/src/main/assets/reference_headphones.json"
TYPES = {"WIRED_3_5MM", "USB_C", "BLUETOOTH"}
REFS = {"PER_MILLIWATT", "PER_VOLT", "MAX_OUTPUT_SPL"}


def norm(text):
    return re.sub(r"[^\w]+", " ", text.lower()).strip()


def is_number(value):
    return isinstance(value, (int, float)) and not isinstance(value, bool)


def main():
    try:
        data = json.loads(PATH.read_text(encoding="utf-8"))
    except Exception as exc:
        print(f"ERROR: файл не читається як JSON: {exc}")
        return 1
    if not isinstance(data, list):
        print("ERROR: очікується масив записів")
        return 1

    errors, warnings, seen = [], [], set()
    for i, entry in enumerate(data):
        label = f"#{i + 1}"
        if not isinstance(entry, dict):
            errors.append(f"{label}: запис має бути об'єктом")
            continue
        name = entry.get("name")
        label = f"#{i + 1} {name}"
        ctype, ref = entry.get("connectionType"), entry.get("sensitivityReference")
        sens, imp = entry.get("sensitivityDb"), entry.get("impedanceOhms")
        source, aliases = entry.get("source"), entry.get("aliases", [])

        if not isinstance(name, str) or not name.strip() or len(name) > 80:
            errors.append(f"{label}: назва порожня або довша за 80 символів")
        if ctype not in TYPES:
            errors.append(f"{label}: connectionType має бути одним із {sorted(TYPES)}")
        if ref not in REFS:
            errors.append(f"{label}: sensitivityReference має бути одним із {sorted(REFS)}")
        if ref == "MAX_OUTPUT_SPL" and ctype != "USB_C":
            errors.append(f"{label}: MAX_OUTPUT_SPL лише для USB_C")
        if not is_number(sens) or not (70 <= sens <= (120 if ref == "MAX_OUTPUT_SPL" else 140)):
            errors.append(f"{label}: sensitivityDb поза допустимими межами")
        if not is_number(imp) or not (0 < imp <= 1000):
            errors.append(f"{label}: impedanceOhms має бути в (0; 1000]")
        if not isinstance(source, str) or not source.strip() or len(source) > 300:
            errors.append(f"{label}: source порожнє або довше за 300 символів")
        elif ctype != "BLUETOOTH" and "http" not in source:
            warnings.append(f"{label}: у source бажано вказати посилання")
        if not isinstance(aliases, list) or len(aliases) > 10 or \
                any(not isinstance(a, str) or len(a) > 80 for a in aliases):
            errors.append(f"{label}: aliases — до 10 рядків по 80 символів")
        if isinstance(name, str):
            key = f"{norm(name)}|{ctype}"
            if key in seen:
                errors.append(f"{label}: дубль (та сама назва й тип)")
            seen.add(key)

    for w in warnings:
        print(f"WARNING: {w}")
    for e in errors:
        print(f"ERROR: {e}")
    print(f"Записів: {len(data)}, помилок: {len(errors)}, попереджень: {len(warnings)}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
