import {readFileSync,writeFileSync} from 'node:fs';
import {crc32} from 'node:zlib';
const u32=v=>{const b=Buffer.alloc(4);b.writeUInt32BE(v);return b};
const png=(name,...data)=>{
 const bytes=Buffer.concat([Buffer.from(name),...data]);
 return Buffer.concat([u32(bytes.length-4),bytes,u32(crc32(bytes))]);
};
function chunks(img){
 let o=8,result=[];
 while(o<img.length){
  const n=img.readUInt32BE(o);
  result.push([img.toString('ascii',o+4,o+8),img.subarray(o+8,o+n+8)]);
  o+=12+n;
 }
 return result;
}
// Only the model area changes. Each frame uses the real clip at 1/16 second intervals.
export async function exportLoop(cmd,run){
 const base=readFileSync(new URL('../Brownie_R03-A.png',import.meta.url));
 const list=chunks(base),header=list[0][1],out=[base.subarray(0,8),png('IHDR',header),png('acTL',u32(48),u32(0))];
 let seq=0;
 for(let i=0;i<48;i++){
   let parts=list;
   const clip=i?{x:630,y:178,width:340,height:577,scale:1}:{x:0,y:0,width:1600,height:900};
   if(i){
     await run('draw('+((.75+i/16)%3)+')');
     const r=await cmd('Page.captureScreenshot',{format:'png',clip});
     parts=chunks(Buffer.from(r.data,'base64'));
     if(!parts[0][1].subarray(8).equals(header.subarray(8)))throw Error('Color format mismatch');
   }
   const info=parts[0][1];
   if(info.readUInt32BE(0)!==clip.width||info.readUInt32BE(4)!==clip.height)throw Error('Clip mismatch');
   out.push(png('fcTL',u32(seq++),u32(clip.width),u32(clip.height),u32(clip.x),u32(clip.y),Buffer.from([0,1,0,16,0,0])));
   for(const [key,data] of parts) if(key==='IDAT')out.push(i?png('fdAT',u32(seq++),data):png('IDAT',data));
 }
 out.push(png('IEND',Buffer.alloc(0)));
 writeFileSync(new URL('../Brownie_R03-A_idle.png',import.meta.url),Buffer.concat(out));
}

// Show the entire E-key cycle, with the same three-second equipment animation.
export function exportSequence(){
 const load=name=>readFileSync(new URL('../Brownie_R03-A_'+name+'.png',import.meta.url));
 const idle=load('idle'), out=[idle.subarray(0,8)];
 let seq=0,frames=0;
 for(const [name,data] of chunks(idle)){
   if(name==='IEND')break;
   if(name==='fcTL')frames++;
   if(name==='fcTL'||name==='fdAT')seq++;
   out.push(name==='acTL'?png(name,u32(50),u32(0)):png(name,data));
 }
 if(frames!==48) throw Error('Unexpected Idle frame count');
 for(const [screen,seconds] of [['inventory',3],['start',2]]){
   const parts=chunks(load(screen));
   if(!parts[0][1].equals(chunks(idle)[0][1]))throw Error('Check preview dimensions');
   out.push(png('fcTL',u32(seq++),u32(1600),u32(900),u32(0),u32(0),Buffer.from([0,seconds,0,1,0,0])));
   for(const [name,data] of parts)if(name==='IDAT')out.push(png('fdAT',u32(seq++),data));
 }
 out.push(png('IEND',Buffer.alloc(0)));
 writeFileSync(new URL('../Brownie_R03-A_cycle.png',import.meta.url),Buffer.concat(out));
}
