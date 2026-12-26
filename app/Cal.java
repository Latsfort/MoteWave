package fr.thor.wiilien;
import java.util.*;
final class Cal {
 // yaw, roll, pitch. Sign bits describe physical gestures before the Dolphin profile.
 float[] zero=new float[3], flat=new float[3], dead=new float[3];
 int signs,tiltSigns;
 float sensitivity=1;
 float cx=511.5f,cy=383.5f,sx=1,sy=1;
 String save(){
   StringBuilder b=new StringBuilder(""+signs+","+sensitivity);
   for(float[] v:new float[][]{zero,flat,dead})for(float f:v)b.append(',').append(f);
   return b+","+cx+","+cy+","+sx+","+sy+","+tiltSigns;
 }
 static Cal read(String s){
   if(s==null)return null;
   try{
     String[] a=s.split(",");if(a.length!=15&&a.length!=16)return null;
     Cal c=new Cal();c.signs=Integer.parseInt(a[0]);c.sensitivity=Float.parseFloat(a[1]);
     int i=2;
     for(float[] v:new float[][]{c.zero,c.flat,c.dead})for(int j=0;j<3;j++){
       v[j]=Float.parseFloat(a[i++]);if(!Float.isFinite(v[j]))return null;
     }
     c.cx=Float.parseFloat(a[i++]);c.cy=Float.parseFloat(a[i++]);
     c.sx=Float.parseFloat(a[i++]);c.sy=Float.parseFloat(a[i++]);
     if(a.length==16)c.tiltSigns=Integer.parseInt(a[i])&5;
     return c.flat[2]>=70&&c.flat[2]<=140&&c.sensitivity>=.5f&&c.sensitivity<=2&&c.cx>=0&&c.cx<=1023&&c.cy>=0&&c.cy<=767&&Math.abs(c.sx)<=1.5&&Math.abs(c.sy)<=1.5?c:null;
   }catch(Exception e){return null;}
 }
 static class Rest {
   int n;
   float[] mean=new float[6],var=new float[6];
   void add(int[] g,int[] a){
     n++;
     for(int i=0;i<6;i++){
       float x=i<3?g[i]:a[i-3],d=x-mean[i];
       mean[i]+=d/n;var[i]+=d*(x-mean[i]);
     }
   }
   Cal finish(boolean gyro){
     if(n<50||mean[5]<70||mean[5]>140||Math.abs(mean[3])>35||Math.abs(mean[4])>35)return null;
     Cal c=new Cal();
     for(int i=0;i<3;i++){
       float sigma=(float)Math.sqrt(var[i]/n)/167.564f;
       if((gyro&&sigma>1.8f)||var[i+3]/n>10)return null;
       c.zero[i]=mean[i];c.flat[i]=mean[i+3];c.dead[i]=Math.max(.25f,Math.min(1.6f,2*sigma));
     }
     return c;
   }
 }
 static int direction(float[] degrees,int axis){
   if(Math.abs(degrees[axis])<10)return 0;
   for(int i=0;i<3;i++)if(i!=axis&&Math.abs(degrees[i])>.78f*Math.abs(degrees[axis]))return 0;
   return degrees[axis]>0?1:-1;
 }
 // For a remote without MotionPlus, measure gravity rather than angular velocity.
 static int tiltDirection(int[] a,Cal c,int step){
   int j=step==1?1:0;
   float v=(a[j]-c.flat[j])/c.flat[2],other=(a[1-j]-c.flat[1-j])/c.flat[2];
   float z=a[2]/c.flat[2],norm=v*v+other*other+z*z;
   if(z<.35f||Math.abs(v)<.23f||Math.abs(other)>.75f*Math.abs(v)||norm<.55f||norm>1.55f)return 0;
   return v<0?-1:1;
 }
 static class Frame {
   final String id;
   final float px,py;
   final boolean pointing;
   final int mode,source,manualSigns,manualTilt;
   boolean usesTilt(){return mode==Aim.TILT||!gyro||source==Aim.TILT;}
   String manualKey(){return usesTilt()?RemotePrefs.tilt(id):RemotePrefs.axes(id);}
   final long time;
   final boolean gyro,tracked;
   final int na,ng,points,battery;
   final boolean camera,rested,starting,stale;
   final int[] g,a;
   final float[] ir,rate;
   final Cal current;
   final String buttons;
   final boolean held;
   Frame(Pad p,String id,long t){
     manualTilt=p.manualTilt;manualSigns=p.manualSigns;px=p.aim.x;py=p.aim.y;mode=p.aim.mode;source=p.aim.source;pointing=p.aim.valid;
     battery=p.battery;camera=p.hasIR;rested=p.rested;starting=t-p.started<2300;
     stale=t-p.lastAcc>4000||(p.hasGyro&&t-p.lastGyro>4000);
     this.id=id;time=t;gyro=p.hasGyro;na=p.na;ng=p.ng;
     g=p.gyro.clone();a=p.accel.clone();ir=p.ir.pos.clone();
     points=p.hasIR?p.ir.visible:0;tracked=p.hasIR&&p.ir.tracked(t);
     rate=p.filtered.clone();current=p.cal;held=p.keys[304];
     StringBuilder s=new StringBuilder();
     for(int j=0;j<codes.length;j++)if(p.keys[codes[j]])s.append(names[j]).append(" ");
     buttons=s.toString();
   }
   static final int[] codes={304,305,257,258,412,407,316,103,108,105,106};
   static final String[] names={"A","B","1","2","−","+","HOME","↑","↓","←","→"};
 }
}
