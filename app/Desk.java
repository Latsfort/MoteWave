package fr.thor.wiilien;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
class Desk {
 final Main m;
 final int surface=0xff162239,sub=0xff243551;
 final Button[] pages=new Button[2];
 final LinearLayout[] decks=new LinearLayout[2];
 final TextView[] names=new TextView[4],ids=new TextView[4],state=new TextView[4],battery=new TextView[4];
 final Remote[] art=new Remote[4];
 final Button[] modes=new Button[4];
 final Button[] options=new Button[4];
 Button stop,play;
 TextView caption;
 int current;
 int d(int n){return m.dp(n);}
 TextView label(String s,int size,int color){
   TextView t=new TextView(m);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;
 }
 LinearLayout box(LinearLayout parent,boolean vertical){
   LinearLayout b=new LinearLayout(m);b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);
   if(parent!=null)parent.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;
 }
 void gap(LinearLayout l,int n){l.addView(new View(m),d(n),d(n));}
 void flex(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void place(View v,int w,int h){
   v.setLayoutParams(new LinearLayout.LayoutParams(w<0?w:d(w),d(h),w==0?1:0));
 }
 static GradientDrawable bg(int col,int r,int stroke){
   GradientDrawable b=new GradientDrawable();b.setColor(col);b.setCornerRadius(r);if(stroke!=0)b.setStroke(2,stroke);return b;
 }
 static void style(Button b,int color,int text,int r){
   StateListDrawable s=new StateListDrawable();
   s.addState(new int[]{android.R.attr.state_pressed},bg(0xff506787,r,0xffffffff));
   s.addState(new int[]{android.R.attr.state_focused},bg(color,r,0xfff1f6ff));
   s.addState(new int[]{},bg(color,r,0));
   b.setBackground(s);b.setTextColor(text);b.setAllCaps(false);b.setTextSize(13);b.setTypeface(Typeface.create("sans-serif-medium",0));
   b.setMinWidth(0);b.setMinimumWidth(0);b.setStateListAnimator(null);
 }
 Button btn(LinearLayout p,String text,int w,int h,boolean accent,Runnable action){
   Button b=m.button(p,text,accent,action);b.setPadding(d(3),0,d(3),0);place(b,w,h);return b;
 }
 Desk(Main owner){
   m=owner;boolean narrow=m.getResources().getConfiguration().screenWidthDp<640;
   LinearLayout head=box(m.root,false);
   ImageView icon=new ImageView(m);icon.setImageResource(m.getApplicationInfo().icon);head.addView(icon,d(36),d(36));gap(head,7);
   TextView logo=label("MoteWave",18,m.white);logo.setTypeface(Typeface.DEFAULT_BOLD);head.addView(logo);gap(head,16);
   LinearLayout tabs=box(null,false);tabs.setBackground(bg(0xff111c30,d(13),0xff21324b));tabs.setPadding(d(3),d(3),d(3),d(3));
   for(int j=0;j<3;j++){final int k=j;m.nav[k]=btn(tabs,new String[]{"Joueurs","Connexion","Réglages"}[k],0,34,false,()->m.show(k));}
   if(!narrow)flex(head,tabs);
   m.relay=label("",13,m.teal);m.relay.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
   if(narrow){flex(head,m.relay);m.add(m.root,tabs);}else head.addView(m.relay,d(145),d(38));
   for(int j=0;j<3;j++){m.sections[j]=box(null,true);m.add(m.root,m.sections[j]);}
   m.page=m.sections[0];
   LinearLayout bar=box(m.page,false);place(bar,-1,42);
   TextView title=label("Mes manettes",18,m.white);title.setTypeface(Typeface.DEFAULT_BOLD);flex(bar,title);
   for(int i=0;i<2;i++){int k=i;pages[i]=btn(bar,i==0?"J1   /   J2":"J3   /   J4",80,30,false,()->select(k));gap(bar,3);}
   for(int i=0;i<2;i++){
     LinearLayout pair=decks[i]=box(m.page,narrow);
     for(int j=i*2;j<i*2+2;j++){
       if(j%2==1)gap(pair,12);
       card(pair,j,narrow);
     }
   }
   select(0);
   gap(m.page,11);
   LinearLayout dock=box(m.page,false);
   m.runButton=btn(dock,"Démarrer",0,45,false,()->m.start(false));gap(dock,8);
   stop=btn(dock,"Arrêter",0,45,false,()->m.stopService(new Intent(m,Bridge.class)));gap(dock,8);
   play=btn(dock,"▶   Jouer dans Dolphin",0,45,true,()->m.start(true));
   play.setTextSize(narrow?12:15);((LinearLayout.LayoutParams)play.getLayoutParams()).weight=1.6f;
   caption=label("",12,m.muted);caption.setGravity(Gravity.CENTER);m.page.addView(caption,-1,d(27));
 }
 void select(int n){
   current=n;
   for(int i=0;i<2;i++){
     decks[i].setVisibility(i==n?0:8);
     style(pages[i],i==n?sub:0,m.white,d(9));
   }
   for(Remote a:art)a.invalidate();
 }
 void card(LinearLayout pair,int j,boolean narrow){
   int color=Remote.colors[j];
   LinearLayout card=box(null,false);
   int h=Math.max(224,Math.min(265,m.getResources().getConfiguration().screenHeightDp-210));
   pair.addView(card,new LinearLayout.LayoutParams(narrow?-1:0,d(h),narrow?0:1));
   GradientDrawable panel=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(18+Color.red(color)/12,28+Color.green(color)/12,49+Color.blue(color)/12),0xff121e32});
   panel.setStroke(d(1),(color&0xffffff)|0x34000000);panel.setCornerRadius(d(19));card.setBackground(panel);
   card.setPadding(d(3),d(5),d(14),d(5));
   Remote remote=art[j]=new Remote(m,j);card.addView(remote,new LinearLayout.LayoutParams(0,-1,.76f));
   LinearLayout info=box(null,true);flex(card,info);
   LinearLayout first=box(info,false);
   names[j]=label("J"+(j+1),22,color);names[j].setTypeface(Typeface.DEFAULT_BOLD);flex(first,names[j]);
   battery[j]=label("",13,m.white);first.addView(battery[j]);
   ids[j]=label("",14,m.white);ids[j].setTypeface(Typeface.create("sans-serif-medium",0));info.addView(ids[j]);
   state[j]=label("",12,m.muted);state[j].setMinLines(2);info.addView(state[j]);
   gap(info,4);
   modes[j]=btn(info,"Visée",-1,34,false,()->choose(j));
   style(modes[j],0xff253751,color,d(10));
   gap(info,4);
   m.testPad[j]=btn(info,"Test et calibrage",-1,36,false,()->{
     Cal.Frame f=Bridge.live.get(j);
     if(Bridge.active&&f!=null)m.wizard=new Wizard(m,j,f);
     else m.show(1);
   });
   style(m.testPad[j],color,m.ink,d(10));
   gap(info,5);
   LinearLayout tools=box(info,false);
   m.buzz[j]=btn(tools,"Vibrer",0,34,false,()->{Bridge.buzz.set(j);Toast.makeText(m,"Test J"+(j+1),Toast.LENGTH_SHORT).show();});gap(tools,5);
   options[j]=btn(tools,"Détails",0,34,false,()->detail(j));
 }
 void choose(int j){
   Cal.Frame f=Bridge.live.get(j);
   if(f==null)return;
   String[] choices={"Automatique  •  IR → gyro → inclinaison","Barre IR  •  deux points requis","MotionPlus  •  sans barre","Inclinaison  •  bascule le poignet","Désactivée  •  boutons et gestes seuls"};
   new AlertDialog.Builder(m).setTitle("Visée de J"+(j+1))
     .setSingleChoiceItems(choices,f.mode,(dialog,i)->{
       m.settings.edit().putInt(Bridge.modeKey(f.id),i).apply();
       dialog.dismiss();
     }).setNegativeButton("Annuler",null)
     .setNeutralButton("Recentrer",(dialog,i)->Bridge.centerRequest.set(f.id)).show();
 }
 void detail(int j){
   Cal.Frame f=Bridge.live.get(j);
   if(f==null){m.show(1);return;}
   AlertDialog.Builder b=new AlertDialog.Builder(m).setTitle("Manette J"+(j+1))
     .setMessage((f.id.startsWith("temp-")?"Identifiant temporaire • réglages limités à cette connexion.\n":"")+Bridge.cards[j]+"\n\n"+(f.current==null?"Réglages manuels":"Calibrage personnalisé")+"\n"+(f.rested?"Gyroscope stable":"Gyroscope en observation"))
     .setNegativeButton("Fermer",null);
   b.setNeutralButton("Réinitialiser",(d,w)->m.resetOne(f));
   if(j>0)b.setPositiveButton("Passer en J1",(a,x)->new AlertDialog.Builder(m).setTitle("Échanger les places ?").setMessage("Pose les manettes à plat. La visée suit la manette. Les moteurs de Dolphin restent liés aux places.")
     .setPositiveButton("Échanger",(e,y)->Bridge.move.set(j)).setNegativeButton("Annuler",null).show());
   b.show();
 }
 void tick(int j,Cal.Frame f){
   boolean on=f!=null;
   int n=on?f.battery:-1;
   art[j].invalidate();
   battery[j].setText(n<0?"":n+" %");
   battery[j].setTextColor(n>=0&&n<=20?0xffffa475:m.white);
   if(n>=0){
     Bitmap b=Bitmap.createBitmap(d(23),d(12),Bitmap.Config.ARGB_8888);
     Canvas c=new Canvas(b);Paint p=new Paint(1);p.setColor(0xff8296b4);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d(1));
     c.drawRoundRect(d(1),d(1),d(20),d(11),d(2),d(2),p);p.setStyle(Paint.Style.FILL);c.drawRect(d(21),d(4),d(23),d(8),p);
     p.setColor(n<=20?0xffff915e:Remote.colors[j]);c.drawRect(d(3),d(3),d(3)+d(15)*n/100f,d(9),p);
     battery[j].setCompoundDrawablePadding(d(5));battery[j].setCompoundDrawablesWithIntrinsicBounds(new BitmapDrawable(m.getResources(),b),null,null,null);
   }else battery[j].setCompoundDrawables(null,null,null,null);
   ids[j].setText(on?"Wiimote   "+f.id.substring(f.id.length()-5):"Place libre");
   modes[j].setVisibility(on?0:8);
   if(on)modes[j].setText("Visée   •   "+Aim.names[f.mode]+"   ▾");
   String detail=!on?"":f.starting?"Calibrage…":f.mode==Aim.OFF?"Visée désactivée":f.pointing?
     Aim.names[f.source]+(f.source==Aim.IR?"  •  2 points":"  •  actif"):f.mode==Aim.IR?"Vise la barre IR":"Capteur indisponible";
   state[j].setText(on?detail+"\n"+(f.buttons.isEmpty()?f.current!=null?"Profil personnalisé":"Profil manuel":"Touches   "+f.buttons):"Appuie sur A pour\nréveiller ta manette.");
   m.testPad[j].setText(on?"Test et calibrage":"＋  Connecter");
   m.buzz[j].setVisibility(on?0:8);options[j].setVisibility(on?0:8);
 }
 void refresh(){
   boolean on=Bridge.active;
   m.relay.setText((on?"●   ":"○   ")+Bridge.status);m.relay.setTextColor(on?m.teal:m.muted);
   stop.setEnabled(on);stop.setAlpha(on?1:.4f);
   caption.setText(on?"Recalibrage  •  Pose les manettes à plat, bouton A vers le haut, pendant 3 secondes.":"Démarre le relais pour détecter les Wiimotes déjà associées.");
 }
}
