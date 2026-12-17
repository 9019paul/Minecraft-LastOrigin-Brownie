// Verify the local preview with a temporary headless browser. No game instance required.
import {spawn} from 'node:child_process';
import {mkdtempSync,writeFileSync,existsSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {once} from 'node:events';
import assert from 'node:assert/strict';
const browser=['C:/Program Files/Google/Chrome/Application/chrome.exe','C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'].find(p=>existsSync(p));
const dir=mkdtempSync(join(tmpdir(),'brownie-ui-'));
const p=spawn(browser,['--headless=new','--disable-gpu','--disable-extensions','--disable-background-networking','--no-first-run','--no-default-browser-check','--remote-debugging-port=0','--user-data-dir='+dir,'about:blank'],{windowsHide:true,stdio:['ignore','ignore','pipe']});
let socket;
const sleep=n=>new Promise(r=>setTimeout(r,n));
const errs=[];
try{
 const port=await new Promise((res,rej)=>{
   let timer=setTimeout(()=>rej(Error('browser startup')),12000);
   p.stderr.on('data',data=>{let m=/DevTools listening on ws:\/\/127.0.0.1:(\d+)/.exec(String(data));if(m){clearTimeout(timer);res(m[1])}});
 });
 const page=(await (await fetch('http://127.0.0.1:'+port+'/json/list')).json()).find(t=>t.type==='page');
 socket=new WebSocket(page.webSocketDebuggerUrl);await once(socket,'open');
 let n=0;const queue=new Map();
 socket.onmessage=e=>{const data=JSON.parse(e.data);if(data.id)queue.get(data.id)(data);if(data.method==='Runtime.exceptionThrown')errs.push(data.params.exceptionDetails.exception?.description)};
 function cmd(method,params={}){return new Promise((res,rej)=>{queue.set(++n,data=>{queue.delete(data.id);data.error?rej(Error(data.error.message)):res(data.result)});socket.send(JSON.stringify({id:n,method,params}))})}
 async function run(expression){const d=await cmd('Runtime.evaluate',{expression,returnByValue:true});if(d.exceptionDetails)throw Error(d.exceptionDetails.exception.description);return d.result.value}
 const resize=(width,height)=>cmd('Emulation.setDeviceMetricsOverride',{width,height,deviceScaleFactor:1,mobile:false});
 await cmd('Runtime.enable');await cmd('Page.enable');await resize(1600,900);
 await cmd('Page.navigate',{url:new URL('../Brownie_R03-A.html',import.meta.url).href});
 await sleep(650);
 if(errs.length)throw Error(errs.join('\n'));
 const save=async name=>{const data=await cmd('Page.captureScreenshot',{format:'png'});writeFileSync(new URL('../'+name+'.png',import.meta.url),Buffer.from(data.data,'base64'))};
 const view=()=>run('screenEl.dataset.view');
 const key=async (code='KeyE',key='e',repeat=false)=>{
   await cmd('Input.dispatchKeyEvent',{type:'keyDown',key,code,autoRepeat:repeat});
   await cmd('Input.dispatchKeyEvent',{type:'keyUp',key,code});
 };
 const esc=()=>key('Escape','Escape');
 assert.equal(await view(),'play');
 await save('Brownie_R03-A_start');
 await key();assert.equal(await view(),'gear');
 await key('KeyE','e',true);assert.equal(await view(),'gear');
 await sleep(100);
 const a=await run('elapsed');await sleep(320);const b=await run('elapsed');assert.notEqual(a,b);
 await run("toggle();draw(.75);byId('pause').textContent='Ⅱ　일시정지'");
 await save('Brownie_R03-A');
 if(process.argv.includes('--animate')){
   const {exportLoop}=await import('./loop.mjs');
   await exportLoop(cmd,run);
 }
 const check=await run(`(()=>{
 const shot=t=>{draw(t);return canvas.toDataURL()};
 const st=shot(0);
 const parts=id=>Array.from(byId(id).children,b=>b.dataset.part);
 return {cycle:st===shot(3),motion:st!==shot(1.5),armor:document.querySelectorAll('.row').length,
   upper:parts('upperSlots'),lower:parts('lowerSlots'),
   extra:Array.from(document.querySelectorAll('#bag,#bar,#hand,#craft,#out,.slot')).filter(s=>s.getClientRects().length).length}
 })()`);
 console.log(check);assert.deepEqual(check,{cycle:true,motion:true,armor:4,upper:['helmet','chest'],lower:['legs','boots'],extra:0});
 await key();assert.equal(await view(),'items');
 await save('Brownie_R03-A_inventory');
 if(process.argv.includes('--animate')){
   const {exportSequence}=await import('./loop.mjs');
   exportSequence();
 }
 const counts=await run(`['bag','bar','hand','craft','out'].map(id=>Array.from(byId(id).children).filter(c=>c.getClientRects().length).length)`);
 assert.deepEqual(counts,[27,9,1,4,1]);
 assert.ok(await run("byId('gear').hidden && !canvas.getClientRects().length && tip.hidden"));
 await key('Digit5','5');assert.ok(await run("byId('bar').children[4].getAttribute('aria-pressed')==='true'"));
 await key();assert.equal(await view(),'play');
 await key();await esc();assert.equal(await view(),'play');
 await key('KeyE','ㄷ');assert.equal(await view(),'gear');
 await key();await esc();assert.equal(await view(),'play');
 await run("byId('open').click();byId('next').click()");assert.equal(await view(),'items');
 await run("byId('gearTab').click();byId('itemsTab').click();byId('next').click()");assert.equal(await view(),'play');
 await key();assert.equal(await view(),'gear');
 console.log('E sequence, held key, Korean layout, Esc, tabs, hotbar, slots OK',counts);
 for(const [w,h] of [[854,480],[1280,720],[1366,768],[1024,768]]){
  await resize(w,h);await sleep(90);
  const ok=await run('(()=>{const r=screenEl.getBoundingClientRect();return r.x>=-.1&&r.y>=-.1&&r.right<=innerWidth+.1&&r.bottom<=innerHeight+.1})()');
  assert.ok(ok);
  assert.ok(await run(`(()=>{
   const rect=id=>byId(id).getBoundingClientRect(),c=rect('body'),l=rect('upper'),r=rect('lower');
   return Math.abs(c.left+c.width/2-innerWidth/2)<.2 && l.right<c.left && r.left>c.right &&
     Math.abs(l.left+r.right-innerWidth)<.2 && Math.abs(l.top-r.top)<.2;
  })()`));
  await key();
  assert.ok(await run(`(()=>{
    const bounds=id=>byId(id).getBoundingClientRect(),area=bounds('items');
    return bounds('bag').right<bounds('craft').left && bounds('bag').bottom<bounds('bar').top &&
     Array.from(document.querySelectorAll('.slot')).every(el=>{
       const r=el.getBoundingClientRect();
       return r.width>0 && r.left>=area.left && r.right<=area.right && r.top>=area.top && r.bottom<=area.bottom;
     });
  })()`));
  await key();await key();console.log(w,h,'fit and alignment OK');
 }
 await resize(1280,720);await sleep(110);
 const mouse=(type,x,y,buttons=0)=>cmd('Input.dispatchMouseEvent',{type,button:'left',buttons,x,y,clickCount:1});
 await mouse('mousePressed',585,375,1);await mouse('mouseMoved',710,375,1);await mouse('mouseReleased',710,375);
 await sleep(70);assert.ok(await run('yaw>40'));
 await run("byId('reset').click()");
 for(let i=0;i<4;i++){
   assert.ok(await run(`(()=>{
     const b=document.querySelectorAll('.row')[${i}];b.click();
     return yaw===0 && !tip.hidden && b.classList.contains('chosen') &&
       document.querySelectorAll('.wire.lit').length===1 && byId('wires').children[${i}].classList.contains('lit');
   })()`));
 }
 await run("byId('pause').click()");assert.ok(await run("!paused"));assert.deepEqual(errs,[]);
 console.log('Rotation, reset, armor focus, pause, resume OK');
 await cmd('Browser.close');
}finally{socket?.close();if(!p.killed && p.exitCode===null){await sleep(400);if(p.exitCode===null)p.kill()}}
