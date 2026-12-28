#pragma once
// Mechanical training rules for the three numerical profiles. The existing
// engine handles input buffering, box overlap, scaling, hitstop and rollback.
#include <algorithm>
#include <initializer_list>
struct TrainingRules {
 CharacterData &d;
 Action &a;
 int id;
 using IDs=std::initializer_list<int>;
 bool in(IDs ids)const{return std::find(ids.begin(),ids.end(),id)!=ids.end();}
 enum Test{Always=0,Hit=2,Block=4,Miss=5,Ground=13,Side=16,Range=17,Button=20,Otherwise=1,Armor=21,Counter=22,Punish=46,
           Gauge=24,Style=28,Resource=29,Grab=36,Connect=37,Spent=45,Pose=49,ShotCount=52,Touch=54,Direction=63};
 enum Offset{Restart=0,Continue=1,Stay=2,Flow=3};
 void link(Test test,int start,int end,int target,IDs args={},int offset=Restart,int frame=0,bool combo=false){
  if(start>=end||target<0||args.size()>5)throw std::runtime_error("invalid interval");
  if(!d.actionsByID.count(ActionRef(target,0))&&!d.actionsByID.count(ActionRef(target,a.styleID)))
   throw std::runtime_error(d.charName+" missing action "+std::to_string(target));
  BranchKey k{};
  k.startFrame=start;k.endFrame=end;k.type=test;
  int64_t v[5]={};std::copy(args.begin(),args.end(),v);
  k.param00=v[0];k.param01=v[1];k.param02=v[2];k.param03=v[3];k.param04=v[4];
  k.branchAction=target;k.branchFrame=frame;k.keepFrame=offset&Continue;
  k.keepPlace=offset&Stay;k.advanceCombo=combo;
  a.branchKeys.push_back(k);
 }
 void on(int frame,int to,int dest=0){link(Always,frame,frame+1,to,{},Restart,dest);}
 void land(int frame,int to,int offset=Restart,int next=0){
  link(Ground,frame,std::max(frame+1,a.actionFrameDuration),to,{},offset,next);
 }
 void release(int from,int until,int buttons,int to,int offset=Continue,int dest=0){
  link(Button,from,until,to,{0,buttons,0,1},offset,dest);
 }
 void have(int value,int to,int offset=Restart,int op=0,int slot=0){
  link(Resource,0,1,to,{0,slot,op,value},offset);
 }
 void effect(int when,int type,int effectID,int v1=0,int v2=0,int v3=0,int v4=0,int v5=0,int length=1){
  EventKey k{}; k.startFrame=when;k.endFrame=when+length;k.type=type;k.id=effectID;
  k.param01=v1;k.param02=v2;k.param03=v3;k.param04=v4;k.param05=v5;
  a.eventKeys.push_back(k);
 }
 void set(int at,int slot,int value){effect(at,7,60,0,slot,0,value);}
 void stock(int at,int delta,int limit=0,int length=1){effect(at,7,60,0,0,1,delta,limit,length);}
 void time(int frame,int kind){WorldKey k{}; k.startFrame=frame;k.endFrame=frame+1;k.type=kind;k.flags=kind==1?5:1;a.worldKeys.push_back(k);}
 void freeze(int until,int start=0){time(start,0);time(until,5);}
 void finish(int victim,int duration,int hit,int thaw=-1,int reset=1){
  if(!d.hitByID.count(hit)||!d.actionsByID.count(ActionRef(victim,0)))throw std::runtime_error("invalid hit outcome");
  // Only rectangles, simulated lock duration and damage, no cutscene.
  LockKey grab{},end{};
  grab.startFrame=0;grab.endFrame=1;grab.type=1;grab.param01=victim;grab.param03=thaw>=0;
  end.startFrame=duration;end.endFrame=duration+1;end.type=2;end.param02=hit;end.pHitEntry=&d.hitByID.at(hit)->common[0];
  a.lockKeys.push_back(grab);a.lockKeys.push_back(end);
  if(thaw>=0){time(0,1);time(thaw,5);effect(thaw,0,10,reset);}
 }
 void throws(){
  if(in({715,717})){
   if(id==715)link(Direction,0,1,717,{0,4,1});
   int dest=id==715?720:724;
   link(Grab,4,12,dest+2,{2});link(Grab,4,12,dest);
  }
  if(in({720,722,724,726})){
   int back=id>=724, punish=(id%4)==2;
   int index=d.charID-32;
   const int damage[3][2]={{96,101},{83,90},{197,201}};
   const int frames[3][2]={{81,81},{89,94},{95,75}};
   finish(back?725:721,frames[index][back],damage[index][back]+punish);
  }
 }
 void ingrid(){
  // LP / MP / HP and two-button variants. A tap and a held attack
  // use different projectile speeds and angles.
  if(in({904,905,906,912,913,914})){
   int i=id%8, cost=id>=912;
   int keys[2][3]={{16,32,64},{48,80,96}};
   release(0,i==2?15:17,keys[cost][i],id-(cost?3:4));
  }
  if(in({927,929,931,933,935,937}))link(Spent,0,70,id+1,{},Continue);
  if(id==946){link(Miss,52,53,947,{1},Flow);link(Touch,52,53,947,{248},Flow);}
  if(id==949){link(Miss,35,36,950,{4},Stay);link(Touch,35,36,950,{200},Stay);}
  switch(id){
   case 944:land(28,952);break;case 945:land(60,953);break;case 946:land(83,955);break;
   case 947:land(72,954);break;case 949:land(85,956);break;
   case 962:effect(19,0,3,-135);break;case 963:effect(19,0,5,-135);break;
   case 964:case 965:effect(19,0,5,-140,180);if(id==964)link(Side,24,50,965,{2},Continue);break;
  }
  // Solar stock, max four. Held charge resumes at the prior stock tier.
  if(id==969||id==1021||id==1081)for(int i=1;i<=4;i++)have(i,id+i*(id==1021?2:1));
  if(id>=969&&id<=973){
   if(id==971||id==972)have(4,973);
   if(id!=972)link(Button,22,23,id==973?980:id+6,{1,16,0,1},Stay,id==973?0:27+46*(id-969));
  }
  if(in({975,976,977})){
   for(int t:{46,92,138,186})stock(t,1,4);
   if(id==975)release(89,90,16,978,Restart);
   if(id!=977)release(135,136,16,979,Restart);
  }
  if(id==980){
   for(int frame:{23,69})effect(frame,2,36,4,3000);
   release(61,62,16,981,Restart);release(97,98,16,982,Restart);on(99,980,7);
  }
  if(in({978,979,981,982}))stock(8,1,4);
  if((id>=969&&id<=972)||(id>=1021&&id<=1030)||(id>=1081&&id<=1085))stock(46,1,4);
  if(in({973,1029,1030,1085}))effect(id==1030?45:46,2,36,4,3000);
  if(in({1021,1023,1025,1027,1029}))land(0,id+1,Continue);
  if(id>=1081&&id<=1085)land(40,1022+2*(id-1081),Continue);
  if(in({990,995,1002,1003,1004}))stock(1,-1);
  if(in({995,1003,1004}))stock(17,-1);
  if(in({991,996,1007,1010,1013,1042,1045,1056,1059,1062}))
   link(Spent,0,a.actionFrameDuration,id+1);
  if(in({1037,1051,1072,1074,1088,1091})){
   bool od=in({1051,1074,1091});
   if(od)have(1,id+1);
   have(2,id+(od?2:1),Restart,5);
  }
  if(in({1037,1038,1051,1052,1053,1072,1073,1074,1075,1076,1088,1089,1091,1092,1093}))stock(1,-1);
  if(in({1038,1052,1053,1073,1075,1076,1089,1092,1093}))stock(21,-1);
  if(in({1036,1037,1051,1073,1075,1089,1092}))land(0,1066,Stay,2);
  if(in({1071,1072,1074}))land(0,1067,Stay,2);
  if(in({1038,1052,1053,1076,1093}))land(0,1068,Stay,2);
  if(in({1087,1088,1091})){
   int limit=id==1087?52:57;link(Touch,47,limit,1066,{7},Stay,2);
   link(Touch,47,limit,1067,{248},Stay,2);land(47,1067,Stay,2);
  }
  if(in({1066,1067,1068}))release(id==1066?10:id==1067?12:7,a.actionFrameDuration,2,6,Restart);
  if(in({1101,1102})){
   int t=id==1101?5:0;
   link(Counter,t,20,id==1101?1104:1105,{0,id==1101?1:5});
   link(Counter,t,20,id+14,{0,2});
  }
  if(in({1104,1105})){
   int t=id==1104?11:5, end=id==1104?14:11;
   link(Connect,t,end,id==1104?1107:1112,{0,1});
  }
  if(in({1107,1109,1112,1113}))finish(in({1107,1112})?1108:1110,80,id>=1112?198:197);
  if(in({1115,1116}))effect(id==1115?18:15,2,36,2,id==1115?400:500);
  if(id>=1200&&id<=1203){
   freeze(60);
   if(id==1200){have(0,1202,Flow);have(1,1201,Flow);release(59,60,896,1201,Flow);stock(60,-1);}
   if(id<1202){
    release(29,30,896,1202,Flow);stock(30,-1);
    link(Connect,75,76,id==1200?1212:1208);
   }
   if(id<1203)link(Hit,109,110,1203,{4},Flow);
   else link(Connect,116,117,1205,{0,8});
  }
  if(id==1205)finish(1206,38,215);
  if(id==1208)finish(1209,36,217);
  if(id==1212){finish(1213,194,226);time(194,5);}
  if(in({1217,1218,1219,1222,1223,1224,1227,1228,1229})){
   int level=(id-1217)%5;
   freeze(level==2?131:156);
   if(!level){have(0,id+2,Flow);have(1,id+1,Flow);release(72,73,112,id+1,Flow);stock(76,-1);}
   if(level<2){stock(26,-1);release(25,26,112,id+2-level,Flow);}
  }
  if(id==1276||id==1277){
   // Horizontal homing followed by a speed cap for the moving field.
   auto drift=[&](int op,double limit){
    SteerKey k{};k.startFrame=2;k.endFrame=id==1276?260:310;
    k.operationType=op;k.fixValue=Fixed(limit);k.calcValueFrame=op==15?0:20;
    k.multiValueType=op==15?1:3;a.steerKeys.push_back(k);
   };
   if(id==1276)drift(15,10);
   double bound=id==1276?0:2.5;
   drift(10,bound);drift(9,-bound);
  }
  if(in({1287,1296})){freeze(79);link(Side,91,101,id+1,{2},Continue);link(Range,91,101,id+1,{10,30},Continue);}
  if(in({1287,1288,1296,1297}))link(Connect,96,101,id<1296?1292:1301);
  if(id==1292)finish(1293,491,247,490,3);
  if(id==1301)finish(1302,521,253,520);
  if(id==1310){freeze(74,5);link(Grab,74,76,1311);}
  if(id==1311){finish(1312,379,277);time(379,5);}
  if(id==1314)link(Touch,26,33,1315,{7},Flow);
  if(in({1319,1320})){link(Spent,0,50,1321);link(Touch,0,50,id==1319?1320:1319,{id==1319?128:127,3},Continue);}
 }
 void yasmine(){
  if(in({908,910,912}))link(Spent,0,60,id+1,{255},Continue);
  if(in({915,919,923})){link(Spent,0,27,id+1,{},Continue);link(Always,27,28,id+2,{},Continue);}
  if(in({916,917,920,921,924,925}))link(Spent,27,60,id+(id%4==0?2:1),{},Continue);
  // The one-use buff and the timed mode are distinct.
  if(in({930,934,938}))stock(id==930?15:21,1,1);
  if(in({947,953,956,962})){stock(id==962?14:1,-1);a.eventKeys.back().validStyle=1;}
  if(in({968,972,975,980,1045,1046})||(id==947&&a.styleID==1)){
   effect(id>=1045?0:1,2,50,1,-375);
   if(id==947||id>=1045)a.eventKeys.back().validStyle=2;
  }
  if(in({945,946,951,952,955}))link(Style,0,1,id<951?966:id<955?970:974,{1});
  if(in({945,951,960,966,970,978}))link(Pose,1,2,id+1,{1,0,0,1},Flow,2);
  if(in({929,933,937,947,953,956,968,972,975}))link(Hit,34,35,id+1);
  if(in({947,953,956,962,968,972,975,980}))link(Block,34,35,in({962,980})?950:in({947,968})?949:id+1);
  if(in({957,976}))link(Block,25,26,958,{},Flow);
  if(in({941,962,980}))link(Connect,12,33,id+1);
  if(in({942,963,981})){
   finish(id+1,id==981?168:57,id==981?177:147);
   if(id==942)stock(57,1,1);
  }
  if(id>=984&&id<=995){
   int i=(id-984)/3, phase=(id-984)%3;
   int start=i==3?5:i+4;
   if(!phase)link(Hit,start,start+4,id+1,{1},Flow);
   if(phase<2)link(Hit,start+10,start+11,id+2-phase,{2},Stay);
   land(phase==2?49:32+start,i==3&&phase!=2?997:996);
  }
  // Aerial follow-ups and cross-ups
  if(id>=999&&id<=1005){
   int tier=in({1000,1001})?2:in({1002,1003})?3:1;
   set(0,3,0);set(36-2*tier,3,tier);land(37,1039);
   if(in({1000,1002,1004}))link(Side,id==1002?22:20,id==1002?41:47,id+1,{2},Flow);
   if(id>=1004)effect(13,0,49,0,id==1004?524288:262144,-131072,0,0,34);
  }
  if(in({1007,1009,1011,1020,1021,1024,1025,1028,1029}))have(0,id<1020?id+1:id+2,Flow,4,3);
  if(in({1009,1010,1011,1012}))link(Side,0,1,1007+(id%2==0),{2});
  if(id>=1024&&id<=1031)link(Side,0,1,1020+(id-1024)%4,{2});
  if(in({1015,1016,1034,1035,1036,1037}))link(Side,0,1,id<1020?1014:1032+id%2,{2});
  if((id>=1007&&id<=1012)||(id>=1020&&id<=1031))land(in({1011,1012})?19:20,1040);
  if(in({1014,1015,1016})||(id>=1032&&id<=1037))land(20,1041);
  if(id==1041)link(Side,0,1,1042,{2});
  if(in({1041,1042}))release(13,57,2,6,Restart);
  if(in({1044,1045})){
   int t=id==1044?15:17;
   if(id==1045)release(0,9,896,1044,Flow);
   link(Side,t,t+4,1047,{2},Stay);
   link(Touch,t+5,t+6,1049,{248});
   if(id==1045){link(Block,37,38,1046,{},Flow);link(Hit,22,24,1050,{},Flow);}
   else{for(int f:{20,21})link(Hit,f,f+1,1050,{0,2},Stay,f+3);link(Block,35,36,1046,{},Stay,38);}
  }
  if(id==1047)link(Block,17,18,1046,{},Stay,38);
  if(id==1050){link(Touch,23,24,1048,{128});link(Block,42,43,1051,{},Flow);}
  if(id>=1054&&id<=1057){
   if(id!=1055)link(Hit,20,22,1055,{},Flow);
   if(id<1056){link(Touch,21,22,1056,{72},Flow);link(Touch,21,22,1057,{32},Flow);}
   link(Hit,24,25,1060);
  }
  if(id==1058)link(Hit,29,31,1059,{},Flow);
  if(id==1063)link(Hit,16,18,1064,{},Flow);
  if(id==1058||id==1059)link(Hit,38,39,1061,{},Stay);
  if(id==1063||id==1064)link(Hit,20,21,1065,{},Stay);
  if(in({1055,1059,1064}))stock(id==1055?20:id==1059?29:19,1,1,3);
  if(in({1060,1061,1065}))stock(id==1065?14:9,1,1);
  if(id==1200){freeze(58);link(Connect,64,67,1202);link(Hit,67,71,1201,{},Flow);}
  if(id==1201){freeze(58);stock(67,1,1,4);}
  if(id==1202){finish(1203,172,223);time(172,5);stock(137,1,1);}
  if(id==1210){freeze(119);stock(1,1,1);effect(118,2,26,0,1,1,1500);effect(118,2,50,0,1500,0,0,0,11);}
  if(id==1231||id==1232)set(0,1,id==1231);
  if(in({1214,1215,1219,1220})){
   freeze(in({1214,1219})?74:66);link(Connect,75,78,id<1219?1216:1221);
  }
  if(id==1216)finish(1217,503,241,503);
  if(id==1221)finish(1222,523,247,522);
 }
 void sensor(int channel,int rect,int start,int end,bool send,int amount){
  UniqueBoxKey k{};k.startFrame=start;k.endFrame=end;k.condition=0;k.checkMask=channel;
  k.uniquePitcher=send;k.applyOpToTarget=true;k.rects.push_back(d.rectsByIDs.at({6,rect}));
  if(amount){UniqueBoxOp op{};op.op=1;op.opParam0=1;op.opParam2=amount;k.ops.push_back(op);}
  a.uniqueBoxKeys.push_back(k);
 }
 void arjun(){
  if(id==902||id==907)link(Miss,id==902?32:27,id==902?33:28,id+1,{},Flow);
  if(id>=916&&id<=921){
   set(0,0,0);
   int start=id==916?18:id==917?22:id<920?27:21;
   int end=id==916?34:id==917?41:id<920?48:42;
   sensor(2,5,start,end,true,1);
   link(Block,start,end,938+(id==916?0:id==917?1:id<920?2:3));
   auto tier=[&](int from,int until,int dest){link(Resource,from,until,dest,{0,0,0,1});};
   if(id==916){tier(18,24,924);tier(24,25,925);tier(25,35,926);}
   if(id==917){tier(22,28,927);tier(28,42,928);}
   if(id>=918){
    tier(start,start+6,id<920?929:933);tier(start+6,end+1,id<920?930:934);
    if(id%2==0)link(Side,end-1,end,id+1,{2},Flow);
    else link(Side,end+27,end+28,7,{1});
   }
  }
  if(id>=938&&id<=941){sensor(2,6,0,4,true,1);link(Resource,0,5,id==938?926:id==939?928:id==940?929:933,{0,0,0,1});}
  if((id>=924&&id<=931)||(id>=933&&id<=935)){
   set(0,0,0);link(Hit,13,14,in({933,935})?935:931,{},Flow,0,true);
  }
  if(in({948,963}))set(0,0,0);
  if(in({949,964,965})){
   int end=id==949?42:id==964?79:80;
   for(int tier=1;tier<=3;tier++)sensor(1,1,0,end,false,tier);
   for(int i=1;i<=3;i++)link(Resource,0,end,id==949?956+i:971+2*i,{0,0,0,i});
   if(id==964)link(Spent,0,end,965,{},Continue);
  }
  if(in({951,952,953,967,968,969}))sensor(1,2,13,15,true,id-(id<960?950:966));
  if(in({957,958,959}))link(Spent,0,37,960);
  if(in({973,975,977})){link(Spent,0,37,id+1);link(Spent,0,1,960);}
  if(in({986,989,992,997,1000,1003})){
   int masks[]={128,256,512,384,640,768};
   int mask=masks[id<997?(id-986)/3:3+(id-997)/3];
   int limit=id<997?23:18;
   release(5,limit,mask,id+1,Flow);
   link(Button,limit,limit+1,id+2,{1,mask,0,1},Flow);
  }
  if(in({1010,1016})){
   sensor(2,8,9,361,false,1);
   link(Resource,9,361,1019,{0,0,0,1});link(ShotCount,9,361,1019,{773,5,1,34});on(360,1019);
  }
  if(id>=1030&&id<=1040){
   // Maintain stance while HK is held and support walking, counters and cross-ups.
   int ends[]={130,588,6,120,565,181,147,621,105,85,98};
   int end=ends[id-1030], start=id==1030?25:id==1040?35:0;
   if(id==1040){freeze(6);link(Touch,34,35,1041,{128});release(34,35,512,1041,Restart);}
   link(Counter,id==1030?2:start,end,1040,{0,1});
   if(in({1030,1031}))link(Counter,id==1030?26:0,end,1030,{0,2},Restart,25);
   if(id!=1032){
    release(start,end,512,1032,Restart);
    if(id!=1034)link(Side,id==1039?5:start,end,1039,{2});
   }
   if(in({1036,1037}))release(0,end,4,1038,Restart);
   if(in({1033,1034}))release(0,end,8,1035,Restart);
   if(in({1030,1035,1038,1039,1040}))on(end,1031);
   if(id==1033)link(Always,120,121,1034,{},Stay);
   if(id==1036)on(147,1037);
  }
  if(id==1043){link(Spent,0,38,1044);on(38,1044);}
  if(in({1054,1068})){
   int t=id==1054?7:25;
   link(Grab,t,t+3,id==1054?1062:1073,{2});link(Grab,t,t+3,id+1);link(Connect,t,t+3,id+1);
  }
  if(in({1055,1062,1069,1073})){
   LockKey lock{};lock.endFrame=1;lock.type=1;lock.param01=1056;a.lockKeys.push_back(lock);
   int to=id==1055?1057:id+1;
   link(Gauge,1,2,id==1055?1059:to+1,{1,3,0,6});on(1,to);
  }
  if(in({1057,1063,1070,1074}))finish(1058,202,181);
  if(in({1059,1064,1071,1075}))finish(1060,223,182);
  if(id==1200)freeze(54);
  if(in({1216,1217})){freeze(id==1216?59:61);link(Connect,67,71,1218);}
  if(id==1218){finish(1219,233,231);time(184,5);link(Always,441,442,1221,{},Stay);}
  if(id==1221)on(189,1221);
  if(in({1237,1238,1244,1245})){
   freeze(in({1237,1244})?56:63);link(Connect,68,71,id<1244?1239:1246);
  }
  if(id==1239)finish(1240,487,273,473);
  if(id==1246)link(Side,1,2,1247,{4},Flow);
  if(in({1246,1247}))finish(1248,545,285,505);
 }
#include "interaction26.inc"
#include "extended26.inc"
 void build(){
  for(auto &k:a.hitBoxKeys)if(!k.hasValidStyle)k.validStyle=0;
  if(a.common)return;if(id>=1400){extraActions();return;}
  interaction();
  if(id<600)return;
  throws();
  if(d.charID==32)ingrid();
  if(d.charID==33)yasmine();
  if(d.charID==34)arjun();
 }
};
