#include "android.cpp"
#include <iostream>
#include <sstream>
#include <set>
#include <fstream>
#include <numeric>
using namespace std;
// Decimal directions then letters for LP MP HP LK MK HK. Each symbol
// is held for two frames; optional xN holds the preceding input.
int stick(char c){
 static int bits[]={0,6,2,10,4,0,8,5,1,9};
 return c>='0'&&c<='9'?bits[c-'0']:0;
}
vector<int> pattern(string sequence){
 vector<int> pad;
 int last=0;
 for(size_t i=0;i<sequence.size();){
  int p=0;
  if(isdigit(sequence[i]))p=stick(sequence[i++]);
  while(i<sequence.size()&&sequence[i]>='a'&&sequence[i]<='f')p|=16<<(sequence[i++]-'a');
  int n=2;
  if(i<sequence.size()&&sequence[i]=='x'){
   i++;n=0;
   while(i<sequence.size()&&isdigit(sequence[i]))n=n*10+sequence[i++]-'0';
  }
  if(i<sequence.size()&&sequence[i]=='.')i++;
  else if(i<sequence.size()&&!isdigit(sequence[i]))throw runtime_error("bad "+sequence);
  pad.insert(pad.end(),n,p);
 }
 return pad;
}
int main(){
 basePath="./";
 string line;
 while(getline(cin,line)){
  if(line.empty()||line[0]=='#')continue;
  istringstream s(line);
  string name,motion; int range=80,bonus=0,mode=0,frames=820;
  s>>name>>motion>>range>>bonus>>mode>>frames;
  vector<int> inputs=pattern("5x6."+motion);
  cout<<name.substr(0,2)<<" "<<motion<<"("<<range<<" "<<bonus<<") "<<flush;
  sim.reset(new Simulation);
  sim->CreateGuy(name,55,Fixed(-range/2),Fixed(0),1,{1,0,0});
  sim->CreateGuy("ryu",55,Fixed(range/2),Fixed(0),-1,{0,1,0});
  auto a=sim->simGuys[0],b=sim->simGuys[1];
  a->setGauge(30000);if(bonus<0)a->setHealth(1900);else a->getUniqueParam(0)=bonus;
  int prev=0,last=-1,peak=0,hits=0,resource=0,install=0,projectiles=0;set<int> types;
  for(int t=0;t<frames;++t){
   sim->currentFrameEvents.clear();
   sim->RunFrame();int held=t<inputs.size()?inputs[t]:0;
   a->Input(addPressBits(held,prev));prev=held;
   int q=mode==1?8:mode==2?10:mode==3&&t==18?16:0;
   b->Input(addPressBits(q,0)); ::count=0;sim->Render();
   if(last!=a->getCurrentAction()){
    last=a->getCurrentAction();
    if(last>=600||last==1&&t>10)cout<<last<<"/"<<t<<" "<<flush;
   }
   peak=max(peak,a->getPosY().i());resource=max(resource,a->getUniqueParam(0));
   install=max(install,a->getInstallFrames());hits=max(hits,b->getComboHits());
   for(auto &v:a->getMinions())types.insert(v->getCurrentAction());
   sim->AdvanceFrame();
  }
  cout<<"d"<<10000-b->getHealth()<<" h"<<hits<<" g"<<a->getGauge()/100<<" r"<<resource<<"/"<<a->getUniqueParam(0)<<" i"<<install<<"/"<<a->getInstallFrames()<<" p";
  for(int i:types)cout<<i<<",";
  if(!a->canAct()||!b->canAct())cout<<" BUSY "<<a->getCurrentAction()<<"+"<<a->getCurrentFrame()<<"/"<<b->getCurrentAction()<<"+"<<b->getCurrentFrame();
  cout<<endl;
 }
}

