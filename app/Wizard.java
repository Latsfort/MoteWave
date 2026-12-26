package fr.thor.wiilien;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.util.*;

final class Wizard extends Dialog implements Runnable {
 final Main m;
 final int slot;
 final String id,key;
 final TextView title,hint,stats;
 final Button next,side,extra;
 final Scope scope;
 int step=-1; // test, rest, pitch, yaw, roll, review, targets
 Cal draft;
 Cal.Rest rest;
 long start,last;
 int na,ng;
 boolean recording,held,tilt;
 int candidate;
 long stableFrom;
 String gesture(){return tilt&&step==2?moves[3]:moves[step];}
 float[] angle=new float[3];
 float x,y;
 String notice="";
 static final int[] axis={0,2,0,1};
 static final String[] moves={"","Lève la pointe","Tourne la pointe à droite","Incline le bord droit vers le bas"};
 static final String[] targets={"centre","coin supérieur gauche","coin supérieur droit","coin inférieur droit","coin inférieur gauche"};
 int target;
 float[] xs=new float[5],ys=new float[5];
 boolean optical;
 Wizard(Main main,int i,Cal.Frame f){
   super(main,android.R.style.Theme_Material_NoActionBar_Fullscreen);
   m=main;slot=i;id=f.id;key=Bridge.key(id);
   LinearLayout root=new LinearLayout(m);root.setOrientation(LinearLayout.VERTICAL);
   int pad=m.dp(12);root.setPadding(pad,pad,pad,pad);root.setBackgroundColor(m.ink);
   title=text(root,18,m.teal);hint=text(root,15,m.white);
   scope=new Scope();root.addView(scope,new LinearLayout.LayoutParams(-1,0,1));
   stats=text(root,14,m.muted);
   LinearLayout row=m.row(root);
   m.weight(m.button(row,"Fermer",false,this::dismiss));
   side=m.button(row,"",false,this::secondary);m.weight(side);
   extra=m.button(row,"",false,this::other);m.weight(extra);
   next=m.button(row,"",true,this::advance);m.weight(next);
   setContentView(root);
   setOnDismissListener(d->{Bridge.watch=-1;m.handler.removeCallbacks(this);});
   Bridge.watch=i;show();run();
 }
 TextView text(LinearLayout box,int size,int color){
   TextView t=new TextView(m);t.setTextColor(color);t.setTextSize(size);box.addView(t);return t;
 }
 Cal.Frame frame(){
   Cal.Frame f=Bridge.live.get(slot);
   return Bridge.active&&f!=null&&id.equals(f.id)&&SystemClock.elapsedRealtime()-f.time<800?f:null;
 }
 void go(int s){
   step=s;recording=false;notice="";x=y=0;last=0;Arrays.fill(angle,0);
 }
 void secondary(){
   if(step==-1){Bridge.buzz.set(slot);return;}
   if(step==4){go(0);return;}
   if(step==5){go(4);return;}
   go(-1);draft=null;
 }
 void other(){
   Cal.Frame f=frame();if(f==null)return;
   if(step==-1){
     new AlertDialog.Builder(m).setTitle("Retirer le calibrage de J"+(slot+1)+" ?")
       .setMessage("Les réglages manuels reprendront effet. Pose la manette à plat trois secondes.")
       .setPositiveButton("Retirer",(d,w)->{m.settings.edit().remove(key).apply();dismiss();})
       .setNegativeButton("Annuler",null).show();return;
   }
   if(step==4){
     optical=f.source==Aim.IR&&f.tracked;target=0;held=f.held;go(5);
   }else if(step>0&&step<4){
     go(4);notice="Axes restants conservés. Vérifie le résultat avant de valider.";
   }else if(step==5){target=0;x=y=0;notice="";}
 }
 void advance(){
   Cal.Frame f=frame();if(f==null)return;
   if(step==-1){go(0);return;}
   if(step==4){
     m.settings.edit().putString(key,draft.save()).apply();
     Toast.makeText(m,"Calibrage enregistré pour J"+(slot+1),Toast.LENGTH_SHORT).show();dismiss();return;
   }
   if(step==5){capture(f);return;}
   if(recording)return;
   candidate=0;stableFrom=0;notice="";recording=true;start=f.time;last=f.time;
   na=f.na;ng=f.ng;rest=new Cal.Rest();Arrays.fill(angle,0);
 }
 void capture(Cal.Frame f){
   if(optical&&!f.tracked){notice="Deux points IR sont nécessaires.";return;}
   if(target==0)x=y=0;
   xs[target]=optical?(f.ir[0]+f.ir[2])/2:x;
   ys[target]=optical?(f.ir[1]+f.ir[3])/2:y;
   notice="";
   if(++target<5)return;
   float w=(xs[2]+xs[3]-xs[1]-xs[4])/4,h=(ys[3]+ys[4]-ys[1]-ys[2])/4;
   if(Math.abs(w)<(optical?25:2)||Math.abs(h)<(optical?18:1.5f)){
     target=0;notice="Déplacement trop faible. Recommence au centre.";return;
   }
   for(int i=1;i<=4;i++){
     if((xs[i]-xs[0])/w*(i==1||i==4?-1:1)<.25f||(ys[i]-ys[0])/h*(i<3?-1:1)<.25f){
       target=0;notice="Coins incohérents. Recommence au centre.";return;
     }
   }
   if(optical){
     draft.cx=xs[0];draft.cy=ys[0];
     draft.sx=Math.copySign(clamp(Aim.WIDTH*.8f/Math.abs(w),.65f,1.5f),-w);
     draft.sy=Math.copySign(clamp(Aim.HEIGHT*.8f/Math.abs(h),.65f,1.5f),h);
   }else{
     draft.sensitivity=clamp(draft.sensitivity*(10/Math.abs(w)+7/Math.abs(h))/2,.55f,1.8f);
   }
   go(4);notice=optical?"Centrage IR mesuré. Vérifie la visée.":"Sensibilité mesurée. Vérifie le curseur.";
 }
 static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
 void sample(Cal.Frame f,float dt){
   long elapsed=f.time-start;
   if(step==0){
     rest.add(f.g,f.a);
     if(elapsed<3000)return;
     recording=false;
     tilt=f.mode==Aim.TILT||!f.gyro||f.ng==ng;
     Cal c=rest.finish(!tilt);
     if(f.na==0||f.stale&&f.na==na&&f.ng==ng){notice="Capteur sans données. Reconnecte la manette et réessaie.";return;}
     if(rest.mean[5]<-65){notice="Retourne la manette. Le bouton A doit être visible, vers le plafond.";return;}
     if(Math.abs(rest.mean[3])>35||Math.abs(rest.mean[4])>35){notice="Manette inclinée. Pose-la sur une surface horizontale.";return;}
     if(c==null){notice="Mesure instable. Laisse la manette immobile puis réessaie.";return;}
     c.signs=f.manualSigns;c.tiltSigns=f.manualTilt;
     if(f.current!=null){
       Cal old=f.current;c.signs=old.signs;c.tiltSigns=old.tiltSigns;c.sensitivity=old.sensitivity;
       c.cx=old.cx;c.cy=old.cy;c.sx=old.sx;c.sy=old.sy;
     }
     draft=c;go(1);return;
   }
   if(tilt){
     int dir=Cal.tiltDirection(f.a,draft,step);
     if(dir!=candidate){candidate=dir;stableFrom=f.time;}
     if(dir!=0&&elapsed>=200&&f.time-stableFrom>=160){
       draft.tiltSigns=RemotePrefs.set(draft.tiltSigns,step==1?4:1,dir<0);
       go(step==1?2:4);
     }else if(elapsed>6000){
       recording=false;notice="Repars à plat, puis maintiens le geste une seconde. "+gesture();
     }
     return;
   }
   if(!f.gyro){recording=false;notice="MotionPlus déconnecté. Recommence le calibrage au repos.";return;}
   int a=axis[step];
   for(int j=0;j<3;j++)angle[j]+=(f.g[j]-draft.zero[j])/167.564f*dt;
   int dir=Cal.direction(angle,a);
   if(dir!=0&&elapsed>=120){
     draft.signs=(draft.signs&~(1<<a))|(dir<0?1<<a:0);
     go(step+1);
   }else if(elapsed>4000){recording=false;notice="Geste non reconnu. Touche Mesurer puis fais ce geste   •   "+gesture();}
 }
 void render(Cal.Frame f,float dt){
   if(step<4){
     scope.px=f.px;scope.py=f.py;scope.valid=f.pointing;
     scope.roll=(float)Math.toDegrees(Math.atan2(f.a[0],f.a[2]));
     scope.invalidate();
     if(step==-1&&f.held&&!held)Bridge.centerRequest.set(id);
     held=f.held;return;
   }
   Cal c=draft;
   if(tilt&&step==4&&f.source!=Aim.IR){
     float ax=(f.a[0]-c.flat[0])/c.flat[2],ay=(f.a[1]-c.flat[1])/c.flat[2];
     scope.px=Aim.limit(Aim.tilt(ax)*((c.tiltSigns&1)!=0?-1:1));
     scope.py=Aim.limit(Aim.tilt(ay)*((c.tiltSigns&4)!=0?1:-1));
     scope.valid=true;scope.invalidate();return;
   }
   int bits=c.signs;
   float gain=Bridge.gain*(c==null?1:c.sensitivity);
   for(int j=0;j<3;j+=2){
     float v=step>=4?(f.g[j]-c.zero[j])/167.564f:f.rate[j];
     v=Math.copySign(Math.max(0,Math.abs(v)-(c==null?.25f:c.dead[j])),v);
     float d=v*dt*gain*((bits&(1<<j))==0?1:-1);
     if(j==0)x=clamp(x+d,-80,80);else y=clamp(y-d,-80,80);
   }
   boolean camera=step==5?optical:f.source==Aim.IR;
   scope.valid=camera?f.tracked:f.gyro;
   if(camera){
     float u=(f.ir[0]+f.ir[2])/2,v=(f.ir[1]+f.ir[3])/2;
     scope.px=-(u-(c==null?511.5f:c.cx))*(c==null?1:c.sx)/Aim.WIDTH;
     scope.py=(v-(c==null?383.5f:c.cy))*(c==null?1:c.sy)/Aim.HEIGHT;
   }else{scope.px=x/12.5f;scope.py=y/8.75f;}
   scope.roll=(float)Math.toDegrees(Math.atan2(f.a[0],f.a[2]));
   scope.invalidate();
   if(step==5&&f.held&&!held)capture(f);
   if(step!=5&&f.held&&!held){x=y=0;}
   held=f.held;
 }
 public void run(){
   if(!isShowing())return;
   Cal.Frame f=frame();
   if(f==null){Toast.makeText(m,"Manette déconnectée. Mesures annulées.",Toast.LENGTH_LONG).show();dismiss();return;}
   if(f.time!=last){
     float dt=last==0?0:(f.time-last)/1000f;
     if(dt>.25f&&recording){recording=false;notice="Mesure interrompue. Réessaie.";}
     last=f.time;
     if(recording)sample(f,Math.min(.08f,dt));
     render(f,Math.min(.08f,dt));
   }
   boolean test=step==-1,review=step==4,aim=step==5;
   String label=test?"Test en direct":review?"Vérification":aim?"Visée • "+(target+1)+"/5":step==0?"Repos":(tilt?"Inclinaison "+step+"/2":"MotionPlus "+step+"/3");
   title.setText("J"+(slot+1)+"   •   "+id.substring(id.length()-5)+"     "+label);
   String help=test?"Visée • "+Aim.names[f.source]+"   /   A recentre le gyro ou l’inclinaison.":review?
     (tilt?"Teste l’inclinaison. Enregistre pour utiliser les axes mesurés.":"Teste les gestes. A recentre l’aperçu gyro. Enregistre pour valider."):aim?
     "Vise le "+targets[target]+" de la zone de jeu et appuie sur A.":step==0?
     (f.a[2]<-65?"Retourne la Wiimote, bouton A vers le plafond et gâchette B côté table.":"Pose la Wiimote à plat, bouton A vers le plafond, pendant 3 secondes."):
     (recording?"Maintenant   •   ":"À plat, touche Mesurer   •   ")+gesture()+(tilt?" et garde la position.":"");
   hint.setText(notice.isEmpty()?help:notice+"  "+(aim?help:""));
   String detail=f.tracked?"IR • 2 points":"IR • "+f.points+" point(s)"+(f.gyro?"   /   Gyroscope":"");
   if(review&&tilt)detail="Axes mesurés par inclinaison"+(f.mode==Aim.GYRO?" • Choisis Automatique si MotionPlus est absent.":"");
   else if(review)detail=String.format(Locale.FRANCE,"Zone morte H/V %.2f / %.2f °/s   •   Gain %.0f %%",draft.dead[0],draft.dead[2],100*draft.sensitivity);
   else if(recording)detail=step==0?"Repos   "+Math.min(100,(f.time-start)/30)+" %":tilt?"Inclinaison • maintiens la position":"Mouvement   "+Math.round(angle[axis[step]])+"°";
   else if(test&&f.gyro)detail+=String.format(Locale.FRANCE,"   •   H %.1f   V %.1f °/s",f.rate[0],f.rate[2]);
   stats.setText(detail+"     •     Boutons   "+(f.buttons.isEmpty()?"—":f.buttons));
   side.setText(test?"Vibrer":review?"Recommencer":aim?"Retour":"Annuler");
   extra.setVisibility((test?f.current!=null:review?f.pointing&&(f.source==Aim.IR||(!tilt&&f.source==Aim.GYRO)):step>0&&!recording)?View.VISIBLE:View.GONE);
   extra.setText(test?"Retirer":review?(f.source==Aim.IR?"Visée IR":"Visée gyro"):aim?"Reprendre":"Passer les axes");
   next.setEnabled(!recording);
   next.setText(test?"Calibrer":review?"Enregistrer":aim?"Capturer":recording?"Mesure…":"Mesurer");
   m.handler.postDelayed(this,24);
 }
 final class Scope extends View {
   float px,py,roll;boolean valid;
   final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
   Scope(){super(Wizard.this.m);setBackgroundColor(0xff172f49);}
   protected void onDraw(Canvas c){
     float w=getWidth()/2f,h=getHeight()/2f;
     p.setStrokeWidth(m.dp(1));p.setColor(0xff365571);
     for(int j=1;j<8;j++){c.drawLine(w*j/4,0,w*j/4,2*h,p);c.drawLine(0,h*j/4,2*w,h*j/4,p);}
     float tx=w,ty=h;
     if(step==5&&target>0){tx+=w*(target==1||target==4?-.8f:.8f);ty+=h*(target<3?-.8f:.8f);}
     p.setColor(0xffffcc73);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(m.dp(2));c.drawCircle(tx,ty,m.dp(13),p);c.drawCircle(tx,ty,m.dp(4),p);
     if(!valid)return;
     float u=w+clamp(px,-.96f,.96f)*w,v=h+clamp(py,-.94f,.94f)*h;
     p.setColor(m.teal);p.setStyle(Paint.Style.FILL);c.drawCircle(u,v,m.dp(7),p);
     c.save();c.rotate(roll,u,v);c.drawLine(u-m.dp(20),v,u+m.dp(20),v,p);c.restore();
   }
 }
}
