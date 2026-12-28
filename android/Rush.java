package app.psychopad.training;
import android.graphics.*;

// World-space trail samples, updated only on simulation ticks.
final class Rush {
 final float[] history=new float[9];
 final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path shard=new Path();
 final float[] arc={-36,-50,36,50};
 int dir,age,tail;
 boolean active,sync;
 void clear(boolean restoring){dir=age=tail=0;active=false;sync=restoring;}
 void update(Stage game,int side,int facing){
  float x=game.data[side*9];
  if(facing!=0){
   if(!active){
    age=0;dir=facing;
    java.util.Arrays.fill(history,x);
    if(!sync)game.app.sounds.play(7,x/game.feedback.limit);
   }
   tail=9;age++;
  }else if(tail>0){tail--;age++;}
  active=facing!=0;sync=false;
  if(tail!=0){System.arraycopy(history,0,history,1,8);history[0]=x;}
 }
 void slash(Canvas c,float x,float y,float dx,float dy,float w,int color){
  pen.setStyle(Paint.Style.FILL);pen.setColor(color);
  shard.rewind();shard.moveTo(x,y-w);shard.lineTo(x+dx,y+dy);
  shard.lineTo(x,y+w);shard.lineTo(x+10,y);shard.close();c.drawPath(shard,pen);
 }
 void draw(Canvas c,float origin,float scale,float floor){
  if(tail==0)return;
  c.save();c.translate(origin+history[0]*scale,floor);c.scale(dir*scale,scale);
  int fade=tail*255/9;
  float start=Math.min(1,age*.2f);
  // Tapered afterimages behind the collision geometry.
  for(int i=8;i>=2;i-=2){
   float x=(history[i]-history[0])*dir-i*6*start;
   int alpha=fade*(10-i)/28;
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3);
   pen.setColor((alpha<<24)|0x38ffac);
   c.drawRect(x-37,-118+i*2,x+29,-5,pen);
  }
  float travel=Math.max(0,(history[0]-history[8])*dir);
  for(int i=0;i<23;i++){
   float f=((i*47+age*5)%103)/103f;
   float y=-8-i*6.6f;
   float len=(35+travel*.6f+((i*37)%94))*start;
   float x=-9-f*len*.85f;
   int color=i%4==0?0xccff58:i%3==0?0x12cfc4:0x00ff87;
   slash(c,x,y,-len*(1-f*.76f),13+((i*23)%14),i%3==0?6:2,((fade*(i%3==0?5:8)/10)<<24)|color);
   if(i%2==0)slash(c,x-len*.75f,y+20,-12,3,2,(fade<<24)|0x98ffd2);
  }
  // The bright leading edge and launch pulse sit behind the actual boxes.
  pen.setStyle(Paint.Style.STROKE);
  for(int i=0;i<3;i++){
   pen.setStrokeWidth(i==0?15:i==1?6:2);
   pen.setColor(((fade/(i==0?4:1))<<24)|(i==2?0xdeff94:0x00f697));
   c.drawArc(-78,-161,49,2,-116,126,false,pen);
  }
  if(age<13){
   float radius=30+age*6;
   pen.setStrokeWidth(5-age*.3f);pen.setColor(((13-age)*fade/13<<24)|0xb4ff68);
   c.drawOval(-radius,-76-radius,radius,-76+radius,pen);
  }
  slash(c,35,-5,-155*start,2,4,(fade<<24)|0x8aff60);
  c.restore();
 }
}
