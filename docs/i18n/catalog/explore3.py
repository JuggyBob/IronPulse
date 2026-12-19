# -*- coding: utf-8 -*-
from catalog_lib import load_rows, parse_source_expression, english_preview
rows = load_rows()

def dump(text_filter, label):
    print("\n##### %s #####" % label)
    for r in rows:
        t, _, _ = parse_source_expression(r["source_expression"])
        if text_filter(t):
            print("  %s:%s [%s] %r\n        notes=%s\n        src=%s" % (
                r["file"], r["line"], r["kind"], t, r["notes"], r["source_expression"][:150]))

dump(lambda t: t == "Back", "Back")
dump(lambda t: t in ("Set", "Rest", "Start"), "Set/Rest/Start")
dump(lambda t: t in ("Beginner", "Intermediate", "Advanced"), "Fitness levels")
dump(lambda t: t in ("Monday", "Tuesday", "Sunday"), "Weekdays")
