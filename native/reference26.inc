// Test-only export of numeric frame fingerprints for the installed APK.
// Inputs address the same 60 Hz interface as Stage.frame.
int main(){
 basePath="site/";
 ofstream stream("frames26",ios::binary);
 auto put=[&](uint32_t x){stream.write((char*)&x,sizeof(x));};
 string name,motion;
 int walk,mode,modifier,length;
 while(cin>>name>>motion>>walk>>mode>>modifier>>length){
  auto seq=pattern("6x"+to_string(walk)+".5x12."+motion);
  sim.reset(new Simulation);previous=0;
  sim->CreateGuy(name,55,Fixed(-150),Fixed(0),1,{.58f,.49f,1.f});
  sim->CreateGuy("ryu",55,Fixed(150),Fixed(0),-1,{.17f,.86f,.71f});
  auto player=sim->simGuys[0];player->setGauge(30000);player->setFocus(60000,true);
  if(modifier==6)player->setHealth(player->getCharData()->vitality/5);
  if(modifier==8)player->getUniqueParam(0)=name=="ingrid"?4:1;
  if(modifier==9)player->getUniqueParam(0)=0;
  put(player->getCharData()->charID);put(modifier);put(length);
  for(int t=0;t<length;t++){
   int held=t<seq.size()?seq[t]:0;int m=t<walk+8?0:mode;
   sim->currentFrameEvents.clear();sim->RunFrame();
   auto a=sim->simGuys[0],b=sim->simGuys[1];
   a->Input(addPressBits(held,previous));previous=held;
   int away=b->getDirection()==1?BACK:FORWARD;
   b->Input(m==1?away:m==2?away|DOWN:m==3?DOWN:m==4?UP:0);
   ::count=0;
   for(auto g:{a,b}){
    for(float f:{g->getPosX().f(),g->getPosY().f(),float(g->getHealth()),float(g->getGauge()),float(g->getFocus()),float(g->getComboHits()),float(g->getComboDamage()),float(g->getCurrentFrame()),float(g->getCurrentAction())})out[::count++]=f;
   }
   sim->Render();
   uint64_t hash=::count;
   for(int j=0;j<::count;j++){
    uint32_t bits;
    memcpy(&bits,&out[j],4);
    hash=(hash^bits)*1099511628211ull;
   }
   put(held|(m<<16));put(hash);put(hash>>32);
   sim->AdvanceFrame();
  }
  sim.reset();
 }
 put(0);return 0;
}
