package fr.thor.wiilien;
import android.app.*;
import android.content.*;
import android.os.*;
import android.system.*;
import android.hardware.lights.*;
import android.view.InputDevice;
import java.net.*;
import java.nio.*;
import java.nio.channels.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public class Bridge extends Service {
 static native int exclusive(int fd,int enabled);
 static native int readIr(int fd,int axis);
 static volatile boolean active,visible;
 static final Object slotLock=new Object();
 static volatile long epoch;
 final long generation=epoch;
 static final Set<String> resetIds=ConcurrentHashMap.newKeySet();
 final Map<String,String> temporary=new HashMap<>();
 static void clearRuntime(){
   epoch++;
   centerRequest.set(null);move.set(-1);buzz.set(-1);watch=-1;resetIds.clear();
   for(int i=0;i<4;i++)live.set(i,null);
   cards=new String[4];status="Relais arrêté";
 }
 static final AtomicReferenceArray<Cal.Frame> live=new AtomicReferenceArray<>(4);
 static volatile int watch=-1;
 static final AtomicReference<String> centerRequest=new AtomicReference<>();
 static String modeKey(String id){return RemotePrefs.mode(id);}
 static String key(String id){return RemotePrefs.calibration(id);}
 static void loadAxes(SharedPreferences prefs){
   Pad.drift=prefs.getBoolean("drift",true);
   Pad.shortcut=prefs.getInt("shortcut",0);
   auto=prefs.getBoolean("auto",true);
   gain=prefs.getFloat("gain",1.15f);accGain=prefs.getFloat("acc",1f);
   // Slot masks can belong to a different remote. Never import them as device settings.
   SharedPreferences.Editor cleanup=prefs.edit();
   for(String k:prefs.getAll().keySet())if(RemotePrefs.legacy(k))cleanup.remove(k);
   cleanup.apply();
 }
 static volatile float gain=1.15f,accGain=1;
 static volatile String status="Relais arrêté";
 static volatile String[] cards=new String[4];
 static final AtomicInteger buzz=new AtomicInteger(-1);
 static final AtomicInteger move=new AtomicInteger(-1);
 static volatile boolean auto=true;
 static final String[] suffix={""," Accelerometer"," Motion Plus"," IR"};
 volatile boolean done,reset;
 Thread worker;
 SharedPreferences prefs;
 final Player[] players=new Player[4];
 final ExecutorService meter=Executors.newSingleThreadExecutor();
 final String[] problems=new String[4];
 String issue="";
 static final String TITLE="Nintendo Wii Remote";
 public IBinder onBind(Intent i){return null;}
 final BroadcastReceiver reconnect=new BroadcastReceiver(){
   public void onReceive(Context c,Intent i){
     if(!auto||!android.bluetooth.BluetoothDevice.ACTION_PAIRING_REQUEST.equals(i.getAction()))return;
     android.bluetooth.BluetoothDevice d=i.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
     if(d==null||i.getIntExtra(android.bluetooth.BluetoothDevice.EXTRA_PAIRING_VARIANT,-1)!=0)return;
     String addr=d.getAddress();
     if(!prefs.getStringSet("known",Collections.emptySet()).contains(addr))return;
     try{
       String local=prefs.getString("host","");
       if(d.setPin(Pin.from(local))&&isOrderedBroadcast())abortBroadcast();
     }catch(RuntimeException ignored){}
   }
 };
 boolean listening;
 volatile boolean wake;
 final BroadcastReceiver resume=new BroadcastReceiver(){
   public void onReceive(Context c,Intent i){wake=true;}
 };
 String lastNote="";
 final Set<String> warned=new HashSet<>();
 Notification note(String line){
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class)
     .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,Bridge.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
   return new Notification.Builder(this,"relay").setContentTitle("MoteWave  •  Relais actif")
     .setContentText(line).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
     .setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(open).setOngoing(true)
     .addAction(0,"Arrêter",stop).build();
 }
 void notifyLevels(){
   StringJoiner line=new StringJoiner("   •   ");
   NotificationManager nm=getSystemService(NotificationManager.class);
   for(Player p:players)if(p!=null){
     int n=p.percent;
     String who="J"+(p.slot+1);
     line.add(who+(n>=0?"  "+n+" %":" connecté"));
     if(n>25)warned.remove(p.group.id);
     if(n>=0&&n<=20&&prefs.getBoolean("alerts",true)&&nm.areNotificationsEnabled()&&warned.add(p.group.id)){
       nm.notify(100+p.slot,new Notification.Builder(this,"low").setSmallIcon(android.R.drawable.ic_dialog_alert)
        .setContentTitle("MoteWave  •  Piles faibles sur "+who).setContentText("Charge restante estimée à "+n+" %.")
        .setAutoCancel(true).build());
     }
   }
   String text=line.length()==0?"En attente • Appuie sur A":line.toString();
   if(!text.equals(lastNote)&&nm.areNotificationsEnabled()){nm.notify(17,note(text));lastNote=text;}
 }
 public int onStartCommand(Intent i,int flags,int id){
   if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
   NotificationManager nm=getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel("relay","Relais local",NotificationManager.IMPORTANCE_LOW));
   nm.createNotificationChannel(new NotificationChannel("low","Piles faibles",NotificationManager.IMPORTANCE_DEFAULT));
   lastNote="";startForeground(17,note("Recherche des manettes…"));
   prefs=getSharedPreferences("motion",0);loadAxes(prefs);
   if(worker==null){
     SharedPreferences.Editor cleanup=prefs.edit();
     for(String k:prefs.getAll().keySet())if(k.contains(".temp-")&&RemotePrefs.remoteData(k))cleanup.remove(k);
     for(int j=0;j<4;j++){
       String saved=prefs.getString("slot"+j,"");
       if(!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(saved))cleanup.remove("slot"+j);
     }
     cleanup.apply();
   }
   if(!listening){
     IntentFilter events=new IntentFilter(Intent.ACTION_SCREEN_ON);
     events.addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED);
     events.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED);
     if(Build.VERSION.SDK_INT>=33)registerReceiver(resume,events,RECEIVER_NOT_EXPORTED);else registerReceiver(resume,events);
     IntentFilter f=new IntentFilter(android.bluetooth.BluetoothDevice.ACTION_PAIRING_REQUEST);f.setPriority(850);
     if(Build.VERSION.SDK_INT>=33)registerReceiver(reconnect,f,"android.permission.BLUETOOTH_CONNECT",null,RECEIVER_EXPORTED);
     else registerReceiver(reconnect,f,"android.permission.BLUETOOTH_CONNECT",null);
     listening=true;
   }
   reset=true;
   if(worker==null){active=true;status="Recherche de manettes…";worker=new Thread(this::loop,"MoteWave");worker.start();}
   return START_NOT_STICKY;
 }
 public void onDestroy(){
   if(listening){unregisterReceiver(reconnect);unregisterReceiver(resume);}
   done=true;active=false;
   if(worker!=null)try{worker.join(300);}catch(InterruptedException ignored){}
   meter.shutdownNow();super.onDestroy();
 }
 static String read(File dir,String name)throws IOException{
   try(BufferedReader r=new BufferedReader(new FileReader(new File(dir,name)))){return r.readLine().trim();}
 }
 static class Group {
   File root,capacity;
   String id;
   String[] path=new String[4];
   int androidId=-1;
   Group(File dir){
     root=dir;id=root.getName();
     File[] supplies=new File(root,"power_supply").listFiles();
     if(supplies!=null)for(File d:supplies)if(d.getName().startsWith("wiimote_battery_")){
       capacity=d;String s=d.getName().substring("wiimote_battery_".length()).toUpperCase(Locale.ROOT);
       if(android.bluetooth.BluetoothAdapter.checkBluetoothAddress(s))id=s;
     }
   }
 }
 List<Group> groups(){
   TreeMap<String,Group> found=new TreeMap<>();
   File[] paths=new File("/sys/class/input").listFiles();
   if(paths==null)throw new IllegalStateException("Entrées Android inaccessibles");
   for(File f:paths){
     if(!f.getName().matches("event[0-9]+"))continue;
     try{
       File dev=new File(f,"device");
       if(!"057e".equalsIgnoreCase(read(dev,"id/vendor"))||!read(dev,"id/product").matches("0306|0330"))continue;
       String name=read(dev,"name");
       String path=Os.readlink(f.toString());
       String hid=null;
       for(String e:path.split("/"))if(e.matches("(?i)0005:057e:(0306|0330)\\.[0-9a-f]+"))hid=e;
       if(hid==null)continue;
       int k=-1;for(int j=0;j<4;j++)if(name.equals(TITLE+suffix[j]))k=j;
       if(k<0)continue;
       Group g=found.get(hid);
       if(g==null){g=new Group(new File("/sys/bus/hid/devices",hid));found.put(hid,g);}
       g.path[k]="/dev/input/"+f.getName();
     }catch(Exception ignored){}
   }
   List<Group> result=new ArrayList<>();
   for(Group g:found.values())if(g.path[0]!=null&&g.path[1]!=null)result.add(g);
   ArrayList<Integer> ids=new ArrayList<>();
   for(int id:InputDevice.getDeviceIds()){
     InputDevice d=InputDevice.getDevice(id);
     if(d!=null&&d.getVendorId()==0x57e&&TITLE.equals(d.getName()))ids.add(id);
   }
   Collections.sort(ids);
   if(ids.size()==result.size())for(int k=0;k<ids.size();k++)result.get(k).androidId=ids.get(k);
   // Kernel device numbers can be reused. Unknown addresses stay session-local.
   temporary.keySet().retainAll(found.keySet());
   Set<String> seen=new HashSet<>();
   for(Group g:result){
     if(!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(g.id)||g.id.equals("00:00:00:00:00:00")||g.id.equals("02:00:00:00:00:00")||!seen.add(g.id)){
       String name=g.root.getName();
       if(!temporary.containsKey(name))temporary.put(name,"temp-"+UUID.randomUUID());
       g.id=temporary.get(name);
     }
   }
   return result;
 }
 final byte[] buf=new byte[24*128];
 final ByteBuffer view=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
 class Player extends Pad {
   long nextRepair;
   int repairs;
   void repair(long now){
     if(now<nextRepair||now-started<4500)return;
     if(!hasGyro&&group.path[2]!=null){
       nextRepair=now+6000;
       try{
         fd[2]=Os.open(group.path[2],OsConstants.O_RDONLY|OsConstants.O_NONBLOCK|OsConstants.O_CLOEXEC,0);
         hasGyro=true;reset(now);
       }catch(Exception ignored){}
       return;
     }
     boolean staleA=now-lastAcc>4000,staleG=hasGyro&&now-lastGyro>4000;
     if(!staleA&&!staleG){repairs=0;return;}
     nextRepair=now+Math.min(60000,6000L<<Math.min(4,repairs++));
     for(int k=1;k<=2;k++)if((k==1?staleA:staleG)&&group.path[k]!=null){
       try{
         FileDescriptor replacement=Os.open(group.path[k],OsConstants.O_RDONLY|OsConstants.O_NONBLOCK|OsConstants.O_CLOEXEC,0);
         FileDescriptor old=fd[k];fd[k]=replacement;
         if(old!=null)Os.close(old);
       }catch(Exception ignored){}
     }
     if(!hasIR&&!opening){attempts=0;nextAttempt=now;}
     android.util.Log.i("WiiDSU","J"+(slot+1)+" reprise capteurs "+repairs);
   }
   long nextFrame,nextProfile;
   final RemotePrefs profileState=new RemotePrefs();
   void profile(long now){
     if(now>=nextProfile){
       nextProfile=now+120;
       boolean fresh=resetIds.remove(group.id);
       profileState.load(this,group.id,prefs.getAll(),now,fresh);
       if(fresh){attempts=0;nextAttempt=0;nextRepair=0;}
     }
   }
   void publish(long now){
     String request=centerRequest.get();
     point(now,gain,group.id.equals(request)&&centerRequest.compareAndSet(request,null));
     if(now>=nextFrame){
       nextFrame=now+(watch==slot?16:visible?32:350);
       live.set(slot,new Cal.Frame(this,group.id,now));
     }
   }
   Group group;
   final FileDescriptor[] fd=new FileDescriptor[4];
   boolean grabbed,light;
   LightsManager.LightsSession session;
   long lastPoll=-30000;
   volatile int percent=-1;
   int actionId=-1;
   String feedback="";
   volatile boolean closed,opening;
   volatile FileDescriptor readyCamera;
   int attempts;
   long nextAttempt;
   void tryCamera(long now){
     if(group.path[3]==null||opening||hasIR||closed||now<nextAttempt||attempts>=3)return;
     opening=true;nextAttempt=now+12000;attempts++;
     final String path=group.path[3];
     meter.execute(()->{
       try{
         if(closed)return;
         FileDescriptor camera=Os.open(path,OsConstants.O_RDONLY|OsConstants.O_NONBLOCK|OsConstants.O_CLOEXEC,0);
         synchronized(this){if(closed)Os.close(camera);else readyCamera=camera;}
       }catch(Exception e){android.util.Log.i("WiiDSU","J"+(slot+1)+" IR "+e.getClass().getSimpleName());}
       finally{opening=false;}
     });
   }
   Player(Group g,int i,long now)throws Exception{
     super(i);group=g;
     try{
       System.loadLibrary("wiibuttons");
       for(int k=0;k<3;k++)if(g.path[k]!=null){
         try{fd[k]=Os.open(g.path[k],OsConstants.O_RDONLY|OsConstants.O_NONBLOCK|OsConstants.O_CLOEXEC,0);}
         catch(ErrnoException e){if(k==2)continue;throw e;}
         if(k==0)try(ParcelFileDescriptor dup=ParcelFileDescriptor.dup(fd[k])){
           grabbed=exclusive(dup.getFd(),1)==0;
         }
       }
       hasGyro=fd[2]!=null;hasIR=fd[3]!=null;
       reset(now);setLed();
     }catch(Exception|LinkageError e){close();throw e;}
   }
   void setLed(){
     if(session!=null)try{session.close();}catch(Exception ignored){}
     session=null;light=false;actionId=group.androidId;
     if(actionId<0)return;
     try{
       InputDevice device=InputDevice.getDevice(actionId);
       if(device==null||!TITLE.equals(device.getName()))return;
       LightsManager lm=device.getLightsManager();
       for(Light l:lm.getLights())if(l.getType()==Light.LIGHT_TYPE_PLAYER_ID){
         session=lm.openSession();
         session.requestLights(new LightsRequest.Builder().addLight(l,new LightState.Builder().setPlayerId(slot).build()).build());
         light=lm.getLightState(l).getPlayerId()==slot;break;
       }
     }catch(Exception ignored){}
   }
   void vibrate(){
     feedback="Vibration indisponible";
     try{
       InputDevice d=InputDevice.getDevice(actionId);
       if(d==null||!TITLE.equals(d.getName())||d.getVendorId()!=0x057e)return;
       Vibrator v=d.getVibratorManager().getDefaultVibrator();
       if(v.hasVibrator()){v.vibrate(VibrationEffect.createOneShot(180,VibrationEffect.DEFAULT_AMPLITUDE));feedback="Test de vibration envoyé";}
     }catch(Exception ignored){}
   }
   void battery(long now){
     if(now-lastPoll<20000)return;
     lastPoll=now;meter.execute(()->{
       try{
         if(group.capacity!=null)try{
           int value=Integer.parseInt(read(group.capacity,"capacity"));
           if(value>=0&&value<=100){percent=value;return;}
         }catch(Exception ignored){}
         InputDevice d=InputDevice.getDevice(actionId);
         if(d!=null&&TITLE.equals(d.getName())){
           float level=d.getBatteryState().getCapacity();
           if(level>=0&&level<=1)percent=Math.round(100*level);
         }
       }catch(Exception ignored){}
     });
   }
   void pump(long now)throws Exception{
     if(readyCamera!=null){
       fd[3]=readyCamera;readyCamera=null;hasIR=true;
       try(ParcelFileDescriptor dup=ParcelFileDescriptor.dup(fd[3])){
         for(int j=0;j<8;j++)ir.raw[j]=readIr(dup.getFd(),j);ir.sample(now);
       }catch(IOException ignored){}
     }
     if(now>started+450)tryCamera(now);
     for(int k=0;k<4;k++)if(fd[k]!=null){
       int n;
       try{n=Os.read(fd[k],buf,0,buf.length);}catch(ErrnoException e){
         if(e.errno==OsConstants.EAGAIN)continue;
         if(k==3){try{Os.close(fd[k]);}catch(Exception ignored){}fd[k]=null;hasIR=false;continue;}
         throw e;
       }
       if(n<=0)throw new IOException("Manette retirée");
       for(int j=0;j+24<=n;j+=24)event(k,view.getShort(j+16),view.getShort(j+18)&65535,view.getInt(j+20),now);
     }
     repair(now);battery(now);battery=percent;profile(now);update(now,accGain);publish(now);
   }
   synchronized void close(){
     closed=true;
     if(readyCamera!=null)try{Os.close(readyCamera);}catch(Exception ignored){}
     if(session!=null)try{session.close();}catch(Exception ignored){}
     for(FileDescriptor f:fd)if(f!=null)try{Os.close(f);}catch(Exception ignored){}
   }
   String info(long now){
     String suffix=group.id.substring(group.id.length()-5);
     return "J"+(slot+1)+"   •   "+suffix+"    "+(percent<0?"Batterie ?":percent+" %")+(light?"    LED "+(slot+1):"")+
      "\n"+(now-started<2300?"Calibrage…":hasIR?(ir.tracked(now)?"IR stable • 2 points":ir.visible+" point(s) IR"):"Sans IR")+(hasGyro?"    MotionPlus":"")+
      "\n"+(grabbed?"Boutons exclusifs":"Boutons partagés")+(feedback.isEmpty()?"":" • "+feedback)+
      "\n"+presses+" appuis • "+packets+" paquets"+(cal!=null?" • Calibrée":"");
   }
 }
 void drop(int i){if(players[i]!=null)players[i].close();players[i]=null;live.set(i,null);}
 void scan(long now){
   List<Group> all=groups();issue=all.size()>4?"Limite de quatre manettes":"";
   for(int i=0;i<4;i++){
     problems[i]=null;Player p=players[i];if(p==null)continue;
     Group match=null;
     for(Group g:all)if(g.id.equals(p.group.id)&&g.root.equals(p.group.root)&&Arrays.equals(g.path,p.group.path))match=g;
     if(match==null)drop(i);
     else {p.group=match;if(p.actionId!=match.androidId)p.setLed();all.remove(match);}
   }
   int promote=move.getAndSet(-1);
   if(promote>0&&promote<4&&players[promote]!=null){
     String first=players[promote].group.id;
     String old=players[0]==null?prefs.getString("slot0",""):players[0].group.id;
     synchronized(slotLock){
       if(done||generation!=epoch)return;
       prefs.edit().putString("slot0",first).putString("slot"+promote,old).apply();
     }
     drop(promote);drop(0);scan(now);return;
   }
   String[] saved=new String[4];
   for(int i=0;i<4;i++)saved[i]=prefs.getString("slot"+i,"");
   for(int pass=0;pass<2;pass++)for(Iterator<Group> it=all.iterator();it.hasNext();){
     Group g=it.next();int slot=-1;
     for(int j=0;j<4;j++)if(players[j]==null&&saved[j].equals(g.id)){slot=j;break;}
     if(slot<0&&pass==1){for(int j=0;j<4;j++)if(players[j]==null&&saved[j].isEmpty()){slot=j;break;} if(slot<0)for(int j=0;j<4;j++)if(players[j]==null){slot=j;break;}}
     if(slot<0)continue;
     it.remove();
     try{
       Player p=new Player(g,slot,now);players[slot]=p;
       synchronized(slotLock){
         if(done||generation!=epoch)return;
         prefs.edit().putString("slot"+slot,g.id).apply();saved[slot]=g.id;
       }
     }catch(Exception|LinkageError e){problems[slot]="J"+(slot+1)+" • ouverture impossible ("+e.getClass().getSimpleName()+")";}
   }
 }
 class Server implements Closeable {
   final int channel;
   final DatagramChannel sock;
   final SocketAddress[] dest=new SocketAddress[4];
   final long[] expiry=new long[4];
   final ByteBuffer rx=ByteBuffer.allocate(128);
   Server(int c)throws Exception{
     channel=c;sock=DatagramChannel.open();
     try{sock.configureBlocking(false);sock.bind(new InetSocketAddress("127.0.0.1",26760+c));}
     catch(Exception e){sock.close();throw e;}
   }
   public void close()throws IOException{sock.close();}
   void run(long now)throws IOException{
     for(int n=0;n<16;n++){
       rx.clear();SocketAddress address=sock.receive(rx);if(address==null)break;
       if(!((InetSocketAddress)address).getAddress().isLoopbackAddress())continue;
       int mask=Pad.request(rx.array(),rx.position(),channel);if(mask<=0)continue;
       for(int i=0;i<4;i++)if((mask&(1<<i))!=0){
         Player p=players[i];boolean present=p!=null;
         if((mask&16)!=0){
           byte[] bytes=Pad.header(i,channel,false,present,present?p.battery:-1);Pad.finish(bytes);sock.send(ByteBuffer.wrap(bytes),address);
         }else{dest[i]=address;expiry[i]=now+5000;}
       }
     }
     for(int i=0;i<4;i++){
       Player p=players[i];if(dest[i]==null||now>=expiry[i])continue;
       if(p==null){
         byte[] bytes=Pad.header(i,channel,true,false,-1);Pad.finish(bytes);sock.send(ByteBuffer.wrap(bytes),dest[i]);dest[i]=null;continue;
       }
       sock.send(ByteBuffer.wrap(p.data(channel,SystemClock.elapsedRealtimeNanos()/1000,gain)),dest[i]);
       p.packets++;
     }
   }
 }
 void loop(){
   String end="Relais arrêté";
   try(Server main=new Server(0)){
     long scanAt=0,display=0,report=0;
     while(!done&&generation==epoch){
       long now=SystemClock.elapsedRealtime();
       if(wake){
         wake=false;scanAt=0;
         for(Player p:players)if(p!=null){
           p.lastPoll=-30000;p.attempts=0;p.nextAttempt=now+500;p.nextRepair=now+1200;
           p.quietAt=0;
         }
       }
       if(now>=scanAt||move.get()!=-1){scan(now);scanAt=now+1000;}
       int test=buzz.getAndSet(-1);boolean calibrate=reset;reset=false;
       for(int i=0;i<4;i++){
         Player p=players[i];if(p==null)continue;
         try{if(calibrate){p.reset(now);p.attempts=0;p.nextAttempt=0;}if(test==i)p.vibrate();p.pump(now);}
         catch(Exception e){drop(i);scanAt=now+350;}
       }
       main.run(now);
       if(now>=display){
         display=now+300;int count=0;String[] rows=new String[4];
         for(int i=0;i<4;i++){
           Player p=players[i];if(p==null){rows[i]=problems[i];continue;}
           count++;rows[i]=p.info(now);
           if(now>=report)android.util.Log.i("WiiDSU","J"+(i+1)+" battery="+p.percent+" led="+p.light+" exclusive="+p.grabbed+" ir="+p.ir.visible+" gyro="+p.ng+" acc="+p.na+" presses="+p.presses+" sent="+p.packets);
         }
         cards=rows;status=(count==0?"En attente":count+" / 4 en ligne")+(issue.isEmpty()?"":" • "+issue);
         if(now>=report)try{notifyLevels();}catch(RuntimeException ignored){}
         if(now>=report){report=now+5000;android.util.Log.i("WiiDSU","players="+count);}
       }
       Thread.sleep(Math.max(1,8-(SystemClock.elapsedRealtime()-now)));
     }
   }catch(Exception|LinkageError e){end="Relais • "+e.getClass().getSimpleName()+" • "+e.getMessage();android.util.Log.e("WiiDSU",end);}
   finally{for(int j=0;j<4;j++)drop(j);cards=new String[4];active=false;status=end;if(!done)stopSelf();}
 }
}
