extern std::unordered_map<std::string,CharacterData*> mapCharDataLoader;
using Vec=vector<int64_t>;
enum Fields{ActionState,Coordinates,Boxes,Triggers,Combo,Meters,Mode,CategoryCount};
const char* fields[]={"action","x/y","box","cancel","combo","meters","mode"};
struct State {
 Vec v[CategoryCount];
 vector<HitBox> hit; vector<HurtBox> hurt,thr;vector<Box> push;vector<UniqueBox> sensor;
 void add(Box b){v[Boxes].insert(v[Boxes].end(),{b.x.data,b.y.data,b.w.data,b.h.data});}
 void measure(Simulation& game) {
  for(auto &it:v)it.clear();
  game.gatherEveryone();
  for(auto g:game.everyone){
    auto &a=v[ActionState],&p=v[Coordinates],&b=v[Boxes],&t=v[Triggers],&c=v[Combo],&m=v[Meters],&s=v[Mode];
    a.insert(a.end(),{g->getCurrentAction(),g->getCurrentFrame(),g->getDirection(),g->getStyle(),g->getPoseStatus(),g->canAct()});
    p.insert(p.end(),{g->getPosX().data,g->getPosY().data,g->getHitVelX().data,g->getHitAccelX().data});
    c.insert(c.end(),{g->getHealth(),g->getComboHits(),g->getComboDamage(),g->getHitStun(),g->getHitStop(),g->getJuggleCounter(),g->getLastDamageScale(),g->getWarudo(),g->getIsDown(),g->getLocked()});
    m.insert(m.end(),{g->getGauge(),g->getFocus(),g->getBurnout()});
    s.insert(s.end(),{g->getUniqueParam(0),g->getUniqueParam(1),g->getInstallFrames(),g->getProjHitCount()});
    t.push_back(g->getFrameTriggers().size());
    for(auto &r:g->getFrameTriggers()){t.push_back(r.actionID());t.push_back(r.styleID());}
    hit.clear();hurt.clear();push.clear();thr.clear();sensor.clear();
    g->getHitBoxes(&hit);g->getHurtBoxes(&hurt,&thr);g->getPushBoxes(&push);g->getUniqueBoxes(&sensor);
    b.push_back(hit.size());for(auto &h:hit){add(h.box);b.push_back(h.type);b.push_back(h.hitID);b.push_back(h.flags);}
    b.push_back(hurt.size());for(auto &h:hurt){add(h.box);b.push_back(h.flags);}
    b.push_back(thr.size());for(auto &h:thr){add(h.box);b.push_back(h.flags);}
    b.push_back(push.size());for(auto &h:push)add(h);
    b.push_back(sensor.size());for(auto &h:sensor){add(h.box);b.push_back(h.checkMask);b.push_back(h.uniquePitcher);b.push_back(h.holderIsTarget);}
  }
 }
};
struct Side{
 unordered_map<string,CharacterData*> cache;
 unique_ptr<Simulation> game;
 Guy *a,*b;
 int prev,prevb;
 State state;
 void init(string dir,string name,string dummy,int range,int stock,int wall,int reverse){
  basePath=dir+"/";mapCharDataLoader=cache;
  game.reset(new Simulation);prev=prevb=0;
  int dirn=reverse?-1:1;int x=wall?765-wall:range/2;
  game->CreateGuy(name,55,Fixed((x-range)*dirn),Fixed(0),dirn,{1,0,0});
  game->CreateGuy(dummy,55,Fixed(x*dirn),Fixed(0),-dirn,{0,1,0});
  a=game->simGuys[0];b=game->simGuys[1];
  for(Guy *g:{a,b}){g->setGauge(30000);g->setRecordFrameTriggers(true,true);}
  if(stock<0)a->setHealth(1900);else a->getUniqueParam(0)=stock;
  cache=mapCharDataLoader;
 }
 void tick(int pad,int other,int guard){
  game->currentFrameEvents.clear();game->RunFrame();
  if(guard)other=(b->getDirection()==1?BACK:FORWARD)|(guard==2?DOWN:0);
  a->Input(addPressBits(pad,prev));prev=pad;b->Input(addPressBits(other,prevb));prevb=other;
  state.measure(*game);
 }
};
int mirror(int pad){return (pad&~12)|((pad&4)<<1)|((pad&8)>>1);}
int main(int argc,char**argv){
 if(argc<3)return 2;
 Side site,app;
 long long totals[CategoryCount]={},total=0;int n=0,bad=0;
 string line;set<int> moves[3];
 while(getline(cin,line)){
  if(line.empty()||line[0]=='#')continue;
  string name,motion,enemy="5",dummy="ryu"; int range=80,stock=0,frames=160,wall=0,reverse=0,counter=0;
  istringstream input(line);input>>name>>motion>>range>>stock>>enemy>>frames>>wall>>reverse>>counter>>dummy;
  forceCounter=counter==1;forcePunishCounter=counter==2;
  int move=0,air=0,install=0;input>>move>>air>>install;
  int guard=enemy=="B"?1:enemy=="L"?2:0;
  auto codes=pattern("5x6."+motion),other=pattern("5x6."+(guard?string("5"):enemy));
  site.init(argv[1],name,dummy,range,stock,wall,reverse);app.init(argv[2],name,dummy,range,stock,wall,reverse);
  int seen=0;ostringstream diff;int active=0,combo=0,damage=0,first=0;
  const int idx=name=="ingrid"?0:name=="yasmine"?1:2;
  for(int i=0;i<frames;i++){
   int pad=i<codes.size()?codes[i]:0,q=i<other.size()?other[i]:0;
   if(i==6&&move){
    for(Side* team:{&site,&app}){
     if(air)team->a->setPos(team->a->getPosX(),Fixed(air));
     if(install)team->a->ChangeStyle(1);
     team->a->setAction(move,0);
     if(team->a->getCurrentAction()!=move)throw runtime_error(line);
    }
   }
   if(reverse){pad=mirror(pad);q=mirror(q);}
   site.tick(pad,q,guard);app.tick(pad,q,guard);
   int id=site.a->getCurrentAction();
   if(id>=600){active=id;moves[idx].insert(id);}
   for(auto g:site.a->getMinions())moves[idx].insert(g->getCurrentAction());
   combo=max(combo,site.b->getComboHits());damage=max(damage,site.b->getComboDamage());
   for(int j=0;j<CategoryCount;j++){
    auto &l=site.state.v[j],&r=app.state.v[j];
    if(l==r)continue;
    totals[j]++;
    if(!(seen&(1<<j))){
     int k=0;while(k<l.size()&&k<r.size()&&l[k]==r[k])k++;
     if(!seen){first=i;diff<<" "<<id<<"+"<<site.a->getCurrentFrame()<<"/"<<app.a->getCurrentAction()<<"+"<<app.a->getCurrentFrame()<<" vs "<<site.b->getCurrentAction()<<"+"<<site.b->getCurrentFrame();}
     diff<<" "<<fields[j]<<"@"<<i<<"#"<<k<<"="<<(k<l.size()?l[k]:-999)<<"|"<<(k<r.size()?r[k]:-999);
     seen|=1<<j;
    }
   }
   if(argc>3&&i>=atoi(argv[3])){
    cout<<i;
    for(auto g:{site.a,app.a,site.b,app.b})cout<<" "<<g->getCurrentAction()<<"+"<<g->getCurrentFrame()<<":"<<g->getPosX().f()<<","<<g->getPosY().f()<<"/"<<g->getHealth()<<"."<<g->getUniqueParam(0)<<"."<<g->getHitStun()<<"."<<g->getHitStop()<<"."<<g->getWarudo();
    cout<<endl;
   }
   site.game->AdvanceFrame();app.game->AdvanceFrame();total++;
  }
  n++;bad+=!!seen;
  cout<<(seen?"DIFF ":"PASS ")<<line<<" : "<<active<<" "<<combo<<" "<<damage<<diff.str()<<"\n";
  if(n%100==0)cout.flush();
 }
 cout<<"total "<<n<<" divergent "<<bad<<" frames "<<total;
 for(int j=0;j<CategoryCount;j++)cout<<" "<<fields[j]<<"="<<totals[j];
 cout<<endl;
 for(auto &st:moves){cout<<"actions "<<st.size();for(auto id:st)cout<<" "<<id;cout<<endl;}
}
