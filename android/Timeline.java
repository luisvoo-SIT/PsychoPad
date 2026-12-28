package app.psychopad.training;
import android.graphics.*;
final class Timeline {
 final Stage s;
 static final int N=60;
 static final String[] names={"Ready","Startup","Active","Recovery","Hitstun","Blockstun","Parry","Freeze","Rush","Projectile","Locked","Movement"};
 static final int[] colors={0xff525974,0xff72c0ff,0xffff605b,0xffffb354,0xffbc83fe,0xff55dfdc,0xff517aff,0xff9095ac,0xff58df79,0xfff3e466,0xffd581b4,0xff858cb4};
 final int[][] state=new int[2][N],frame=new int[2][N],flags=new int[2][N],move=new int[2][N],stun=new int[2][N];
 final int[] first={-1,-1},start={0,0},rec={0,0},total={0,0},last={0,0};
 final int[] impact=new int[2],shield=new int[2],perfect=new int[2],face=new int[2];
 int head=-1,idle,selected=-1,adv,at;
 boolean waiting,known,restore;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 Timeline(Stage game){s=game;}
 void reset(boolean saved){
  restore=saved;head=selected=-1;idle=0;waiting=known=false;
  for(int i=0;i<2;i++){
   impact[i]=shield[i]=perfect[i]=start[i]=rec[i]=total[i]=last[i]=0;
   java.util.Arrays.fill(frame[i],0);
  }
 }
 void tick(){
  float[] f=s.data;int n=s.n,k=n+8+(n-18)/7;
  selected=-1;
  boolean contact=f[n+4]!=0||f[n+5]!=0;
  if(contact){waiting=true;known=false;first[0]=first[1]=-1;at=s.sim;}
  boolean neutral=true;
  for(int i=0;i<2;i++){
   int bits=(int)f[k+6*i];
   if((bits&1)==0||(bits&512)!=0)neutral=false;
   boolean reversalReady=i==1&&s.tape.rev.releaseTick==s.sim-1;
   if(waiting&&first[i]<0&&((bits&1)!=0||reversalReady))first[i]=s.sim;
  }
  if(waiting&&first[0]>=0&&first[1]>=0){adv=first[1]-first[0];waiting=false;known=true;}
  if(waiting&&s.sim-at>1200)waiting=false;
  idle=neutral&&!contact?idle+1:0;
  boolean record=idle<=8;
  if(record)head=(head+1)%N;
  for(int i=0;i<2;i++){
   int q=k+6*i,b=i*9,id=(int)f[b+8],t=(int)f[b+7],bits=(int)f[q],hit=(int)f[n+4+i];
   int active=(int)f[q+3],recovery=(int)f[q+4],end=(int)f[q+5];
   boolean di=id>=855&&id<=860,parry=(bits&4)!=0||id==480||id==481||id==489;
   face[i]=(int)f[q+1];
   if(di&&impact[i]==0&&!restore)s.app.sounds.play(40,f[b]/765);
   if(parry&&shield[i]==0&&!restore&&hit!=37)s.app.sounds.play(41,f[b]/765);
   impact[i]=di?impact[i]+1:0;shield[i]=parry?shield[i]+1:0;
   if(hit==37){perfect[i]=46;s.app.sounds.play(42,f[b]/765);}
   else if(perfect[i]>0)perfect[i]--;
   if(!record)continue;
   int group=hit==37||hit==5||(perfect[i]>0&&(bits&8)!=0)?6:(bits&128)!=0?10:f[q+2]>0?((bits&2)!=0?5:4):
    (bits&256)!=0?2:parry?6:f[k-2+i]!=0?8:(bits&512)!=0?9:
    (bits&1)!=0?0:i==1&&s.tape.rev.confirmed>=2&&s.tape.rev.releaseTick==s.sim-1?1:recovery>=0&&t>=recovery?3:active>=0&&t<active?1:
    (bits&64)!=0||id==482?3:id>=600?1:11;
   if(id>=600&&active>=0&&(t==0||last[i]!=id)){
    start[i]=active+1;total[i]=Math.max(0,end);rec[i]=recovery>=0?Math.max(0,end-recovery):0;
   }
   last[i]=id;
   state[i][head]=group;flags[i][head]=bits;move[i][head]=id;
   frame[i][head]=t+1;stun[i][head]=(int)f[q+2];
  }
  restore=false;
 }
 void effects(Canvas c,float ox,float z,float floor){
  for(int i=0;i<2;i++){
   int a=impact[i],b=shield[i],w=perfect[i];if(a+b+w==0)continue;
   c.save();c.translate(ox+s.data[9*i]*z,floor-s.data[9*i+1]*z-82*z);c.scale(face[i]*z,z);
   p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
   if(a>0&&a<45){
    int opacity=Math.min(240,(45-a)*13);
    for(int j=0;j<27;j++){
     float t=((j*47+a*3)%97)/97f;
     float y=j*6-78;
     p.setColor((opacity<<24)|(j%3==0?0xffd341:j%2==0?0xff4531:0xfd1871));
     p.setStrokeWidth(j%4==0?10:3);
     float x=20-130*t;
     c.drawLine(x,y,x-20-(j*37%62),y+24,p);
     c.drawPoint(x-100,y+16,p);
    }
    p.setStrokeWidth(9);p.setColor((opacity<<24)|0xff7032);
    c.drawArc(-90,-90,65,83,-120,158,false,p);
   }
   if(b>0||w>0){
    float r=76+(float)Math.sin(b*.22)*4;
    for(int j=0;j<3;j++){
     p.setColor(j==0?0x663668ff:j==1?0xff459aff:0xffb7faff);
     p.setStrokeWidth(j==0?20:j==1?7:2);
     c.drawArc(-r,-r-15,r,r+15,b*4,296,false,p);
    }
   }
   if(w>0){
    int alpha=Math.min(255,14*w);float r=58+(46-w)*2.3f;
    p.setColor((alpha<<24)|0xd0ffff);p.setStrokeWidth(3);c.drawCircle(0,0,r,p);
    for(int j=0;j<20;j++){
     c.rotate(18);p.setColor((alpha<<24)|(j%2==0?0xffffff:0x5cedff));
     c.drawLine(r-16,0,r+(j%5==0?67:15),0,p);
    }
   }
   c.restore();
  }
 }
 boolean facingLeftSide(int i){return s.data[i*9]<=s.data[(1-i)*9];} void select(float x){selected=Math.max(0,Math.min(N-1,(int)((x-158)/10.5f)));s.invalidate();}
 void draw(Canvas c){
  if(head<0)return;
  s.rect(c,10,342,950,449,0xff191e30);
  int pos=selected<0?59:selected,idx=(head+1+pos)%N;
  s.text(c,selected<0?"FRAME METER":"FRAME "+(pos+1),22,358,13,Stage.fg);
  for(int i=0;i<2;i++){
   float y=366+i*22;
   for(int j=0;j<N;j++){
    int r=(head+1+j)%N;float x=158+j*10.5f;
    if(i==0&&(j%5==4))s.text(c,""+(j+1),x-2,358,11,Stage.dim);
    boolean has=frame[i][r]!=0;
    s.rect(c,x,y,x+9,y+16,has?colors[state[i][r]]:0xff30364c);
    if(has&&(flags[i][r]&8)!=0)s.rect(c,x,y,x+9,y+4,0xfff0f3ff);
    if(has&&(flags[i][r]&1024)!=0)s.rect(c,x,y+12,x+9,y+16,0xffffe65d);
    if(pos==j)s.rect(c,x,y+17,x+9,y+19,0xffffffff);
   }
   int stateId=state[i][idx],bits=flags[i][idx];boolean ok=frame[i][idx]!=0;
   s.text(c,i==0?"P1":"P2",22,y+13,14,i==0?Stage.purp:Stage.mint);
   s.text(c,ok?names[stateId]+"  "+frame[i][idx]+"f":"-",51,y+13,13,Stage.fg);
   int plus=i==0?adv:-adv;
   s.text(c,known?(plus>0?"+":"")+plus+"f":waiting?"...":"--",801,y+14,17,!known||plus==0?Stage.dim:plus>0?Stage.mint:0xffff8989);
   String prop=(bits&8)!=0?"Freeze":(bits&1024)!=0?"Armor":(bits&16)!=0?"Airborne":(bits&64)!=0?"Punishable":(bits&32)!=0?"Counterable":stun[i][idx]>0?stun[i][idx]+"f stun":"";
   if(ok)s.text(c,prop,852,y+13,13,Stage.fg);
   if(!s.inputs&&perfect[i]>0)s.text(c,"PERFECT PARRY",facingLeftSide(i)?26:739,264,20,0xff88f5ff);
  }
  s.text(c,"ADV",801,358,11,Stage.dim);s.text(c,"PROPERTY",852,358,11,Stage.dim);
  s.text(c,"P1   Startup "+start[0]+"f    Recovery "+rec[0]+"f    Total "+total[0]+"f",22,429,14,Stage.fg);
  s.text(c,s.inputLine,358,429,14,Stage.mint);
  s.text(c,"Hits "+(int)s.data[14]+"    Damage "+(int)s.data[15],743,429,14,Stage.fg);
  s.text(c,"Tap a frame to inspect",535,429,13,Stage.dim);
 }
}

