"""A loopback-only Chat Completions fixture for an empty ReachQA AVD.
Requires the matching Vivy bench/device/steer_provider.py and ephemeral TLS files.
No account data, captures or production model calls.
"""
from pathlib import Path
import json, re, ssl, sys, time, uuid, socket, threading
sys.path.insert(0,str(Path(sys.argv[1])/'bench/device'))
import steer_provider as transport

def decide(req):
    turns=req['messages']
    starts=[i for i,m in enumerate(turns) if m.get('role')=='user' and 'ReachQA' in str(m['content'])]
    if not starts: return 'ReachQA only',False
    section=turns[starts[-1]:]
    trace=[m['content'] for m in section if m.get('role')=='tool']
    names=[t.get('function',{}).get('name') for t in req['tools']]
    print('step',len(trace),'skill_call' in names,flush=True)
    if 'Catalog' in str(section[0]['content']):
        if not trace: return ('core_info',dict(member='reach_shizuku',refresh=True)),False
        reply=str(trace[-1])
        print('catalog',reply[:500],flush=True)
        if len(trace)==1:
            if 'reach_shizuku' not in reply or 'setup' not in reply: return 'Guide unavailable',False
            return ('skill_call',dict(namespace='reach_shizuku',action='resource',args={'name':'setup'})),False
        if len(trace)==2:
            if 'status_01' not in reply and 'lookup' not in reply:return 'Resource unavailable',False
            return ('core_info',dict(member='reach',refresh=True)),False
        try:
            row=json.loads(reply)['members'][0]
            ready=(row['id']=='reach' and row['available'] is True and row['version']=='0.2.0'
                   and 'lookup' in row['operations'] and row['actionSpecs']['lookup']['effect']=='read')
        except (ValueError,KeyError,IndexError,TypeError): ready=False
        return ('Reach contract present' if ready else 'Manual guide only'),False
    if trace:
        text=str(trace[-1])
        print('response',text[:420] if 'Slate' not in str(section[0]['content']) else ('blocked' if 'window_unavailable' in text and 'nodes' not in text else 'check'),flush=True)
        if re.search(r'"ok"\s*:\s*false',text): return 'ReachQA blocked. Check the last receipt.',False
    secure='Slate' in str(section[0]['content'])
    pkg='dev.sample.slate' if secure else 'dev.sample.amber'
    def call(action,**fields):
        a=dict(id='step_'+uuid.uuid4().hex,pkg=pkg,**fields)
        return ('skill_call',dict(namespace='reach',action=action,args=a)),False
    step=len(trace)
    if 'Status' in str(section[0]['content']):
        if step: return 'ReachQA checked status.',False
        return ('skill_call',dict(namespace='reach',action='lookup',args={'id':'status_01'})),False
    if step==0:return call('act',gesture='launch')
    if step in (1,3,5,7):
        time.sleep(1)
        return call('observe')
    if secure:
        return 'ReachQA ERROR protected content returned',False
    if step==8:
        if 'Color Amber' not in text: return 'ReachQA no verified color',False
        return 'ReachQA verified Color Amber on screen.',False
    if step not in (2,4,6):return 'ReachQA stopped',False
    match=re.search(r'"revision"\s*:\s*"([a-f0-9-]{36})"',text)
    if not match: return 'ReachQA missing observation',False
    for raw in re.findall(r'\{[^{}]*"node"[^{}]*\}',text):
        row=json.loads(raw)
        if step==4 and row.get('input'):
            return call('act',gesture='input',node=row['node'],revision=match[1],value='Amber')
        if step in (2,6) and row.get('label','').lower()=='show color':
            return call('act',gesture='click',node=row['node'],revision=match[1])
    return 'ReachQA expected controls missing',False

class Provider(transport.Api):
    lock=threading.Lock()
    dropped=False
    def do_POST(self):
        if '--drop-once' in sys.argv:
            import io
            body=self.rfile.read(int(self.headers['Content-Length']))
            turns=json.loads(body)['messages']
            start=max([i for i,m in enumerate(turns) if m.get('role')=='user' and 'ReachQA' in str(m.get('content'))] or [len(turns)])
            outputs=[m['content'] for m in turns[start:] if m.get('role')=='tool']
            if len(outputs)==1 and 'requested' in str(outputs[0]):
                with Provider.lock:
                    if not Provider.dropped:
                        Provider.dropped=True
                        print('dropping after first receipt',str(outputs[0])[:160],flush=True)
                        self.close_connection=True
                        self.connection.shutdown(socket.SHUT_RDWR)
                        return
            self.rfile=io.BytesIO(body)
        super().do_POST()

if __name__=='__main__':
    tls=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    tls.load_cert_chain(sys.argv[2],sys.argv[3])
    transport.decide=decide
    with transport.ThreadingHTTPServer(('127.0.0.1',39740 if '--drop-once' in sys.argv else 39738),Provider) as server:
        server.socket=tls.wrap_socket(server.socket,server_side=True)
        server.pause=0
        server.serve_forever()
