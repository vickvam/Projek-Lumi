const assert=require('node:assert/strict');
const {JSDOM}=require('jsdom');
const dom=new JSDOM('<video></video>',{runScripts:'outside-only'});
const w=dom.window,v=w.document.querySelector('video');
const js=require('fs').readFileSync('assets/player.js','utf8');
Object.defineProperties(v,{duration:{value:100},paused:{value:false}});
v.getBoundingClientRect=()=>({left:0,right:400,width:400,top:0,bottom:250});
w.eval(js);w.eval(js);
const api=w.lumi;
function touch(name,...xs){
 const e=new w.Event('touch'+name,{bubbles:true,cancelable:true});
 e.touches=xs.map(clientX=>({clientX,clientY:90}));
 v.dispatchEvent(e);
}
function tap(x){touch('start',x);touch('end');}
(async()=>{
 v.currentTime=15;tap(15);tap(15);assert.equal(v.currentTime,5);
 api.step=15;tap(380);tap(380);assert.equal(v.currentTime,20);
 api.run('jump',500);assert.equal(v.currentTime,100);
 api.run('jump',-500);assert.equal(v.currentTime,0);
 api.run('speed',1.25);touch('start',130);
 await new Promise(r=>setTimeout(r,520));assert.equal(v.playbackRate,2);
 touch('end');assert.equal(v.playbackRate,1.25);
 touch('start',50,100);touch('move',50,300);touch('end');
 assert.equal(v.dataset.lumiScale,'3');api.run('zoom');assert.equal(v.dataset.lumiScale,'1');
 api.run('loop');assert.equal(v.loop,true);
 touch('start',90);touch('move',140);touch('end');tap(90);assert.equal(v.currentTime,0);
 console.log('Player OK');w.close();
})().catch(e=>{console.error(e);process.exit(1)});
