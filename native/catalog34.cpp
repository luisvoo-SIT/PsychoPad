#include "android.cpp"
#include <iostream>
using namespace std;
int main(){
 basePath="./";
 for(auto name:roster){
  auto d=loadCookedCharacter(string(name)+"55.bin",55);
  if(!d) return 1;
  for(auto &e:d->triggerGroupByID.at(0)->entries){
   auto t=e.pTrigger;
   if(!t||e.actionID<750)continue;
   auto act=d->actionsByID.find(ActionRef(e.actionID,0));
   auto c=t->pCommandClassic;
   cout<<name<<" "<<e.actionID<<" "<<(act==d->actionsByID.end()?"?":act->second->name)<<" "<<t->id<<" "<<t->flags<<" "<<t->focusCost<<" "<<t->gaugeCost<<" "<<t->validStyles<<" "<<t->okKeyFlags<<" "<<t->okCondFlags<<" "<<(c?c->id:-1)<<" "<<t->vitalRatio;
   cout<<" "<<t->useUniqueParam<<"/"<<t->condParamID<<"/"<<t->condParamOp<<"/"<<t->condParamValue<<" "<<t->stateCondition<<" "<<t->dcIncFlags<<" "<<t->dcExcFlags;if(c&&!c->variants.empty())for(auto &v:c->variants.front().inputs)cout<<" "<<v.okKeyFlags<<"/"<<v.okCondFlags<<"/"<<(v.pCharge?v.pCharge->chargeFrames:v.rotatePointsNeeded);
   cout<<"\n";
  }
 }
}

