#include "android.cpp"
#include <iostream>
#include <fstream>
using namespace std;
int main(){
 basePath="./";
 string name,code;int button,level;
 while(cin>>name>>code>>button>>level){
  Simulation g;
  g.CreateGuy(name,55,Fixed(-45),Fixed(0),1,{1,1,1});
  g.CreateGuy("ingrid",55,Fixed(45),Fixed(0),-1,{1,1,1});
  auto a=g.simGuys[0],b=g.simGuys[1];
  if(name=="manon")a->getUniqueParam(0)=1;
  if(name=="kimberly")a->getUniqueParam(0)=2;
  if(name=="jamie")a->getUniqueParam(0)=4;
  if(level==4)a->setHealth(2000);
  int bits[]={0,6,2,10,4,0,8,5,1,9},prev=0;
  for(int t=0;t<140;t++){
   g.currentFrameEvents.clear();g.RunFrame();
   int w=a->reversalWindow(),p=0;
   if(w==-3&&code.size()>25)p=bits[code[0]-48];
   if(w>0&&(w&3)==1){
    int idx=(int)code.size()-1-(w>>2);
    if(idx>=0)p=bits[code[idx]-48];
    if(w==1)p|=button;
   }
   a->Input(addPressBits(p,prev));prev=p;
   b->Input(t==8?addPressBits(514,0):0);
   int old=a->getGauge(),drive=a->getFocus();
   g.AdvanceFrame();
   if(w==1||t==139){
    cout<<name<<" "<<code<<" "<<button<<" "<<level<<" "<<a->getCurrentAction()<<" "<<a->acceptedAttack()<<" "<<(old-a->getGauge())<<" "<<(drive-a->getFocus())<<" "<<t<<"\n";
    break;
   }
  }
 }
}

