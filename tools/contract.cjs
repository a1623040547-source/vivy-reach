// Run with a trusted local Vivy source checkout.
const fs=require('node:fs'), path=require('node:path'), vm=require('node:vm')
const assert=require('node:assert/strict')
const manifest=require('../application/skills/reach/skill.json')
const load=name=>fs.readFileSync(path.join(process.argv[2], 'application',name,'skills.js'),'utf8')
const sandbox={manifest,session:{}}
vm.runInNewContext(load('evolution')+'\n'+load('intelligence')+
  '\nsession.state=skillState({skills:[manifest]});',sandbox)
assert.deepEqual([...sandbox.session.state.skills[0].actions],['lookup','observe','act','session'])
const receipt={ok:true,status:'requested',verified:true,id:'sample_01',data:{state:'requested'}}
const call=(r,action='act')=>sandbox.skillObservation('reach',action,r)
assert.equal(call(receipt).status,'requested')
assert.equal(call({...receipt,verified:false}).code,'uncertain')
assert.equal(call({...receipt,id:''}).code,'uncertain')
assert.equal(call({ok:false,code:'declined'}).code,'declined')
assert.equal(call({ok:true,data:{nodes:[{label:'Amber'}]}},'observe').data.nodes[0].label,'Amber')
assert.equal(call({ok:true,data:{state:'unknown'}},'lookup').data.state,'unknown')
assert.equal(manifest.actionSpecs.session.effect,'read')
assert.equal(manifest.actionSpecs.session.fields.length,0)
for(const state of ['inactive','remote','active']) {
  const data=state==='active'?{state,packages:['dev.sample.amber'],remainingSeconds:60}:{state}
  assert.equal(call({ok:true,data},'session').data.state,state)
}
console.log('Reach discovery, receipt, uncertainty, decline, observe and lookup passed')
// Exercise the host composition graph separately from its APK import checks.
const child='application/skills/reach_shizuku/'
const guide=Object.fromEntries(['skill.json','setup.json'].map(file=>
  [child+file,fs.readFileSync(path.join(__dirname,'..',child,file),'utf8')]))
sandbox.editable=p=>p.startsWith('application/skills/')
sandbox.toolset=()=>({}) // No package-local recipes.
sandbox.qualityCatalog=()=>{} // No custom quality rules in either package.
const standalone=sandbox.skillCatalog(guide)
assert.equal(standalone.length,1)
const portable=JSON.parse(guide[child+'skill.json'])
for (const key of ['members','hostTools','nativeEntry','sources','modules','rules'])
  assert.equal(Object.hasOwn(portable,key),false)
assert.equal(portable.runtime,'runtime')
assert.ok(portable.agentGuide.includes('core_info(member=reach, refresh=true)'))
assert.ok(portable.agentGuide.includes('version '+manifest.version))
assert.ok(portable.agentGuide.includes('actionSpecs.session.effect=read'))
const base={'application/skills/reach/skill.json':JSON.stringify(manifest)}
assert.equal(sandbox.skillCatalog(base).length,1)
const both={...base,...guide}
const info=sandbox.skillCatalog(both).find(item=>item.id==='reach_shizuku')
assert.deepEqual([...info.members],[])
assert.equal(info.actions.length,0)
assert.equal(sandbox.skillPackage(both,info.id).resource('setup').entries.length,3)
console.log('Standalone guide, combined catalog and read-only dependency contract passed')
