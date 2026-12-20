// Execute the scripts extracted from the signed artifact using a small DOM harness.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const el={innerHTML:'',addEventListener(){},insertAdjacentHTML(){}};
let saved=null;
const ctx=vm.createContext({assert,console,document:{getElementById:()=>el},window:{scrollTo(){}},localStorage:{getItem(){return saved},setItem(k,v){saved=v}}});
const run=s=>vm.runInContext(s,ctx);
for(const file of ['cards.js','fracture.js','game.js'])run(fs.readFileSync(process.argv[2]+'/'+file,'utf8'));
run(`
assert.equal(cards.length,38);
assert($.innerHTML.includes('Start duel'));
click('edit:0');click('minus:0');click('plus:1');click('save');
assert.equal(data.decks[0][1],2);
click('mode:0');click('start');assert.equal(screen,'pass');
click('reveal');click('tactics');click('link');click('observe');
assert(me().state && foe().state && me().state!==foe().state);
click('end');assert.equal(screen,'pass');click('reveal');
click('power');click('hand');click('rules');click('back');
click('home');
for(let trial=0;trial<2000;trial++){
 data.mode=1+trial%4;stage=trial%4;data.first=trial%4;
 start();
 while(g.win===-1){
  assert(g.turn<=78);assert.equal(g.a,0);
  if(trial<20)render();
  if(trial%7)bot();else end();
  if(g.win<0)bot();
  for(const p of g.players)assert(p.hp>=0&&p.hp<=100&&p.shield>=0&&p.hand.length<=8);
 }
 assert.equal(screen,'result');render();
}
for(stage=0;stage<4;stage++){
 data.mode=4;data.cleared=stage;start();
 me().elements=new Set(['EARTH','FIRE','WATER']);g.energy=7;gate();end();end();end();end();
 assert(g.quest&&g.win===0&&data.cleared===stage+1);
}
console.log('38 cards, editor, privacy, observation, 2,000 complete matches and four campaign unlocks passed');
`);
run(`
data.field=fresh();click('home');click('map');click('site:0');
click('focus:0');assert.equal(field().scans,0);
click('scan:0');click('scan:0');assert.equal(field().scans,1);
click('map');click('site:3');click('scan:3');assert.equal(field().scans,1);
click('site:1');click('scan:1');click('map');
assert(!available(2)&&available(3));
click('site:3');click('scan:3');click('map');click('next');
assert.equal(field().sector,2);assert.equal(field().scans,3);
assert.deepEqual(JSON.parse(localStorage.getItem('qq062')).field,field());
const random=Math.random;
Math.random=()=>0.999999;
data.field=fresh();
for(let k=1;k<=1800;k++){
 journey('map');if(field().visited.length===3)journey('next');
 const n=[0,1,3][(k-1)%3];
 journey('site',n);journey('scan',n);
 assert.equal(field().misses,k%600);
 assert.equal(myths.filter(has).length,Math.floor(k/600));
}
assert.equal(odds(299),.001111);assert.equal(odds(300),.001211);
assert.equal(odds(599),1);
data.field=fresh();click('map');Math.random=()=>0;
click('site:0');click('scan:0');assert(has(3));
click('collection');field().shards=1000;
click('craft:6');assert(!has(6));click('craft:7');click('equip:7');
assert.equal(field().shards,980);
click('map');click('site:1');click('focus:1');
assert.equal(field().shards,979);assert(has(6));
click('map');click('site:3');click('scan:3');assert(has(9));
click('collection');click('equip:6');assert.equal(data.first,6);
click('edit:0');click('reset');click('minus:0');click('plus:37');click('save');
assert.equal(data.decks[0][37],1);
Math.random=random;
for(let h=4;h<=6;h++){
 data.first=h;data.mode=1;start();me().hp=80;power();power();
 assert.equal(me().shield,[7,5,8][h-4]);assert.equal(foe().shield,h===4?2:8);
 assert.equal(me().hp,h===5?89:80);assert.equal(chance(),h===6?80:50);
 me().hand=[34,35,36,37];
 for(let j=0;j<4;j++){g.energy=6;assert(play(0,1));render()}
 const count=field().shards;finish(0);finish(0);assert.equal(field().shards,count+5);
}
console.log('Map, persistence, crafting, equipment, duel integration and three forced 600-scan guarantees passed');
let survival=1,mean=0;
for(let n=1;n<=600;n++){
 mean+=survival;survival*=1-odds(n-1);
 if([10,100,300,379,490,600].includes(n))console.log(n,(100*(1-survival)).toFixed(3)+'%');
}
console.log('Mean scans to Legendary or higher:',mean.toFixed(2));
`);
run(`
const counts=base.map(()=>0),limits=boundaries(0);
for(let k=0;k<1000000;k++)counts[rankOf(k,limits)]++;
assert.deepEqual(counts,[648889,250000,80000,20000,1000,100,10,1]);
assert.equal(rankOf(110,boundaries(599)),5);
assert.equal(rankOf(111,boundaries(599)),4);
for(const boost of [0,150000,300000]){
 const cuts=boundaries(598,boost);
 assert.equal(cuts[5]-cuts[3],100000+boost);
 assert.equal(cuts[2],111);
}
click('home');click('collection');click('vault');click('star:1');click('filter:8');
assert(field().copies[0].star&&$.innerHTML.includes('#000001'));
assert.equal(field().copies[0].rank,7);
assert.equal(field().copies[1].source,'Crafted');
assert.equal(field().copies.length,4);
const before=JSON.stringify(data);
click('lab');click('simulate:1000000');
assert.equal(report.totals.reduce((a,b)=>a+b,0),1000000);
assert(report.longest<=600);
assert.equal(before,JSON.stringify(data));
assert.equal(localStorage.getItem('qq062'),before);
console.log('Eight exact probability bands, protected rolls, local serials, stars and isolated million-scan simulation passed');
`);
run(`
data.field=fresh();data.echoes=0;data.mode=0;data.first=2;
click('home');
const deckState=JSON.stringify(data.decks),cleared=data.cleared;
click('learn');click('end');assert.equal(g.step,0);
click('home');assert(!data.taught&&data.echoes===0);
const oldRandom=Math.random;
for(const roll of [0,.99]){
 click('learn');
 const step=id=>{
  assert($.innerHTML.includes('data-action="'+id+'"'));
  assert.equal(lesson[g.step][0],id);click(id);
 };
 step('lane:0');step('play:0');assert.equal(foe().hp,98);
 step('lane:2');step('play:0');assert.equal(me().shield,8);
 step('end');assert.equal(me().hp,96);assert.equal(g.energy,3);
 step('tactics');step('power');assert.equal(me().shield,14);
 assert.equal(chance(),70);
 Math.random=()=>roll;step('observe');Math.random=oldRandom;
 assert.equal(screen,'graduation');assert.equal(me().shield,roll?22:14);
 assert.equal(foe().hp,roll?98:86);assert.equal(data.echoes,20);
 assert.equal(data.mode,0);assert.equal(data.first,2);
 assert.equal(data.cleared,cleared);assert.equal(JSON.stringify(data.decks),deckState);
}
click('forge');click('quote:6');click('quote:5');assert.equal(screen,'forge');
click('quote:4');click('forge');click('redeem:4');assert.equal(data.echoes,20);
click('quote:4');click('redeem:0');assert.equal(data.echoes,20);
click('redeem:4');click('redeem:4');assert.equal(data.echoes,0);
assert(has(4)&&field().copies.length===1&&field().copies[0].source==='Echo Forge');
click('equip:4');assert.equal(data.first,4);
for(const [mode,win,played,amount] of [[0,0,true,0],[1,1,false,0],[2,1,true,10],[3,0,true,15],[4,1,true,10]]){
 data.mode=mode;const old=data.echoes;start();
 if(played)assert(play(0,0));
 finish(win);finish(win);assert.equal(data.echoes,old+amount);
}
click('forge');const shards=field().shards;
click('quote:10');click('redeem:10');click('redeem:10');
assert.equal(field().shards,shards+3);assert.equal(data.echoes,25);
assert.equal(JSON.parse(localStorage.getItem('qq062')).echoes,25);
click('quote:4');assert.equal(screen,'forge');
console.log('Thorne lesson, both Sentinel outcomes, replay, compensation and Echo crafting passed');
`);
