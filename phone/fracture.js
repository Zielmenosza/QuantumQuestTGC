'use strict';
// Stable collection IDs. First four are deck cards, next three are champions.
cards.push(['QUANTUM','Rift Spark',1,3,2,0],['WATER','Glass Tide',2,7,0,3],
 ['SHADOW','Night Lantern',3,11,3,2],['FIRE','Sun Eater',5,21,0,6]);
const recruits=['Iris','Vesper','The Observer'];
const talents=['Gain 7 shield and deal 6 damage','Heal up to 9 HP and gain 5 shield','Gain 8 shield and shift your pending Strike chance up 30 points (bias capped at 40)'];
const relics=['Echo Lens','Star Compass','Hourglass of Nyx'];
const effects=['Earn 1 extra shard per scan.','Earn 4 extra shards at each beacon.','Earn 2 extra shards per scan.'];
const finds=cards.slice(34).map(c=>c[1]).concat(recruits,relics);
const pools=[[0,1,2],[4,5],[7,8]],myths=[3,6,9];
const kind=i=>i<4?'Card':i<7?'Hero':'Relic';
const tier=i=>myths.includes(i)?'Super rare':[2,5,8].includes(i)?'Rare':'Field';
const cost=i=>tier(i)==='Rare'?80:20;
const regions=['Glasswater','The Drowned Crown','Ember Reach','Veil of Stars'];
const fresh=()=>({sector:1,sites:[],visited:[],scans:0,misses:0,shards:0,owned:[],equipped:-1});
let site=-1,prize=null;
const field=()=>data.field;
const has=i=>field().owned.includes(i);
const odds=n=>n>=599?1:(10+Math.max(0,n-299))/10000;
const pick=list=>list[Math.floor(Math.random()*list.length)];
function generate(){
 const f=field(),sites=[0,1,2];
 for(let j=2;j>0;j--){
  const k=Math.floor(Math.random()*(j+1));
  [sites[j],sites[k]]=[sites[k],sites[j]];
 }
 f.sites=sites.concat(pick(sites));f.visited=[];
}
function available(n){
 const v=field().visited;
 return Number.isInteger(n)&&n>=0&&n<4&&!v.includes(n)&&(n===3?v.length===2:v.length<2);
}
function obtain(i,bonus){
 const f=field(),duplicate=has(i);
 if(duplicate)bonus+=myths.includes(i)?40:tier(i)==='Rare'?8:3;
 else f.owned.push(i);
 f.shards+=bonus;
 prize={i,bonus,duplicate};screen='find';
}
function scan(n,focus){
 const f=field();
 if(screen!=='map'||site!==n||!available(n)||(focus&&f.shards<3))return;
 if(focus)f.shards-=3;
 const pool=pools[f.sites[n]],missing=myths.filter(i=>!has(i));
 let i;
 if(Math.random()<odds(f.misses)){
  i=pick(missing.length?missing:myths);f.misses=0;
 }else{
  f.misses++;
  const rare=Math.random()<(focus ? .40 : n===3 ? .25 : .10);
  i=rare?pool[pool.length-1]:pick(pool.slice(0,-1));
 }
 f.visited.push(n);f.scans++;
 obtain(i,1+(f.equipped===7?1:f.equipped===8&&n===3?4:f.equipped===9?2:0));
 site=-1;
}
function journey(action,i){
 const f=field();
 switch(action){
  case 'map':if(!f.sites.length)generate();site=-1;screen='map';break;
  case 'collection':screen='collection';break;
  case 'site':if(screen==='map'&&available(i))site=i;break;
  case 'scan':case 'focus':scan(i,action==='focus');break;
  case 'next':if(screen==='map'&&f.visited.length===3){f.sector++;generate();site=-1}break;
  case 'craft':
   if(screen==='collection'&&finds[i]&&!has(i)&&!myths.includes(i)&&f.shards>=cost(i)){
    f.shards-=cost(i);obtain(i,0);
   }break;
  case 'equip':
   if(!has(i))break;
   if(i>=7)f.equipped=i;
   else if(i>=4)data.first=i;
   break;
 }
}
function details(i){
 if(i>=7)return effects[i-7];
 if(i>=4)return talents[i-4];
 const [e,name,c,d,s,h]=cards[34+i];
 return e+' · '+c+' energy · '+d+' hit'+(s?' · '+s+' shield':'')+(h?' · +'+h+' HP':'');
}
function useFind(i){
 if(!has(i))return myths.includes(i)?'<small>Only in the field</small>':btn('craft:'+i,'Craft · '+cost(i)+' shards','tiny',field().shards<cost(i));
 if(i<4)return btn('edit:0','Edit deck','tiny');
 const on=i>=7?field().equipped===i:data.first===i;
 return btn('equip:'+i,on?'Equipped':i>=7?'Equip relic':'Lead duels','tiny',on);
}
function findPage(){
 const {i,bonus,duplicate}=prize;
 return '<div class="discovery"><small>'+tier(i).toUpperCase()+' · '+kind(i)+'</small>'+art(36+i,130)+
 '<h1>'+finds[i]+'</h1><p>'+details(i)+'</p><p class="me">'+(duplicate?'Duplicate converted':'Added to collection')+(bonus?' · +'+bonus+' shards':'')+'</p>'+
 useFind(i)+'</div>'+btn('map','Return to map','primary wide')+btn('collection','Collection','wide');
}
function fieldHeader(){
 const f=field();
 return '<div class="spread">'+btn('home','‹ Duels','tiny')+'<strong class="me">'+f.shards+' shards</strong>'+btn(screen==='map'?'collection':'map',screen==='map'?'Collection · '+f.owned.length+'/10':'Map','tiny')+'</div>';
}
function progress(){
 const f=field();
 return '<div class="panel"><div class="spread"><strong>Super rare</strong><b class="gold">'+(odds(f.misses)*100).toFixed(2)+'% next</b></div>'+
 '<div class="hp gold"><i style="width:'+f.misses/6+'%"></i></div><small>Guaranteed within '+(600-f.misses)+' scans · '+f.scans+' total scans</small>'+
 '<p class="caption">Any site can drop a super rare. Odds rise after 300 misses. A hit resets the count. No repeats until you have all three.</p></div>';
}
function collection(){
 return fieldHeader()+'<h1>Field collection</h1><p>Equip one relic for exploration. Choose a hero for Player 1. Swap cards in My deck. Duplicate finds become shards.</p>'+progress()+
 finds.map((name,i)=>'<div class="hero">'+art(36+i,58)+'<div><small class="'+(myths.includes(i)?'gold':'me')+'">'+tier(i)+' · '+kind(i)+(has(i)?' · Owned':' · Locked')+'</small><h2>'+name+'</h2><p>'+details(i)+'</p>'+useFind(i)+'</div></div>').join('')+fieldHeader();
}
// The map uses a shared viewBox so touch targets line up at different screen widths.
const points=[[18,58],[49,36],[82,63],[80,17]];
const places=['Rift','Citadel','Vault'];
function chart(){
 const f=field();
 let stars='',trees='';
 for(let j=0;j<65;j++){
  stars+='<circle cx="'+(j*137%360)+'" cy="'+(j*j*17%106)+'" r="'+(j%3*.35+.3)+'" fill="#ddfaff"/>';
  const x=(j*83)%360,y=150+Math.sin(j)*25+j%42;
  if(x<115||x>220)trees+='<path d="M'+x+' '+y+'l7 -21 7 21z" fill="#0a2336" stroke="#367375"/>';
 }
 const pins=points.map(([x,y],n)=>{
  const done=f.visited.includes(n),label=n===3?'Beacon':places[f.sites[n]];
  return '<button style="left:'+x+'%;top:'+y+'%" class="pinpoint '+(site===n?'selected':'')+'" data-action="site:'+n+'" '+(available(n)?'':'disabled')+'><b>'+(done?'✓':n===3?'✦':['◇','♜','✧'][f.sites[n]])+'</b>'+label+'</button>';
 }).join('');
 return `<div class="chart"><svg viewBox="0 0 360 240" aria-hidden="true" style="filter:hue-rotate(${(f.sector-1)%4*58}deg)">
 <defs><linearGradient id="sky" x2="0" y2="1"><stop stop-color="#111744"/><stop offset=".48" stop-color="#477490"/><stop offset="1" stop-color="#0c172b"/></linearGradient>
 <radialGradient id="moon"><stop stop-color="#fffbd1"/><stop offset=".5" stop-color="#aafbed"/><stop offset=".53" stop-color="#78ffe8" stop-opacity=".4"/><stop offset="1" stop-color="#88faca" stop-opacity="0"/></radialGradient></defs>
 <rect width="360" height="240" fill="url(#sky)"/>${stars}<circle cx="71" cy="54" r="52" fill="url(#moon)"/>
 <path fill="#25415e" d="M0 97L39 41 98 104 139 56 202 118 247 58 300 106 349 39 360 60V240H0Z"/>
 <path fill="#99c3d2" d="M16 74L39 41 67 71 43 58 36 66 34 54ZM122 76L139 56 161 78 138 65ZM320 79L349 39 360 60 348 51Z"/>
 <path fill="#143447" d="M0 114Q70 75 170 118T360 88V240H0Z"/>
 <path fill="#2e7286" stroke="#63b3bd" d="M155 240Q244 189 182 164T206 106Q145 147 197 160T203 240Z"/>${trees}
 <path d="M65 139L176 86 295 151 288 41 176 86 65 139 295 151" fill="none" stroke="#ffe0a3" stroke-width="2" stroke-dasharray="3 6"/>
 </svg>${pins}<small>SECTOR ${f.sector} · ${f.visited.length}/3</small></div>`;
}
function mapPage(){
 const f=field(),n=site;
 let controls='<p>Tap two different sites, one at a time. Then open the beacon. Each scan keeps one find.</p>';
 if(f.visited.length===3)controls=btn('next','Travel to next sector ›','primary wide');
 else if(available(n)){
  const pool=pools[f.sites[n]];
  controls='<div class="panel"><small>Possible '+kind(pool[0]).toLowerCase()+' finds</small><h2>'+pool.map(i=>finds[i]).join(' / ')+'</h2>'+
  '<p class="caption">If no super rare drops, the chance of '+finds[pool[pool.length-1]]+' is '+(n===3?25:10)+'%. Focus raises it to 40%.</p><div class="row">'+
  btn('scan:'+n,'Observe · Free','primary')+btn('focus:'+n,'Focus · 3 shards','',f.shards<3)+'</div></div>';
 }else if(f.visited.length===2)controls='<p class="gold">Beacon open! Tap the star for a better chance at a rare find.</p>';
 return fieldHeader()+'<h1>'+regions[(f.sector-1)%4]+'</h1><small>THE FRACTURE · SIMULATED MAP</small>'+chart()+controls+progress()+'<p class="caption">Win a solo or campaign duel for 5 shards. Craft missing field and rare finds in Collection.</p>';
}
// New art IDs are separate from the base atlas and the campaign reward tiles.
function emblem(i,size){
 const ink=['#6cfbfa','#84ccff','#d19bfa','#ffbd65','#81faca','#cb9dff','#ffd575','#a4f5ff','#e5b9ff','#ffcf77'][i];
 const shapes=[
 'M33 3L11 36 29 33 25 57 50 22 33 26Z',
 'M5 41Q18 9 49 18Q24 23 40 39Q48 46 55 32Q53 60 5 41Z',
 'M19 18H41L37 45H23ZM25 15Q30 0 35 15M30 21L36 33 30 41 24 33Z',
 'M30 3L36 17 49 11 43 24 57 30 43 36 49 49 36 43 30 57 24 43 11 49 17 36 3 30 17 24 11 11 24 17ZM39 30A9 9 0 1 0 21 30A9 9 0 1 0 39 30',
 'M7 55Q11 43 24 41Q10 35 14 17L6 8 24 14 30 4 36 14 54 8 46 17Q50 35 36 41Q49 43 53 55L30 47ZM17 23L29 30 22 32ZM43 23L31 30 38 32Z',
 'M5 54L15 33Q13 10 30 5Q47 10 45 33L55 54 30 43ZM16 29L30 17 44 29 30 41ZM21 29L28 31 26 33ZM39 29L32 31 34 33Z',
 'M3 30Q30 0 57 30Q30 60 3 30ZM41 30A11 11 0 1 0 19 30A11 11 0 1 0 41 30M30 22L34 30 30 38 26 30Z',
 'M41 25A16 16 0 1 0 9 25A16 16 0 1 0 41 25M36 25A11 11 0 1 0 14 25A11 11 0 1 0 36 25M38 35L54 50 50 54 35 38Z',
 'M30 4L35 25 56 30 35 35 30 56 25 35 4 30 25 25ZM12 12L21 17 17 21ZM48 48L39 43 43 39Z',
 'M12 8H48L34 30 48 52H12L26 30ZM20 15H40L30 27ZM20 47H40L30 36Z'
 ];
 return `<svg class="art sigil" width="${size}" height="${size}" viewBox="0 0 60 60" style="color:${ink}" aria-hidden="true"><circle cx="30" cy="30" r="27" fill="none" stroke="currentColor" opacity=".4"/><path fill-rule="evenodd" fill="currentColor" stroke="white" stroke-width=".6" d="${shapes[i]}"/></svg>`;
}
