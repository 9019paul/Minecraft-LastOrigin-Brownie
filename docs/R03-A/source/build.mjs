// Run with Node.js. Only the unarmed body and its idle clip enter the preview.
import {readFileSync, writeFileSync} from 'node:fs';
const root = new URL('../../../src/main/resources/assets/lao_t2_brownie/',import.meta.url);
const src = path=> readFileSync(new URL(path,import.meta.url),'utf8');
const asset = path=> readFileSync(new URL(path,root));
const geometry = JSON.parse(asset('geo/brownie.geo.json'))['minecraft:geometry'][0];
const idle = JSON.parse(asset('animations/brownie_unarmed.animation.json')).animations['animation.brownie.idle'];
const rest = {arm_left:-7,arm_right:7,arm_bot_left:-3,arm_bot_right:3,hand_left:0,hand_right:0};
const bones=[], names=new Set();
for (const b of geometry.bones){
  if(b.name==='weapon_anchor'){ b.cubes=[]; }
  else if (b.parent==='weapon_anchor'||(b.parent&&!names.has(b.parent))) continue;
  if (b.name in rest) b.rotation=[0,0,rest[b.name]];
  names.add(b.name);
  bones.push(b);
}
const count=bones.reduce((n,b)=>n+(b.cubes?.length||0),0);
if(count!==142 || !idle.loop || idle.animation_length!==3 || Object.keys(idle.bones).some(k=>!names.has(k)))throw Error('Check V2 geometry or clip');
const model={bones,idle,texture:asset('textures/entity/brownie.png').toString('base64')};
const html=src('layout.html').replace('/*MODEL*/',()=>JSON.stringify(model))
 .replace('/*PLAY_IMAGE*/',()=>readFileSync(new URL('../../previews/brownie_v2_final_game_front.png',import.meta.url)).toString('base64'))
 .replace('/*PAGES_CSS*/',()=>src('pages.css')).replace('/*PAGES*/',()=>src('pages.js'))
 .replace('/*RENDER*/',()=>src('render.js')).replace('/*SLOTS*/',()=>src('placeholder/slots.placeholder.js'));
writeFileSync(new URL('../Brownie_R03-A.html',import.meta.url),html);
console.log({count,bones:bones.length,tracks:Object.keys(idle.bones).length,loop:idle.animation_length});
