// Original placeholder pictograms for the standalone preview. No game inventory data is read.
const byId=id=>document.getElementById(id);
const tile=(color,d)=>'<path fill="'+color+'" d="'+d+'"/>';
const iron='#d5e2e6',dark='#647f91',bright='#fbffff',gold='#fab442',wood='#ae6538',green='#6fbc63';
const art={
 helmet:tile(dark,'M3 4H5V2H15V4H17V16H13V13H7V16H3Z')+tile(iron,'M3 5H5V3H15V5H16V14H14V10H6V14H3Z')+tile(bright,'M5 4H10V6H6V9H4V6H5Z')+tile('#94adbc','M12 5H15V10H13V8H12ZM5 9H14V11H5Z'),
 chest:tile(dark,'M2 5H5V3H8V6H12V3H16V5H18V11H15V18H5V11H2Z')+tile(iron,'M2 5H5V3H7V7H13V3H15V5H17V10H14V16H6V10H2Z')+tile('#93aebd','M6 11H14V13H6ZM13 8H15V10H13ZM3 9H6V11H3Z')+tile(bright,'M3 5H6V7H3ZM6 8H11V10H6ZM7 13H9V16H7Z'),
 legs:tile(dark,'M4 2H16V18H11V10H9V18H4Z')+tile(iron,'M4 3H15V16H12V8H8V16H4Z')+tile(bright,'M5 4H11V5H6V10H5ZM12 9H14V12H12Z')+tile('#93aebb','M4 12H8V14H4ZM12 12H15V14H12ZM4 6H15V7H4Z'),
 boots:tile(dark,'M4 4H9V16H1V12H3V10H4ZM12 4H17V11H19V16H11V9H12Z')+tile(iron,'M4 5H8V14H2V12H4ZM12 5H16V11H18V14H12Z')+tile(bright,'M4 6H6V10H4ZM12 6H14V10H12ZM2 12H6V13H2Z')+tile('#93aebb','M5 10H8V12H5ZM14 10H16V12H14Z'),
 shield:tile(dark,'M3 3H17V14H15V16H12V18H8V16H5V14H3Z')+tile(iron,'M3 3H16V13H14V15H11V16H8V15H6V13H3Z')+tile(wood,'M5 5H15V12H13V14H8V13H6V12H5Z')+tile('#743c24','M7 5H8V13H7ZM11 5H12V14H11Z')+tile('#efae5f','M5 5H6V11H5ZM9 5H10V13H9Z'),
 apple:tile('#713835','M9 2H11V6H15V7H17V14H15V17H6V15H4V8H6V6H9Z')+tile('#ec4540','M6 7H15V9H16V13H14V16H7V14H4V9H6Z')+tile('#ff9c70','M6 8H9V10H7V12H6Z')+tile(green,'M11 3H13V2H16V4H14V5H11Z'),
 gem:tile('#138d93','M3 8L7 3H13L18 8V12L11 18H9L3 12Z')+tile('#50ead6','M4 8L7 4H13L16 8 10 16Z')+tile('#a1ffff','M4 8H16V10H4ZM9 5H11V14H9Z')+tile(bright,'M7 5H9V7H7Z'),
 bar:tile(dark,'M2 10L10 5H16L19 11 11 16H3Z')+tile(iron,'M2 10L10 5H16L17 10 10 14H3Z')+tile(bright,'M2 10L10 5H16L9 10Z')+tile('#92adbd','M9 10L16 5 17 10 10 14Z'),
 torch:tile('#7c4b30','M8 6H12V18H8Z')+tile('#e3a859','M8 6H10V17H8Z')+tile('#f1752b','M7 4H9V1H12V3H14V8H12V10H7Z')+tile('#ffed72','M8 5H11V3H12V8H8Z'),
 leaf:tile('#31724c','M2 17L5 7 12 4 18 3 16 12 11 16Z')+tile(green,'M3 15L5 7 12 4 17 4 12 11Z')+tile('#bbe076','M6 11L7 7 14 5Z')+tile('#bd985b','M1 17L13 8 5 16 2 19Z'),
 bread:tile('#995026','M2 11L10 4H16V6H18V11L9 17H4V15H2Z')+tile('#e99a3e','M2 11L10 4H16V6H17V9L7 16H4V14H2Z')+tile('#ffdc86','M3 11L10 4H15L5 13Z')+tile('#ae5e27','M6 9L8 7 11 10 9 11ZM11 5L13 4 15 7 14 8Z'),
 book:tile('#733c33','M2 7L10 2 18 7V13L10 18 2 13Z')+tile('#f7e3b4','M3 10L10 14 17 10V12L10 16 3 12Z')+tile('#b3673d','M2 7L10 2 18 7 10 12Z')+tile('#e5af65','M5 5L7 4 14 9 12 10Z'),
 coal:tile('#091117','M2 10L6 5 13 3 17 8V13L12 17H6L2 14Z')+tile('#424c57','M3 10L7 5 13 4 16 9 10 14H4Z')+tile('#798592','M4 10L8 5 12 5 8 10Z'),
 compass:tile(dark,'M2 7H4V4H7V2H13V4H16V7H18V13H16V16H13V18H7V16H4V13H2Z')+tile('#14232c','M4 7H7V4H13V7H16V13H13V16H7V13H4Z')+tile('#ef5553','M6 5L12 9 9 12Z')+tile(iron,'M14 15L12 9 9 12Z'),
 stick:tile('#77402a','M2 16L15 3 18 5 5 18Z')+tile('#e2a65d','M2 16L15 3 16 4 3 17Z'),
 carrot:tile(green,'M11 8V2H13V6L17 2 19 4 15 8H18V10H12Z')+tile('#ec772e','M2 18L5 10 10 6 14 10 10 15Z')+tile('#fcc34f','M3 16L5 10 10 6 11 8 6 13Z'),
};
function cube(top,l,r,detail){
 return tile(l,'M2 6L10 10V19L2 15Z')+tile(r,'M10 10L18 6V15L10 19Z')+tile(top,'M2 6L10 2 18 6 10 10Z')+tile(detail,'M4 9L6 10V12L4 11ZM7 13L9 14V16L7 15ZM13 11L16 10V12L13 13Z');
}
art.stone=cube('#b2b9b9','#7d8b92','#535d68','#4c5964');
art.grass=cube('#91ca56','#a16943','#744733','#633722')+tile('#68ad45','M2 6L10 10 18 6V9L10 13 2 9Z');
art.wood=cube('#e7bd77','#946139','#69462b','#c99c55')+tile('#b78041','M6 6L10 4 14 6 10 8Z');
art.plank=cube('#e8bd78','#c6944c','#936134','#b6793a')+tile('#614127','M2 9L10 13 18 9V10L10 14 2 10ZM2 12L10 16 18 12V13L10 17 2 13Z');
art.pick=art.stick+tile(dark,'M4 3H13L18 8V15L15 12V10L10 5H6Z')+tile(iron,'M4 3H13L18 8V12L16 9 11 5H6Z');
const info={
 helmet:'철 투구',chest:'철 흉갑',legs:'철 각반',boots:'철 부츠',shield:'방패',wood:'참나무 원목',plank:'참나무 판자',stone:'조약돌',grass:'잔디 블록',apple:'사과',gem:'다이아몬드',bar:'철 주괴',torch:'횃불',leaf:'묘목',bread:'빵',book:'책',coal:'석탄',compass:'나침반',stick:'막대기',carrot:'당근',pick:'철 곡괭이'
};
const icon=k=>'<svg aria-hidden="true" viewBox="0 0 20 20" shape-rendering="crispEdges">'+art[k]+'</svg>';
const tip=byId('tip');
function hint(btn,name,detail){
 btn.setAttribute('aria-label',name+' '+detail);
 const show=()=>{
  const s=screenEl.getBoundingClientRect(),r=btn.getBoundingClientRect(),k=s.width/1600;
  tip.innerHTML=name+'<small>'+detail+'</small>';tip.hidden=false;
  tip.style.left=(r.left-s.left+r.width/2)/k-tip.offsetWidth/2+'px';
  const above=(r.top-s.top)/k-tip.offsetHeight;
  tip.style.top=(btn.classList.contains('slot') ? above-8 :
    btn.previousElementSibling ? (r.bottom-s.top)/k+10 : above-68)+'px';
 };
 btn.onmouseenter=btn.onfocus=btn.onclick=show;
 btn.onmouseleave=btn.onblur=()=>tip.hidden=true;
}
const equipment=[['helmet','머리',2,92,275],['chest','가슴',6,78,398],['legs','다리',5,86,595],['boots','발',2,67,682]];
equipment.forEach(([key,label,def,dur,end],i)=>{
 const left=i<2,dir=left?1:-1;
 const x=[676,648,903,897][i],btn=document.createElement('button');
 btn.dataset.part=key;
 btn.setAttribute('aria-pressed',String(i===1));
 btn.className='row'+(i===1?' chosen':'');
 btn.innerHTML='<span class="art">'+icon(key)+'</span><span class="details"><small>'+label+'</small><strong>'+info[key]+'</strong><span class="life"><i style="width:'+dur+'%"></i></span></span><span class="value">+'+def+'</span>';
 byId(left?'upperSlots':'lowerSlots').append(btn);
 // Use the card's actual edge in the unscaled layout so resizing keeps the guides aligned.
 const start=btn.offsetParent.offsetLeft+(left?btn.offsetWidth:0);
 const y=btn.offsetParent.offsetTop+btn.offsetTop+btn.offsetHeight/2;
 const elbow=start+dir*45;
 const bend=elbow+dir*Math.min(Math.abs(y-end),Math.abs(x-elbow)-34);
 byId('wires').insertAdjacentHTML('beforeend',`<g class="wire ${i===1?'lit':''}">
   <path d="M${start} ${y}H${elbow}L${bend} ${end}H${x-dir*6}"/>
   <circle cx="${x}" cy="${end}" r="5"/>
   <path d="M${start} ${y-6}v12" stroke-width="6"/>
 </g>`);
 const choose=()=>{
   document.querySelectorAll('.row').forEach((b,n)=>{b.classList.toggle('chosen',i===n);b.setAttribute('aria-pressed',String(i===n))});
   document.querySelectorAll('.wire').forEach((b,n)=>b.classList.toggle('lit',i===n));
 };
 hint(btn,info[key],'방어력 +'+def+'　내구도 '+dur+'%');
 btn.addEventListener('click',choose);
});
