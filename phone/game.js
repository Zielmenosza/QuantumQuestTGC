'use strict';
const $=document.getElementById('game');
const heroes=['Thorne','Luna','Rex','Nyx'], powers=['Gain 14 shield','Gain 12 shield and recover up to 3 spent energy','Deal 12 damage','Steal up to 7 shield'];
heroes.push(...recruits);powers.push(...talents);
const stages=['Glass Causeway','Starlight Spire','Prism Keep','Black Sun Gate'];
const modes=['Pass & play','Easy','Normal','Hard','Campaign'];
const rooms=['Fire Chamber · Fire +3 damage','Aqua Mirage · Water costs 1 less','Stone Vault · Earth +4 shield','Quantum Rift · Sentinel effects +4'];
const lanes=['Forge','Nexus','Bastion'],bonus=['+2 attack','Hold to heal 2','+2 defence'];
const colors={FIRE:'#ff997d',EARTH:'#adeda1',WATER:'#7ce2fc',SHADOW:'#ef8ed0',QUANTUM:'#7ff9dc',ARCANE:'#cfa8ff'};
const starter=()=>cards.map((_,i)=>+(i<30));
const data={echoes:0,taught:false,field:fresh(),cleared:0,first:0,second:2,mode:4,sound:true,decks:[starter(),starter()]};
try{Object.assign(data,JSON.parse(localStorage.getItem('qq062')||'{}'))}catch(e){}
let unsaved=false;
const save=()=>{try{localStorage.setItem('qq062',JSON.stringify(data));unsaved=false}catch(e){unsaved=true}};
let stage=Math.min(3,data.cleared),g=null,screen='home',edit=0,draft=[],tactics=false,ac;
const boss=()=>[2,1,0,3][stage],campaign=()=>data.mode===4;
const me=()=>g.players[g.a],foe=()=>g.players[1-g.a],room=()=>Math.floor((g.turn-1)/6)%4;
const cap=()=>Math.min(10,2+Math.floor((g.turn-1)/2));
const clamp=(n,min,max)=>Math.min(max,Math.max(min,n));
function player(hero,list,shield){
 const deck=[];
 list.forEach((n,i)=>{for(let j=0;j<n;j++)deck.push(i)});
 for(let i=deck.length-1;i>0;i--){let j=Math.floor(Math.random()*(i+1));[deck[i],deck[j]]=[deck[j],deck[i]]}
 const hand=deck.splice(deck.findIndex(i=>cards[i][2]<=2),1).concat(deck.splice(0,4));
 return {hero,deck,hand,shield,hp:100,bias:0,state:'',used:false,elements:new Set(),gate:0,taken:0,fatigue:0};
}
// A scripted opening with real lane, card, power and Sentinel resolution.
// The training board never reads from or writes to a player's chosen deck.
const lesson=[
 ['lane:0','I’m Thorne. Let’s take Rex down to 0 HP. Tap Forge on the left to give our attack a little extra bite.'],
 ['play:0','See the 10 hit on Ember? Tap Play · 1 under Ember. That spends one of your two energy.'],
 ['lane:2','His shield took 8. The other 2 came off his health. Now tap Bastion on the right.'],
 ['play:0','Pixel Ward usually gives 6 shield. Here it gives 8. Tap Play · 1 under Pixel Ward.'],
 ['end','We’ve spent both points. Tap End turn. Rex has been waiting very politely.'],
 ['tactics','Ouch. His 12 hit got through our 8 shield. We’re at 96 HP with 3 fresh energy. Tap Abilities.'],
 ['power','Tap my name for 14 shield. It’s free, but I can only do that once per duel.'],
 ['observe','See the Strike chance? Ember helped with that. Tap Observe · 1. Our helper will attack or protect us.']
];
const training=()=>screen==='battle'&&g&&Number.isInteger(g.step);
function beginLesson(){
 const trainee=player(0,starter(),0),rex=player(2,starter(),8);
 for(const p of [trainee,rex]){
  p.hand=[0,1,2,3,4];
  p.deck=Array.from({length:25},(_,i)=>29-i);
 }

 g={step:0,turn:1,a:0,energy:2,players:[trainee,rex],lane:1,board:[null,null,null],
  linked:false,win:-1,quest:false,log:[],last:'',msg:''};
 tactics=false;screen='battle';
}
function coach(){
 return `<div class="coach">${art(30,45)}<div><div class="spread"><strong class="gold">Thorne · ${g.step+1}/${lesson.length}</strong>${btn('home','Exit lesson','tiny')}</div>${lesson[g.step][1]}</div></div>`;
}
function train(id){
 if(id!==lesson[g.step][0])return;
 const [action,arg]=id.split(':');
 switch(action){
  case 'lane':g.lane=Number(arg);break;
  case 'play':if(!play(Number(arg),g.lane))return;break;
  case 'end':
   end();play(2,0);end();break; // Rex plays Arc Bolt through the Forge.
  case 'tactics':tactics=true;break;
  case 'power':power();break;
  case 'observe':observe();break;
 }
 if(++g.step===lesson.length){
  g.bonus=data.taught?0:20;
  data.taught=true;data.echoes+=g.bonus;
  screen='graduation';
 }
}
function graduation(){
 const outcome=me().state==='Strike'?'Our helper hit Rex for 12. He’s down to 86 HP.':'Our helper added 8 shield. You’ve got 22 now.';
 return `<div class="discovery">${art(30,88)}<h1>Nicely played.</h1><p>${outcome}</p>
 <p>That’s the opening. In a real duel you choose your cards. Keep going until Rex runs out of health.</p>
 <p class="gold">${g.bonus?'You earned 20 Echoes. That’s enough to craft Iris.':'You’ve already earned your lesson reward.'}</p></div>
 ${btn('forge','Visit the Echo Forge','primary wide')}${btn('home','Choose a duel','wide')}${btn('learn','Play lesson again','wide')}`;
}

function start(){
 const enemy=campaign()?starter():data.decks[1];
 if(campaign())for(let i=0;i<stage;i++){enemy[10+i]--;enemy[30+i]++}
 g={turn:1,a:0,energy:2,players:[player(data.first,data.decks[0],0),player(campaign()?boss():data.second,enemy,8+(campaign()?[0,0,6,24][stage]:0))],
 lane:1,board:[null,null,null],linked:false,win:-1,quest:false,log:[],last:'',msg:'Select a lane and tap Play.'};
 tactics=false;screen=data.mode?'battle':'pass';save();
}
function finish(w,quest=false){
 if(g.win>=0)return;
 g.win=w;g.quest=quest;screen='result';
 if(data.mode&&g.played){
  g.earned=w===0?15:10;
  data.echoes+=g.earned;
 }
 if(data.mode&&w===0)field().shards+=5;
 if(campaign()&&w===0&&stage===data.cleared){data.cleared++;g.reward=true}
 save();
}
function hit(p,n){
 const blocked=Math.min(n,p.shield);p.shield-=blocked;n=Math.min(n-blocked,p.hp);p.hp-=n;
 if(p===foe()&&p.gate&&(p.taken+=n)>=2){p.gate=0;p.elements.clear();g.log.push('Portal broken')}
 if(!p.hp)finish(p===me()?1-g.a:g.a);
 return n;
}
function stats(i,lane=g.lane){
 const [e,name,c,d,s,h]=cards[i];
 return [Math.max(1,c-+(room()===1&&e==='WATER')),d+(d&&lane===0?2:0)+(room()===0&&e==='FIRE'?3:0),
 s+(s&&lane===2?2:0)+(room()===2&&e==='EARTH'?4:0),h];
}
function play(slot,lane){
 const p=me(),i=p.hand[slot];if(g.win>=0||i==null||lane<0||lane>2)return false;
 const [cost,d,s,h]=stats(i,lane);if(cost>g.energy)return false;
 if(g.a===0)g.played=true;
 const [e,name]=cards[i];p.hand.splice(slot,1);g.energy-=cost;p.elements.add(e);g.board[lane]=[g.a,i];
 if(!p.state)p.bias=clamp(p.bias+(e==='FIRE'?20:e==='WATER'?-20:0),-40,40);
 const lost=hit(foe(),d),heal=Math.min(h,100-p.hp);p.hp+=heal;p.shield+=s;
 g.msg=`${name} · ${lost} damage · +${s} shield · +${heal} HP`;
 g.log.push(name+' → '+lanes[lane]);return true;
}
function canPower(){return !me().used&&(me().hero!==1||g.energy<cap())&&(me().hero!==3||foe().shield>0)}
function power(){
 if(g.win>=0||!canPower())return;
 const p=me();p.used=true;
 if(p.hero===0)p.shield+=14;
 if(p.hero===1){p.shield+=12;g.energy=Math.min(cap(),g.energy+3)}
 if(p.hero===2)hit(foe(),12);
 if(p.hero===3){const v=Math.min(7,foe().shield);p.shield+=v;foe().shield-=v}
 if(p.hero===4){p.shield+=7;hit(foe(),6)}
 if(p.hero===5){p.shield+=5;p.hp=Math.min(100,p.hp+9)}
 if(p.hero===6){p.shield+=8;if(!p.state)p.bias=clamp(p.bias+30,-40,40)}
 g.msg=heroes[p.hero]+' · '+powers[p.hero];g.log.push(g.msg);
}
const chance=()=>clamp(50+me().bias-(g.linked?foe().bias:0),10,90);
function observe(){
 if(g.win>=0||me().state||!g.energy)return;
 g.energy--;const attack=Math.random()*100<chance(),a=attack?me():foe(),b=attack?foe():me(),extra=room()===3?4:0;
 if(!attack||g.linked){b.shield+=8+extra;b.state='Guard'}
 if(attack||g.linked){a.state='Strike';hit(b,12+extra)}
 g.msg='Observed · '+me().state+(g.linked?' / Rival '+foe().state:'');g.log.push(g.msg);g.linked=false;
}
function gate(){
 if(g.win>=0||me().gate||me().elements.size<3||g.energy<7)return;
 g.energy-=7;me().gate=2;g.msg='Portal opened';g.log.push(g.msg);
}
function end(){
 if(g.win>=0)return;
 g.last=g.log.join(' · ')||'Passed';g.log=[];g.a=1-g.a;const p=me();p.taken=0;
 if(p.gate&&!--p.gate){finish(g.a,true);return}
 if(g.board[1]&&g.board[1][0]===g.a)p.hp=Math.min(100,p.hp+2);
 if(g.board.filter(x=>x&&x[0]===g.a).length>=2)p.shield+=3;
 g.turn++;g.energy=cap();g.lane=1;tactics=false;
 if(g.turn%6===1)g.players.forEach(x=>{if(x.state){x.state='';x.bias=0}});
 g.msg='Your move';
 if(g.turn>2){
   if(!p.deck.length){p.fatigue+=5;p.hp=Math.max(0,p.hp-p.fatigue);g.msg='Fatigue −'+p.fatigue+' HP';if(!p.hp)finish(1-g.a)}
   else{let i=p.deck.pop();if(p.hand.length<8){p.hand.push(i);g.msg='Drew '+cards[i][1]}else g.msg='Discarded '+cards[i][1]}
 }
}
function bot(){
 const level=campaign()?[1,2,2,3][stage]:data.mode;
 if(me().hero===0||foe().shield>=6||foe().hp<=12||foe().gate)power();
 if(level===3&&!g.linked&&!me().state&&!foe().state&&foe().bias>=20&&me().bias>=0)g.linked=true;
 if(!foe().gate&&foe().hp+foe().shield>6*g.energy)gate();
 if(level>1&&(!g.linked||chance()>=50))observe();
 for(let k=0;k<[0,1+ +(g.turn%4===0),2,8][level]&&g.win<0;k++){
   if(me().hero===1&&cap()-g.energy>=3)power();
   let best=-1,move;
   me().hand.forEach((i,j)=>{
    for(let l=0;l<3;l++){
     let [c,d,s,h]=stats(i,l);if(c>g.energy)continue;
     let score=d*10+8*(s+Math.min(100-me().hp,h));
     if(level===1)score=100-j*5+(l===g.turn%3?1:0);
     if(level===3){
       if(d>=foe().hp+foe().shield)score+=10000;
       if(foe().gate)score+=20*d;
       if(!g.board[l]||g.board[l][0]!==g.a)score+=l===1?35:24;
       if(me().elements.size<3&&!me().elements.has(cards[i][0]))score+=25;
     }
     if(score>best){best=score;move=[j,l]}
    }
   });
   if(!move)break;
   play(move[0],move[1]);
 }
 if(g.turn>=7)power();
 if(!g.linked||chance()>=50)observe();gate();end();
}
function endMove(){
 end();if(g.win>=0)return;
 if(data.mode===0)screen='pass';else bot();
}

function art(i,size=64){
 if(i>=36)return emblem(i-36,size);
 const r=Math.floor(i/6),y=r===5?1018:r*209,side=r===4?174:201,f=size/side;
 const x=(i%6)*209+(209-side)/2,top=y+((r===5?236:r===4?181:209)-side)/2;
 return `<span class="art" style="width:${size}px;height:${size}px;background-size:${1254*f}px;background-position:-${x*f}px -${top*f}px"></span>`;
}
const portrait=h=>h<4?30+h:36+h;
const unlocked=i=>i<30||i<30+data.cleared||(i>=34&&has(i-34));
const tile=i=>i>=34?36+i-34:i<30?i:[32,31,30,33][i-30];
const btn=(id,text,cls='',disabled=false)=>{
 if(training()&&id!=='home'){
  if(id===lesson[g.step][0])cls+=' guide';
  else disabled=true;
 }
 return `<button data-action="${id}" class="${cls}" ${disabled?'disabled':''}>${text}</button>`;
};
const hero=(id,h,who)=>btn(id,art(portrait(h))+`<div><small>${who}</small><br><strong>${heroes[h]}</strong><br>${powers[h]}</div>›`,'hero');
function home(){
 const cp=campaign(),r=cp?boss():data.second;
 return `<div class="banner">${art(34,122)}<h1>Quantum Quest</h1><p>Three lanes. One portal.</p></div>
 ${btn('learn',data.taught?'Replay Thorne’s lesson':'Learn with Thorne · 20 Echoes','lesson wide')}
 <div class="row">${btn('map','Explore the Fracture','primary')}${btn('collection','Collection')}</div>
 <div class="spread"><h2>Choose your duel</h2>${btn('sound',data.sound?'Sound on':'Sound off','tiny')}</div>
 <div class="row">${btn('mode:4','Campaign',cp?'active':'')}${btn('mode:2','Solo',[1,2,3].includes(data.mode)?'active':'')}${btn('mode:0','Local',!data.mode?'active':'')}</div>
 ${cp?`<div class="panel"><small>CAMPAIGN · ${data.cleared}/4 CLEARED</small><h2>${stages[stage]}</h2>
 <div class="row">${stages.map((_,i)=>btn('stage:'+i,i+1,stage===i?'active':'',i>data.cleared)).join('')}</div>
 <small>${modes[[1,2,2,3][stage]]} · Reward: ${cards[30+stage][1]}</small></div>`:data.mode?`<div class="row">${[1,2,3].map(i=>btn('mode:'+i,modes[i],data.mode===i?'active':'')).join('')}</div>`:'<p>Two players share this phone.</p>'}
 ${hero('first',data.first,'PLAYER 1 · TAP TO CHANGE')}
 ${cp?`<div class="hero">${art(30+r)}<div><small>OPPONENT</small><br>${heroes[r]} · ${powers[r]}</div></div>`:hero('second',r,'PLAYER 2 · TAP TO CHANGE')}
 <div class="row">${btn('edit:0','My deck')}${cp?'':btn('edit:1','Rival deck')}${btn('rules','Rules')}</div>
 ${btn('start','Start duel','primary wide')}`;
}
function card(i,j){
 const [e,name]=cards[i],build=screen==='edit';
 const [c,d,s,h]=build?cards[i].slice(2):stats(i);
 const controls=build?(!unlocked(i)?(i>=34?'Find in the Fracture':'Win stage '+(i-29)):
 `<div class="spread">${btn('minus:'+i,'−','',!draft[i])} ${draft[i]} ${btn('plus:'+i,'+','',draft[i]>=3||total()>=30)}</div>`)
 :btn('play:'+j,'Play · '+c,'primary',c>g.energy);
 return `<div class="card" style="--c:${colors[e]}"><small>${e} · ${c} ◆</small>${art(tile(i),106)}
 <strong>${name}</strong><div class="caption">${[d?d+' hit':'',s?s+' shield':'',h?'+'+h+' HP':''].filter(Boolean).join(' · ')}</div>${controls}</div>`;
}
const total=()=>draft.reduce((a,b)=>a+b,0);
function editor(){
 let ready=total()===30&&draft.some((n,i)=>n&&cards[i][2]<=2);
 return `<section class="pin"><div class="spread"><h2>Deck ${edit+1} · ${total()}/30</h2>${btn('home','Cancel','tiny')}</div>
 <div class="row">${btn('reset','Starter deck')}${btn('save','Save','primary',!ready)}</div>
 <small>Max 3 copies. Include a 1 or 2 energy card. Remove one to add another.</small></section><div class="grid">${cards.map((_,i)=>card(i)).join('')}</div>`;
}
function status(p,own){
 const n=own?g.a:1-g.a;
 return `<div class="spread">${art(portrait(p.hero),39)}<div style="flex:1"><div class="spread"><strong>${own?'You':'Rival'} · ${heroes[p.hero]}</strong><span>${p.hp} HP · ${p.shield} shield</span></div>
 <div class="hp ${own?'me':'them'}"><i style="width:${p.hp}%"></i></div><small>${p.gate?'Portal · defend '+p.gate+' turns':'Charge '+Math.min(p.elements.size,3)+'/3'} · ${p.deck.length} left · ${p.state||'Pending'}</small></div></div>`
}
function battle(){
 const p=me(),buff=room()===3?4:0;
 return `<div class="spread"><b>Turn ${g.turn} · P${g.a+1}</b><strong class="me">${g.energy}/${cap()} ◆</strong></div>
 <p class="caption">${rooms[room()]}</p>${status(foe(),false)}
 <div class="row" style="margin-top:9px">${lanes.map((l,i)=>{
 const v=g.board[i];return btn('lane:'+i,`<strong>${l}</strong>${v?art(tile(v[1]),42):'<div style="height:42px;font-size:28px">◇</div>'}
 <span class="${!v?'':v[0]===g.a?'me':'them'}">${!v?'Open':v[0]===g.a?'Yours':'Rival'}</span>${bonus[i]}`,'lane '+(i===g.lane?'active':''))
 }).join('')}</div>${status(p,true)}
 ${training()?coach():'<div class="message">'+g.msg+'</div>'}
 <div class="row">${btn('hand','Hand · '+p.hand.length,tactics?'':'active')}${btn('tactics','Abilities',tactics?'active':'')}${btn('end','End turn','primary')}</div>
 ${tactics?`<div class="panel"><h2>${g.linked?'Linked Sentinels':'Quantum Sentinel'}</h2>
 <p>${p.state||chance()+'% strike for '+(12+buff)+' · '+(100-chance())+'% guard for '+(8+buff)}</p>
 <div class="row">${btn('observe','Observe · 1','',!!p.state||!g.energy)}${btn('link','Entangle','',g.linked||!!p.state||!!foe().state)}</div>
 ${btn('power',heroes[p.hero]+' · '+powers[p.hero],'wide',!canPower())}
 ${btn('gate','Open portal · 7','wide',p.elements.size<3||g.energy<7||p.gate>0)}
 <small>Charged: ${Array.from(p.elements).join(', ')||'None'}</small></div>`:
 `<div class="hand">${p.hand.length?p.hand.map(card).join(''):'Hand empty. Use abilities or end turn.'}</div>`}
 ${training()?'':g.last?'<div class="message">Rival · '+g.last+'</div>':''}${training()?'':btn('rules','Rules','tiny')+' '+btn('quit','Leave duel','tiny')}`
}
function render(){
 const body={
 home,edit:editor,battle,graduation,forge,confirmEcho,map:mapPage,collection,find:findPage,vault,lab,
 pass:()=>`<div class="panel"><h2>Pass to Player ${g.a+1}</h2>${btn('reveal','Reveal hand','primary wide')}</div>`,
 result:()=>`<div class="panel">${art(g.reward?35:portrait(g.players[g.win].hero),116)}<h1>${data.mode?(g.win?'Defeat':'Victory'):'Player '+(g.win+1)+' wins'}</h1><p>${g.quest?'Portal defended':'Combat'} · Turn ${g.turn}</p>${data.mode&&!g.win?'<p>+5 exploration shards</p>':''}${g.reward?'<p>Unlocked '+cards[stage+30][1]+'</p>':''}${g.earned?'<p class="gold">+'+g.earned+' Quantum Echoes · '+data.echoes+' total</p>'+btn('forge','Echo Forge','wide'):''}${btn('home','Return to setup','wide primary')}</div>`,
 quit:()=>btn('back','Resume game','wide primary')+btn('home','Abandon duel','wide'),
 rules:()=>`<h1>How to play</h1><div class="panel"><p>Win by bringing the rival to 0 HP, or play three distinct elements, pay 7 energy and hold a portal for two rival turns. Taking 2 HP damage in one rival turn breaks the portal.</p>
 <p>Tap a lane, swipe through your hand and play. Forge adds 2 to attacks. Bastion adds 2 to shield cards. Keep Nexus to heal 2 at turn start. Holding two lanes grants 3 shield.</p>
 <p>Observe for 1 energy. Fire raises strike odds by 20 points, Water lowers them. Entangle to make one Sentinel guard and the other strike. Resolved Sentinels renew every three rounds.</p>
 <p>Use each hero power once. Shields absorb hits. Player 2 starts with 8 shield. Energy refills and increases each round. Empty decks inflict increasing fatigue.</p>${btn('back','Back','primary wide')}</div>`
 };
 $.innerHTML='<header><strong>◇ QUANTUM QUEST</strong><small>0.6.2 · OFFLINE</small></header>'+(unsaved?'<p>Storage unavailable. Progress may be lost.</p>':'')+body[screen]();
}
function click(id){
 const [action,arg]=id.split(':'),i=Number(arg),previous=screen;
 let fx=-1,label='',freq=400;
 if(training()&&id!=='home'){
  train(id);save();render();window.scrollTo(0,0);
  if($.querySelector){
   const target=$.querySelector('.guide');
   if(target)target.scrollIntoView({block:'nearest',inline:'nearest'});
  }
  return;
 }
 switch(action){
  case 'learn':beginLesson();break;
  case 'mode':data.mode=i;break;
  case 'stage':stage=i;break;
  case 'first':case 'second':do{data[action]=(data[action]+1)%heroes.length}while(data[action]>=4&&!has(data[action]));break;
  case 'sound':data.sound=!data.sound;break;
  case 'home':stage=Math.min(3,data.cleared);screen='home';g=null;break;
  case 'rules':case 'quit':screen=action;break;
  case 'back':screen=g?'battle':'home';break;
  case 'edit':edit=i;draft=data.decks[i].slice();screen='edit';break;
  case 'plus':if(unlocked(i)&&draft[i]<3&&total()<30)draft[i]++;break;
  case 'minus':draft[i]--;break;
  case 'save':data.decks[edit]=draft;screen='home';break;
  case 'reset':draft=starter();break;
  case 'start':start();break;
  case 'reveal':screen='battle';break;
  case 'lane':g.lane=i;tactics=false;break;
  case 'hand':case 'tactics':tactics=action==='tactics';break;
  case 'play':{let c=me().hand[i];if(play(i,g.lane)){fx=tile(c);label=cards[c][1];freq=215}break}
  case 'power':fx=portrait(me().hero);label=heroes[me().hero];freq=660;power();break;
  case 'observe':observe();fx=34;label=me().state;freq=800;break;
  case 'link':g.linked=true;g.msg='Sentinels linked';break;
  case 'gate':gate();fx=34;label='Portal opened';break;
  case 'end':endMove();break;
  default:journey(action,i);
 }
 save();render();
 if(previous!==screen||action==='end'||action==='sheet')window.scrollTo(0,0);
 if(fx>=0)$.insertAdjacentHTML('beforeend',`<div class="flash">${art(fx,94)}${label}</div>`);
 if(data.sound)try{
   if(!ac)ac=new AudioContext();
   if(ac.state==='suspended')ac.resume();
   const o=ac.createOscillator(),v=ac.createGain();
   o.frequency.value=freq;v.gain.value=.04;v.gain.exponentialRampToValueAtTime(.001,ac.currentTime+.14);
   o.connect(v);v.connect(ac.destination);o.start();o.stop(ac.currentTime+.15);
 }catch(e){}
}
$.addEventListener('click',e=>{const b=e.target.closest('button');if(b&&!b.disabled)click(b.dataset.action)});
render();
