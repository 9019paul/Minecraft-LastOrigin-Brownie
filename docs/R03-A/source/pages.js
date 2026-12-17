// The mock-up uses examples only. Nothing is written to the game or to local storage.
const bagItems=[
 ['wood',16],['plank',32],['stone',48],['grass',6],['stick',12],['coal',21],['bar',8],['gem',3],null,
 ['apple',5],['carrot',9],['bread',4],['leaf',7],null,null,null,['book'],['compass'],
 null,null,null,null,null,null,null,null,null
];
const barItems=[['pick'],['stone',64],['torch',24],['wood',8],['bread',6],null,null,['apple',2],['compass']];
function selectHotbar(i){
 const entry=barItems[i];
 Array.from(byId('bar').children).forEach((cell,n)=>cell.setAttribute('aria-pressed',String(i===n)));
 byId('selected').textContent=(i+1)+'번　'+(entry?info[entry[0]]:'빈칸');
}
function cell(group,entry,index){
 const [key,n=1]=entry||[], hot=group==='bar';
 const el=document.createElement(key||hot?'button':'div');
 el.className='slot'+(key?'':' empty');
 if(key){
   el.innerHTML=icon(key)+(n>1?'<span class="qty">'+n+'</span>':'');
   const detail=group==='hand'?'보조 손 · 내구도 96%':group==='out'?'제작 결과 예시 · 4개':n+'개';
   hint(el,info[key],detail);
 }
 if(hot){
   el.insertAdjacentHTML('beforeend','<span class="key">'+(index+1)+'</span>');
   el.setAttribute('aria-label',(index+1)+'번 '+(key?info[key]+' '+n+'개':'빈칸'));
   el.addEventListener('click',()=>selectHotbar(index));
 }
 byId(group).append(el);
}
byId('capacity').textContent=bagItems.filter(Boolean).length+' / 27';
bagItems.forEach((e,i)=>cell('bag',e,i));
barItems.forEach((e,i)=>cell('bar',e,i));
[['wood'],null,null,null].forEach((e,i)=>cell('craft',e,i));
cell('out',['plank',4]);
cell('hand',['shield']);
selectHotbar(0);

const pages=['play','gear','items'];
function show(view){
 if(screenEl.dataset.view===view)return;
 if(screenEl.contains(document.activeElement))document.activeElement.blur();
 tip.hidden=true;
 drag=null;
 screenEl.dataset.view=view;
 byId('menu').hidden=view==='play';
 for(const name of pages)byId(name).hidden=name!==view;
 for(const name of ['gear','items']){
   const tab=byId(name+'Tab');
   if(name===view)tab.setAttribute('aria-current','page');
   else tab.removeAttribute('aria-current');
 }
 byId('action').innerHTML=view==='gear'?'소지품으로':'또는 <kbd>Esc</kbd> 닫기';
 byId('exit').hidden=view==='items';
 prev=0;dirty=true;queueDraw();
}
function advance(){show(pages[(pages.indexOf(screenEl.dataset.view)+1)%pages.length])}
byId('open').onclick=byId('next').onclick=advance;
byId('exit').onclick=()=>show('play');
byId('gearTab').onclick=()=>show('gear');
byId('itemsTab').onclick=()=>show('items');
document.addEventListener('keydown',e=>{
 if(e.altKey||e.ctrlKey||e.metaKey)return;
 const inv=e.code==='KeyE'||(!e.code&&e.key?.toLowerCase()==='e');
 const digit=screenEl.dataset.view==='items'&&/^Digit[1-9]$/.test(e.code);
 if(!inv && e.key!=='Escape' && !digit)return;
 e.preventDefault();
 if(e.repeat)return;
 if(inv)advance();
 else if(digit){tip.hidden=true;selectHotbar(Number(e.code.slice(-1))-1)}
 else show('play');
});
// Build the armor guides while all cards still have a layout, then start closed.
show('play');
