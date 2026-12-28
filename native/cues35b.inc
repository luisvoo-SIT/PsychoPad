int main(){
 basePath="./";
 for(auto name:{"dictator"}){
 for(int variant=0;variant<5;variant++){
 Simulation g;
 g.CreateGuy(name,55,Fixed(-150),Fixed(0),1,{1,1,1});
 g.CreateGuy("ryu",55,Fixed(150),Fixed(0),-1,{1,1,1});
 auto a=g.simGuys[0],b=g.simGuys[1];bool mine=string(name)=="dictator";
 auto p=pattern(mine?(variant==0?"6x108.5x12.214ab":variant==1?"6x108.5x12.214c":"6x108.5x12.214b"):variant==0?"5x6.214d":variant==1?"5x6.214df":"5x6.214fx82");
 auto q=pattern("4x62.6a");
 int prev=0,tm=0;string old;
 cout<<name<<" "<<variant<<"\n";
 for(int i=0;i<510;i++){
  g.currentFrameEvents.clear();g.RunFrame();
  int x=i<p.size()?p[i]:0;
  if(mine&&variant==3&&i>=220&&i<220+q.size())x=q[i-220];
  a->Input(addPressBits(x,prev));prev=x;
  b->Input(variant==4&&i==255?addPressBits(64,0):0);
  string now;ostringstream detail;
  for(auto u:g.simGuys)for(auto m:u->getMinions()){
   now+=to_string(m->getCurrentAction())+" ";
   vector<HitBox> boxes;m->getHitBoxes(&boxes);
   detail<<m->getCurrentAction()<<"."<<m->getCurrentFrame()<<"("<<m->getPosX().f()<<","<<m->getPosY().f()<<") h"<<boxes.size()<<" ";
  }
  int t=b->getDebuffTimer();
  if(now!=old||t>tm||tm>0&&tm<4||t>0&&i%80==0||(!mine&&i%110==0))cout<<i<<" a"<<a->getCurrentAction()<<" t"<<t<<" b"<<b->getPosX().f()<<" "<<detail.str()<<"\n";
  old=now;tm=t;g.AdvanceFrame();
 }
 }
 }
}

