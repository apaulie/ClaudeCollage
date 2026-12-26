"""Prints the reference values used in FsrsSchedulerTest.

    pip install fsrs==6.3.4
    python3 scripts/fsrs-reference.py
"""
from datetime import datetime, timedelta, timezone
from fsrs import Scheduler, Card, Rating
s = Scheduler(enable_fuzzing=False)
seqs = {
 "goodPath": [(0,3),(1,3),(None,3),(None,3),(None,3)],
 "mixed": [(0,1),(1,3),(10,3),(None,1),(10,3),(None,4),(None,2)],
 "easyFirst": [(0,4),(None,3)],
}
for name, seq in seqs.items():
    c = Card(card_id=1, due=datetime(2027,1,1,12,0,tzinfo=timezone.utc))
    t = datetime(2027,1,1,12,0,tzinfo=timezone.utc)
    print("##", name)
    for mins, r in seq:
        if mins is not None:
            t = c.due if mins==0 else t + timedelta(minutes=mins)
        else:
            t = c.due
        c, _ = s.review_card(c, Rating(r), t)
        print(f'{t.isoformat()} r={r} state={c.state.name} step={c.step} S={c.stability!r} D={c.difficulty!r} due={c.due.isoformat()}')
