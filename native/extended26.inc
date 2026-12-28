// Extras that can alter spacing, meter or collision even when entered
// through a six-button input. Non-interactive effects stay out of the lab.
void extraActions(){
 const int end=a.actionFrameDuration;
 if(end<1)return;
 auto direction=[&](int mask,int target){link(Direction,0,1,target,{0,mask,1});};
 auto steer=[&](int at,int until,int fwd,int back){effect(at,0,49,0,fwd,back,0,0,until-at);};
 if(d.charID==32){
  if(id==1465){link(Connect,45,57,1466);on(end-1,1478);}
  if(id==1466){
   finish(1467,5,298);link(Pose,12,end-1,1471,{1,0,147715,4});on(end-1,1471);
  }
  if(id==1469)link(Spent,0,end,1470);
  if(in({1478,1479,1480,1489})){
   int start=id==1489?50:0;
   if(id!=1479)link(Button,start,end,1479,{1,8});
   if(id!=1480)link(Button,start,end,1480,{1,4});
   link(Button,start,end,1481,{1,1});
  }
  if(id==1478)on(end-1,1491);
  if(in({1479,1480,1481,1485,1486,1487,1488,1489,1499}))on(end-1,1478);
  if(id==1479||id==1480)steer(10,end,id==1479?144179:98304,id==1479?-98304:-144179);
  if(id==1481){steer(2,45,196608,-196608);link(Button,15,41,1489,{1,1008,0,1});}
  if(in({1486,1487,1488}))steer(0,id==1486?29:27,131072,0);
  if(id==1489)steer(0,27,196608,-196608);
  if(id==1492){
   for(int t:{249,330,385,429})stock(t,1,4);
   effect(65,2,36,2,40,0,0,0,185);effect(250,2,36,2,120,0,0,0,230);set(480,2,1);
  }
  if(id==1497){direction(8,1498);direction(4,1499);direction(2,1500);}
  if(id==1498)link(Range,330,470,1495,{10,140});
 }
 if(d.charID==33){
  if(id==1494){direction(4,1499);direction(8,1495);}
  if(id==1495)link(Button,274,275,1497,{1,1008},Stay);
 }
 if(d.charID==34){
  if(id==1487){direction(4,1497);direction(8,1496);}
  if(id==1487||id==1492){
   auto choose=[&](int buttons,int next){link(Button,end-1,end,next,{1,buttons});};
   choose(2,1489);choose(1,1491);choose(id==1487?(1<<30)+8:8,1488);choose(4,1490);
   if(id==1492)choose(1<<30,1493);
   else link(Otherwise,end-1,end,1488);
  }
  if(id>=1488&&id<=1491)on(end-1,1492);
  if(id==1497)sensor(8,10,255,256,true,1);
  if(id==1498){
   sensor(8,11,0,end,false,1);link(Resource,0,end,1499,{0,0,0,1});land(0,1500);
  }
 }
}
