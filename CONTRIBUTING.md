# Adding headphones to the database

File: `androidApp/src/main/assets/reference_headphones.json` (the app bundles it and can also download it from here).

## Rules
1. Use only **official manufacturer specs** or **published lab measurements**, and put the link in `source`. No guesses, no values from memory.
2. Do not bulk-copy third-party databases (Reference Audio Analyzer, RTINGS, ...). Single values with a link are fine.
3. Units matter: `PER_MILLIWATT` = dB SPL/mW, `PER_VOLT` = dB SPL/V. A sheet saying "108 dB @ 3 mW" must be converted: 108 - 10·log10(3) = 103.2 dB/mW. If the unit is unclear, do not add the model.
4. `MAX_OUTPUT_SPL` is only for USB-C earphones with a built-in DAC whose maker publishes a maximum output level.
5. Wireless (`BLUETOOTH`) entries are name-only (placeholders `100.0` / `PER_MILLIWATT` / `32.0`): the app does not use their driver specs.
6. Same name and connection type are merged, so do not duplicate.

## Entry format
json
{
"name": "Panasonic RP-HJE125",
"aliases": ["RP-HJE125E"],
"connectionType": "WIRED_3_5MM",
"sensitivityDb": 97.0,
"sensitivityReference": "PER_MILLIWATT",
"impedanceOhms": 16.0,
"source": "Panasonic official specs: https://..."
}
## Checking
`python3 scripts/validate_db.py`. CI runs the same check on every pull request.
