// Orthographic, textured cuboids. Same pivots, mirror, UV order and Euler convention as BrownieModel.
const canvas=document.getElementById('body'), ctx=canvas.getContext('2d');
const W=canvas.width,H=canvas.height, frame=ctx.createImageData(W,H), depth=new Float32Array(W*H);
const zero=[0,0,0], add=(a,b)=>[a[0]+b[0],a[1]+b[1],a[2]+b[2]], sub=(a,b)=>[a[0]-b[0],a[1]-b[1],a[2]-b[2]];
const mirror=([x,y,z])=>[-x,y,z];
function rotate([x,y,z]){
  const r=Math.PI/180,c=Math.cos,s=Math.sin;
  const a=c(-x*r),b=c(-y*r),d=c(z*r),e=s(-x*r),f=s(-y*r),g=s(z*r);
  return [d*b,d*f*e-g*a,d*f*a+g*e,g*b,g*f*e+d*a,g*f*a-d*e,-f,b*e,b*a];
}
function apply(m,[x,y,z]){
  return [m[0]*x+m[1]*y+m[2]*z,m[3]*x+m[4]*y+m[5]*z,m[6]*x+m[7]*y+m[8]*z];
}
function mul(a,b){
  let m=[];
  for(let i=0;i<9;i+=3)for(let j=0;j<3;j++)m.push(a[i]*b[j]+a[i+1]*b[j+3]+a[i+2]*b[j+6]);
  return m;
}
function curve(channel){
  if(!channel || Array.isArray(channel))return ()=>channel||zero;
  const ks=Object.entries(channel).map(([t,v])=>[Number(t),v]).sort((a,b)=>a[0]-b[0]);
  return t=>{
    for(let i=1;i<ks.length;i++)if(t<=ks[i][0]){
      const [t0,p]=ks[i-1],[t1,q]=ks[i], k=Math.max(0,(t-t0)/(t1-t0));
      return p.map((v,j)=>v+(q[j]-v)*k);
    }
    return ks[ks.length-1][1];
  };
}
const faceIds={north:[3,2,1],south:[6,7,4],west:[2,6,0],east:[7,3,5],up:[2,3,6],down:[4,5,0]};
const skeleton=model.bones.map(b=>{
  const tr=model.idle.bones[b.name]||{};
  const cubes=(b.cubes||[]).map(c=>{
    const o=mirror(c.origin),end=add(o,mirror(c.size)),pad=c.inflate||0;
    const center=mirror(c.pivot||zero),mat=rotate(c.rotation||zero);
    const points=Array.from({length:8},(_,i)=>{
      const p=o.map((v,j)=>(i&(1<<j))?Math.max(v,end[j])+pad:Math.min(v,end[j])-pad);
      return add(apply(mat,sub(p,center)),center);
    });
    const faces=Object.entries(c.uv).map(([key,f])=>[...faceIds[key],...f.uv,...f.uv_size]);
    return {points,faces};
  });
  return {...b,p:mirror(b.pivot),pos:curve(tr.position),rot:curve(tr.rotation),cubes};
});
let pixels,tw,th;
function face(p,q,r,u0,v0,du,dv){
  const ax=q[0]-p[0],ay=q[1]-p[1],az=q[2]-p[2],bx=r[0]-p[0],by=r[1]-p[1],bz=r[2]-p[2];
  const det=ax*by-ay*bx;
  if(det<.0001)return;
  const nx=ay*bz-az*by,ny=az*bx-ax*bz;
  const shade=.74+.32*Math.max(0,(-.4*nx-.6*ny+.79*det)/Math.hypot(nx,ny,det));
  const x0=Math.max(0,Math.floor(p[0]+Math.min(ax,0)+Math.min(bx,0))),x1=Math.min(W,Math.ceil(p[0]+Math.max(ax,0)+Math.max(bx,0)));
  const y0=Math.max(0,Math.floor(p[1]+Math.min(ay,0)+Math.min(by,0))),y1=Math.min(H,Math.ceil(p[1]+Math.max(ay,0)+Math.max(by,0)));
  const d=frame.data;
  for(let y=y0;y<y1;y++)for(let x=x0;x<x1;x++){
    const dx=x+.5-p[0],dy=y+.5-p[1],u=(dx*by-dy*bx)/det,v=(dy*ax-dx*ay)/det;
    if(u<0||v<0||u>=1||v>=1)continue;
    const iz=y*W+x,z=p[2]+u*az+v*bz;
    if(z<=depth[iz]+.00001)continue;
    const k=4*(Math.min(th-1,Math.max(0,Math.floor(v0+dv*v)))*tw+Math.min(tw-1,Math.max(0,Math.floor(u0+du*u))));
    if(pixels[k+3]<100)continue;
    depth[iz]=z;
    const j=4*iz;
    d[j]=pixels[k]*shade;d[j+1]=pixels[k+1]*shade;d[j+2]=pixels[k+2]*shade;d[j+3]=255;
  }
}
let yaw=-12,elapsed=0,paused=false,dirty=true,prev=0;
function draw(t){
  frame.data.fill(0);depth.fill(-1e6);
  const transforms={}, scale=H/36, view=mul(rotate([3,0,0]),rotate([0,-yaw,0]));
  for(const b of skeleton){
    const [parent,off]=transforms[b.parent]||[view,zero];
    const local=rotate(add(b.rotation||zero,b.rot(t))),m=mul(parent,local);
    const shift=add(off,apply(parent,add(sub(b.p,apply(local,b.p)),mirror(b.pos(t)))));
    transforms[b.name]=[m,shift];
    for(const {points,faces} of b.cubes){
      const pts=points.map(p=>{
        const [x,y,z]=add(apply(m,p),shift);
        return [W/2-x*scale,H*.972-y*scale,-z*scale];
      });
      for(const [i,j,k,u,v,w,h] of faces)face(pts[i],pts[j],pts[k],u,v,w,h);
    }
  }
  ctx.putImageData(frame,0,0);
}
let animId;
function queueDraw(){
 cancelAnimationFrame(animId);
 if(pixels && screenEl.dataset.view==='gear')animId=requestAnimationFrame(animate);
}
function animate(now){
  if(dirty||(!paused&&now-prev>=1000/30-1)){
    if(!paused&&prev)elapsed=(elapsed+(now-prev)/1000)%model.idle.animation_length;
    prev=now;dirty=false;draw(elapsed);
  }
  if(!paused||dirty)queueDraw();
}
function refresh(){dirty=true;if(paused && pixels)draw(elapsed)}
const pauseButton=document.getElementById('pause');
function toggle(){
  paused=!paused;pauseButton.textContent=paused?'▶  재생':'Ⅱ  일시정지';
  pauseButton.setAttribute('aria-pressed',String(paused));
  if(!paused){prev=0;queueDraw()}
}
pauseButton.onclick=toggle;
document.getElementById('reset').onclick=()=>{yaw=0;refresh()};
let drag;
canvas.onpointerdown=e=>{canvas.setPointerCapture(e.pointerId);drag=[e.clientX,yaw]};
canvas.onpointermove=e=>{if(drag){yaw=drag[1]+(e.clientX-drag[0])*320/canvas.getBoundingClientRect().width;refresh()}};
canvas.onlostpointercapture=()=>drag=null;
document.addEventListener('keydown',e=>{
 if(screenEl.dataset.view!=='gear'||e.altKey||e.ctrlKey||e.metaKey)return;
 if(e.key==='ArrowLeft'||e.key==='ArrowRight'){yaw+=e.key==='ArrowLeft'?-12:12;refresh();e.preventDefault()}
 if(e.code==='Space'&&e.target.tagName!=='BUTTON'&&!e.repeat){toggle();e.preventDefault()}
});
const tex=new Image();
tex.onload=()=>{
 const buf=document.createElement('canvas');tw=buf.width=tex.width;th=buf.height=tex.height;
 const g=buf.getContext('2d');g.drawImage(tex,0,0); pixels=g.getImageData(0,0,tw,th).data;
 queueDraw();
};
tex.src='data:image/png;base64,'+model.texture;
