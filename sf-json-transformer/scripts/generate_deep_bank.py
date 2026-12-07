#!/usr/bin/env python3
"""Generates src/test/resources/transforms/data/deep_bank.json.

Deterministic (fixed seed): re-running produces the same file. The tree is
bank.regions[*] -> countries[*] -> cities[*] -> branches[*] -> accounts[*]
with uneven sizes and a few pinned edge cases that DeepNestingTransformationTest
relies on:

- regions[0].countries[0].cities[0].branches[0]: >= 2 accounts, all with balance
- regions[0].countries[0].cities[1].branches[0]: >= 3 accounts, accounts[1] has no balance
- regions[0].countries[1].cities[0].branches[0].accounts: empty
- regions[1].countries[0].cities[0].branches: empty
- ~5% of the other accounts have no balance
- currencies include JPY and CHF, which the test lookup table does not know

Usage: python3 scripts/generate_deep_bank.py
"""

import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

SEED = 20261206
OUT = Path(__file__).resolve().parent.parent / "src/test/resources/transforms/data/deep_bank.json"

REGIONS = ["AM", "EU", "AS", "AF", "OC"]
CURRENCIES = ["BRL", "USD", "EUR", "JPY", "CHF"]
TAGS = ["vip", "pf", "pj", "gold", "new", "dormant"]
BASE_DATE = datetime(2024, 1, 1, tzinfo=timezone.utc)

rnd = random.Random(SEED)
counter = 0


def account(with_balance=True):
    global counter
    counter += 1
    acc = {"id": f"acc-{counter:05d}"}
    if with_balance:
        acc["balance"] = rnd.randrange(10, 50_000, 10)  # non-zero, divisible by 10
    acc["active"] = rnd.random() < 0.7
    acc["currency"] = rnd.choice(CURRENCIES)
    acc["openedAt"] = (BASE_DATE + timedelta(days=rnd.randrange(0, 900))).strftime(
        "%Y-%m-%dT%H:%M:%SZ"
    )
    acc["tags"] = rnd.sample(TAGS, rnd.randint(0, 3))
    return acc


def accounts(r, c, ci, b):
    if (r, c, ci, b) == (0, 1, 0, 0):
        return []
    if (r, c, ci, b) == (0, 0, 0, 0):
        return [account() for _ in range(rnd.randint(2, 8))]
    if (r, c, ci, b) == (0, 0, 1, 0):
        return [account(), account(with_balance=False)] + [
            account() for _ in range(rnd.randint(1, 8))
        ]
    return [account(with_balance=rnd.random() > 0.05) for _ in range(rnd.randint(0, 14))]


def branches(r, c, ci):
    if (r, c, ci) == (1, 0, 0):
        return []
    n = rnd.randint(1, 6)
    if (r, c, ci) == (0, 1, 0):
        n = max(n, 2)
    return [
        {"id": f"B{r}{c}{ci}{b}", "accounts": accounts(r, c, ci, b)} for b in range(n)
    ]


def cities(r, c):
    n = rnd.randint(2 if (r, c) in {(0, 0), (1, 0)} else 1, 7)
    return [{"name": f"CITY-{r}{c}{ci}", "branches": branches(r, c, ci)} for ci in range(n)]


def countries(r):
    return [
        {"code": f"{REGIONS[r]}{c}", "cities": cities(r, c)}
        for c in range(rnd.randint(2, 6))
    ]


bank = {
    "bank": {
        "name": "SF Bank",
        "meta": {
            "l1": {"l2": {"l3": {"l4": {"l5": {"value": "deep", "nullValue": None}}}}},
            "a b": {"c.d": {"x": {"y": {"z": "special"}}}},
        },
        "regions": [
            {"code": code, "feeRate": r + 2, "countries": countries(r)}
            for r, code in enumerate(REGIONS)
        ],
    }
}

OUT.write_text(json.dumps(bank, indent=1, ensure_ascii=False) + "\n")
print(f"{counter} accounts written to {OUT}")
