// Execute the scripts extracted from the signed artifact using a small DOM harness.
const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const el={innerHTML:'',addEventListener(){},insertAdjacentHTML(){}};
const ctx=vm.createContext({assert,console,document:{getElementById:()=>el},window:{scrollTo(){}},localStorage:{getItem(){},setItem(){}}});
const run=s=>vm.runInContext(s,ctx);
for(const file of ['cards.js','game.js'])run(fs.readFileSync(process.argv[2]+'/'+file,'utf8'));
run(`
assert.equal(cards.length,34);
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
console.log('34 cards, editor, privacy, observation, 2,000 complete matches and four campaign unlocks passed');
`);
