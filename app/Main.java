package fr.thor.wiilien;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.hardware.input.InputManager;
import android.graphics.drawable.GradientDrawable;
import java.util.*;
import static android.bluetooth.BluetoothDevice.*;

public class Main extends Activity implements InputManager.InputDeviceListener {
 final int ink=0xff0a1221, teal=0xff49e6da, white=0xfff0f7ff, muted=0xffbacbdf;
 final String[] perms={"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"};
 BluetoothAdapter bt;
 InputManager inputs;
 LinearLayout page,list;
 TextView status,pads,test,log;
 EditText host;
 CheckBox sync;
 BluetoothDevice pending;
 byte[] pin;
 boolean searching;
 final Set<String> seen=new HashSet<>();
 final Handler handler=new Handler(Looper.getMainLooper());
 final Runnable expire=()->{pending=null;pin=null;note("Délai dépassé. Rallume la Wiimote et relance la recherche.");};
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void add(LinearLayout box,View v){
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
   lp.topMargin=dp(7); box.addView(v,lp);
 }
 TextView line(String s,int size,int color){
   TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);add(page,t);return t;
 }
 Button button(LinearLayout box,String s,boolean main,Runnable action){
   Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(main?ink:white);
   GradientDrawable bg=new GradientDrawable();bg.setColor(main?teal:0xff254260);bg.setCornerRadius(dp(13));
   Desk.style(b,main?teal:0xff243551,main?ink:white,dp(11));b.setPadding(dp(9),dp(7),dp(9),dp(7));
   b.setOnClickListener(v->action.run());add(box,b);return b;
 }
 protected void onCreate(Bundle saved){
   super.onCreate(saved);
   bt=getSystemService(BluetoothManager.class).getAdapter();
   inputs=getSystemService(InputManager.class);
   ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(ink);
   page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
   page.setPadding(dp(20),dp(22),dp(20),dp(36));scroll.addView(page);setContentView(scroll);
   scroll.setOnApplyWindowInsetsListener((v,i)->{
     android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
     v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
   scrollView=scroll;root=page;
   page.setPadding(dp(16),dp(8),dp(16),dp(26));
   getWindow().setStatusBarColor(ink);
   getWindow().setNavigationBarColor(ink);
   desk=new Desk(this);
   page=sections[2];
   button(page,"Tout réinitialiser",false,()->confirmReset(true));
   line("Pour une seule manette, ouvre Joueurs → Détails → Réinitialiser.",13,muted);
   line("Mouvements • tous les joueurs",18,white);
   SharedPreferences prefs=getSharedPreferences("motion",0);
   settings=prefs;
   Bridge.auto=prefs.getBoolean("auto",true);
   Bridge.accGain=prefs.getFloat("acc",1f);
   TextView accLabel=line("Sensibilité des gestes • "+Math.round(100*Bridge.accGain)+" %",15,white);
   SeekBar accSlider=new SeekBar(this);accSlider.setMax(150);accSlider.setProgress(Math.round(100*Bridge.accGain)-50);
   accSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onProgressChanged(SeekBar s,int i,boolean user){if(user){Bridge.accGain=(50+i)/100f;accLabel.setText("Sensibilité des gestes • "+(50+i)+" %");}}
     public void onStartTrackingTouch(SeekBar s){}
     public void onStopTrackingTouch(SeekBar s){prefs.edit().putFloat("acc",Bridge.accGain).apply();}
   });add(page,accSlider);
   Bridge.loadAxes(prefs);
   Bridge.gain=prefs.getFloat("gain",1.15f);
   TextView gain=line("Sensibilité du gyroscope • "+Math.round(100*Bridge.gain)+" %",15,white);
   SeekBar slider=new SeekBar(this);slider.setMax(150);slider.setProgress(Math.round(100*Bridge.gain)-50);
   slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onProgressChanged(SeekBar s,int i,boolean user){if(user){Bridge.gain=(50+i)/100f;gain.setText("Sensibilité du gyroscope • "+(50+i)+" %");}}
     public void onStartTrackingTouch(SeekBar s){}
     public void onStopTrackingTouch(SeekBar s){prefs.edit().putFloat("gain",Bridge.gain).apply();}
   });add(page,slider);
   line("Inverser les axes par manette",18,white);
   line("Chaque réglage suit la Wiimote connectée, même après un échange de places.",14,muted);
   for(int j=0;j<4;j++){
     LinearLayout axesRow=row(page);
     for(int a=0;a<2;a++){
       final int slot=j,axis=a,index=j+4*a;
       CheckBox box=new CheckBox(this);
       switches[index]=box;
       box.setText("J"+(j+1)+(a==0?" • Horizontal":" • Vertical"));
       box.setTextColor(white);
       box.setEnabled(false);
       box.setOnCheckedChangeListener((v,x)->{
         if(refreshing)return;
         Cal.Frame f=Bridge.live.get(slot);
         if(!Bridge.active||f==null||!f.manualKey().equals(v.getTag()))return;
         String key=Bridge.key(f.id);
         Cal c=Cal.read(prefs.getString(key,null));
         int flag=axis==0?1:4;
         if(c!=null){
           if(f.usesTilt())c.tiltSigns=RemotePrefs.set(c.tiltSigns,flag,x);
           else c.signs=RemotePrefs.set(c.signs,flag,x);
           prefs.edit().putString(key,c.save()).apply();
         }else{
           int signs=RemotePrefs.set(prefs.getInt(f.manualKey(),f.usesTilt()?0:RemotePrefs.DEFAULT_SIGNS),flag,x);
           prefs.edit().putInt(f.manualKey(),signs).apply();
         }
       });
       cell(axesRow,box);
     }
   }
   line("Stabilité et raccourcis",18,white);
   CheckBox drift=new CheckBox(this);drift.setText("Corriger la dérive au repos");drift.setChecked(Pad.drift);
   drift.setOnCheckedChangeListener((v,x)->{Pad.drift=x;prefs.edit().putBoolean("drift",x).apply();});add(page,drift);
   String[] names={"1 + 2","− et +","HOME • 0,7 s","Désactivé"};
   Button hot=button(page,"Recentrage   /   "+names[Pad.shortcut],false,()->{});
   hot.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Recentrer dans Dolphin").setSingleChoiceItems(names,Pad.shortcut,(d,i)->{
     prefs.edit().putInt("shortcut",i).apply();Pad.shortcut=i;hot.setText("Recentrage   /   "+names[i]);d.dismiss();
   }).show());
   line("En mode MotionPlus ou Inclinaison, vise le centre puis maintiens le raccourci. Le jeu reçoit aussi les touches.",14,muted);
   CheckBox alerts=new CheckBox(this);alerts.setText("Alerte à 20 % de piles");alerts.setChecked(prefs.getBoolean("alerts",true));add(page,alerts);
   alerts.setOnCheckedChangeListener((v,x)->prefs.edit().putBoolean("alerts",x).apply());
   button(page,"Notifications de batterie",false,()->startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())));
   line("Le relais réserve les boutons de la Wiimote pour Dolphin. Arrête-le pour les rendre à Android.",14,muted);
   CheckBox automatic=new CheckBox(this);automatic.setText("Répondre au PIN des Wiimotes mémorisées");automatic.setChecked(Bridge.auto);
   automatic.setOnCheckedChangeListener((v,x)->{Bridge.auto=x;prefs.edit().putBoolean("auto",x).apply();});add(page,automatic);
   button(page,"Effacer les manettes mémorisées",false,()->confirmReset(false));
   line("MoteWave 0.14.1   •   Les moteurs de jeu utilisent les sorties Android de Dolphin. Connecte J1 avant J2.",14,muted);
   page=sections[1];
   line("Associer une manette",18,white);
   status=line("Appuie sur A pour réveiller une Wiimote connue.",15,teal);
   button(page,"Ajouter une Wiimote • recherche SYNC",true,this::scan);
   list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);add(page,list);
   line("Appuie sur le bouton rouge SYNC de la nouvelle manette, lance la recherche, puis touche son nom. Une seule nouvelle manette à la fois.",14,muted);
   knownList=new LinearLayout(this);knownList.setOrientation(LinearLayout.VERTICAL);add(page,knownList);
   quick=button(page,"Associer avec SYNC",true,()->direct(true));
   listen=button(page,"Écouter la reconnexion pendant 90 s",false,()->direct(false));
   quick.setVisibility(View.GONE);listen.setVisibility(View.GONE);

   line("Déjà associée par SYNC ? Laisse les voyants s’éteindre puis appuie sur A seul. Si rien ne répond, touche la manette dans les réglages Bluetooth pendant le clignotement.",15,muted);
   link=line("",15,teal);
   button(page,"Réglages Bluetooth de la Thor",true,()->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)));
   button(page,"Vérifier les services Bluetooth",false,this::probe);

   line("Adresse de la Thor • mémorisée sur cet appareil",16,white);
   sync=new CheckBox(this);sync.setText("Utiliser le bouton rouge SYNC");add(page,sync);
   host=new EditText(this);host.setHint("Adresse Bluetooth de la Thor");host.setSingleLine();host.setVisibility(View.GONE);
   host.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);host.setSaveEnabled(false);add(page,host);
   TextView tip=line("Dans les paramètres Android, cherche l’adresse Bluetooth de la console dans « À propos ». Saisis les six paires séparées par des deux-points, puis appuie sur SYNC. Ce mode peut remplacer l’ancienne association de la manette.",14,muted);
   tip.setVisibility(View.GONE);
   sync.setOnCheckedChangeListener((v,c)->{host.setVisibility(c?0:8);tip.setVisibility(c?0:8);});
   host.setText(prefs.getString("host",""));
   sync.setChecked(true);
   button(page,"Enregistrer l’adresse",false,()->{
     try{String a=host.getText().toString().trim();Pin.from(a);settings.edit().putString("host",a).apply();note("Adresse enregistrée.");}
     catch(Exception e){note("Vérifie les six paires de chiffres et lettres.");}
   });
   page=sections[2];
   line("Diagnostic des entrées",17,white);
   pads=line("",14,muted);test=line("Le compteur des joueurs affiche les appuis quand le relais fonctionne.",14,muted);
   line("Dans Dolphin, charge une fois le profil MoteWave J1 à J4 Universal correspondant au joueur. Change ensuite de visée dans Joueurs.",14,muted);
   line("Journal de test",20,white);
   log=line(Build.MODEL+" • Android "+Build.VERSION.RELEASE+" • API "+Build.VERSION.SDK_INT,13,muted);
   log.setTextIsSelectable(true);
   button(page,"Copier le journal",false,this::copyReport);
   show(0);handler.post(tick);savedButtons();
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!prefs.getBoolean("asked12",false)){
     prefs.edit().putBoolean("asked12",true).apply();
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},12);
   }
   IntentFilter f=new IntentFilter();f.setPriority(900);
   for(String a:new String[]{ACTION_ACL_CONNECTED,ACTION_ACL_DISCONNECTED,ACTION_UUID,HID,ACTION_FOUND,ACTION_PAIRING_REQUEST,ACTION_BOND_STATE_CHANGED,BluetoothAdapter.ACTION_DISCOVERY_FINISHED}) f.addAction(a);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,"android.permission.BLUETOOTH_CONNECT",null,RECEIVER_EXPORTED);
   else registerReceiver(receiver,f,"android.permission.BLUETOOTH_CONNECT",null);
 }
 void confirmReset(boolean all){
   String title=all?"Tout réinitialiser ?":"Effacer les manettes ?";
   String message="Le relais va s’arrêter. Les places, manettes mémorisées, axes, calibrages et modes de visée seront effacés. "
     +(all?"Les sensibilités, raccourcis et l’adresse locale seront aussi réinitialisés. ":"L’adresse de la console et les réglages généraux seront conservés. ")
     +"Les associations Bluetooth Android et les profils Dolphin restent en place.";
   new AlertDialog.Builder(this).setTitle(title).setMessage(message)
     .setNegativeButton("Annuler",null).setPositiveButton("Réinitialiser",(d,w)->{
       handler.removeCallbacks(stop);clear();armed=null;reply=null;chosen=null;target=null;
       if(searching&&allowed()&&bt!=null)try{bt.cancelDiscovery();}catch(SecurityException ignored){}
       searching=false;waitPlay=waitStart=false;
       stopService(new Intent(this,Bridge.class));
       synchronized(Bridge.slotLock){
         Bridge.clearRuntime();
         SharedPreferences.Editor e=settings.edit();
         if(all)e.clear().putBoolean("asked12",true);
         else for(String k:settings.getAll().keySet())if(RemotePrefs.remoteData(k))e.remove(k);
         e.apply();
       }
       Bridge.loadAxes(settings);
       getSystemService(NotificationManager.class).cancelAll();
       Toast.makeText(this,"Réinitialisation terminée. Pose les manettes à plat puis touche Démarrer.",Toast.LENGTH_LONG).show();
       recreate();
     }).show();
 }
 void resetOne(Cal.Frame f){
   new AlertDialog.Builder(this).setTitle("Réinitialiser la Wiimote "+f.id.substring(f.id.length()-5)+" ?")
    .setMessage("Efface seulement ses axes, sa visée et son calibrage. Pose-la à plat trois secondes. Les autres manettes gardent leurs réglages.")
    .setNegativeButton("Annuler",null).setPositiveButton("Réinitialiser",(d,w)->{
      settings.edit().remove(Bridge.key(f.id)).remove(Bridge.modeKey(f.id)).remove(RemotePrefs.axes(f.id)).remove(RemotePrefs.tilt(f.id)).apply();
      Bridge.resetIds.add(f.id);
      Toast.makeText(this,"Réglages de cette manette effacés",Toast.LENGTH_SHORT).show();
    }).show();
 }
 static final String HID="android.bluetooth.input.profile.action.CONNECTION_STATE_CHANGED";
 TextView link;
 BluetoothDevice target;
 String acl="non observée", hid="non observé", buttons="aucune touche reçue";
 boolean input;
 long start=SystemClock.elapsedRealtime();
 void event(String s){android.util.Log.i("MoteWave",s.startsWith("Services en cache")?"Cache SDP":s);log.append("\n+"+((SystemClock.elapsedRealtime()-start)/1000)+" s   "+s);}
 void note(String s){status.setText(s);event(s);}
 Desk desk;
 TextView relay;
 ScrollView scrollView;
 LinearLayout root,knownList;
 LinearLayout[] sections=new LinearLayout[3];
 Button[] nav=new Button[3],buzz=new Button[4],promote=new Button[4];
 TextView[] labels=new TextView[4];
 Button[] testPad=new Button[4];
 Wizard wizard;
 CheckBox[] switches=new CheckBox[8];
 boolean refreshing;
 Button runButton;
 SharedPreferences settings;
 boolean waitPlay,waitStart;
 LinearLayout row(LinearLayout parent){
   LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);add(parent,l);return l;
 }
 void weight(View v){
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);v.setLayoutParams(lp);
   if(v instanceof Button){((Button)v).setTextSize(13);v.setMinimumHeight(dp(38));((Button)v).setMinHeight(dp(38));}
 }
 void cell(LinearLayout parent,View v){parent.addView(v);weight(v);}
 void show(int selected){
   for(int i=0;i<3;i++){sections[i].setVisibility(i==selected?View.VISIBLE:View.GONE);Desk.style(nav[i],i==selected?0xff293c56:0,i==selected?teal:muted,dp(10));}
   scrollView.post(()->scrollView.scrollTo(0,0));
 }
 void start(boolean play){
   if(!allowed()){waitPlay=play;waitStart=true;requestPermissions(perms,1);return;}
   if(!Bridge.active||!play)startForegroundService(new Intent(this,Bridge.class));
   if(play){
     if(!Bridge.active||Bridge.cards[0]==null){
       Toast.makeText(this,"Relais lancé. Attends que J1 soit prêt puis touche Jouer.",Toast.LENGTH_LONG).show();return;
     }
     Intent i=getPackageManager().getLaunchIntentForPackage("org.dolphinemu.dolphinemu");
     if(i!=null)startActivity(i);else Toast.makeText(this,"Dolphin introuvable",Toast.LENGTH_SHORT).show();
   }
 }
 void remember(BluetoothDevice d){
   
   String a=host.getText().toString().trim();
   try{Pin.from(a);}catch(Exception e){return;}
   Set<String> s=new LinkedHashSet<>(settings.getStringSet("known",Collections.emptySet()));s.add(d.getAddress());
   settings.edit().putStringSet("known",s).putString("host",a).apply();
   if(log!=null)savedButtons();
 }
 void savedButtons(){
   knownList.removeAllViews();
   if(!allowed()||bt==null)return;
   for(String a:settings.getStringSet("known",Collections.emptySet())){
     BluetoothDevice d=bt.getRemoteDevice(a);
     if(chosen==null)shortcut(d);
     button(knownList,"Écouter • "+a.substring(12),false,()->{shortcut(d);direct(false);});
   }
 }
 final Runnable tick=new Runnable(){public void run(){
   desk.refresh();runButton.setText(Bridge.active?"Recalibrer":"Démarrer");
   String[] rows=Bridge.cards;
   for(int j=0;j<4;j++){
     Cal.Frame f=Bridge.live.get(j);
     boolean online=Bridge.active&&f!=null;
     desk.tick(j,online?f:null);
     Cal c=online?Cal.read(settings.getString(Bridge.key(f.id),null)):null;
     boolean tilt=online&&f.usesTilt();
     int mask=!online?0:c==null?settings.getInt(f.manualKey(),tilt?0:RemotePrefs.DEFAULT_SIGNS):tilt?c.tiltSigns:c.signs;
     for(int idx:new int[]{j,j+4}){
       CheckBox box=switches[idx];
       box.setEnabled(online);
       box.setTag(online?f.manualKey():null);
       String suffix=online?f.id.substring(f.id.length()-5)+(tilt?" • Inclinaison":" • Gyro"):"Libre";
       box.setText("J"+(j+1)+" • "+suffix+(idx<4?"  Horizontal":"  Vertical"));
     }
     refreshing=true;
     switches[j].setChecked((mask&1)!=0);switches[j+4].setChecked((mask&4)!=0);
     refreshing=false;
   }
   handler.postDelayed(this,Bridge.visible?250:1800);
 }};
 Button quick,listen;
 BluetoothDevice chosen,armed;
 byte[] reply;
 final Runnable stop=()->{armed=null;reply=null;event("Fin de l’écoute");if(pending==null)status.setText("Écoute terminée. Vérifie le test des boutons.");};
 void shortcut(BluetoothDevice d){
   chosen=d;quick.setText("Associer avec SYNC • "+d.getAddress().substring(12));
   quick.setVisibility(View.VISIBLE);listen.setVisibility(View.VISIBLE);
 }
 void arm(BluetoothDevice d,byte[] code){
   handler.removeCallbacks(stop);armed=d;reply=code.clone();handler.postDelayed(stop,90000);
   event("Réponse au PIN activée pour 90 s");
 }
 void direct(boolean initiate){
   if(chosen==null||!allowed()||!bt.isEnabled()){note("Vérifie le Bluetooth et les permissions.");return;}
   if(pending!=null){note("Association déjà en cours.");return;}
   if(searching){searching=false;bt.cancelDiscovery();}
   select(chosen);
   try{
     if(initiate)sync.setChecked(true);
     if(sync.isChecked()&&chosen.getBondState()==BOND_BONDED)remember(chosen);
     arm(chosen,Pin.from(sync.isChecked()?host.getText().toString().trim():chosen.getAddress()));
     if(initiate&&chosen.getBondState()==BOND_NONE)pair(chosen);
     else note("Écoute active 90 s. Une fois les voyants éteints, appuie sur A seul.");
   }catch(IllegalArgumentException ex){note("Renseigne l’adresse Bluetooth de la Thor dans la section SYNC.");}
 }
 void copyReport(){getSystemService(ClipboardManager.class).setPrimaryClip(
   ClipData.newPlainText("MoteWave",log.getText()+"\n"+link.getText()+"\n"+pads.getText()+"\n"+test.getText()));
   Toast.makeText(this,"Journal copié",Toast.LENGTH_SHORT).show();}
 void render(){
   link.setText("Liaison Bluetooth • "+acl+"\nProfil HID • "+hid+"\nEntrée Wiimote • "+(input?"présente":"absente")+"\nTest • "+buttons);
 }
 void select(BluetoothDevice d){
   if(d.equals(target))return;
   target=d;acl="non observée";hid="non observé";buttons="aucune touche reçue";render();
   event("Wiimote sélectionnée • "+d.getAddress().substring(12));
 }
 boolean probeRequested;
 void probe(){
   if(!allowed()){probeRequested=true;requestPermissions(perms,1);return;}
   if(bt==null||!bt.isEnabled()){note("Active le Bluetooth.");return;}
   try{
     if(target==null)for(BluetoothDevice d:bt.getBondedDevices())if(wii(d.getName())){select(d);break;}
     if(target==null||target.getBondState()!=BOND_BONDED){note("Aucune Wiimote associée sélectionnée.");return;}
     if(searching){searching=false;bt.cancelDiscovery();}
     note(target.fetchUuidsWithSdp()?"Vérification des services demandée. Ce test ne force pas la connexion HID.":"Demande de services refusée.");
   }catch(SecurityException ex){note("Lecture des services bloquée.");}
 }
 void services(ParcelUuid[] ids){
   if(ids==null||ids.length==0){note("Aucun service communiqué par Android.");return;}
   for(ParcelUuid id:ids)if(id.toString().startsWith("00001124-")){note("Service HID annoncé. Teste A puis B pour vérifier les commandes.");return;}
   note("Service HID absent de la liste reçue.");
 }
 void watch(BluetoothDevice d,String a,Intent i){
   if(target==null&&wii(d.getName()))select(d);
   if(!d.equals(target))return;
   if(ACTION_ACL_CONNECTED.equals(a)){acl="établie";event("ACL +");}
   if(ACTION_ACL_DISCONNECTED.equals(a)){acl="coupée";hid="hors liaison";event("ACL −");}
   if(HID.equals(a)){
     int state=i.getIntExtra(BluetoothProfile.EXTRA_STATE,-1);
     hid=state>=0&&state<=3?new String[]{"déconnecté","connexion…","connecté","déconnexion…"}[state]:"inconnu";
     event("HID "+hid);
   }
   if(ACTION_UUID.equals(a)){
     Parcelable[] raw=i.getParcelableArrayExtra(EXTRA_UUID);
     services(raw==null?null:Arrays.copyOf(raw,raw.length,ParcelUuid[].class));
   }
   if(ACTION_BOND_STATE_CHANGED.equals(a))event("Association Android "+i.getIntExtra(EXTRA_BOND_STATE,-1));
   refresh();
 }
 boolean allowed(){return checkSelfPermission(perms[0])==0 && checkSelfPermission(perms[1])==0;}
 public void onRequestPermissionsResult(int code,String[] p,int[] r){
   super.onRequestPermissionsResult(code,p,r);if(code==12)return;
   if(waitStart){waitStart=false;if(allowed())start(waitPlay);else Toast.makeText(this,"Autorise les appareils à proximité",Toast.LENGTH_LONG).show();return;}
   boolean probeNow=probeRequested;probeRequested=false;if(allowed()){if(probeNow)probe();else scan();}else note("Autorise les appareils à proximité pour continuer.");
 }
 boolean wii(String n){return n!=null && (n.startsWith("Nintendo RVL-CNT") || n.toLowerCase(Locale.ROOT).contains("wiimote"));}
 void found(BluetoothDevice d,String name){
   if(!wii(name)||!seen.add(d.getAddress()))return;
   boolean paired=d.getBondState()==BOND_BONDED;
   button(list,name+"  •  "+d.getAddress().substring(12)+(paired?"  •  associée":"  •  associer"),false,()->pair(d));
   note(paired?"Déjà associée. Teste les boutons.":"Manette trouvée. Touche son nom.");
 }
 void scan(){
   if(bt==null){note("Bluetooth indisponible.");return;}
   if(!allowed()){requestPermissions(perms,1);return;}
   if(pending!=null){note("Association en cours…");return;}
   try{
     if(!bt.isEnabled()){note("Active le Bluetooth dans les réglages.");return;}
     if(bt.isDiscovering()){note("Recherche déjà en cours. Attends quelques secondes.");return;}
     seen.clear();list.removeAllViews();
     for(BluetoothDevice d:bt.getBondedDevices())found(d,d.getName());
     searching=bt.startDiscovery();
     note(searching?"Recherche en cours…":"Recherche refusée par Android. Vérifie les autorisations.");
   }catch(SecurityException e){note("Accès Bluetooth refusé.");}
 }
 void pair(BluetoothDevice d){
   if(pending!=null)return;
   try{
     shortcut(d);select(d);if(d.getBondState()==BOND_BONDED){direct(false);return;}
     pin=Pin.from(sync.isChecked()?host.getText().toString().trim():d.getAddress());
     if(searching){searching=false;bt.cancelDiscovery();}
     arm(d,pin);pending=d;
     if(!d.createBond()){clear();note("Android a refusé la demande.");return;}
     handler.postDelayed(expire,35000);
     note("Association en cours "+(sync.isChecked()?"avec SYNC":"avec 1 + 2")+"…");
   }catch(IllegalArgumentException e){note("Vérifie l’adresse Bluetooth de la Thor.");}
   catch(SecurityException e){clear();note("Association interdite par Android.");}
 }
 void clear(){handler.removeCallbacks(expire);pending=null;pin=null;}
 final BroadcastReceiver receiver=new BroadcastReceiver(){
   public void onReceive(Context c,Intent i){
     if(!allowed())return;
     String a=i.getAction();
     if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(a)){
       if(searching){searching=false;note(seen.isEmpty()?"Aucune Wiimote reconnue. Réessaie pendant le clignotement.":"Recherche terminée. Sélectionne ta Wiimote.");}return;
     }
     BluetoothDevice d=i.getParcelableExtra(EXTRA_DEVICE);
     if(d==null)return;
     try{
       if(ACTION_FOUND.equals(a)&&searching){String n=i.getStringExtra(EXTRA_NAME);found(d,n==null?d.getName():n);return;}
       watch(d,a,i);
       if(!d.equals(pending)&&!d.equals(armed)){
         if(!Bridge.active&&Bridge.auto&&ACTION_PAIRING_REQUEST.equals(a)&&settings.getStringSet("known",Collections.emptySet()).contains(d.getAddress())&&i.getIntExtra(EXTRA_PAIRING_VARIANT,-1)==0){
           try{if(d.setPin(Pin.from(settings.getString("host","")))&&isOrderedBroadcast())abortBroadcast();}catch(IllegalArgumentException ignored){}
         }
         return;
       }
       if(ACTION_PAIRING_REQUEST.equals(a)){
         int variant=i.getIntExtra(EXTRA_PAIRING_VARIANT,-1);
         event("Demande de PIN • méthode "+variant);
         byte[] code=d.equals(pending)?pin:reply;
         if(variant==PAIRING_VARIANT_PIN&&code!=null&&d.setPin(code)){
           if(isOrderedBroadcast())abortBroadcast();
           note("Code envoyé. Attente du résultat…");
         }else note("Code automatique indisponible (méthode "+variant+"). Annule si Android exige un code.");
       }else if(ACTION_BOND_STATE_CHANGED.equals(a)){
         int state=i.getIntExtra(EXTRA_BOND_STATE,-1);
         if(state==BOND_BONDED){if(sync.isChecked())remember(d);if(d.equals(pending))clear();note("Association enregistrée. Attends l’extinction des voyants puis appuie sur A seul.");refresh();}
         if(state==BOND_NONE){if(d.equals(pending))clear();note("Association perdue. Attends l’extinction puis réessaie avec SYNC.");}
       }
     }catch(SecurityException e){note("Android bloque cette opération Bluetooth.");}
   }
 };
 void refresh(){
   boolean detected=false;StringBuilder s=new StringBuilder("Entrées Android");
   for(int id:inputs.getInputDeviceIds()){
     InputDevice d=inputs.getInputDevice(id);
     if(isWii(d))detected=true;
     if(d!=null&&!d.isVirtual()&&(isWii(d)||d.supportsSource(InputDevice.SOURCE_GAMEPAD)||d.supportsSource(InputDevice.SOURCE_JOYSTICK)))s.append("\n• ").append(d.getName());
   }
   if(input!=detected)event(detected?"Entrée Wiimote ajoutée":"Entrée Wiimote retirée");
   input=detected;render();pads.setText(s.toString());
 }
 public void onInputDeviceAdded(int id){refresh();}
 public void onInputDeviceChanged(int id){refresh();}
 public void onInputDeviceRemoved(int id){refresh();}
 boolean isWii(InputDevice d){return d!=null&&!d.isVirtual()&&(wii(d.getName())||(d.getVendorId()==0x057e&&(d.getProductId()==0x0306||d.getProductId()==0x0330)));}
 protected void onResume(){
   super.onResume();Bridge.visible=true;inputs.registerInputDeviceListener(this,null);refresh();
   if(bt!=null&&allowed()&&bt.isEnabled())try{
     for(BluetoothDevice d:bt.getBondedDevices())if(wii(d.getName())){
       if(target==null){select(d);shortcut(d);}
       if(d.equals(target)){note("Wiimote enregistrée • "+d.getAddress().substring(12)+" • Appuie sur A seul.");event("Services en cache • "+Arrays.toString(d.getUuids()));}
     }
   }catch(SecurityException ignored){}
 }
 protected void onPause(){Bridge.visible=false;if(wizard!=null&&wizard.isShowing())wizard.dismiss();inputs.unregisterInputDeviceListener(this);super.onPause();}
 public boolean dispatchKeyEvent(KeyEvent e){
   InputDevice d=e.getDevice();
   if(d!=null&&!d.isVirtual()&&(isWii(d)||e.isFromSource(InputDevice.SOURCE_GAMEPAD))){
     if(e.getAction()==KeyEvent.ACTION_DOWN)test.setText(d.getName()+" • "+KeyEvent.keyCodeToString(e.getKeyCode())+" ("+e.getScanCode()+")");
     if(isWii(d)){
       if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){buttons="touche reçue • "+e.getScanCode();event("Bouton Wiimote reçu");render();}
       return true;
     }
   }
   return super.dispatchKeyEvent(e);
 }
 protected void onDestroy(){
   handler.removeCallbacks(tick);handler.removeCallbacks(stop);reply=null;armed=null;clear();unregisterReceiver(receiver);
   try{if(searching&&allowed())bt.cancelDiscovery();}catch(SecurityException ignored){}
   super.onDestroy();
 }
}
