package app.psychopad.training;

import android.media.AudioAttributes;
import android.media.SoundPool;
import android.content.SharedPreferences;
import android.util.Log;

final class Impacts {
 private final SharedPreferences prefs;
 private SoundPool bank;
 private final int[] ids=new int[8];
 private int variation;
 int ready,plays,rushPlays;final int[] streams=new int[6];
 boolean enabled;
 Impacts(Main app){
  prefs=app.prefs; enabled=prefs.getBoolean("hitSounds",true);
  try{
   AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
     .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   bank=new SoundPool.Builder().setAudioAttributes(attrs).setMaxStreams(6).build();
   bank.setOnLoadCompleteListener((pool,id,status)->{
    if(pool!=bank||status!=0)return;
    for(int i=0;i<ids.length;i++)if(ids[i]==id)ready|=1<<i;
   });
   int[] files={R.raw.impact_snap,R.raw.impact_thump,R.raw.impact_slam,R.raw.impact_guard,R.raw.drive_rush,R.raw.drive_impact,R.raw.drive_parry,R.raw.drive_perfect};
   for(int i=0;i<ids.length;i++)ids[i]=bank.load(app,files[i],1);
  }catch(RuntimeException failure){
   close();Log.w("PsychoPad","Effects unavailable",failure);
  }
 }
 void toggle(){
  enabled=!enabled;prefs.edit().putBoolean("hitSounds",enabled).apply();
  if(!enabled)quiet();
 }
 void play(int cue,float pan){
  if(!enabled||bank==null||cue==0)return;
  int kind=cue&7;
  int sample=cue>=40?cue-35:kind==7?4:kind>=4?3:(cue>=16?2:kind-1);
  if(sample<0||(ready&(1<<sample))==0)return;
  float pitch=cue>=40?1f:kind==5?1.28f:kind==6?.78f:cue>=16?.84f:cue>=8?.91f:1f;
  float volume=cue>=40?.73f:kind>=4?.63f:kind==1?.74f:.83f;
  pitch+=((variation++*3)%7-3)*.012f;
  pan=Math.max(-1f,Math.min(1f,pan))*.23f;
  int stream=bank.play(ids[sample],volume*(1-Math.max(0,pan)),volume*(1+Math.min(0,pan)),1,0,pitch);
  if(stream!=0&&kind==7)rushPlays++;
  if(stream!=0)streams[plays++%streams.length]=stream;
 }
 void quiet(){if(bank!=null)for(int i=0;i<streams.length;i++){if(streams[i]!=0)bank.stop(streams[i]);streams[i]=0;}}
 void close(){if(bank!=null){bank.release();bank=null;}ready=0;}
}

