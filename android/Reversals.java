package app.psychopad.training;

import android.content.SharedPreferences;

final class Reversals {
 static final String[] NAME={"Wakeup","After block","After hit"};
 static final int MAX_DELAY=120;
 final DummyTape tape;
 final int[] masks=new int[3],delay=new int[3];
 int releaseTick=-2;
 int enabled,trigger=-1,slot=-1,index,wait,notice;
 String label="";
 Reversals(DummyTape t){
  presets=Presets.load(Roster.key[t.stage.picks[1]]);
  tape=t;buffer=t.prefs.getBoolean("buffer",true);
  int filled=0;
  for(int i=0;i<DummyTape.SLOTS;i++)if(t.length(i)>0)filled|=1<<i;
  enabled=t.prefs.getInt("responses",0)&7;
  for(int i=0;i<3;i++){
   chosen[i]=t.prefs.getInt("preset55_"+i,0)&((1<<presets.length)-1);
   masks[i]=t.prefs.getInt("slots"+i,0)&filled;
   delay[i]=Math.max(0,Math.min(MAX_DELAY,t.prefs.getInt("delay"+i,0)));
   if(count(i)==0)enabled&=~(1<<i);
  }
 }
 void clear(){
  preset=armed=previousLead=-1;prefixSize=button=confirmed=0;
  releaseTick=-2;trigger=slot=-1;index=wait=notice=0;label="";
 }
 void save(){
  clear();
  SharedPreferences.Editor e=tape.prefs.edit();
  for(int i=0;i<3;i++){
   if(count(i)==0)enabled&=~(1<<i);
   e.putInt("preset55_"+i,chosen[i]).putInt("slots"+i,masks[i]).putInt("delay"+i,delay[i]);
  }
  e.putBoolean("buffer",buffer).putInt("responses",enabled).apply();
 }
 void remove(int s){
  for(int i=0;i<3;i++)masks[i]&=~(1<<s);
  save();
 }
 void toggle(int i,int s){
  if(tape.length(s)==0)return;
  masks[i]^=1<<s;
  if((masks[i]&(1<<s))!=0)enabled|=1<<i;
  save();
 }
 boolean buffer,charging;
 final int[] prefix=new int[DummyTape.MAX];
 int armed=-1,previousLead=-1,prefixSize,button,confirmed;
 final Presets[] presets;
 final int[] chosen=new int[3];
 int preset=-1;
 int count(int k){return Integer.bitCount(masks[k])+Integer.bitCount(chosen[k]);}
 void togglePreset(int k,int i){
  chosen[k]^=1<<i;
  if((chosen[k]&(1<<i))!=0)enabled|=1<<k;
  save();
 }
 boolean on(int i){return (enabled&(1<<i))!=0;}
 String summary(int k){
  if(!on(k))return "Off";
  String name=count(k)>1?"Random "+count(k):chosen[k]!=0?presets[Integer.numberOfTrailingZeros(chosen[k])].title:
   "Slot "+(Integer.numberOfTrailingZeros(masks[k])+1);
  return name+" / "+delay[k]+"f";
 }
 int[] clip(){return preset<0?tape.clips[slot]:presets[preset].pad;}
 int replay(int i){
  if(preset<0)return tape.replayPad(slot,i);
  Presets p=presets[preset];
  int value=DummyTape.DIRECT|DummyTape.REPLAY|p.pad[i];
  if(i==0)value|=DummyTape.FIRST;
  if(i==p.pad.length-1)value|=p.kind<<20;
  return value;
 }
 void prepare(int k,int available){
  int pick=tape.rng.nextInt(count(k));
  int n=Integer.bitCount(masks[k]);
  boolean builtIn=pick>=n;
  if(builtIn)pick-=n;
  int bits=builtIn?chosen[k]:masks[k];
  while(pick-->0)bits&=bits-1;
  if(builtIn)preset=Integer.numberOfTrailingZeros(bits);
  else slot=Integer.numberOfTrailingZeros(bits);
  armed=k;
  plan(available);
 }

 void plan(int available){
  prefixSize=button=0;
  int[] clip=clip();
  if(!buffer)return;
  int end=0;
  if(preset>=0)end=clip.length-1;else while(end<clip.length&&(clip[end]&1008)==0)end++;
  // Pure movement recordings still start on recovery. For motions, preserve
  // direction changes and trim redundant holds only if the window is short.
  if(end==0||end==clip.length)return;
  int excess=Math.max(0,end-available);
  for(int i=0;i<end;i++){
   if(excess>0&&i>0&&clip[i]==clip[i-1]){excess--;continue;}
   prefix[prefixSize++]=i;
  }
  if(prefixSize>available){prefixSize=0;return;}
  button=end;
 }
 int beforeButton(int remaining,int idle){
  if(remaining>prefixSize)return idle;
  int offset=prefixSize-remaining;
  int pad=replay(prefix[offset]);
  if(offset==0)pad|=DummyTape.FIRST|(preset<0&&tape.left[slot]?DummyTape.LEFT:0);
  return pad;
 }
 // The native clock counts actual input ticks through hitstop, stun and
 // wakeup. Zero is the tick consumed by the first actionable frame.
 int input(int signal){
  int idle=tape.stage.mode;
  if(notice>0)notice--;
  // During an airborne knockdown the final wakeup tick is not yet known.
  // Begin long directional holds here so charge accrues on real input ticks.
  if(signal==-3&&buffer&&on(0)){
   if(armed!=0||previousLead!=-3){
    clear();prepare(0,DummyTape.MAX);previousLead=-3;
    int[] clip=clip();
    charging=button>=24&&(clip[0]&15)!=0;
    for(int j=1;charging&&j<24;j++)charging=clip[j]==clip[0];
   }
   return charging?replay(0):idle;
  }
  if(signal==-3)signal=-1;
  if(signal==-1){
   if(armed>=0||trigger>=0||notice>0)clear();
   return idle;
  }
  if(signal>0){
   int k=(signal&3)-1,lead=signal>>>2;
   if(k==0&&armed==0&&previousLead==-3)plan(lead+delay[k]);
   else if(armed!=k||lead>previousLead){
    clear();
    if(!on(k)||count(k)==0)return idle;
    prepare(k,lead+delay[k]);
   }
   previousLead=lead;
   if(lead>0)return beforeButton(lead+delay[k],idle);
   trigger=k;armed=-1;wait=delay[k];releaseTick=tape.stage.sim;
  }
  if(trigger<0)return idle;
  if(wait>0){
   if(signal==-2)return idle<=3?idle:0;
   return beforeButton(wait--,idle<=3?idle:0);
  }
  if(index==0){
   index=button;
   label=NAME[trigger]+"   /   Playback +"+delay[trigger]+"f";
   notice=32;
  }
  int pad=replay(index);
  if(++index==clip().length)trigger=-1;
  return pad;
 }
 void confirm(int attack){
  if(preset>=0&&index>0&&releaseTick==tape.stage.sim&&attack==0){label="Unavailable   /   "+presets[preset].title;notice=52;}
  if(attack==0||releaseTick!=tape.stage.sim||index==0)return;
  if(attack==1&&button>0)return; // A normal may be a failed special.
  confirmed=attack;notice=58;
  label=attack==4?"REVERSAL   /   OD":attack==3?"REVERSAL   /   SUPER":attack==2?"REVERSAL   /   SPECIAL":"REVERSAL   /   NORMAL";
 }
}
