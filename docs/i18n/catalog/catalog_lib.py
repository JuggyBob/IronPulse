# -*- coding: utf-8 -*-
"""Shared parsing / normalization helpers for the IronPulse UI string catalog.

This module is read-only with respect to the project source: it only parses the
audit CSV produced earlier. It is used by build_catalog.py and explore.py.
"""
import csv
import re
import unicodedata

CSV_PATH = r"A:\Projects\Active\IronPulse\Internal\docs\i18n\audit\ui-strings.csv"

# --- Kotlin string literal parsing ------------------------------------------------

def unescape_kotlin(body: str) -> str:
    """Unescape the body of a Kotlin escaped string literal (no surrounding quotes)."""
    out = []
    i = 0
    simple = {
        "n": "\n", "t": "\t", "r": "\r", "b": "\b", "f": "\f",
        '"': '"', "'": "'", "\\": "\\", "$": "$",
    }
    while i < len(body):
        c = body[i]
        if c == "\\" and i + 1 < len(body):
            nxt = body[i + 1]
            if nxt in simple:
                out.append(simple[nxt]); i += 2; continue
            if nxt == "u" and i + 5 < len(body) and re.match(r"^[0-9a-fA-F]{4}$", body[i+2:i+6]):
                out.append(chr(int(body[i+2:i+6], 16))); i += 6; continue
            # unknown escape: keep backslash + char
            out.append(c); out.append(nxt); i += 2; continue
        out.append(c); i += 1
    return "".join(out)


def parse_source_expression(raw: str):
    # Return (text, is_triple, had_surrounding_quotes) from a source_expression cell.
    # The cell is the literal as written in Kotlin (already CSV-unescaped by the
    # csv module); it may be an ordinary quoted literal or a triple-quoted one.
    s = raw.strip()
    is_triple = s.startswith('"""')
    if is_triple and s.endswith('"""') and len(s) >= 6:
        body = s[3:-3]
        return unescape_kotlin(body), True, True
    if s.startswith('"') and s.endswith('"') and len(s) >= 2:
        return unescape_kotlin(s[1:-1]), False, True
    return unescape_kotlin(s), False, False


# --- Placeholder handling ---------------------------------------------------------

PLACEHOLDER_RE = re.compile(
    r"\$\{[^{}]+\}"          # ${expr}
    r"|\$[A-Za-z_][A-Za-z0-9_]*(\?\?)?"  # $var or $var!!
)
FORMAT_RE = re.compile(r"%(\d+\$)?[-+#0 ]*(\d+)?(\.\d+)?[sdlxXfFeEgGc%]")


def placeholder_tokens(text: str):
    """List of format/placeholder tokens present in the raw (unescaped) text."""
    toks = []
    for m in PLACEHOLDER_RE.finditer(text):
        toks.append(("expr", m.group(0)))
    for m in FORMAT_RE.finditer(text):
        if m.group(0) != "%%":
            toks.append(("format", m.group(0)))
    if "\n" in text:
        toks.append(("escape", "\\n"))
    if "\t" in text:
        toks.append(("escape", "\\t"))
    emoji = [ch for ch in text if unicodedata.category(ch) == "So" or ord(ch) > 0xFFFF]
    for ch in sorted(set(emoji)):
        toks.append(("emoji", ch))
    return toks


def normalize_for_dedupe(text: str) -> str:
    """Canonical form used to group 'identical English text'.

    - interpolation expressions/variables collapse to a single %s token
    - existing positional format tokens are normalized by dropping the index
      and flags so `%1$s` and `%s` group together (index kept in metadata)
    - whitespace runs collapse
    - case is preserved (different case can be a genuinely different label)
    """
    t = PLACEHOLDER_RE.sub("%s", text)
    t = re.sub(r"%(\d+\$)?[-+#0 ]*(\d+)?(\.\d+)?([sdlxXfFeEgGc])", r"%\4", t)
    t = re.sub(r"\s+", " ", t).strip()
    return t


def english_preview(text: str, limit: int = 90) -> str:
    t = text.replace("\n", "\\n").replace("\t", "\\t")
    return t if len(t) <= limit else t[:limit - 1] + "…"


def load_rows(path=CSV_PATH):
    with open(path, encoding="utf-8", newline="") as fh:
        return list(csv.DictReader(fh))
