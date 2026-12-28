package app.psychopad.training;

import android.content.SharedPreferences;
import android.util.Base64;
import java.util.Arrays;
import java.util.Random;

final class DummyTape {
 static final int SLOTS=8, MAX=1200, DIRECT=0x10000, FIRST=0x20000, LEFT=0x40000, REPLAY=0x80000;
 static final int[] GAPS={0,15,30,60,120};
 final Stage stage;
 final Reversals rev;
 final SharedPreferences prefs;
 final Random rng=new Random();
 final int[][] clips=new int[SLOTS][];
 final boolean[] left=new boolean[SLOTS];
 final int[] take=new int[MAX];
 int selected,pool,gap,slot,index,rest;
 boolean loop,recording,playing,random,fromLeft;
 String status="";
 DummyTape(Stage game,SharedPreferences store){
  stage=game;prefs=store;
  selected=store.getInt("slot",0);pool=store.getInt("pool",0);
  gap=store.getInt("gap",0);loop=store.getBoolean("loop",true);
  if(selected<0||selected>=SLOTS)selected=0;
  if(gap<0||gap>=GAPS.length)gap=0;
  for(int i=0;i<SLOTS;i++){
   String text=store.getString("take"+i,"");
   if(text.length()>0&&text.length()<4000){
    try{
     byte[] data=Base64.decode(text,Base64.NO_WRAP);
     if(data.length>=3&&data.length<=MAX*2+1&&data.length%2==1){
      left[i]=data[0]!=0;
      int[] clip=new int[data.length/2];
      for(int f=0;f<clip.length;f++)clip[f]=(data[1+2*f]&255)|((data[2+2*f]&255)<<8);
      clips[i]=clip;
     }
    }catch(IllegalArgumentException ignored){}
   }
   if(clips[i]==null)pool&=~(1<<i);
  }
  rev=new Reversals(this);
 }
 boolean busy(){return recording||playing;}
 int length(int i){return clips[i]==null?0:clips[i].length;}
 void options(){
  prefs.edit().putInt("slot",selected).putInt("pool",pool).putInt("gap",gap).putBoolean("loop",loop).apply();
 }
 void select(int i){selected=i;options();}
 void include(){
  if(length(selected)>0){pool^=1<<selected;options();}
 }
 void erase(){
  if(busy())return;
  rev.remove(selected);clips[selected]=null;pool&=~(1<<selected);
  prefs.edit().remove("take"+selected).putInt("pool",pool).apply();
 }
 void record(){
  if(busy())return;
  rev.clear();slot=selected;index=rest=0;recording=true;
  stage.paused=stage.one=false;stage.edge=0;
  status="REC "+(slot+1)+"   /   Waiting for input";
  changed();
 }
 void stop(boolean save){
  if(recording&&save&&index>0){
   if(clips[slot]==null)pool|=1<<slot;
   clips[slot]=Arrays.copyOf(take,index);left[slot]=fromLeft;
   byte[] data=new byte[index*2+1];data[0]=(byte)(fromLeft?1:0);
   for(int f=0;f<index;f++){data[1+2*f]=(byte)take[f];data[2+2*f]=(byte)(take[f]>>8);}
   prefs.edit().putString("take"+slot,Base64.encodeToString(data,Base64.NO_WRAP)).putInt("pool",pool).apply();
   stage.say("Saved slot "+(slot+1)+"   /   "+index+"f");
  }
  playing=recording=random=false;rest=index=0;status="";
  changed();
 }
 void changed(){
  if(stage.app.stage==stage)stage.app.tapeButton();
  stage.invalidate();
 }
 boolean play(boolean shuffle){
  if(busy())return false;
  if(shuffle?pool==0:length(selected)==0){
   stage.say(shuffle?"Include a recorded slot in Random first":"Record slot "+(selected+1)+" first");return false;
  }
  rev.clear();playing=true;random=shuffle;rest=0;
  stage.paused=stage.one=false;
  startClip();changed();return true;
 }
 void startClip(){
  slot=selected;
  if(random){
   int draw=rng.nextInt(Integer.bitCount(pool));
   for(int i=0;i<SLOTS;i++)if((pool&(1<<i))!=0&&draw--==0){slot=i;break;}
  }
  index=0;
  status=random?"Random playback":"Play "+(slot+1)+"   /   "+length(slot)+"f";
 }
 // Called exactly once per simulation tick. Button edges survive consecutive
 // taps sampled as the same held mask on back-to-back frames.
 int pad(int held,int edge){
  if(recording){
   if(index==0&&held==0)return DIRECT;
   int previous=index==0?0:take[index-1];
   take[index]=held|((((held&~previous)|edge)&1008)<<6);
   return DIRECT|take[index];
  }
  if(!playing)return stage.mode;
  if(rest>0)return DIRECT;
  return replayPad(slot,index);
 }
 int replayPad(int slot,int index){
  return DIRECT|REPLAY|(index==0?FIRST|(left[slot]?LEFT:0):0)|clips[slot][index];
 }
 void advance(int held){
  if(recording){
   if(index==0){
    if(held==0)return;
    fromLeft=stage.timebar.face[1]<0;
   }
   index++;
   if(index==MAX){stop(true);return;}
   status="REC "+(slot+1)+"   /   "+index+"f of "+MAX+"f";
  }else if(playing){
   if(rest>0){
    if(--rest==0)startClip();
   }else if(++index==length(slot)){
    if(!loop){stop(false);return;}
    rest=GAPS[gap];
    if(rest==0)startClip();
    else status="Repeat   /   "+rest+"f gap";
   }
  }
 }
}
