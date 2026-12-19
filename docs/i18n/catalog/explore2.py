# -*- coding: utf-8 -*-
import re
from catalog_lib import load_rows, parse_source_expression, english_preview

rows = load_rows()

def show(label, pred, n=14):
    hits = [r for r in rows if pred(r)]
    print("\n=== %s : %d ===" % (label, len(hits)))
    for r in hits[:n]:
        t, _, _ = parse_source_expression(r["source_expression"])
        print("  %s:%s [%s] %r :: %s" % (
            r["file"], r["line"], r["kind"], english_preview(t, 80), r["notes"][:70]))

show("nav_/route ids", lambda r: bool(re.search(r"\bnav_", parse_source_expression(r["source_expression"])[0], re.I)) or "route" in r["notes"].lower())
show("testTag", lambda r: "testtag" in (r["notes"] + r["source_expression"]).lower())
show("API_KEY / keys", lambda r: bool(re.search(r"API_KEY|api.?key|GEMINI|token|secret|password", r["source_expression"] + r["notes"], re.I)))
show("Log/Timber", lambda r: bool(re.search(r"\bLog\.|Timber\.|logger", r["source_expression"] + r["notes"], re.I)))
show("SQL/PRAGMA", lambda r: bool(re.search(r"PRAGMA|SELECT |INSERT |UPDATE |DELETE FROM|CREATE TABLE|ALTER TABLE", parse_source_expression(r["source_expression"])[0], re.I)))
show("tool error codes", lambda r: bool(re.search(r"unknown_tool|invalid_arguments|permission_denied|result_too_large|not_found", parse_source_expression(r["source_expression"])[0], re.I)))
