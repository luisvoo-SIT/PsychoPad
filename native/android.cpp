#include <jni.h>
#include <memory>
#include "simulation.hpp"
#include "guy.hpp"
#include "render.hpp"
#include "input.hpp"
EGameMode gameMode=Training;
bool forceCounter=false,forcePunishCounter=false,thickboxes=false,renderPositionAnchors=false,resetpos=false;
float startPos1=-150,startPos2=150;
const char* charVersions[]={"55"};
const int charVersionCount=1;
std::string basePath;
void log(std::string) {}

static const char* roster[]={"aki","akuma","alex","arjun","blanka","viper","cammy","chunli","deejay","dhalsim","honda","ed","elena","guile","ingrid","jamie","jp","juri","ken","kimberly","lily","luke","dictator","mai","manon","marisa","rashid","ryu","sagat","terry","yasmine","zangief"};
static const int ids[]={13,22,31,34,15,30,9,4,11,8,20,19,29,18,32,21,7,16,10,3,12,2,26,28,5,17,14,1,25,27,33,6};
constexpr int total=sizeof(ids)/sizeof(*ids);
const char *getCharNameFromID(int id){for(int i=0;i<total;i++)if(ids[i]==id)return roster[i];return "";}
int getCharIDFromName(const char *name){for(int i=0;i<total;i++)if(!strcmp(name,roster[i]))return ids[i];return -1;}
int addPressBits(int now,int prev){return now|((now&~prev&1008)<<6);}
static std::unique_ptr<Simulation> sim,snapshot;
// Preserve the 18-value state and 7-value box records. Stage reads a
// sidecar after that payload, with one owner tag for each rendered box.
static float out[4896];
static uint8_t hurtOwners[584];
static int count;
static int previous,savedInput;
static bool mirrorClip=false;
void drawHitBox(Box box,float,float,color col,bool,bool,bool,float,int owner){
 if(count<18||count+7>4096)return;
 hurtOwners[(count-18)/7]=owner;
 for(float f:{box.x.f(),box.y.f(),box.w.f(),box.h.f(),col.r,col.g,col.b})out[count++]=f;
}
void drawBox(float,float,float,float,float,float,float,float,float,float,bool){}
void drawHitMarker(float,float,float,int,int,int,float,float,int){}
void addHitMarker(HitMarker){}
#define JNI(name) extern "C" JNIEXPORT jint JNICALL Java_app_psychopad_training_Stage_##name
JNI(open)(JNIEnv* e,jclass,jstring path,jint left,jint right){
 if(left<0||left>=total||right<0||right>=total)return 0;
 const char* str=e->GetStringUTFChars(path,nullptr);basePath=std::string(str)+"/";e->ReleaseStringUTFChars(path,str);
 try{
 snapshot.reset();sim.reset(new Simulation);previous=0;
 sim->CreateGuy(roster[left],55,Fixed(-150),Fixed(0),1,{.58f,.49f,1.f});
 sim->CreateGuy(roster[right],55,Fixed(150),Fixed(0),-1,{.17f,.86f,.71f});
 if(ids[right]==5)sim->simGuys[1]->getUniqueParam(0)=1;
 return 1;
 }catch(...){sim.reset();return 0;}
}
JNI(command)(JNIEnv*,jclass,jint code){
 if(!sim)return 0;
 if(code>=5){
  if(sim->simGuys.size()!=2)return 0;
  auto p=sim->simGuys[0];auto d=p->getCharData();
  if(code>=24&&code<=28){
   auto b=sim->simGuys[1];auto info=b->getCharData();
   if(code==24||code==25){
    b->setGauge(info->gauge);b->setFocus(60000,true);
    b->setHealth(code==25?info->vitality/5:info->vitality);
   }else if(code==26)b->setGauge(0);
   else if(info->charID==21||info->charID==getCharIDFromName("kimberly")||info->charID==5)
    b->getUniqueParam(0)=code==27?(info->charID==21?4:info->charID==getCharIDFromName("kimberly")?2:5):(info->charID==5?1:0);
   return 1;
  }
  if(code==29)return sim->simGuys[1]->getUniqueParam(0);
  if(code==5||code==6){
   p->setGauge(d->gauge);p->setFocus(60000,true);
   p->setHealth(code==6?d->vitality/5:d->vitality);return 1;
  }
  if(code==7){p->setGauge(0);return 1;}
  if(code==8||code==9){
   if(d->charID!=32&&d->charID!=33)return 0;
   p->getUniqueParam(0)=code==8?(d->charID==32?4:1):0;return 1;
  }
  if(code==10)return p->getUniqueParam(0);
  if(code==11)return p->getInstallFrames();
  if(code==12)return p->getStyle();
  if(code==13)return p->getMinions().size();
  if(code==14)return p->canAct()&&sim->simGuys[1]->canAct();
  if(code==15)return p->getGauge();
  if(code==16)return p->getHealth();
  if(code==17)return p->getFocus();
  if(code>=18&&code<=21){
   const bool refill=code>=20;
   auto g=sim->simGuys[code&1];
   g->setFocus(refill?60000:0,refill);
   return g->getFocus();
  }
  if(code==22)return int(p->getBurnout())|(int(sim->simGuys[1]->getBurnout())<<1);
  if(code==23)return sim->simGuys[1]->getFocus();
  return 0;
 }
 if(code==1){snapshot.reset(new Simulation);sim->gatherEveryone();snapshot->Clone(sim.get());savedInput=previous;}
 if(code==2){if(!snapshot)return 0;sim->Clone(snapshot.get());previous=savedInput;}
 if(code==3)sim->simGuys[0]->setGauge(sim->simGuys[0]->getGauge()+10000);
 if(code==4){sim.reset();snapshot.reset();}
 return 1;
}
static void enforceSinglePillar(Simulation *sim) {
  // Keep one set pillar per Arjun. Setup objects can coexist until placement.
  for(auto owner:sim->simGuys) {
   if(owner->getCharData()->charID!=34)continue;
   Guy *keep=nullptr;
   for(auto m:owner->getMinions()) {
    int id=m->getCurrentAction();
    if(!m->isMarkedForRemoval() && (id==1010||id==1016) &&
       (!keep || m->getUniqueID()>keep->getUniqueID()))keep=m;
   }
   if(keep)for(auto m:owner->getMinions()) {
    int id=m->getCurrentAction();
    if(m!=keep && (id==1010||id==1016))m->removePillar();
   }
  }
}
static jint tick(JNIEnv* e,jint held,jint edge,jint mode,jfloatArray buffer,jobject reversals){
 if(!sim)return -1;
 try{
  int oldHits[]={sim->simGuys[0]->getComboHits(),sim->simGuys[1]->getComboHits()};
  sim->currentFrameEvents.clear();
  sim->RunFrame();
  enforceSinglePillar(sim.get());
  auto a=sim->simGuys[0],b=sim->simGuys[1];
  int pad=addPressBits(held,previous)|((edge&1008)<<6);
  a->Input(pad);previous=held;
  int window=0;
  if(reversals){
   static jmethodID input=e->GetMethodID(e->GetObjectClass(reversals),"input","(I)I");
   if(!input)return -1;
   window=b->reversalWindow();
   mode=e->CallIntMethod(reversals,input,window);
   if(e->ExceptionCheck())return -1;
  }
  int guard=b->getDirection()==1?BACK:FORWARD;
  // Direct input carries the held mask and the actual press edges.
  // Determine reflection once per playback, retaining recorded side switches.
  int dummyPad;
  if(mode&0x10000){
   dummyPad=mode&0xffff;
   if(mode&0x20000)mirrorClip=((mode&0x40000)!=0)!=(b->getDirection()<0);
   if((mode&0x80000)&&mirrorClip){
    dummyPad=(dummyPad&~12)|((dummyPad&4)<<1)|((dummyPad&8)>>1);
   }
  }else dummyPad=mode==1?guard:mode==2?(guard|DOWN):mode==3?DOWN:mode==4?UP:mode==5?addPressBits(288|guard,b->getCurrentInput()):mode==6&&sim->frameCounter%60==0?addPressBits(16,0):0;
  b->Input(dummyPad);
  count=0;
  for(auto g:{a,b}){
   for(float f:{g->getPosX().f(),g->getPosY().f(),float(g->getHealth()),float(g->getGauge()),float(g->getFocus()),float(g->getComboHits()),float(g->getComboDamage()),float(g->getCurrentFrame()),float(g->getCurrentAction())})out[count++]=f;
  }
  sim->Render();
  int end=count;
  out[end++]=Fixed(wallDistance).f();
  out[end++]=a->getPosX(true).f();
  out[end++]=b->getPosX(true).f();
  out[end++]=int(a->getBurnout())|(int(b->getBurnout())<<1);
  for(int i=0;i<2;i++){
   auto g=sim->simGuys[i];
   int cue=0;
   for(const auto &event:sim->currentFrameEvents){
    if(event.type==FrameEvent::Hit && event.hitEventData.targetID==g->getUniqueID())
      cue=event.hitEventData.contactCue;
   }
   // Direct damage during a throw/super may have no intersection marker.
   if(!cue && g->getComboHits()>oldHits[i] && g->getComboDamage()>0)cue=3;
   out[end++]=cue;
  }
  for(int i=0;i<(count-18)/7;i++)out[end++]=hurtOwners[i];
  // Drive can carry into a normal. Emit a signed direction only while
  // the current move has its own active rush window.
  for(auto g:{a,b}){
   int dir=0;
   auto action=g->getCurrentActionPtr();
   if(action && g->getIsDrive()){
    int f=g->getCurrentFrame();
    for(const auto &k:action->switchKeys)
     if((k.systemFlag&0x08000000)&&f>=k.startFrame&&f<k.endFrame&&
        (!k.validStyle||(k.validStyle&(1<<g->getStyle())))){dir=g->getDirection();break;}
   }
   out[end++]=dir;
  }
  for(auto g:{a,b}){
   auto m=g->getCurrentActionPtr();
   int flags=g->meterBits();
   std::vector<HitBox> boxes;g->getHitBoxes(&boxes);
   for(auto &h:boxes)if(h.type==hit||h.type==projectile||h.type==grab||h.type==domain||h.type==direct_damage)flags|=256;
   for(auto p:g->getMinions()){boxes.clear();p->getHitBoxes(&boxes);for(auto &h:boxes)if(h.type==hit||h.type==projectile)flags|=512;}
   if(m)for(auto &k:m->hurtBoxKeys)if(k.isArmor&&g->getCurrentFrame()>=k.startFrame&&g->getCurrentFrame()<k.endFrame)flags|=1024;
   out[end++]=flags;out[end++]=g->getDirection();out[end++]=g->getHitStun();
   out[end++]=m?m->activeFrame:-1;out[end++]=m?m->recoveryStartFrame:-1;out[end++]=m?m->recoveryEndFrame:-1;
  }
  // Screen directions and held buttons as submitted, without trigger metadata.
  out[end++]=pad&1023;out[end++]=dummyPad&1023;
  // Snapshot world cues with the boxes, before advancing or deleting projectiles.
  const int resultIndex=end++,cueIndex=end++;
  out[cueIndex]=0;
  auto cue=[&](int kind,int side,float x,float y,int frame,int length){
   if(end+6>int(sizeof(out)/sizeof(*out)))return;
   out[cueIndex]++;
   out[end++]=kind;out[end++]=side;out[end++]=x;out[end++]=y;
   out[end++]=frame;out[end++]=length;
  };
  for(int side=0;side<2;side++){
   auto owner=side?b:a, target=side?a:b;
   int character=owner->getCharData()->charID;
   if(character==34){
    for(auto m:owner->getMinions()){
     if(m->isMarkedForRemoval())continue;
     int id=m->getCurrentAction(),frame=m->getCurrentFrame();
     bool forming=id==1008||id==1009||id==1014||id==1015;
     if(!forming&&id!=1010&&id!=1016)continue;
     auto action=m->getCurrentActionPtr();
     if(!action)continue;
     int length=action->actionFrameDuration-1;
     // The final setup tick also creates the persistent pillar.
     if(forming&&frame>=length)continue;
     float x=m->getPosX().f(), y=m->getPosY().f();
     m->getPillarAnchor(x,y);
     cue(forming?1:2,side,x,y,frame,length);
    }
   }else if(character==26){
    int timer=target->getDebuffTimer();
    bool planted=false;
    for(auto m:owner->getMinions()){
     int id=m->getCurrentAction();
     if(id==1094)planted=true;
     if(id==1096)cue(4,1-side,m->getPosX().f(),m->getPosY().f(),m->getCurrentFrame(),9);
    }
    if(planted&&timer>0)cue(3,1-side,target->getPosX().f(),target->getPosY().f(),timer,300);
   }
  }

  b->requestedClass=(mode>>20)&7;
  sim->AdvanceFrame();
  b->requestedClass=0;
  out[resultIndex]=(window>0&&window<=3)?b->acceptedAttack():0;
  int capacity=e->GetArrayLength(buffer);
  if(capacity<count)return -1;
  e->SetFloatArrayRegion(buffer,0,capacity>=end?end:count,out);return count;
 }catch(...){return -1;}
}
JNI(frame)(JNIEnv* e,jclass,jint held,jint edge,jint mode,jfloatArray buffer){
 return tick(e,held,edge,mode,buffer,nullptr);
}
JNI(reversalFrame)(JNIEnv* e,jclass,jint held,jint edge,jobject reversals,jfloatArray buffer){
 return tick(e,held,edge,0,buffer,reversals);
}
Simulation defaultSim;
std::vector<Guy*>&guys=defaultSim.simGuys;
nlohmann::json parse_json_file(const std::string &){throw std::runtime_error("Missing character file");}
std::string to_string_leading_zeroes(unsigned int n,unsigned int w){auto s=std::to_string(n);if(w>s.size())s.insert(0,w-s.size(),'0');return s;}




