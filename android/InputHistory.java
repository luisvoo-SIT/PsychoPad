package app.psychopad.training;
import android.graphics.*;

// One sample for each simulation tick. Rows represent runs of the same
// direction + button combination, including neutral and hitstop frames.
final class InputHistory {
 static final int ROWS=12, VISIBLE=8;
 static final int[] colors={0xff87dcff,0xffffd578,0xffff938e};
 static final Typeface bold=Typeface.create("sans-serif-condensed",Typeface.BOLD);
 final int[] mask=new int[ROWS], frames=new int[ROWS];
 final char[] digits=new char[11];
 int size;
 void clear(){size=0;}
 void copyFrom(InputHistory other){
  size=other.size;
  System.arraycopy(other.mask,0,mask,0,size);
  System.arraycopy(other.frames,0,frames,0,size);
 }
 void push(int value){
  if(size>0&&mask[0]==value){
   if(frames[0]<Integer.MAX_VALUE)frames[0]++;
   return;
  }
  int keep=Math.min(size,ROWS-1);
  System.arraycopy(mask,0,mask,1,keep);
  System.arraycopy(frames,0,frames,1,keep);
  mask[0]=value;frames[0]=1;size=keep+1;
 }
 void count(Canvas c,Paint p,int n,float x,float y,int color){
  int j=digits.length;
  digits[--j]='f';
  do{digits[--j]=(char)('0'+n%10);n/=10;}while(n>0);
  int len=digits.length-j;
  p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextAlign(Paint.Align.RIGHT);
  p.setTypeface(bold);p.setTextSize(14);
  float w=p.measureText(digits,j,len);
  p.setTextScaleX(Math.min(1f,41f/w));
  c.drawText(digits,j,len,x,y+5,p);
  p.setTextScaleX(1);
 }
 void draw(Canvas c,FightHud h,int side){
  int accent=side==0?Stage.purp:Stage.mint;
  float x=side==0?12:786;
  h.fill(c,x,150,x+162,169+19*Math.min(size,VISIBLE),0xdb171b2b);
  h.label(c,side==0?"P1 INPUTS":"DUMMY INPUTS",x+8,163,12,accent,Paint.Align.LEFT,bold);
  h.label(c,"HELD",x+155,163,11,Stage.dim,Paint.Align.RIGHT,bold);
  for(int i=0;i<Math.min(size,VISIBLE);i++){
   int v=mask[i],d=v&15;
   float y=178+i*19;
   if(i==0){
    h.fill(c,x,y-9,x+162,y+9,side==0?0xff393353:0xff20413f);
    h.fill(c,x,y-9,x+3,y+9,accent);
   }else if(i%2==0)h.fill(c,x,y-9,x+162,y+9,0x302f3650);
   count(c,h.p,frames[i],x+156,y,i==0?accent:Stage.fg);
   if(d==0){
    h.label(c,"N",x+15,y+5,13,Stage.dim,Paint.Align.CENTER,bold);
   }else{
    int dx=(d&8)!=0?1:(d&4)!=0?-1:0,dy=(d&2)!=0?1:(d&1)!=0?-1:0;
    float u=x+15;
    c.save();c.rotate(dx==0?90*dy:dx==1?45*dy:180-45*dy,u,y);
    h.line(c,u-6,y,u+6,y,Stage.fg,2);
    h.line(c,u+1,y-5,u+6,y,Stage.fg,2);h.line(c,u+1,y+5,u+6,y,Stage.fg,2);
    c.restore();
   }
   int buttons=Integer.bitCount(v>>4);
   float width=buttons>0?Math.min(25,88f/buttons):0;
   float l=x+26;
   for(int k=0;k<6;k++)if((v&(16<<k))!=0){
    h.fill(c,l,y-7.5f,l+width-1,y+7.5f,colors[k%3]);
    h.label(c,h.game.pads[k],l+(width-1)*.5f,y+4.3f,buttons>=5?9.5f:12.5f,0xff141925,Paint.Align.CENTER,bold);
    l+=width;
   }
  }
 }
}

