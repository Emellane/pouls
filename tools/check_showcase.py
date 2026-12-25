#!/usr/bin/env python3
"""Validate the bilingual Pouls showcase and its downloadable artifacts.

Standard library only. Checks:
- identical, duplicate-free section ids on the English and French pages;
- every local link and asset resolves, including same-page anchors;
- no external runtime asset (script, stylesheet, image, font);
- language-switch links use the canonical directory URLs;
- the full APK SHA-256 is displayed and matches dist/ and docs/download/.
"""

from __future__ import annotations

import hashlib
import re
import sys
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs"
PAGES = {
    "en": DOCS / "index.html",
    "fr": DOCS / "fr" / "index.html",
}
EXPECTED_LANG_SWITCH = {
    "en": ("fr/", "fr/"),
    "fr": ("../", "../"),
}
EXTERNAL_SCHEMES = {"http", "https", "mailto", "tel", "data", "javascript"}
RUNTIME_ASSET_TAGS = {"script", "img", "source"}
RUNTIME_LINK_RELS = {"stylesheet", "icon", "preload", "prefetch", "modulepreload"}


class PageParser(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.ids: list[tuple[str, int]] = []
        self.references: list[tuple[str, str, str, int]] = []
        self.lang_links: list[tuple[str, str, int]] = []
        self.data_copies: list[str] = []
        self.external_assets: list[tuple[str, str, int]] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        values = {name: value or "" for name, value in attrs}
        line = self.getpos()[0]
        if values.get("id"):
            self.ids.append((values["id"], line))
        for attr in ("href", "src"):
            ref = values.get(attr)
            if not ref:
                continue
            self.references.append((tag, attr, ref, line))
            parts = urlsplit(ref)
            scheme = parts.scheme.lower()
            if scheme in {"http", "https"} or ref.startswith("//"):
                rel = set(values.get("rel", "").lower().split())
                if tag in RUNTIME_ASSET_TAGS or (tag == "link" and rel & RUNTIME_LINK_RELS):
                    self.external_assets.append((tag, ref, line))
        if "data-lang-switch" in values:
            self.lang_links.append((values.get("href", ""), values.get("data-base-href", ""), line))
        if "data-copy" in values:
            self.data_copies.append(values["data-copy"])


def fail(errors: list[str], message: str) -> None:
    errors.append(message)


def parse_page(path: Path) -> PageParser:
    parser = PageParser()
    parser.feed(path.read_text(encoding="utf-8"))
    parser.close()
    return parser


def resolve_local(
    page: Path,
    ref: str,
    page_ids: dict[Path, set[str]],
    parsed: dict[Path, PageParser],
    errors: list[str],
    line: int,
) -> None:
    parts = urlsplit(ref)
    scheme = parts.scheme.lower()
    if scheme in EXTERNAL_SCHEMES or ref.startswith("//"):
        return
    if scheme:
        fail(errors, f"{page.relative_to(ROOT)}:{line}: unsupported scheme in {ref!r}")
        return

    path = unquote(parts.path)
    if path.startswith("/"):
        target = (DOCS / path.lstrip("/")).resolve()
    elif path:
        target = (page.parent / path).resolve()
    else:
        target = page.resolve()

    if not target.exists():
        fail(errors, f"{page.relative_to(ROOT)}:{line}: missing local target {ref!r} -> {target}")
        return

    if parts.fragment and target in page_ids:
        if parts.fragment not in page_ids[target]:
            fail(
                errors,
                f"{page.relative_to(ROOT)}:{line}: unknown anchor #{parts.fragment} in {path or page.name}",
            )


def check_checksums(errors: list[str]) -> None:
    sums_path = DOCS / "download" / "SHA256SUMS.txt"
    dist_sums_path = ROOT / "dist" / "SHA256SUMS.txt"
    sums = sums_path.read_text(encoding="utf-8")
    if sums_path.read_bytes() != dist_sums_path.read_bytes():
        fail(errors, "docs/download/SHA256SUMS.txt differs from dist/SHA256SUMS.txt")

    apk_match = re.search(r"^\[APK\]\s+(\S+)", sums, re.MULTILINE)
    size_match = re.search(r"^Size \(bytes\)\s*:\s*(\d+)", sums, re.MULTILINE)
    hash_match = re.search(r"^SHA-256 \(file\)\s*:\s*([0-9A-Fa-f]{64})", sums, re.MULTILINE)
    if not (apk_match and size_match and hash_match):
        fail(errors, "cannot parse [APK], Size (bytes) and SHA-256 (file) from docs/download/SHA256SUMS.txt")
        return

    apk_name = apk_match.group(1)
    size = int(size_match.group(1))
    digest = hash_match.group(1).upper()
    for folder in (DOCS / "download", ROOT / "dist"):
        apk = folder / apk_name
        if not apk.is_file():
            fail(errors, f"missing APK {apk}")
            continue
        data = apk.read_bytes()
        if len(data) != size:
            fail(errors, f"{apk} is {len(data)} bytes, checksum file expects {size}")
        actual = hashlib.sha256(data).hexdigest().upper()
        if actual != digest:
            fail(errors, f"{apk} SHA-256 is {actual}, checksum file expects {digest}")

    for lang, page in PAGES.items():
        text = page.read_text(encoding="utf-8")
        if apk_name not in text:
            fail(errors, f"{page.relative_to(ROOT)} does not reference {apk_name}")
        if digest not in text:
            fail(errors, f"{page.relative_to(ROOT)} does not display the full APK SHA-256")
        truncated = digest[:8] + "\u2026"
        if truncated in text:
            fail(errors, f"{page.relative_to(ROOT)} still displays the truncated SHA-256 {truncated!r}")


def main() -> int:
    errors: list[str] = []
    parsed = {lang: parse_page(page) for lang, page in PAGES.items()}
    page_ids = {
        path.resolve(): {identifier for identifier, _ in parsed[lang].ids}
        for lang, path in PAGES.items()
    }

    for lang, page in PAGES.items():
        parser = parsed[lang]
        seen: set[str] = set()
        for identifier, line in parser.ids:
            if identifier in seen:
                fail(errors, f"{page.relative_to(ROOT)}:{line}: duplicate id {identifier!r}")
            seen.add(identifier)

    if page_ids[PAGES["en"].resolve()] != page_ids[PAGES["fr"].resolve()]:
        missing_fr = sorted(page_ids[PAGES["en"].resolve()] - page_ids[PAGES["fr"].resolve()])
        missing_en = sorted(page_ids[PAGES["fr"].resolve()] - page_ids[PAGES["en"].resolve()])
        fail(errors, f"section ids differ: only in EN {missing_fr}, only in FR {missing_en}")

    for lang, page in PAGES.items():
        parser = parsed[lang]
        identifiers = page_ids[page.resolve()]
        for tag, attr, ref, line in parser.references:
            resolve_local(page, ref, page_ids, parsed, errors, line)
        for tag, ref, line in parser.external_assets:
            fail(errors, f"{page.relative_to(ROOT)}:{line}: external runtime asset <{tag}> {ref!r}")
        expected = EXPECTED_LANG_SWITCH[lang]
        if len(parser.lang_links) != 1:
            fail(errors, f"{page.relative_to(ROOT)}: expected one data-lang-switch link, found {len(parser.lang_links)}")
        else:
            href, base_href, line = parser.lang_links[0]
            if (href, base_href) != expected:
                fail(
                    errors,
                    f"{page.relative_to(ROOT)}:{line}: language switch is {(href, base_href)!r}, expected {expected!r}",
                )

    check_checksums(errors)

    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        print(f"SHOWCASE_FAILED ({len(errors)} error(s))", file=sys.stderr)
        return 1

    print(
        "SHOWCASE_OK: "
        f"{len(page_ids[PAGES['en'].resolve()])} shared section ids, "
        "local links/assets, language switches and APK/checksum consistency verified"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
