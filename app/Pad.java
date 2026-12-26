package fr.thor.wiilien;
import java.util.*;
import java.util.zip.CRC32;
import java.nio.*;

// One independent state per physical remote.
class Pad {
 final int slot;
 final Aim aim=new Aim();
 int manualTilt;
 int manualSigns=RemotePrefs.DEFAULT_SIGNS;
 int signs(){return cal==null?manualSigns:cal.signs;}
 void point(long now,float gain,boolean manualCenter){
   int bits=signs();
   float right=speed(0,gain)*((bits&1)==0?1:-1);
   float up=speed(2,gain)*((bits&4)==0?1:-1);
   boolean ready=now-started>=2300;
   boolean gyro=ready&&hasGyro&&ng>0&&now-lastGyro<500;
   boolean tilt=ready&&na>0&&now-lastAcc<1500;
   boolean center=recenter(now)||manualCenter;
   int tiltMask=cal==null?manualTilt:cal.tiltSigns;
   aim.step(now,hasIR&&ir.tracked(now),ir.pos,cal,gyro,tilt,
       Math.abs(right)<.8f?0:right,Math.abs(up)<.8f?0:up,
       smoothAccel[0]*((tiltMask&1)!=0?-1:1),
       smoothAccel[1]*((tiltMask&4)!=0?-1:1),center);
 }
 Cal cal;
 Cal.Rest startup;
 boolean checked;
 static volatile boolean drift=true;
 static volatile int shortcut=0;
 long lastAcc,lastGyro,quietAt,chordAt;
 Cal.Rest quiet=new Cal.Rest();
 boolean rested;
 boolean recenter(long now){
   boolean down=shortcut==0?keys[257]&&keys[258]:shortcut==1?keys[412]&&keys[407]:shortcut==2&&keys[316];
   if(!down){chordAt=0;return false;}
   if(chordAt==0)chordAt=now;
   return now-chordAt>=(shortcut==2?700:120);
 }
 void trackRest(long now){
   if(!drift||!hasGyro||now-lastGyro>400||now-lastAcc>800||now-lastSample>200){
     quietAt=0;rested=false;return;
   }
   if(quietAt==0){quietAt=now;quiet=new Cal.Rest();}
   quiet.add(gyro,accel);
   if(now-quietAt<2000)return;
   quietAt=0;
   double norm=0;
   for(int j=0;j<3;j++)norm+=quiet.mean[3+j]*quiet.mean[3+j];
   rested=quiet.n>=80&&norm>=70*70&&norm<=135*135;
   for(int j=0;j<3;j++){
     if(quiet.var[j]/quiet.n>160*160||quiet.var[3+j]/quiet.n>7||
        Math.abs(quiet.mean[j]-bias[j])>167.564f*1.35f)rested=false;
   }
   if(rested)for(int j=0;j<3;j++)bias[j]+=.35f*(quiet.mean[j]-bias[j]);
 }
 int battery=-1,presses,bpress,na,ng,packets;
 boolean hasGyro,hasIR;
 final IrPair ir=new IrPair();
 final int[] accel=new int[3],gyro=new int[3];
 final boolean[] keys=new boolean[512];
 final float[] filtered=new float[3],smoothAccel=new float[3],offset=new float[3],bias=new float[3],slow=new float[3];
 long started,lastSample;
 int samples;
 float scale=100;
 int[] seq=new int[2];
 static final int[] CODES={105,108,106,103,257,304,305,258};
 Pad(int s){slot=s;}
 void reset(long now){
   aim.reset();quietAt=0;rested=false;chordAt=0;lastAcc=lastGyro=now;
   startup=new Cal.Rest();checked=false;
   started=now;lastSample=now;samples=0;scale=100;
   for(float[] arr:new float[][]{filtered,smoothAccel,bias,offset,slow})Arrays.fill(arr,0);
 }
 void event(int device,int type,int code,int val,long now){
   if(device==3){
     if(type==3&&code>=16&&code<24)ir.raw[code-16]=val;
     if(type==0&&code==0)ir.sample(now);
   }else if(type==1&&code>=0&&code<512&&device==0){
     keys[code]=val!=0;
     if(val==1){presses++;if(code==305)bpress++;}
   }else if(type==3){
     if(code<3||code>5)return;
     if(device==1){accel[code-3]=val;na++;lastAcc=now;}
     if(device==2){gyro[code-3]=val;ng++;lastGyro=now;}
   }
 }
 void update(long now,float ag){
   if(now-started>2300)trackRest(now);
   float dt=Math.min(.06f,Math.max(0,now-lastSample)*.001f);
   lastSample=now;
   boolean ready=now-started>=2300;
   if(!ready&&now-started>350){
     if(na>0&&(!hasGyro||ng>0))startup.add(gyro,accel);
     samples++;
     if(ng>0)for(int j=0;j<3;j++)bias[j]+=(gyro[j]-bias[j])/samples;
     if(accel[2]>70&&accel[2]<135&&Math.abs(accel[0])<25&&Math.abs(accel[1])<25){
       for(int j=0;j<2;j++)offset[j]+=(accel[j]-offset[j])/samples;
       scale+=(accel[2]-scale)/samples;
     }
   }
   if(ready&&!checked){
     checked=true;
     if(cal!=null&&startup.finish(hasGyro)==null)System.arraycopy(cal.zero,0,bias,0,3);
   }
   for(int j=0;j<3;j++){
     float v=ready&&hasGyro&&now-lastGyro<500?(gyro[j]-bias[j])/167.564f:0;
     float tau=Math.abs(v-filtered[j])>14?.006f:.018f;
     filtered[j]+=dt/(dt+tau)*(v-filtered[j]);
     float a=cal==null?(accel[j]-offset[j])/scale:(accel[j]-(j==2?0:cal.flat[j]))/cal.flat[2];
     slow[j]+=dt/(dt+.32f)*(a-slow[j]);
     a+=(a-slow[j])*(ag-1);
     smoothAccel[j]+=dt/(dt+.013f)*(a-smoothAccel[j]);
   }
 }
 float speed(int axis,float gain){
   float v=filtered[axis];return Math.copySign(Math.max(0,Math.abs(v)-(cal==null?.25f:cal.dead[axis])),v)*gain*(cal==null?1:cal.sensitivity);
 }
 static void finish(byte[] out){
   CRC32 crc=new CRC32();crc.update(out);ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).putInt(8,(int)crc.getValue());
 }
 static byte[] header(int id,int channel,boolean data,boolean connected,int level){
   byte[] out=new byte[data?100:32];
   ByteBuffer p=ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
   p.putInt(0x53555344).putShort((short)1001).putShort((short)(out.length-16)).putInt(0).putInt(0x5749494c+channel);
   p.putInt(data?0x100002:0x100001).put((byte)id);
   if(connected)p.put(new byte[]{2,2,2,2,87,73,73,(byte)(76+channel),(byte)(1+id),(byte)(level<0?0:Math.min(5,1+level/20)),(byte)(data?1:0)});
   return out;
 }
 byte[] data(int channel,long micros,float gain){
   int m=signs();
   return data(channel,micros,gain,(m&4)!=0,(m&1)!=0);
 }
 byte[] data(int channel,long micros,float gain,boolean pitch,boolean yaw){
   byte[] out=header(slot,channel,true,true,battery);
   ByteBuffer p=ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
   p.putInt(32,++seq[channel]);p.putLong(68,micros);
   Arrays.fill(out,40,44,(byte)128);
   p.position(76);
   if(channel==0){
     out[36]|=(byte)((keys[412]?1:0)|(keys[407]?8:0));
     out[38]=(byte)(keys[316]?1:0);
     out[39]=(byte)(recenter(micros/1000)?1:0);
     aim.encode(out);
     for(int j=0;j<CODES.length;j++)if(keys[CODES[j]])out[44+j]=(byte)255;
     p.putFloat(-smoothAccel[0]).putFloat(-smoothAccel[2]).putFloat(smoothAccel[1]);
     p.putFloat(pitch?-speed(2,gain):speed(2,gain)).putFloat(yaw?-speed(0,gain):speed(0,gain)).putFloat(cal!=null&&(cal.signs&2)!=0?-speed(1,gain):speed(1,gain));
   }
   finish(out);return out;
 }
 static int request(byte[] raw,int length,int channel){
   if(length<20||length>raw.length)return -1;
   ByteBuffer p=ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
   if(p.getInt(0)!=0x43555344||p.getShort(6)!=length-16)return -1;
   int check=p.getInt(8);p.putInt(8,0);CRC32 crc=new CRC32();crc.update(raw,0,length);p.putInt(8,check);
   if((int)crc.getValue()!=check)return -1;
   if(p.getInt(16)==0x100001&&length>=25){
     int mask=0;for(int j=0;j<Math.min(4,p.getInt(20))&&24+j<length;j++){int id=raw[24+j]&255;if(id<4)mask|=1<<id;}
     return 16|mask;
   }
   if(p.getInt(16)!=0x100002||length<28)return -1;
   int mask=15;
   if((raw[20]&1)!=0)mask=raw[21]>=0&&raw[21]<4?1<<raw[21]:0;
   if((raw[20]&2)!=0){
     if(raw[22]!=2||raw[23]!=87||raw[24]!=73||raw[25]!=73||raw[26]!=76+channel||raw[27]<1||raw[27]>4)return 0;
     mask&=1<<(raw[27]-1);
   }
   return mask;
 }
}
