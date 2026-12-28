package app.psychopad.training;
import android.app.*;
import android.os.*;
import android.content.*;
import android.hardware.input.InputManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

import java.security.MessageDigest;
import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import static android.view.KeyEvent.*;
import static android.view.MotionEvent.*;

public class Main extends Activity implements InputManager.InputDeviceListener {
 
 static final int BG=0xff111322, CARD=0xff212539, FG=0xfff6f5ff, DIM=0xffb4bad2, MINT=0xff75ebce, VIOLET=0xff6750da;
 static final String[] labels={"Light punch","Medium punch","Heavy punch","Light kick","Medium kick","Heavy kick","Parry","Drive impact","Throw","Reset","Pause","Step","Toggle HUD","Save state","Restore","Add super","Left","Right","Up","Down","Record / save","Play / stop","Random / stop","Next slot","Dummy menu"};
 static final String[] keys={"U","I","O","J","K","L","IK","OL","UJ","Q","P","0","~","Z","X","2","A","D","W","S","R","V","Y","N","B"};
 static final int[] base={99,100,103,96,97,105,102,104,0,109,108,106,107,0,0,0,21,22,19,20,0,0,0,0,0};
 int[] map=base.clone();
 final Set<Integer> physical=new HashSet<>(),axes=new HashSet<>();
 final ArrayList<TextView> cells=new ArrayList<>();
 int waiting=-1,device=-1,screen=0;
 boolean stick=true,ready,mini;
 String last="",profile="default",padName="Connect a controller",script;
 TextView msg,head,live,menu;
 LinearLayout panel;
 Stage stage; boolean preparing;
 SharedPreferences prefs;Impacts sounds;
 InputManager im;
 FrameLayout root;
 Handler main=new Handler(Looper.getMainLooper());
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 void box(View v,int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));v.setBackground(g);}
 TextView label(String text,int size,int color){
  TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding(dp(7),dp(4),dp(7),dp(4));v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return v;
 }
 TextView button(String s,View.OnClickListener action){
  TextView v=label(s,14,FG);v.setMinHeight(dp(43));v.setGravity(Gravity.CENTER);v.setOnClickListener(action);v.setFocusable(true);box(v,CARD,10);return v;
 }
 LinearLayout line(boolean vertical){LinearLayout v=new LinearLayout(this);v.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
 void put(LinearLayout row,View v,int w,int h,float weight){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(v,lp);
 }
 void full(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 public void onWindowFocusChanged(boolean yes){super.onWindowFocusChanged(yes);if(yes)full();else release();}
 public void onCreate(Bundle b){
  super.onCreate(b);full();WindowManager.LayoutParams lp=getWindow().getAttributes();lp.preferredRefreshRate=60f;getWindow().setAttributes(lp);root=new FrameLayout(this);root.setBackgroundColor(BG);setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=28&&i.getDisplayCutout()!=null){DisplayCutout c=i.getDisplayCutout();v.setPadding(c.getSafeInsetLeft(),c.getSafeInsetTop(),c.getSafeInsetRight(),c.getSafeInsetBottom());}return i;});
  prefs=getSharedPreferences("layout",MODE_PRIVATE);sounds=new Impacts(this);boolean reversed=prefs.getBoolean("side",false);
  pick[0]=fighter(prefs.getString("p1",reversed?"alex":"dictator"));
  pick[1]=fighter(prefs.getString("dummy",reversed?"dictator":"alex"));
  im=(InputManager)getSystemService(INPUT_SERVICE);im.registerInputDeviceListener(this,main);findPad();
  home();
 }
 boolean game(InputDevice d){return d!=null&&(d.supportsSource(InputDevice.SOURCE_GAMEPAD)||d.supportsSource(InputDevice.SOURCE_JOYSTICK));}
 void findPad(){
  for(int id:im.getInputDeviceIds())if(game(im.getInputDevice(id))){select(im.getInputDevice(id));return;}
  device=-1;profile="default";padName="Connect a gamepad via Bluetooth or USB";load();
 }
 void select(InputDevice d){
  release();device=d.getId();profile=d.getDescriptor();padName=d.getName();load();
 }
 void load(){
  for(int i=0;i<map.length;i++)map[i]=prefs.getInt(profile+":"+i,base[i]);
  stick=prefs.getBoolean(profile+":stick",true);refresh();
 }
 void save(){
  SharedPreferences.Editor e=prefs.edit();
  for(int i=0;i<map.length;i++)e.putInt(profile+":"+i,map[i]);
  e.putBoolean(profile+":stick",stick).apply();
 }
 public void onInputDeviceAdded(int id){if(device<0&&game(im.getInputDevice(id)))select(im.getInputDevice(id));}
 public void onInputDeviceRemoved(int id){if(id==device){release();waiting=-1;findPad();}}
 public void onInputDeviceChanged(int id){if(device<0)onInputDeviceAdded(id);}
 void clear(){root.removeAllViews();cells.clear();head=null;msg=null;live=null;menu=null;waiting=-1;}
 void home(){
  screen=0;clear();ScrollView sc=new ScrollView(this);sc.setFillViewport(true);root.addView(sc);
  LinearLayout body=line(false);body.setPadding(dp(13),dp(10),dp(13),dp(10));sc.addView(body);
  LinearLayout a=line(true),b=line(true);put(body,a,0,-2,1.1f);put(body,b,0,-2,1);
  put(a,label("NATIVE   /   OFFLINE   •   60 Hz",12,MINT),-1,-2,0);
  put(a,label("PsychoPad",32,FG),-1,-2,0);
  head=label(padName,14,MINT);put(a,head,-1,-2,0);
  put(a,label("S4 December Update + Hotfix 1",14,FG),-1,-2,0);
  put(a,button("Controller setup   ›",v->bindings()),-1,48,0);
  put(a,button("Input monitor",v->play(true)),-1,44,0);
  put(b,label("MATCHUP     /     " + Roster.name.length + " fighters",13,DIM),-1,-2,0);
  LinearLayout row=line(false);put(b,row,-1,-2,0);matchup(row,true);repaint();
  put(b,button("Choose fighters",v->chooseScreen(0)),-1,46,0);
  launch=button("Start training   →",v->start());box(launch,VIOLET,10);put(b,launch,-1,50,0);
  put(b,label("A   Choose fighters      Menu   Train",12,DIM),-1,-2,0);
 }

 static final int PURPLE=0xffb9a8ff;
 final int[] pick=new int[2];
 int choosing,cursor,cols;
 final ArrayList<TextView> tiles=new ArrayList<>();
 final TextView[] sides=new TextView[2];
 final Set<Integer> cached=new HashSet<>();
 TextView launch;
 int fighter(String code){
  int i=Arrays.asList(Roster.key).indexOf(code);return Math.max(0,i);
 }
 void remember(){
  prefs.edit().putString("p1",Roster.key[pick[0]]).putString("dummy",Roster.key[pick[1]]).apply();
 }
 void matchup(LinearLayout row,boolean home){
  for(int j=0;j<2;j++){
   final int side=j;
   TextView v=button("",a->{if(home)chooseScreen(side);else changeSide(side);});
   sides[j]=v;v.setTextSize(home?16:14);v.setPadding(dp(2),0,dp(2),0);
   put(row,v,0,home?76:52,1);
   if(j==0){TextView flip=button("⇄",a->{int tmp=pick[0];pick[0]=pick[1];pick[1]=tmp;remember();cursor=pick[choosing];repaint();});
    flip.setContentDescription("Swap fighters");flip.setTextSize(24);flip.setPadding(0,0,0,0);put(row,flip,43,48,0);}
  }
 }
 void style(TextView t,int fill,int border){
  GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(9));d.setColor(fill);
  if(border!=0)d.setStroke(dp(2),border);
  t.setBackground(d);
 }
 void repaint(){
  for(int j=0;j<2;j++){
   int tone=j==0?PURPLE:MINT;
   TextView t=sides[j];
   t.setText((j==0?"P1":"DUMMY")+"\n"+Roster.name[pick[j]]);
   t.setTextColor(tone);
   style(t,j==0?0xff322958:0xff163e40,screen==3&&choosing==j?tone:0);
  }
  if(screen!=3)return;
  for(int i=0;i<tiles.size();i++){
   TextView t=tiles.get(i);
   boolean p=pick[0]==i,q=pick[1]==i;
   String name=i==Roster.name.length?"Random":Roster.name[i];
   t.setText((p&&q?"P1 + D  ":p?"P1  ":q?"D  ":"")+name);
   t.setTextColor(p&&q?FG:p?PURPLE:q?MINT:i==Roster.name.length?DIM:FG);
   style(t,p&&q?0xff444365:p?0xff322958:q?0xff163e40:CARD,cursor==i?(choosing==0?PURPLE:MINT):0);
  }
  if(msg!=null)msg.setText((choosing==0?"Choose P1":"Choose dummy")+"    •    LB / RB  switch side     A  select     Menu  train");
 }
 void changeSide(int side){
  choosing=side;cursor=pick[side];repaint();reveal();
 }
 void reveal(){
  if(cursor<tiles.size()){
   TextView t=tiles.get(cursor);
   t.requestRectangleOnScreen(new Rect(0,0,t.getWidth(),t.getHeight()),true);
  }
 }
 void selectTile(int index){
  if(preparing)return;
  pick[choosing]=index==Roster.name.length?new Random().nextInt(Roster.name.length):index;
  remember();
  if(choosing==0)changeSide(1);else {cursor=pick[1];repaint();}
 }
 void chooseScreen(int side){
  if(preparing)return;
  release();clear();screen=3;choosing=side;cursor=pick[side];tiles.clear();
  LinearLayout body=line(true);body.setPadding(dp(7),dp(4),dp(7),dp(5));root.addView(body);
  LinearLayout row=line(false);put(body,row,-1,-2,0);
  put(row,button("‹ Back",a->home()),68,48,0);
  matchup(row,false);
  launch=button("Train  →",v->start());box(launch,VIOLET,10);put(row,launch,96,49,0);
  msg=label("",12,DIM);put(body,msg,-1,-2,0);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);put(body,scroll,-1,0,1);
  LinearLayout grid=line(true);scroll.addView(grid);
  cols=getResources().getConfiguration().screenWidthDp>=675?6:5;
  for(int i=0;i<=Roster.name.length;i++){
   if(i%cols==0){row=line(false);put(grid,row,-1,49,1);}
   final int index=i;
   TextView t=button("",v->selectTile(index));t.setTextSize(14);t.setPadding(dp(2),0,dp(2),0);
   t.setSingleLine();t.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   t.setMinHeight(0);put(row,t,0,-1,1);tiles.add(t);
  }
  int empty=(cols-tiles.size()%cols)%cols;
  for(int i=0;i<empty;i++)put(row,new Space(this),0,-1,1);
  repaint();scroll.post(()->reveal());
 }
 void nav(int k){
  if(preparing)return;
  if(screen==0){
   if(k==108)start();
   else if(k==96||k==102||k==103||k==21||k==22)chooseScreen(k==103||k==22?1:0);
   return;
  }
  if(screen!=3)return;
  switch(k){
   case 97:home();return;
   case 108:start();return;
   case 102:changeSide(0);return;
   case 103:changeSide(1);return;
   case 96:selectTile(cursor);return;
   case 21:cursor--;break;
   case 22:cursor++;break;
   case 19:case 20:cursor=RosterGrid.vertical(cursor,cols,tiles.size(),k==20);break;
   default:return;
  }
  cursor=(cursor+tiles.size())%tiles.size();repaint();reveal();
 }

 String name(int k){
  switch(k){case 0:return "Unbound";case 96:return "A";case 97:return "B";case 99:return "X";case 100:return "Y";case 102:return "LB";case 103:return "RB";case 104:return "LT";case 105:return "RT";case 106:return "LS";case 107:return "RS";case 108:return "Menu";case 109:return "View";}
  return KeyEvent.keyCodeToString(k).replace("KEYCODE_","").replace("BUTTON_","").replace('_',' ');
 }
 void bindings(){if(stage!=null)stage.suspend();
  release();screen=1;clear();LinearLayout body=line(true);body.setPadding(dp(8),dp(4),dp(8),dp(4));root.addView(body);
  LinearLayout bar=line(false);put(body,bar,-1,-2,0);head=label(padName,13,MINT);head.setSingleLine(true);head.setEllipsize(android.text.TextUtils.TruncateAt.END);put(bar,head,0,-2,1);
  put(bar,button("Defaults",v->{new AlertDialog.Builder(this).setTitle("Restore default bindings?").setMessage("Only the selected controller will change.").setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,i)->{map=base.clone();stick=true;save();bindings();}).show();}),88,43,0);
  TextView done=button("Done",v->resumePage());box(done,VIOLET,9);put(bar,done,72,43,0);
  msg=label("",14,FG);put(body,msg,-1,-2,0);
  ScrollView sc=new ScrollView(this);put(body,sc,-1,0,1);LinearLayout grid=line(true);sc.addView(grid);
  int cols=getResources().getConfiguration().screenWidthDp>=740?4:3;LinearLayout row=null;
  for(int j=0;j<map.length;j++){
   if(j%cols==0){row=line(false);put(grid,row,-1,-2,0);}
   final int i=j;TextView t=button("",v->{waiting=waiting==i?-1:i;refresh();});
   t.setOnLongClickListener(v->{map[i]=0;waiting=-1;save();refresh();msg.setText(labels[i]+" unbound");return true;});cells.add(t);put(row,t,0,56,1);
  }
  LinearLayout bot=line(false);put(body,bot,-1,-2,0);
  CheckBox cb=new CheckBox(this);cb.setChecked(stick);cb.setText("Left stick");cb.setOnCheckedChangeListener((v,on)->{stick=on;save();});put(bot,cb,-2,-2,0);
  put(bot,label("Hold a tile to clear. Changes save automatically.",12,DIM),0,-2,1);
  refresh();
 }
 void refresh(){
  if(head!=null)head.setText(padName);
  if(msg!=null)msg.setText(waiting<0?"Tap an action, then press a button. Conflicts swap bindings.":"Press a button for "+labels[waiting]+"   ·   Tap again to cancel");
  for(int i=0;i<cells.size();i++){
   TextView t=cells.get(i);boolean test=pressed(map[i]);box(t,i==waiting?VIOLET:test?0xff227563:CARD,9);
   t.setText(labels[i]+"\n"+(i==waiting?"Listening…":name(map[i])));t.setTextColor(test||i==waiting?Color.WHITE:map[i]==0?DIM:FG);
  }
 }
 void bind(int key){
  int i=waiting,other=-1;
  for(int j=0;j<map.length;j++)if(map[j]==key)other=j;
  if(other>=0)map[other]=map[i];map[i]=key;waiting=-1;save();refresh();
  msg.setText(labels[i]+"  →  "+name(key)+(other>=0&&other!=i?"     •     "+labels[other]+"  →  "+name(map[other]):"     ✓"));
 }
 boolean pressed(int k){return physical.contains(k)||axes.contains(k);}
 void release(){physical.clear();axes.clear();emit("");}
 void emit(String now){
  if(now.equals(last))return;if(stage!=null&&ready)stage.input(now,last);last=now;
  
 }
 void changed(){
  if(screen==1){CharSequence notice=msg.getText();refresh();msg.setText(notice);return;}
  if(screen!=2||!ready)return;
  String s="";
  for(int i=0;i<keys.length;i++)if(pressed(map[i]))for(char k:keys[i].toCharArray())if(s.indexOf(k)<0)s+=k;
  if(s.contains("A")&&s.contains("D"))s=s.replace("A","").replace("D","");
  if(s.contains("W")&&s.contains("S"))s=s.replace("W","").replace("S","");
  if(s.contains("B")&&!last.contains("B")&&!stage.lab&&!stage.tape.busy()){dummyMenu();return;}
  emit(s);
 }
 public boolean dispatchKeyEvent(KeyEvent e){
  int k=e.getKeyCode();if(screen==4){if(k==KEYCODE_BUTTON_A&&getCurrentFocus() instanceof TextView){if(e.getAction()==KeyEvent.ACTION_UP)getCurrentFocus().performClick();return true;}if(k==KEYCODE_BUTTON_B){if(e.getAction()==KeyEvent.ACTION_UP)resumePage();return true;}return super.dispatchKeyEvent(e);}boolean pad=game(e.getDevice())||e.isFromSource(InputDevice.SOURCE_GAMEPAD)||KeyEvent.isGamepadButton(k);
  if((pad||e.isFromSource(InputDevice.SOURCE_DPAD))&&(KeyEvent.isGamepadButton(k)||k>=19&&k<=22||k==KEYCODE_BUTTON_MODE)){
   if(e.getDeviceId()!=device&&game(e.getDevice()))select(e.getDevice());
   boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
   if(e.getRepeatCount()>0)return true;
   boolean prior=pressed(k);
   if(down)physical.add(k);else physical.remove(k);
   if(screen==1&&waiting>=0&&down&&!prior){bind(k);return true;}
   if(screen==0||screen==3){if(down&&!prior)nav(k);return true;}
   changed();return true;
  }
  return super.dispatchKeyEvent(e);
 }
 public boolean dispatchGenericMotionEvent(MotionEvent e){
  if(screen==4||!e.isFromSource(InputDevice.SOURCE_JOYSTICK))return super.dispatchGenericMotionEvent(e);
  if(e.getDeviceId()!=device&&game(e.getDevice()))select(e.getDevice());
  Set<Integer> newer=new HashSet<>();
  float x=e.getAxisValue(AXIS_HAT_X),y=e.getAxisValue(AXIS_HAT_Y);
  if(stick&&waiting<0){if(x==0)x=e.getAxisValue(AXIS_X);if(y==0)y=e.getAxisValue(AXIS_Y);}
  if(x<-.48f)newer.add(21);if(x>.48f)newer.add(22);if(y<-.48f)newer.add(19);if(y>.48f)newer.add(20);
  if(Math.max(e.getAxisValue(AXIS_LTRIGGER),e.getAxisValue(AXIS_BRAKE))>.45f)newer.add(104);
  if(Math.max(e.getAxisValue(AXIS_RTRIGGER),e.getAxisValue(AXIS_GAS))>.45f)newer.add(105);
  if(!newer.equals(axes)){
   int fresh=0;for(int k:newer)if(!pressed(k))fresh=k;
   axes.clear();axes.addAll(newer);
   if(screen==0||screen==3){if(fresh!=0)nav(fresh);return true;}
   if(screen==1&&waiting>=0&&fresh!=0)bind(fresh);else changed();
  }
  return true;
 }
 final String[] files=Roster.f,hashes=Roster.hash;
 boolean valid(File f,int idx)throws Exception{
  if(!f.isFile())return false;
  MessageDigest md=MessageDigest.getInstance("SHA-256");
  try(InputStream in=new BufferedInputStream(new FileInputStream(f))){
   byte[] buf=new byte[65536];int n;
   while((n=in.read(buf))!=-1)md.update(buf,0,n);
  }
  StringBuilder hex=new StringBuilder();
  for(byte b:md.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
  return hashes[idx].equals(hex.toString());
 }
 void start(){
  if(preparing)return;
  if(cached.contains(pick[0])&&cached.contains(pick[1])){play(false);return;}
  final int[] pair=pick.clone(); final int from=screen; launch.setText("Loading…");
  preparing=true;
  new Thread(()->{
   boolean ok=false;
   try{
    for(int i:pair){
     File f=new File(getFilesDir(),files[i]);
     if(valid(f,i))continue;
     File tmp=new File(getFilesDir(),files[i]+".tmp");
     try(InputStream in=getAssets().open(files[i]);FileOutputStream out=new FileOutputStream(tmp)){
      byte[] buf=new byte[65536];int n;
      while((n=in.read(buf))!=-1)out.write(buf,0,n);
     }
     if(!valid(tmp,i)||!tmp.renameTo(f))throw new IOException();
    }
    ok=true;
   }catch(Exception e){android.util.Log.e("PsychoPad","Could not prepare bundled data",e);}
   boolean success=ok;
   main.post(()->{
    preparing=false;if(success){cached.add(pair[0]);cached.add(pair[1]);}
    if(isDestroyed()||isFinishing()||screen!=from)return;
    launch.setText(from==3?"Train  →":"Start training   →");if(!Arrays.equals(pick,pair))return;
    if(success)play(false);
    else Toast.makeText(this,"Could not prepare training data. Check free storage and retry.",Toast.LENGTH_LONG).show();
   });
  }).start();
 }
 void play(boolean monitor){
  release();mini=false;
  try{stage=new Stage(this,monitor);training();}
  catch(Exception e){stage=null;home();Toast.makeText(this,"Training data could not be opened",Toast.LENGTH_LONG).show();}
 }
 TextView dummyButton,resetButton;
 void tapeButton(){
  if(stage==null||stage.lab||screen!=2||dummyButton==null||resetButton==null)return;
  DummyTape t=stage.tape;
  dummyButton.setText(t.recording?"Save "+(t.slot+1):t.playing?"Stop":"Dummy");
  resetButton.setText(t.recording?"Cancel":"Reset");
  box(dummyButton,t.recording?0xffa73455:t.playing?0xff196b5a:CARD,10);
 }
 void reversalMenu(){
  if(stage==null||stage.lab||stage.tape.busy())return;
  DummyTape t=stage.tape;Reversals r=t.rev;
  clear();screen=4;
  LinearLayout page=line(true);page.setPadding(dp(9),dp(3),dp(9),dp(3));root.addView(page);
  LinearLayout header=line(false);put(page,header,-1,-2,0);
  put(header,label("Reversals   /   "+Roster.name[stage.picks[1]],17,MINT),0,-2,1);
  TextView buffer=button("",v->{r.buffer=!r.buffer;r.save();((TextView)v).setText(r.buffer?"Buffer on":"Buffer off");box(v,r.buffer?0xff196b5a:CARD,10);});
  buffer.setText(r.buffer?"Buffer on":"Buffer off");box(buffer,r.buffer?0xff196b5a:CARD,10);put(header,buffer,-2,42,0);
  put(header,button("Recordings",v->dummyMenu()),-2,42,0);
  put(header,button("Done",v->resumePage()),76,42,0);
  ScrollView sc=new ScrollView(this);put(page,sc,-1,0,1);
  LinearLayout body=line(true);sc.addView(body);
  LinearLayout tabs=line(false);put(body,tabs,-1,-2,0);
  TextView[] tab=new TextView[3],clips=new TextView[8];
  int[] active={0};
  for(int i=0;i<3;i++){tab[i]=button("",null);tab[i].setTextSize(13);put(tabs,tab[i],0,54,1);}
  LinearLayout adjust=line(false);put(body,adjust,-1,-2,0);
  TextView toggle=button("",null);put(adjust,toggle,0,42,1.25f);
  TextView down10=button("-10",null),down=button("-1",null),up=button("+1",null),up10=button("+10",null);
  TextView delay=label("",14,FG);delay.setGravity(Gravity.CENTER);
  put(adjust,down10,0,42,.7f);put(adjust,down,0,42,.7f);put(adjust,delay,0,42,1.4f);
  put(adjust,up,0,42,.7f);put(adjust,up10,0,42,.7f);
  final int[] group={1};
  for(int i=0;i<8;i++)if(t.length(i)>0)group[0]=0;
  String[] categories={"Slots","Specials","OD","Supers"};
  TextView[] filters=new TextView[4];
  LinearLayout bar=line(false);put(body,bar,-1,-2,0);
  for(int i=0;i<4;i++){filters[i]=button("",null);put(bar,filters[i],0,40,1);}
  TextView clear=button("Clear",null);put(bar,clear,68,40,0);
  LinearLayout[] grids=new LinearLayout[4];
  TextView[] options=new TextView[r.presets.length];
  for(int g=0;g<4;g++){
   grids[g]=line(true);put(body,grids[g],-1,-2,0);
   LinearLayout row=null;int cells=0;
   for(int i=0;i<(g==0?8:options.length);i++){
    if(g!=0&&r.presets[i].group!=g)continue;
    if(cells++%4==0){row=line(false);put(grids[g],row,-1,-2,0);}
    TextView item=button("",null);item.setTextSize(13);item.setPadding(dp(1),0,dp(1),0);put(row,item,0,51,1);
    if(g==0)clips[i]=item;else options[i]=item;
   }
   while(cells++%4!=0)put(row,new Space(this),0,51,1);
  }
  TextView hint=label("",13,DIM);put(body,hint,-1,-2,0);
  put(body,label("Commands face right and mirror automatically. Buffer on times the attack for recovery plus delay. Use Dummy + Set for meters and stocks.",12,DIM),-1,-2,0);
  Runnable paint=()->{
   int k=active[0];
   for(int i=0;i<3;i++){
    tab[i].setText(Reversals.NAME[i]+"\n"+r.summary(i));box(tab[i],i==k?VIOLET:CARD,10);
    tab[i].setTextColor(i!=k&&r.on(i)?MINT:FG);
   }
   toggle.setText(r.on(k)?"Enabled":"Off");toggle.setEnabled(r.count(k)>0);
   box(toggle,r.on(k)?0xff196b5a:CARD,10);
   delay.setText("Delay  "+r.delay[k]+"f");
   int[] counts={Integer.bitCount(r.masks[k]),0,0,0};
   for(int i=0;i<8;i++){
    boolean used=t.length(i)>0,selected=(r.masks[k]&(1<<i))!=0;
    clips[i].setText("Slot "+(i+1)+(selected?"  \u2713":"")+"\n"+(used?t.length(i)+"f":"Empty"));
    clips[i].setEnabled(used);clips[i].setAlpha(used?1f:.44f);
    box(clips[i],selected?0xff196b5a:CARD,9);
   }
   for(int i=0;i<options.length;i++){
    Presets p=r.presets[i];boolean checked=(r.chosen[k]&(1<<i))!=0;
    if(checked)counts[p.group]++;
    options[i].setText(p.title+(checked?" \u2713":"")+(p.detail.isEmpty()?"":"\n"+p.detail));
    box(options[i],checked?0xff196b5a:CARD,9);
   }
   for(int i=0;i<4;i++){
    filters[i].setText(categories[i]+(counts[i]==0?"":"  "+counts[i]));
    filters[i].setTextColor(group[0]==i?MINT:FG);
    box(filters[i],group[0]==i?0xff303d54:CARD,9);
    grids[i].setVisibility(i==group[0]?View.VISIBLE:View.GONE);
   }
   hint.setText("Select one response or mix several for random playback. Clear removes selections for "+Reversals.NAME[k]+" only.");
  };
  for(int j=0;j<4;j++){final int g=j;filters[j].setOnClickListener(v->{group[0]=g;paint.run();});}
  for(int j=0;j<options.length;j++){final int i=j;options[j].setOnClickListener(v->{r.togglePreset(active[0],i);paint.run();});}
  clear.setOnClickListener(v->{r.masks[active[0]]=r.chosen[active[0]]=0;r.save();paint.run();});

  for(int i=0;i<3;i++){final int k=i;tab[i].setOnClickListener(v->{active[0]=k;paint.run();});}
  for(int i=0;i<8;i++){final int k=i;clips[i].setOnClickListener(v->{r.toggle(active[0],k);paint.run();});}
  toggle.setOnClickListener(v->{r.enabled^=1<<active[0];r.save();paint.run();});
  int step=0;
  for(TextView b:new TextView[]{down10,down,up,up10}){
   final int delta=new int[]{-10,-1,1,10}[step++];
   b.setOnClickListener(v->{int k=active[0];r.delay[k]=Math.min(Reversals.MAX_DELAY,Math.max(0,r.delay[k]+delta));r.save();paint.run();});
  }
  paint.run();dummyFocus(page);full();if(!page.isInTouchMode())tab[0].requestFocus();
 }

 void dummyFocus(LinearLayout page){
  for(View item:page.getFocusables(View.FOCUS_FORWARD)){
   if(!(item instanceof TextView))continue;
   GradientDrawable outline=new GradientDrawable();outline.setColor(Color.TRANSPARENT);
   outline.setStroke(dp(2),MINT);outline.setCornerRadius(dp(10));
   StateListDrawable focus=new StateListDrawable();focus.addState(new int[]{android.R.attr.state_focused},outline);
   item.setForeground(focus);
  }
 }
 void dummyMenu(){
  if(stage==null||stage.lab)return;
  Stage game=stage;DummyTape t=game.tape;
  if(t.busy()){t.stop(true);return;}
  game.suspend();release();screen=4;clear();
  LinearLayout page=line(true);page.setPadding(dp(9),dp(3),dp(9),dp(3));root.addView(page);
  LinearLayout title=line(false);put(page,title,-1,-2,0);
  put(title,label("Dummy   /   "+Roster.name[game.picks[1]],17,MINT),0,-2,1);
  TextView idle=button("Idle   "+game.dummyNames[game.mode],v->{
   new AlertDialog.Builder(this).setTitle("Default dummy action").setSingleChoiceItems(game.dummyNames,game.mode,(d,i)->{
    game.mode=i;((TextView)v).setText("Idle   "+game.dummyNames[i]);d.dismiss();
   }).show();
  });
  TextView reversal=button("Reversals"+(t.rev.enabled!=0?"  \u2022":""),v->reversalMenu());reversal.setTextColor(MINT);put(title,reversal,-2,42,0);
  put(title,idle,-2,42,0);
  put(title,button("Done",v->resumePage()),76,42,0);
  ScrollView scroll=new ScrollView(this);put(page,scroll,-1,0,1);
  LinearLayout body=line(true);scroll.addView(body);
  TextView[] slots=new TextView[DummyTape.SLOTS];
  LinearLayout row=null;
  for(int j=0;j<slots.length;j++){
   if(j%4==0){row=line(false);put(body,row,-1,-2,0);}
   slots[j]=button("",null);put(row,slots[j],0,58,1);
  }
  LinearLayout actions=line(false),settings=line(false);
  put(body,actions,-1,-2,0);put(body,settings,-1,-2,0);
  TextView record=button("",null),play=button("",null),shuffle=button("",null),erase=button("Clear",null);
  TextView include=button("",null),loop=button("",null),gap=button("",null);
  put(actions,record,0,44,1);put(actions,play,0,44,1);put(actions,shuffle,0,44,1.2f);put(actions,erase,0,44,.72f);
  put(settings,include,0,44,1.35f);put(settings,loop,0,44,1);put(settings,gap,0,44,1);
  put(body,label("Record takes control of the dummy on your first input. Tap Save or Cancel within 20 seconds. Full slots save automatically.",13,DIM),-1,-2,0);
  put(body,label("Random picks from marked slots. Loop repeats with the chosen neutral gap. Inputs mirror when starting on the other side.",13,DIM),-1,-2,0);
  Runnable paint=()->{
   reversal.setText("Reversals"+(t.rev.enabled!=0?"  \u2022":""));
   int s=t.selected;boolean filled=t.length(s)>0;
   for(int i=0;i<slots.length;i++){
    int f=t.length(i);boolean marked=(t.pool&(1<<i))!=0;
    slots[i].setText("Slot "+(i+1)+(marked?"   \u2022 Random":"")+"\n"+(f==0?"Empty":f+"f   /   "+String.format(java.util.Locale.ROOT,"%.2f s",f/60f)));
    slots[i].setTextSize(13);
    slots[i].setTextColor(i==s?FG:marked?MINT:f>0?FG:DIM);
    box(slots[i],s==i?VIOLET:CARD,10);
   }
   record.setText((filled?"Replace ":"Record ")+(s+1));box(record,0xffa73455,10);
   play.setText("Play "+(s+1));shuffle.setText("Random  ("+Integer.bitCount(t.pool)+")");
   box(play,0xff196b5a,10);box(shuffle,0xff196b5a,10);
   include.setText("In random   "+((t.pool&(1<<s))==0?"Off":"On"));
   loop.setText("Loop   "+(t.loop?"On":"Off"));gap.setText("Gap   "+DummyTape.GAPS[t.gap]+"f");
   for(TextView b:new TextView[]{play,erase,include,shuffle}){
    boolean active=b==shuffle?t.pool!=0:filled;b.setEnabled(active);b.setAlpha(active?1f:.4f);
   }
  };
  for(int j=0;j<slots.length;j++){
   final int i=j;slots[i].setOnClickListener(v->{t.select(i);paint.run();});

  }
  record.setOnClickListener(v->{
   if(t.length(t.selected)==0){t.record();resumePage();return;}
   new AlertDialog.Builder(this).setTitle("Replace slot "+(t.selected+1)+"?")
    .setMessage("The current recording stays until you save or reach 20 seconds.")
    .setNegativeButton("Cancel",null).setPositiveButton("Record",(d,i)->{t.record();resumePage();}).show();
  });
  erase.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Clear slot "+(t.selected+1)+"?")
    .setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,i)->{t.erase();paint.run();}).show());
  play.setOnClickListener(v->{if(t.play(false))resumePage();});
  shuffle.setOnClickListener(v->{if(t.play(true))resumePage();});
  include.setOnClickListener(v->{t.include();paint.run();});
  loop.setOnClickListener(v->{t.loop=!t.loop;t.options();paint.run();});
  gap.setOnClickListener(v->{t.gap=(t.gap+1)%DummyTape.GAPS.length;t.options();paint.run();});
  dummyFocus(page);
  paint.run();full();if(!page.isInTouchMode())slots[t.selected].requestFocus();
 }

 void training(){
  clear();screen=2;ready=true;root.addView(stage);stage.requestFocus();full();
  panel=line(false);panel.setPadding(dp(3),0,dp(3),0);box(panel,0xec111322,12);
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);lp.setMargins(dp(2),0,dp(2),dp(2));root.addView(panel,lp);
  dummyButton=resetButton=null;
  if(!mini){
   String[] captions={"HUD","Reset","Pause","+1f","Dummy","Controls","Exit"};
   String codes="~QP0B";
   for(int i=0;i<captions.length;i++){
    if(stage.lab&&(i==0||i==4))continue;if(i==0&&getResources().getConfiguration().screenWidthDp<620)continue;
    final int j=i;TextView tool=button(captions[i],v->{if(j==5)bindings();else if(j==6)exitGame();else stage.action(codes.charAt(j));});if(j==4)dummyButton=tool;if(j==1)resetButton=tool;put(panel,tool,-2,42,0);
   }
  }
  tapeButton();
  put(panel,button(mini?"Pad":"−",v->{mini=!mini;training();}),42,42,0);
 }
 void meters(int side){
  if(stage==null||stage.lab||screen!=2)return;
  Stage game=stage;release();game.suspend();
  ArrayList<String> choices=new ArrayList<>();
  ArrayList<Integer> commands=new ArrayList<>();
  if(side==0){
   choices.add("Full health, Drive and Super");commands.add(5);
   choices.add("Critical Art   /   20% health, full meters");commands.add(6);
   choices.add("Empty Super gauge");commands.add(7);
  }
  if(side==1){
   choices.add("Full health, Drive and Super");commands.add(24);
   choices.add("Critical Art   /   20% health, full meters");commands.add(25);
   choices.add("Empty Super gauge");commands.add(26);
   String key=Roster.key[game.picks[1]];
   if(key.equals("jamie")||key.equals("kimberly")||key.equals("manon")){
    choices.add(key.equals("jamie")?"Set drinks to 4":key.equals("kimberly")?"Set cans to 2":"Set medals to 5");commands.add(27);
    choices.add(key.equals("manon")?"Reset medals to 1":"Clear stock");commands.add(28);
   }
  }
  choices.add("Start burnout");commands.add(18+side);
  choices.add("Refill Drive");commands.add(20+side);
  if(side==0&&game.fighter.equals("ingrid")){
   choices.add("Set stock to 4");commands.add(8);choices.add("Clear stock");commands.add(9);
  }
  if(side==0&&game.fighter.equals("yasmine")){
   choices.add("Ready one Bayani move");commands.add(8);choices.add("Clear single-use Bayani");commands.add(9);
  }
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle((side==0?"P1":"Dummy")+"   /   "+Roster.name[pick[side]])
   .setItems(choices.toArray(new String[0]),(d,i)->{
     if(stage!=game)return;
     Stage.command(commands.get(i));
     game.data[2]=Stage.command(16);game.data[3]=Stage.command(15);
     game.data[4]=Stage.command(17);game.data[13]=Stage.command(23);
     game.feedback.burn=Stage.command(22);
     game.invalidate();
   }).setNegativeButton("Cancel",null).create();
  dialog.setOnDismissListener(d->{if(stage==game&&screen==2&&!isFinishing()){game.activate();full();}});
  dialog.show();
 }

 void resumePage(){release();if(stage==null)home();else training();}
 void exitGame(){if(stage.lab){dispose();home();return;}new AlertDialog.Builder(this).setTitle("End this session?").setMessage("Your controller layout stays saved.").setNegativeButton("Keep playing",null).setNeutralButton("Change fighters",(d,i)->{dispose();chooseScreen(0);}).setPositiveButton("Exit",(d,i)->{dispose();home();}).show();}
 void dispose(){release();ready=false;if(stage!=null){root.removeView(stage);stage.destroy();stage=null;}}
 public void onBackPressed(){if(waiting>=0){waiting=-1;refresh();}else if(screen==3)home();else if(screen==1||screen==4)resumePage();else if(screen==2)exitGame();else super.onBackPressed();}
 protected void onPause(){release();if(stage!=null)stage.suspend();super.onPause();}
 protected void onResume(){super.onResume();if(stage!=null&&screen==2)stage.activate();full();}
 protected void onDestroy(){im.unregisterInputDeviceListener(this);dispose();sounds.close();super.onDestroy();}
}


