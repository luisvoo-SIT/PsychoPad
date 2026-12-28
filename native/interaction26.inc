// Offline lab. Contact-sensitive routes and meter rules are calculated
// from the current move, posture, contact kind, input and resource state.
void interaction(){
 const bool solar=d.charID==32, bayani=d.charID==33, field=d.charID==34;
 const int frames=a.actionFrameDuration;
 if(frames<1)return;
 const int last=frames-1;
 const int landing=field?663:657;
 const int airStart=field?1109:1156;
 // Moving forward replenishes Drive. Holding parry spends Drive until
 // the recovery branch takes over, including the sustained parry state.
 if(in({9,10,516,517})){
  int start=(id==9||id==516);
  int end=(id==9||id==516)?last:frames;
  if(end>start)effect(start,2,36,4,20,0,0,0,end-start);
 }
 if(id==9||id==13)on(last,id+1);
 if(id==320)effect(1,2,36,4,5000);
 if(in({480,481,489})){
  int start=id==481?0:3;
  int end=id==481?frames:last+(id==480&&solar);
  effect(start,2,36,4,-50,0,0,0,end-start);
 }
 if(id==480||(id>=483&&id<=489))on(last,481);
 if(id==470)freeze(120);
 if(solar&&in({580,581}))set(0,0,1);
 if(bayani&&id==584)set(0,3,0);
 // The guard pose can change before the hit or immediately on release.
 if(in({100,107,114,121,128,150,101,108,115,122,129,151})){
   const bool low=in({121,128,122,129});
   const bool hold=in({101,108,115,122,129,151});
   int target=id+(low?-14:in({100,101,150,151})?21:14);
   if(!d.actionsByID.count(ActionRef(target,0)))target=1;
   int window=id==150?11:id==151?59:hold?190:24;
   link(Button,0,window,target,{!low,2},hold?Restart:Continue);
 }
 // Landing is a real state, with new hurtboxes and options on its fourth tick.
 const bool airNormal=field?in({649,651,653,657,659,661}):id>=650&&id<=(solar?656:655);
 if(airNormal)link(Ground,0,frames,landing,{1});
 if(id==airStart)on(4,id+1);
 if(id==airStart+1||id==airStart+2)
  link(Ground,0,field&&id==1111?38:frames,id==airStart+1?40:id+1,{1});
 if(id==airStart+3){
  link(Miss,0,1,landing,{},Continue);
  link(Touch,0,1,landing,{160},Continue);
 }
 if(in({39,40,41})||id==landing||id==airStart+3)
  link(Button,4,frames,6,{0,2});
 // Ground normals have distinct follow-throughs on hit, block, or whiff.
 auto route=[&](Test condition,int t,int target,int filter=0){
   link(condition,t,t+1,target,{filter},Flow);
 };
 if(solar){
  if(in({609,610}))route(Touch,17,610,7);
  if(in({627,628}))route(Miss,10,628);
  if(in({663,664}))route(Touch,20,664,79);
  if(id==902||id==911)route(Touch,id==902?38:33,id==902?906:914,255);
 }
 if(bayani){
  if(in({600,602,604}))route(Miss,10,id+1);
  if(in({606,607}))route(Block,12,608);
  if(in({618,619}))route(Hit,17,619);
  if(id==628){route(Hit,7,629);route(Miss,7,630);}
  if(id==662)route(Miss,25,663);
  if(id==958)route(Block,25,958);
 }
 if(field){
  if(id==606||id==617)route(Block,id==606?15:8,id+1);
  if(id==609)link(Connect,17,20,610,{0,1});
  if(id==610)finish(611,178,25);
  if(id==622)release(14,30,64,623,Stay,15);
 }
 // Shared Drive mechanics. Preserve the contact tick when switching
 // from armor to the counterattack so pushback starts on the right frame.
 const int rush=solar?739:bayani?500:740;
 if(id==rush||id==rush+1){
  freeze(9+(solar?(id-rush):(id==rush)));
  link(Button,31,55,rush+2,{1,15});
 }
 if(id==rush+2)on(2,11);
 if(id==850||id==851)freeze(9,5);
 if(id==850)link(Hit,26,27,851,{!solar},Flow,-1);
 if(id>=852&&id<=854)link(Hit,20,21,851,{bayani},Stay,26);
 if(id==852)link(Counter,0,17,853,{0,4},Flow);
 if(id==853){
  WorldKey stop{};stop.type=3;stop.timer=12;stop.endFrame=18;a.worldKeys.push_back(stop);
  link(Always,0,18,854,{},Flow);
 }
 const int armored=892-d.charID;
 if(id==855||id==armored){
  link(Punish,25,27,856,{1});
  link(Armor,0,27,857,{7,0,1},Continue,-1);
  if(id==855)link(Touch,25,26,armored,{32},Continue);
 }
 if(id==857)link(Touch,25,27,856,{7});
}

