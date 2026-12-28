#include "chara.hpp"
#include <fstream>
#include <cstdio>
#include <iostream>
#include "training.hpp"
const char* charVersions[]={"55"};
const int charVersionCount=1;
std::string basePath="unused/";
int getCharIDFromName(const char *name){
 if(!strcmp(name,"ingrid"))return 32;
 if(!strcmp(name,"yasmine"))return 33;
 if(!strcmp(name,"arjun"))return 34;
 return -1;
}
nlohmann::json parse_json_file(const std::string &name){
 std::ifstream in(name); if(!in)throw std::runtime_error(name);
 nlohmann::json obj;in>>obj;return obj;
}
std::string to_string_leading_zeroes(unsigned int n,unsigned int w){
 auto s=std::to_string(n);if(w>s.size())s.insert(0,w-s.size(),'0');return s;
}
void log(std::string){}
int main(int argc,char **argv){
 try{
 if(argc!=2)return 2;
 std::string who=argv[1];
 CharacterData *base=loadCookedCharacter("shared.bin",55);
 CharacterData *p=loadCharacter(who,55);
 if(!base||!p||p->charID<0||p->vitality<=0||p->actions.empty())return 3;
 if(who=="yasmine"){auto &s=p->styles.at(1);s.hasStartAction=s.hasExitAction=true;s.startActionID=1231;s.exitActionID=1232;s.startActionStyle=1;s.exitActionStyle=1;} int n=0,attacks=0,rects=0,shots=0;
 for(auto &a:p->actions){
   // The existing lab switches between paired high/low guard actions on
   // directional input. Apply that shared rule to the measured guard boxes.
   if(!a.common && a.styleID==0){
     switch(a.actionID){
       case 157:case 158:case 164:case 165:case 171:case 172:case 178:case 179:{
         auto it=base->actionsByID.find(ActionRef(a.actionID,0));
         if(it!=base->actionsByID.end())for(const auto &b:it->second->branchKeys){
           if(b.type==20 && std::abs(b.branchAction-a.actionID)==14 &&
              p->actionsByID.count(ActionRef(b.branchAction,0)))a.branchKeys.push_back(b);
         }
         break;
       }
     }
   }
   // Shared system actions, e.g. getting up from knockdown, use the existing project's state logic.
   // Only these existing shared actions are used. Character-specific branches are excluded.
   for(const auto& shared:base->actions){
    if(!a.common||!shared.common||a.actionID!=shared.actionID||a.styleID!=shared.styleID) continue;
    a.branchKeys=shared.branchKeys;a.eventKeys=shared.eventKeys;
    a.switchKeys=shared.switchKeys;a.worldKeys=shared.worldKeys;
    a.placeKeys=shared.placeKeys;a.steerKeys=shared.steerKeys;
    ++n;break;
   }
   if(!a.common&&a.actionID>=600&&a.actionID<660&&!a.hitBoxKeys.empty())++attacks;
   rects+=a.hitBoxKeys.size();
   shots+=a.shotKeys.size();
   TrainingRules{*p,a,a.actionID}.build();a.name.clear();
 }
 p->vecMoveList.clear();
 if(n==0||attacks<12||p->hits.empty()||p->rects.empty())return 4;
 bool ok=cookCharacter(p,who+"55.bin");
 std::cout<<who<<" vitality "<<p->vitality<<" common "<<n<<" actions "<<p->actions.size()<<" attacks in 600-659 "<<attacks<<" hit windows "<<rects<<" shots "<<shots<<std::endl;
 return ok?0:5;
 }catch(const std::exception &e){std::cerr<<e.what()<<std::endl;return 6;}
}

