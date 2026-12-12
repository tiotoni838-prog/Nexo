#!/usr/bin/env python3
"""Render Cloudflare Worker bindings on a CI runner from Actions variables."""
from __future__ import annotations

import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "services" / "content-api" / "wrangler.toml"


def required(name: str) -> str:
    value = os.environ.get(name, "").strip()
    if not value:
        raise ValueError(f"Missing required environment variable: {name}")
    return value


def main() -> int:
    try:
        account_id = required("CLOUDFLARE_ACCOUNT_ID")
        namespace_id = required("NEWS_KV_NAMESPACE_ID")
        bucket_name = required("NEXO_NEWS_R2_BUCKET")
        if not re.fullmatch(r"[a-fA-F0-9]{32}", account_id):
            raise ValueError("CLOUDFLARE_ACCOUNT_ID must be a 32-character hexadecimal ID.")
        if not re.fullmatch(r"[a-fA-F0-9]{32}", namespace_id):
            raise ValueError("NEWS_KV_NAMESPACE_ID must be a 32-character hexadecimal ID.")
        if not re.fullmatch(r"[a-z0-9][a-z0-9-]{1,61}[a-z0-9]", bucket_name):
            raise ValueError("NEXO_NEWS_R2_BUCKET is not a valid R2 bucket name.")
        source = CONFIG.read_text(encoding="utf-8")
        source = source.replace(
            'id = "REPLACE_WITH_CLOUDFLARE_KV_NAMESPACE_ID"',
            f'id = "{namespace_id}"',
        )
        source = source.replace(
            'bucket_name = "REPLACE_WITH_NEXO_RED_NEWS_IMAGES_BUCKET"',
            f'bucket_name = "{bucket_name}"',
        )
        if "REPLACE_WITH_CLOUDFLARE_KV_NAMESPACE_ID" in source or (
            "REPLACE_WITH_NEXO_RED_NEWS_IMAGES_BUCKET" in source
        ):
            raise ValueError("Could not replace the placeholder binding IDs in wrangler.toml.")
        if not re.search(r"(?m)^account_id\s*=", source):
            source = source.replace(
                'compatibility_date = "2026-12-12"',
                'compatibility_date = "2026-12-12"\n'
                f'account_id = "{account_id}"',
                1,
            )
        else:
            source = re.sub(
                r'(?m)^account_id\s*=\s*"[^"]+"',
                f'account_id = "{account_id}"',
                source,
                count=1,
            )
        CONFIG.write_text(source, encoding="utf-8")
        print("Cloudflare Worker configuration rendered on the CI runner.")
        return 0
    except (OSError, ValueError) as error:
        print(f"::error::{error}")
        return 1


if __name__ == "__main__":
    sys.exit(main())
