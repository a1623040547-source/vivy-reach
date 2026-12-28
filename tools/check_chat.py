"""Check a single 8-step synthetic chat trace without printing UI contents."""
import argparse, json, re
from pathlib import Path
parser=argparse.ArgumentParser()
parser.add_argument('trace',type=Path)
parser.add_argument('--drop-once',action='store_true')
args=parser.parse_args()
lines=args.trace.read_text().splitlines()
steps=[int(s.split()[1]) for s in lines if s.startswith('step ')]
calls=[s for s in lines if s.startswith('emit tool_calls')]
replies=[s for s in lines if s.startswith('response ')]
assert steps==list(range(9)) and len(calls)==len(replies)==8
assert all(s=='emit tool_calls skill_call' for s in calls)
assert all('"namespace":"reach"' in s and '"ok":true' in s for s in replies)
assert lines[-1]=='emit stop ReachQA verified Color Amber on screen.'
ids=[json.loads(s[len('response '):])['id'] for s in replies[::2]]
assert len(set(ids))==4
assert all('"verified":true' in s and '"state":"requested"' in s for s in replies[::2])
assert all('"action":"observe"' in s and '"state":"observed"' in s for s in replies[1::2])
revisions=[re.search(r'"revision":"([a-f0-9-]+)"',s)[1] for s in replies[1::2]]
assert len(set(revisions))==4
drops=[s for s in lines if s.startswith('dropping after first receipt')]
assert len(drops)==int(args.drop_once)
if drops: assert ids[0] in drops[0]
print(json.dumps(dict(calls=len(calls),observations=len(revisions),distinctDispatches=len(set(ids)),
                      droppedAfterFirstReceipt=bool(drops),result='Color Amber')))
