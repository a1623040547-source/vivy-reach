"""Replay the guide's discovery policy against the active Vivy tool contract."""
from pathlib import Path
import contextlib
import io
import json
import chat_probe

manifest = json.loads(Path('application/skills/reach/skill.json').read_text())
base = dict(id=manifest['id'], version=manifest['version'], available=True,
            operations=manifest['actions'], actionSpecs=manifest['actionSpecs'])

def check(expected, **changes):
    row = dict(base, **changes)
    messages = [dict(role='user', content='ReachQA Catalog')]
    for data in ({'members':[{'id':'reach_shizuku','resources':{'setup':'help'}}]},
                 {'entries':[{'text':'session'}]}, {'members':[row]}):
        messages.append(dict(role='tool', content=json.dumps(data)))
    with contextlib.redirect_stdout(io.StringIO()):
        answer, _ = chat_probe.decide(dict(messages=messages, tools=[]))
    assert answer == expected, (answer, changes)

check('Reach contract present')
for mutation in [dict(id='other'), dict(available=False), dict(version='0.1.0'),
                 dict(operations=[]), dict(actionSpecs={}),
                 dict(actionSpecs={'session':{'effect':'externalWrite'}})]:
    check('Manual guide only', **mutation)
print('Verified status discovery policy and six fallback cases')
