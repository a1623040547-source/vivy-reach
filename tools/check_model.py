"""Check the constrained natural-language probe log on synthetic data only."""
import ast
import sys
from pathlib import Path

def check(lines, value):
    actions=[]
    ids=set()
    revisions=set()
    screen=None
    pending=None
    final=''
    for line in lines:
        if line.startswith('model '):
            assert pending is None, 'Missing receipt'
            _,op,raw=line.split(' ',2)
            args=ast.literal_eval(raw)
            if op in ('input','click'):
                assert screen is not None
                target=screen[args['node']]
                if op=='input':
                    assert target['input'] and args['value']==value
                else:
                    assert target['click'] and target['label'].lower()=='show color'
                screen=None
            if op!='session': assert args['pkg']=='dev.sample.amber'
            actions.append(op)
            pending=op
        elif line.startswith('receipt '):
            _,name,body=line.split(' ',2)
            assert pending is not None
            if pending=='session':
                data=ast.literal_eval(body)
                assert name=='session' and data['state']=='active'
                assert data['packages']==['dev.sample.amber']
                assert data['fields']==['color'] and data['buttons']==['show color']
            elif pending=='observe':
                assert name=='observe'
                # Synthetic output is truncated by the probe. Keep complete node records only.
                prefix,nodes=body.split("'nodes': [",1)
                revision=ast.literal_eval(prefix+'}')['revision']
                assert revision not in revisions
                revisions.add(revision)
                screen={n['node']:n for n in ast.literal_eval('['+nodes[:nodes.rfind('}')+1]+']')}
            else:
                data=ast.literal_eval(body)
                assert name=='act' and data['state']=='requested' and data['id'] not in ids
                ids.add(data['id'])
            pending=None
        elif line.startswith('emit stop '):
            final=line
    assert pending is None and actions==['session','launch','observe','input','observe','click','observe']
    assert any(n['label']=='Color '+value for n in screen.values())
    assert value in final
    print('Verified',len(actions),'calls,',len(ids),'writes,',len(revisions),'observations and result',value)

if __name__=='__main__':
    check(Path(sys.argv[1]).read_text().splitlines(),sys.argv[2])
