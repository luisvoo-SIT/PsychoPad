package app.psychopad.training;

import android.graphics.*;

final class WorldCues {
 static final int SETUP=1,PILLAR=2,MINE=3,BURST=4;
 static final int GOLD=0xffffc85a,ICE=0xff99f6ff,VIOLET=0xffe099ff,HOT=0xffff9162;
 final Stage s;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path path=new Path();
 final String[] frames=new String[362];
 int start,count;
 WorldCues(Stage game){
  s=game;
  for(int i=0;i<frames.length;i++)frames[i]=i+"f";
 }
 void read(int pos){
  start=pos+1;count=(int)s.data[pos];
 }
 boolean pillar(int side){
  for(int n=0,j=start;n<count;n++,j+=6)if(s.data[j]<=PILLAR&&s.data[j+1]==side)return true;
  return false;
 }
 int fade(int color,int alpha){return (color&0xffffff)|(alpha<<24);}
 void ink(int color,float w){
  p.setStyle(w==0?Paint.Style.FILL:Paint.Style.STROKE);
  p.setStrokeWidth(w);p.setColor(color);
 }
 void gem(Canvas c,float x,float y,float w,float h,int col){
  path.rewind();path.moveTo(x,y-h);path.lineTo(x+w,y);path.lineTo(x,y+h);path.lineTo(x-w,y);path.close();
  ink(col,0);c.drawPath(path,p);
 }
 void drawPillar(Canvas c,float x,float y,float scale,int f,int total,boolean forming,int side){
  int tone=side==0?GOLD:ICE;
  int left=Math.max(0,total-f);
  float focus=forming?1f-left/(float)Math.max(1,total):1f;
  float h=forming?22+focus*78:119+Math.max(0,10-f)*2;
  float w=forming?7+focus*5:17;
  c.save();c.translate(x,y);c.scale(scale,scale);
  // Tapered layers and an elliptical footprint stay distinct from collision boxes.
  ink(fade(tone,46),0);c.drawOval(-30,-8,30,6,p);
  ink(tone,2);c.drawOval(-27,-7,27,5,p);
  if(forming){
   ink(tone,3);c.drawArc(-34,-11,34,9,-90,360*focus,false,p);
   for(int k=0;k<5;k++){
    float dy=(f*2+k*21)%104;
    gem(c,((k&1)==0?-1:1)*(w+4),-dy,2,5,fade(tone,172));
   }
  }
  for(int k=0;k<3;k++){
   float r=w*(1.55f-k*.46f);
   path.rewind();path.moveTo(-r,0);path.lineTo(-r*.7f,-h*.7f);
   path.lineTo(0,-h);path.lineTo(r*.7f,-h*.7f);path.lineTo(r,0);path.close();
   ink(fade(tone,(forming?16:31)+k*14),0);c.drawPath(path,p);
  }
  ink(tone,1.6f);
  for(int k=-1;k<=1;k+=2){
   c.drawLine(k*w,0,k*w*.6f,-h+18,p);
   c.drawLine(k*w*.6f,-h+18,0,-h,p);
  }
  for(int k=0;k<3;k++){
   float dy=(f+k*35)%105;
   if(dy<h-10)gem(c,0,-dy,3,7,fade(tone,207));
  }
  gem(c,0,-h,8,12,0xff1c2034);gem(c,0,-h,6,9,tone);gem(c,0,-h,3,5,0xff29223a);
  if(!forming&&f<10){
   ink(fade(tone,220-19*f),2);c.drawOval(-32-3*f,-11-f,32+3*f,8+f,p);
  }
  c.restore();
  if(s.hud){
   float yTag=y-h*scale-24;
   s.feedback.fill(c,x-22,yTag-8,x+22,yTag+9,0xe8181b2a);
   s.feedback.label(c,frames[Math.min(left,361)],x,yTag+5,13,tone,Paint.Align.CENTER,s.feedback.bold);
  }
 }
 void mine(Canvas c,float x,float y,int time,boolean burst,int target){
  boolean urgent=burst||time<=60;
  int col=urgent?HOT:VIOLET;
  float pulse=(float)Math.cos(time*(time<=20?.91:urgent?.45:.16));
  float radius=burst?16+time*5:14+pulse*(urgent?2.4f:1.2f)+Math.max(0,time-282)*.26f;
  c.save();c.translate(x,y);
  if(!burst){
   ink(fade(col,50),0);c.drawCircle(0,0,radius+6,p);
   ink(0xf5221332,0);c.drawCircle(0,0,radius,p);
   ink(0xff574260,2);c.drawCircle(0,0,radius,p);
   ink(col,2.5f);c.drawArc(-radius,-radius,radius,radius,-90,time*1.2f,false,p);
   gem(c,0,0,8,11,col);gem(c,0,0,4,7,0xff391645);gem(c,0,0,2,4,0xffffffff);
  }else{
   ink(fade(0xffffcd82,Math.max(0,234-time*25)),3);c.drawCircle(0,0,radius,p);
  }
  c.rotate(time*(urgent?3:1));
  for(int k=0;k<(burst?12:4);k++){
   gem(c,0,-radius-4,burst?3:2,burst?9:4,burst?fade(VIOLET,Math.max(0,240-24*time)):col);
   c.rotate(burst?30:90);
  }
  c.restore();
  if(!s.hud||burst)return;
  float side=s.data[target*9]<s.data[(1-target)*9]?-1:1;
  float tx=FightHud.clamp(x+side*94,s.inputs?231:58,s.inputs?729:902);
  float ty=FightHud.clamp(y-46,158,285);
  if(Math.abs(tx-x)<53)ty=FightHud.clamp(y+(y<205?59:-59),158,306);
  FightHud h=s.feedback;
  h.line(c,x,y+(ty>y?22:-22),tx,ty,fade(col,170),1.1f);
  h.fill(c,tx-49,ty-11,tx+49,ty+11,0xf4211932);
  h.fill(c,tx-49,ty-11,tx-46,ty+11,col);
  h.label(c,urgent?"MINE !":"MINE",tx-40,ty+4.5f,12,col,Paint.Align.LEFT,h.bold);
  h.label(c,frames[Math.min(time,300)],tx+42,ty+5,14,Stage.fg,Paint.Align.RIGHT,h.bold);
 }
 void draw(Canvas c,float ox,float z,float ground,boolean front){
  float[] a=s.data;
  for(int k=0,j=start;k<count;k++,j+=6){
   int kind=(int)a[j],side=(int)a[j+1],f=(int)a[j+4];
   if((kind>=MINE)!=front)continue;
   float x=ox+a[j+2]*z,y=ground-a[j+3]*z;
   if(front)mine(c,x,y-92*z,f,kind==BURST,side);
   else drawPillar(c,x,y,z,f,(int)a[j+5],kind==SETUP,side);
  }
 }
 void ruler(Canvas c){
  for(int k=0,j=start;k<count;k++,j+=6)if(s.data[j]<=PILLAR){
   float x=480+129*FightHud.clamp(s.data[j+2]/s.feedback.limit,-1,1);
   int tone=s.data[j+1]==0?GOLD:ICE;
   gem(c,x,88,5,7,tone);
   if(s.data[j]==SETUP)gem(c,x,88,2.5f,4,0xff171c29);
  }
 }
}
