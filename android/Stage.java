package app.psychopad.training;
import android.os.*;
import android.view.*;
import android.graphics.*;
import android.widget.*;
import java.io.File;

final class Stage extends View implements Choreographer.FrameCallback {
 static { System.loadLibrary("pad"); }
 static native int open(String path,int left,int right);
 static native int command(int cmd);
 static native int reversalFrame(int held,int edge,Reversals reversals,float[] target);
 static native int frame(int held,int edge,int mode,float[] target);
 final Main app;final int[] picks;
 final boolean lab;
 final float[] data=new float[4896];
 final WorldCues cues=new WorldCues(this);
 final Timeline timebar=new Timeline(this);
 final FightHud feedback=new FightHud(this);
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Choreographer clock=Choreographer.getInstance();
 final String[] pads={"LP","MP","HP","LK","MK","HK"};
 final String[] directions={"•","↑","↓","•","←","↖","↙","•","→","↗","↘","•","•","•","•","•"};
 final String[] dummyNames={"Stand","Back","Low guard","Crouch","Jump","Parry","Jab / 60f"};
 final String[] numbers=new String[101];
 final InputHistory[] history={new InputHistory(),new InputHistory()},saved={new InputHistory(),new InputHistory()};
 boolean inputs;
 int mode,input,edge,n,frames,fps,sim,steps,skip,missed;
 long previous,acc,started;
 boolean running,paused,hud=true,one;
 String stats="60 Hz",inputLine="Neutral",left,right;
 final String fighter;
 final DummyTape tape;
 static final int purp=0xffaf9aff,mint=0xff66e5c1,dim=0xffafb3cd,fg=0xfff4f4ff;
 Stage(Main app,boolean lab){
  super(app);this.app=app;picks=app.pick.clone();this.lab=lab;inputs=app.prefs.getBoolean("showInputs",true);
  setKeepScreenOn(true);setFocusableInTouchMode(true);setDefaultFocusHighlightEnabled(false);
  for(int i=0;i<=100;i++)numbers[i]=String.valueOf(i);
  left=Roster.name[picks[0]].toUpperCase(java.util.Locale.ROOT);right=Roster.name[picks[1]].toUpperCase(java.util.Locale.ROOT);
  fighter=Roster.key[picks[0]];
  tape=lab?null:new DummyTape(this,app.getSharedPreferences("dummy_"+Roster.key[picks[1]],0));
  if(!reset())throw new IllegalStateException();
 }
 boolean reset(){
  if(!lab){tape.rev.clear();if(tape.busy())tape.stop(false);}
  for(int i=0;i<2;i++){history[i].clear();saved[i].clear();}cues.count=0;inputLine="Neutral";edge=0;sim=0;n=0;one=true;feedback.reset(false);timebar.reset(false);app.sounds.quiet();
  return lab||open(app.getFilesDir().getAbsolutePath(),picks[0],picks[1])==1;
 }
 void activate(){
  if(running||!isAttachedToWindow())return;
  running=true;previous=started=0;frames=steps=skip=0;clock.postFrameCallback(this);
 }
 void suspend(){running=false;clock.removeFrameCallback(this);edge=input=0;app.sounds.quiet();}
 protected void onAttachedToWindow(){super.onAttachedToWindow();if(Build.VERSION.SDK_INT>=30)requestUnbufferedDispatch(InputDevice.SOURCE_CLASS_JOYSTICK);activate();}
 protected void onDetachedFromWindow(){suspend();super.onDetachedFromWindow();}
 void destroy(){suspend();if(!lab)command(4);}
 void action(char k){
  switch(k){
   case 'Q':if(!lab&&tape.recording)tape.stop(false);else reset();break;
   case 'R':if(!lab){if(tape.busy())tape.stop(true);else tape.record();}break;
   case 'V':case 'Y':if(!lab){if(tape.busy())tape.stop(true);else tape.play(k=='Y');}break;
   case 'N':if(!lab&&!tape.busy()){tape.select((tape.selected+1)%DummyTape.SLOTS);say("Slot "+(tape.selected+1)+"   /   "+tape.length(tape.selected)+"f");}break;
   case 'P':paused=!paused;break;
   case '0':paused=true;one=true;break;
   case '~':hud=!hud;break;
   case 'Z':if(!lab){command(1);for(int i=0;i<2;i++)saved[i].copyFrom(history[i]);say("State saved");}break;
   case 'X':if(!lab){boolean ok=command(2)==1;say(ok?"State restored":"Save a state first");if(ok){tape.rev.clear();if(tape.busy())tape.stop(false);one=true;app.sounds.quiet();feedback.reset(true);timebar.reset(true);for(int i=0;i<2;i++)history[i].copyFrom(saved[i]);inputLine=history[0].size>0?describe(history[0].mask[0]):"Neutral";}}break;
   case '2':if(!lab)command(3);break;
   case 'B':if(!lab)app.dummyMenu();break;
  }
  invalidate();
 }
 void say(String msg){Toast.makeText(app,msg,Toast.LENGTH_SHORT).show();}
 void input(String now,String old){
  int current=0;
  for(int j=0;j<now.length();j++){
   char c=now.charAt(j);int bit="WSADUIOJKL".indexOf(c);
   if(bit>=0)current|=1<<bit;
   else if(old.indexOf(c)<0)action(c);
  }
  edge|=current&~input;input=current;
 }
 int current(){
  int cur=input|edge;
  if((input&3)!=0)cur=(cur&~3)|(input&3);
  if((input&12)!=0)cur=(cur&~12)|(input&12);
  if((cur&3)==3)cur&=~3;
  if((cur&12)==12)cur&=~12;
  return cur;
 }
 void tick(){
  int cur=current();
  if(!lab&&!tape.busy()&&tape.rev.enabled!=0)n=reversalFrame(cur,edge,tape.rev,data);
  else if(!lab)n=frame(tape.recording?0:cur,tape.recording?0:edge,tape.pad(cur,edge),data);
  if(lab||n>=18){
   // The two input fields follow the box tags, Rush pair and two 6-field meter records.
   int pos=n+6+(n-18)/7+2+12;
   int p1=lab?cur:(int)data[pos];
   history[0].push(p1);
   if(history[0].frames[0]==1)inputLine=describe(p1);
   if(!lab){cues.read(pos+3);history[1].push((int)data[pos+1]);tape.rev.confirm((int)data[pos+2]);feedback.tick();timebar.tick();tape.advance(cur);}
  }
  edge=0;steps++;sim++;
  if(n<0){paused=true;say("Simulation stopped. Reset to retry.");}
 }
 String describe(int v){
  String s=directions[v&15];for(int i=0;i<6;i++)if((v&(16<<i))!=0)s+="  "+pads[i];return s;
 }
 public void doFrame(long time){
  if(!running)return;
  if(started==0)started=time;
  if(previous==0)acc=1000000000L;
  else acc+=Math.max(0,Math.min(time-previous,250000000L))*60;
  previous=time;
  int ticks=(int)((acc+1000000L)/1000000000L);
  acc-=ticks*1000000000L;
  if(ticks>3){skip+=ticks-3;ticks=3;}
  if(paused)ticks=one?1:0;
  if(ticks>0){
   one=false;
   for(int i=0;i<ticks;i++)tick();
   invalidate();
  }
  if(time-started>=1000000000L){
   fps=Math.round(frames*1e9f/(time-started));missed=skip;
   stats=fps+" FPS   /   "+Math.round(steps*1e9f/(time-started))+" ticks/s"+(skip>0?"   /   "+skip+" skipped":"");
   frames=steps=skip=0;started=time;
  }
  clock.postFrameCallback(this);
 }
 void text(Canvas c,String s,float x,float y,float size,int col){
  pen.setStyle(Paint.Style.FILL);pen.setColor(col);pen.setTextSize(size);c.drawText(s,x,y,pen);
 }
 void rect(Canvas c,float x,float y,float r,float b,int col){pen.setStyle(Paint.Style.FILL);pen.setColor(col);c.drawRect(x,y,r,b,pen);}
 void bar(Canvas c,float x,float y,float fraction,int col){rect(c,x,y,x+230,y+6,0xff33374b);rect(c,x,y,x+230*Math.max(0,Math.min(1,fraction)),y+6,col);}
 int pressedTarget;
 int target(MotionEvent e){
  float s=Math.min(getWidth()/960f,getHeight()/450f);
  if(s<=0)return 0;
  float x=(e.getX()-getWidth()/2f)/s+480,y=(e.getY()-getHeight()/2f)/s+225;
  if(x>=292&&x<=668&&y>=51&&y<91)return 5;
  if(x>=419&&x<=541&&y>=111&&y<149)return 4;
  if(x>=827&&x<=948&&y>=112&&y<151)return 3;
  if(y<49||y>=151)return 0;
  if(x>=8&&x<=266)return 1;
  if(x>=694&&x<=948)return 2;
  return 0;
 }
 public boolean onTouchEvent(MotionEvent e){
  if(lab||!hud)return false;
  float z=Math.min(getWidth()/960f,getHeight()/450f);float tx=(e.getX()-getWidth()/2f)/z+480,ty=(e.getY()-getHeight()/2f)/z+225;if(tx>=158&&tx<788&&ty>=342&&ty<413){paused=true;one=false;timebar.select(tx);return true;}
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:pressedTarget=target(e);return pressedTarget!=0;
   case MotionEvent.ACTION_CANCEL:pressedTarget=0;break;
   case MotionEvent.ACTION_UP:
    if(pressedTarget!=0&&target(e)==pressedTarget)performClick();
    pressedTarget=0;break;
  }
  return true;
 }
 public boolean performClick(){
  super.performClick();
  if(!lab&&app.stage==this&&app.screen==2){
   if(pressedTarget==5)app.dummyMenu();
   else if(pressedTarget==4){inputs=!inputs;app.prefs.edit().putBoolean("showInputs",inputs).apply();invalidate();}
   else if(pressedTarget==3){app.sounds.toggle();invalidate();}
   else app.meters(pressedTarget==2?1:0);
  }
  return true;
 }
 String trainingStatus(){
  if(fighter.equals("ingrid"))return "Stock "+command(10)+"/4";
  if(fighter.equals("yasmine")){
   int t=command(11);
   return t>0?"Bayani "+t+"f":command(10)>0?"Bayani ready":"Bayani off";
  }
  if(fighter.equals("arjun")){
   int id=(int)data[8];
   if(id>=1030&&id<=1042)return "Stance";
   if(cues.pillar(0))return "Pillar";
  }
  return "";
 }
 protected void onDraw(Canvas c){
  frames++;c.drawColor(0xff131622);
  float scale=Math.min(getWidth()/960f,getHeight()/450f);
  if(scale<=0)return;
  c.save();c.translate((getWidth()-960*scale)/2,(getHeight()-450*scale)/2);c.scale(scale,scale);
  text(c,paused?"PAUSED   /   "+sim:stats,18,32,15,paused?0xffffc97e:mint);
  if(!lab&&!hud&&tape.busy())text(c,tape.status,310,73,16,tape.recording?0xffff8896:mint);
  if(lab){drawLab(c);c.restore();return;}
  if(n>=18){
   float mid=(data[0]+data[9])/2f;
   boolean show=hud&&inputs;
   float zoom=Math.min(.93f,(show?610f:800f)/(Math.abs(data[0]-data[9])+300f));
   zoom=Math.min(zoom,(hud?204f:275f)/(Math.max(0,Math.max(data[1],data[10]))+190f));
   float span=Math.max(0,feedback.limit*zoom-(show?232:403));
   float ox=480-FightHud.clamp(mid*zoom,-span,span),ground=hud?323:395;
   float margin=Math.max(0,(getWidth()/scale-960)*.5f);
   feedback.stage(c,ox,zoom,ground,margin);cues.draw(c,ox,zoom,ground,false);timebar.effects(c,ox,zoom,ground);
   for(Rush r:feedback.rush)r.draw(c,ox,zoom,ground);
   for(int j=18;j+6<n;j+=7){
    float x=ox+data[j]*zoom,y=ground-data[j+1]*zoom,r=x+data[j+2]*zoom,b=y-data[j+3]*zoom;
    int rgb=Color.rgb(Math.min(255,(int)(255*data[j+4])),Math.min(255,(int)(255*data[j+5])),Math.min(255,(int)(255*data[j+6])));
    int tone=rgb&0xffffff;
    int owner=(int)data[n+6+(j-18)/7];
    if(owner!=0&&feedback.burned(owner-1)){
     feedback.exhaustedBox(c,Math.min(x,r),Math.min(y,b),Math.max(x,r),Math.max(y,b),owner-1,ox+data[(owner-1)*9]*zoom+ground-data[(owner-1)*9+1]*zoom);continue;
    }
    rect(c,Math.min(x,r),Math.min(b,y),Math.max(x,r),Math.max(b,y),0x2f000000|tone);
    pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.8f);pen.setColor(0xe0000000|tone);c.drawRect(Math.min(x,r),Math.min(b,y),Math.max(x,r),Math.max(b,y),pen);
   }
   cues.draw(c,ox,zoom,ground,true);
   if(hud){
    feedback.readouts(c,ox,zoom,ground);
    timebar.draw(c);
    if(inputs)for(int side=0;side<2;side++)history[side].draw(c,feedback,side);
   }
  }
  c.restore();
 }
 void drawLab(Canvas c){
  text(c,"Input monitor",35,105,27,fg);text(c,inputLine,35,153,22,mint);
  for(int i=0;i<6;i++){float x=36+(i%3)*122,y=190+(i/3)*80;
   rect(c,x,y,x+110,y+68,(input&(16<<i))!=0?0xff674dc8:0xff24293e);text(c,pads[i],x+40,y+43,20,fg);}
  text(c,"INPUT HISTORY",520,91,16,purp);
  for(int i=0;i<Math.min(10,history[0].size);i++){
   text(c,describe(history[0].mask[i]),520,125+i*29,16,i==0?mint:dim);
   text(c,history[0].frames[i]+"f",835,125+i*29,16,fg);
  }
  text(c,"One frame = 16.67 ms at 60 Hz",36,400,16,dim);
 }
}

