package app.psychopad.training;

import android.graphics.*;

final class FightHud {
 static final int WALL=0xffffbe65,ASH=0xffffe6f1,ROSE=0xffff8cb0;
 final Stage game;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path panel=new Path();
 final Typeface bold=Typeface.create("sans-serif",Typeface.BOLD);
 final Typeface display=Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC);
 final Rush[] rush={new Rush(),new Rush()};
 final Chain[] chains={new Chain(),new Chain()};
 final float[] anchors=new float[2];
 float limit;
 int burn;
 FightHud(Stage owner){game=owner;p.setStrokeCap(Paint.Cap.BUTT);}
 static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
 static float drivePart(int segment,float drive){return clamp(drive*.0001f-segment,0,1);}
 boolean burned(int side){return (burn&(1<<side))!=0;}
 void reset(boolean restore){
  for(Rush r:rush)r.clear(restore);
  chains[0].clear();chains[1].clear();burn=0;
 }
 void tick(){
  float[] f=game.data;int n=game.n;
  limit=f[n];anchors[0]=f[n+1];anchors[1]=f[n+2];burn=(int)f[n+3];
  for(int i=0;i<2;i++){
   rush[i].update(game,i,(int)f[n+6+(n-18)/7+i]);
   int cue=(int)f[n+4+i];
   if(cue!=0&&cue!=37)game.app.sounds.play(cue,anchors[i]/limit);
   chains[i].update((int)f[i*9+5],(int)f[i*9+6],cue==37?0:cue);
  }
 }
 void fill(Canvas c,float l,float t,float r,float b,int col){
  p.setStyle(Paint.Style.FILL);p.setColor(col);c.drawRect(l,t,r,b,p);
 }
 void line(Canvas c,float x,float y,float xx,float yy,int col,float weight){
  p.setStyle(Paint.Style.STROKE);p.setColor(col);p.setStrokeWidth(weight);
  c.drawLine(x,y,xx,yy,p);
 }
 void label(Canvas c,String text,float x,float y,float size,int col,Paint.Align align,Typeface face){
  p.setStyle(Paint.Style.FILL);p.setTypeface(face);p.setTextAlign(align);
  p.setColor(col);p.setTextSize(size);c.drawText(text,x,y,p);
 }
 void hatch(Canvas c,float l,float t,float r,float b,int col,float gap){
  hatch(c,l,t,r,b,col,gap,gap*.5f);
 }
 void hatch(Canvas c,float l,float t,float r,float b,int col,float gap,float phase){
  if(l>=r||t>=b)return;
  // Intersect diagonals with the rectangle without creating a clip layer.
  float w=r-l,h=b-t;
  for(float d=phase;d<w+h;d+=gap){
   float a=Math.min(h,d),z=Math.max(0,d-w);
   line(c,l+d-a,t+a,l+d-z,t+z,col,1.25f);
  }
 }
 void boundary(Canvas c,float x,int inward,float ground,float margin){
  if(x < -margin-2||x>962+margin)return;
  float top=game.hud?141:113;
  float edge=x-inward*18;
  float l=Math.min(edge,x),r=Math.max(edge,x);
  fill(c,inward>0?-margin:x,113,inward>0?x:960+margin,ground,0xaa10121c);
  fill(c,l,top,r,ground,0x353f352e);
  hatch(c,l,top,r,ground,0xb3e5a95c,14);
  line(c,x,top,x,ground+2,WALL,2.4f);
  for(int i=0;ground-i*50>=top;i++)line(c,x,ground-i*50,x+inward*6,ground-i*50,WALL,1.6f);
  if(game.hud){
   float center=clamp(x-inward*6,26-margin,934+margin);
   fill(c,center-23,ground+3,center+23,ground+19,0xff382e2a);
   label(c,"WALL",center,ground+15,10.5f,WALL,Paint.Align.CENTER,bold);
  }
 }
 void stage(Canvas c,float ox,float zoom,float ground,float margin){
  float x1=ox-limit*zoom,x2=ox+limit*zoom;
  for(int i=-(int)(limit/100);i<=limit/100;i++){
   float x=ox+100*i*zoom;
   fill(c,x,113,x+1,ground,i==0?0xff585178:0xff282c40);
  }
  for(float y=ground;y>112;y-=zoom*50)fill(c,x1,y,x2,y+1,0xff292d43);
  fill(c,x1,ground,x2,ground+2,0xff8586a4);
  boundary(c,x1,1,ground,margin);boundary(c,x2,-1,ground,margin);
 }
 void ruler(Canvas c){
  final float left=351,right=609,y=99;
  Reversals rev=game.tape.rev;
  if(!game.tape.busy()&&rev.notice>0&&rev.confirmed!=0&&rev.releaseTick<game.sim-1){
   int color=rev.confirmed==3?0xffffcd69:Stage.mint;
   float w=119+Math.max(0,rev.notice-50);
   fill(c,480-w,54,480+w,82,0xff222d41);
   line(c,480-w,55,480-w,81,color,3);line(c,480+w,55,480+w,81,color,3);
   label(c,rev.label,480,74,16,color,Paint.Align.CENTER,display);
  }else if(rev.confirmed==0||rev.notice==0)label(c,game.tape.busy()?game.tape.status:game.tape.rev.notice>0?game.tape.rev.label:"Dummy   /   "+game.dummyNames[game.mode],480,74,15,game.tape.recording?0xffff879a:game.tape.playing||game.tape.rev.notice>0?Stage.mint:Stage.dim,Paint.Align.CENTER,Typeface.DEFAULT);
  fill(c,left,y-2,right,y+2,0xff464960);
  for(int i=1;i<12;i++){
   float x=left+(right-left)*i/12;
   float h=i==6?6:3;
   fill(c,x-.6f,y-h,x+.6f,y+h,0xff85869d);
  }
  for(int i=0;i<2;i++){
   float x=i==0?left:right,dir=i==0?1:-1;
   line(c,x,y-8,x,y+8,WALL,2.5f);
   line(c,x,y-7,x+dir*6,y-7,WALL,2);
   line(c,x,y+7,x+dir*6,y+7,WALL,2);
   label(c,"WALL",x-dir*10,y+3.8f,10.5f,WALL,i==0?Paint.Align.RIGHT:Paint.Align.LEFT,bold);
  }
  for(int i=0;i<2;i++){
   float x=480+129*clamp(anchors[i]/limit,-1,1);
   int tone=i==0?Stage.purp:Stage.mint;
   p.setStyle(Paint.Style.FILL);p.setColor(0xff131622);c.drawCircle(x,y,6.4f,p);
   p.setColor(tone);c.drawCircle(x,y,4.7f,p);
  }
 }
 void drive(Canvas c,int side,float x,float value){
  boolean tired=burned(side);
  final int bg=tired?0xff503443:0xff323c42;
  final int ink=tired?ASH:0xff94ed92;
  for(int i=0;i<6;i++){
   float a=x+(side==0?i:5-i)*39f,b=a+35;
   fill(c,a,92,b,101,bg);
   float part=drivePart(i,value);
   if(part>0){
    float lo=side==0?a:b-35*part,hi=side==0?a+35*part:b;
    fill(c,lo,92,hi,101,ink);
    fill(c,lo,92,hi,94,0x5fffffff);
    fill(c,lo,99,hi,101,0x4400231f);
   }
   if(tired){
    hatch(c,a,92,b,101,0x8bc0607c,6);
    line(c,a,101,b,101,ROSE,1);
   }
  }
  if(tired){
   float l=side==0?182:706;
   fill(c,l,115,l+72,135,0xff522538);
   label(c,"BURNOUT",l+36,129.5f,12,ASH,Paint.Align.CENTER,bold);
  }
 }
 void exhaustedBox(Canvas c,float l,float t,float r,float b,int side,float anchor){
  fill(c,l,t,r,b,side==0?0x3eaa93e2:0x3870d0bc);
  // Keep a single stripe pattern across overlapping hurtbox rectangles.
  float phase=((anchor-l-t)%11+11)%11;
  hatch(c,l,t,r,b,0x91fda2c3,11,phase);
  p.setStyle(Paint.Style.STROKE);p.setColor(ASH);p.setStrokeWidth(2);
  c.drawRect(l,t,r,b,p);
 }
 void soundButton(Canvas c){
  boolean on=game.app.sounds.enabled;
  int color=on?Stage.mint:Stage.dim;
  fill(c,837,115,936,139,0xff262c41);
  label(c,on?"Sound on":"Sound off",896,131.5f,13,color,Paint.Align.CENTER,bold);
  panel.rewind();panel.moveTo(847,125);panel.lineTo(851,125);panel.lineTo(856,120);
  panel.lineTo(856,134);panel.lineTo(851,129);panel.lineTo(847,129);panel.close();
  p.setColor(color);c.drawPath(panel,p);
  if(on){
   p.setStrokeWidth(1.6f);p.setStyle(Paint.Style.STROKE);
   c.drawArc(850,122,861,132,-52,104,false,p);c.drawArc(848,119,865,135,-50,100,false,p);
  }else{
   line(c,859,124,865,130,color,1.5f);line(c,859,130,865,124,color,1.5f);
  }
 }
 void readouts(Canvas c,float ox,float zoom,float ground){
  for(int i=0;i<2;i++){
   int base=i*9,tone=i==0?Stage.purp:Stage.mint;
   float x=i==0?24:706;
   label(c,i==0?game.left:game.right,x,74,16,tone,Paint.Align.LEFT,bold);
   if(i==0){
    label(c,game.trainingStatus(),254,74,13,Stage.fg,Paint.Align.RIGHT,Typeface.DEFAULT);
    fill(c,24,115,176,139,0xff292d46);
    label(c,"Meter  "+((int)game.data[3]/10000)+" / "+(Roster.meter[game.picks[0]]/10000)+"    + Set",32,131.5f,14,Stage.purp,Paint.Align.LEFT,Typeface.DEFAULT);
    if(game.data[2]<=Roster.hp[game.picks[0]]*.25f&&game.data[3]>=30000)
      label(c,"CA",185,burned(0)?151:132,14,Stage.mint,Paint.Align.LEFT,bold);
   }else{
    label(c,"+ Set",936,74,14,tone,Paint.Align.RIGHT,Typeface.DEFAULT);
   }
   game.bar(c,x,82,game.data[base+2]/Roster.hp[game.picks[i]],tone);
   drive(c,i,x,game.data[base+4]);
   game.bar(c,x,105,game.data[base+3]/Roster.meter[game.picks[i]],0xff5ba9fc);
   for(int j=10000;j<Roster.meter[game.picks[i]];j+=10000){
    float cut=x+230f*j/Roster.meter[game.picks[i]];fill(c,cut-1,105,cut+1,111,0xff131622);
   }
   float pos=ox+game.data[base]*zoom;
   fill(c,pos-6,ground-2,pos+6,ground+4,tone);
  }
    ruler(c);game.cues.ruler(c);soundButton(c);
  fill(c,425,115,535,139,0xff262c41);
  label(c,game.inputs?"Inputs on":"Inputs off",480,131.5f,13,game.inputs?Stage.mint:Stage.dim,Paint.Align.CENTER,bold);
  if(game.inputs){
   chains[1].compact(c,328,Stage.purp,game.timebar.perfect[0]>0);
   chains[0].compact(c,632,Stage.mint,game.timebar.perfect[1]>0);
   return;
  }
  float left=Math.min(game.data[0],game.data[9])*zoom+ox;
  float right=Math.max(game.data[0],game.data[9])*zoom+ox;
  boolean flip=left<260&&right<650;
  for(int i=0;i<2;i++)chains[i].draw(c,(i==1)!=flip?26:755,i==1?Stage.purp:Stage.mint);
 }
 final class Chain {
  int hits,damage,remain,age;
  String amount="",digits="",note="";
  void clear(){hits=damage=remain=age=0;amount=digits=note="";}
  void update(int h,int d,int cue){
   int kind=cue&7;
   if(remain>0){remain--;age++;}
   if(kind>=4){
    hits=damage=age=0;remain=30;
    note=kind==4?"BLOCK":kind==5?"PARRY":"ARMOR";
    return;
   }
   if(h>0){
    if(cue!=0||h!=hits||damage!=d){
     if(h<=1||hits==0)note=(cue&16)!=0?"PUNISH COUNTER":(cue&8)!=0?"COUNTER HIT":"";
     digits=h<=100?game.numbers[h]:Integer.toString(h);
     amount=d+" DAMAGE";
     hits=h;damage=d;age=0;
    }
    remain=h>1?67:35;
   }
   if(remain==0)clear();
  }
  void compact(Canvas c,float x,int team,boolean perfect){
   if(perfect){label(c,"PERFECT PARRY",x,134,17,0xff88f5ff,Paint.Align.CENTER,display);return;}
   if(remain<=0)return;
   int alpha=Math.min(255,remain*20)<<24;
   int accent=alpha|((hits>1?WALL:team)&0xffffff);
   if(hits>0){
    label(c,digits,x-43,138,28+Math.max(0,7-age),accent,Paint.Align.RIGHT,display);
    label(c,hits==1?"HIT":"HITS",x-39,135,16,accent,Paint.Align.LEFT,display);
    label(c,amount,x+1,134,12,alpha|0xffffff,Paint.Align.LEFT,InputHistory.bold);
   }
   if(!note.isEmpty())label(c,note,x,hits>0?154:134,15,accent,Paint.Align.CENTER,display);
  }
  void draw(Canvas c,float x,int team){
   if(remain<=0)return;
   int alpha=Math.min(255,remain*20)<<24;
   int accent=alpha|((hits>1?WALL:team)&0xffffff);
   int white=alpha|0xf7f6ff;
   float pop=Math.max(0,1-age/8f);
   float y=169;
   c.save();c.translate(x+pop*5,y);
   if(hits>0){
    panel.rewind();panel.moveTo(8,-5);panel.lineTo(166,-5);
    panel.lineTo(153,50);panel.lineTo(-4,50);panel.close();
    p.setStyle(Paint.Style.FILL);p.setColor((Math.min(194,remain*16)<<24)|0x181729);c.drawPath(panel,p);
    line(c,-3,51,147,51,accent,2);
    float width=hits>99?69:hits>9?56:34;
    c.save();c.translate(8+width/2,22);c.scale(1+pop*.18f,1+pop*.18f);
    label(c,digits,0,18,hits>99?47:56,accent,Paint.Align.CENTER,display);
    c.restore();
    label(c,hits==1?"HIT":"HITS",width+14,20,24,white,Paint.Align.LEFT,display);
    label(c,amount,width+14,39,damage>=10000||hits>99?11:12.5f,white,Paint.Align.LEFT,bold);
   }
   if(!note.isEmpty())label(c,note,5,hits>0?69:20,16,hits>0?alpha|0xffab7d:accent,Paint.Align.LEFT,display);
   c.restore();
  }
 }
}

