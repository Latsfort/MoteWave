package fr.thor.wiilien;
import java.util.Arrays;
class Test {
 public static void main(String[] args) {
   if(!Arrays.equals(Pin.from("11:22:33:44:55:66"),new byte[]{102,85,68,51,34,17}))throw new AssertionError();
   if(!Arrays.equals(Pin.from("aA:ff:00:01:02:03"),new byte[]{3,2,1,0,-1,-86}))throw new AssertionError();
   for(String s:new String[]{"","zz:ff:00:01:02:03","02:00:00:00:00:00","00:00:00:00:00:00","11:22"}){
     try{Pin.from(s);throw new AssertionError();}catch(IllegalArgumentException expected){}
   }
   IrPair ir=new IrPair();
   ir.sample(0);
   if(ir.tracked(0))throw new AssertionError();
   ir.raw[4]=575;ir.raw[5]=98;ir.raw[0]=452;ir.raw[1]=103;ir.sample(50);
   byte[] packet=new byte[100];ir.encode(packet,6000);
   if((packet[52]&255)!=113||(packet[53]&255)!=34||(packet[54]&255)!=143||(packet[55]&255)!=33||(packet[40]&255)!=170)throw new AssertionError();
   ir.raw[1]=1023;ir.sample(6010);
   if(ir.tracked(6150))throw new AssertionError();
   ir.raw[1]=103;ir.sample(6200);
   ir.raw[0]=575;ir.raw[4]=452;ir.sample(6210);
   if(!ir.tracked(6210)||ir.pos[0]>ir.pos[2])throw new AssertionError();
   Pad[] group=new Pad[4];
   for(int j=0;j<4;j++){
     Pad p=group[j]=new Pad(j);p.reset(0);p.hasGyro=true;
     p.event(1,3,5,100,0);
     p.event(2,3,4,300,0);
     p.event(0,1,Pad.CODES[j],1,0);
     for(int t=8;t<=3200;t+=8)p.update(t,1);
     packet=p.data(0,3200000,1,false,false);
     if(packet[20]!=j||packet[29]!=j+1||packet[21]!=2||packet[31]!=1)throw new AssertionError();
     for(int k=0;k<8;k++)if((packet[44+k]&255)!=(k==j?255:0))throw new AssertionError();
     java.nio.ByteBuffer buf=java.nio.ByteBuffer.wrap(packet).order(java.nio.ByteOrder.LITTLE_ENDIAN);
     if(Math.abs(buf.getFloat(80)+1)>.001||Math.abs(buf.getFloat(92))>.001)throw new AssertionError();
     byte[] req=new byte[28];java.nio.ByteBuffer r=java.nio.ByteBuffer.wrap(req).order(java.nio.ByteOrder.LITTLE_ENDIAN);
     r.putInt(0,0x43555344);r.putShort(4,(short)1001);r.putShort(6,(short)12);r.putInt(16,0x100002);
     req[20]=1;req[21]=(byte)j;Pad.finish(req);
     if(Pad.request(req,28,0)!=(1<<j))throw new AssertionError();
     req[20]=2;System.arraycopy(packet,24,req,22,6);r.putInt(8,0);Pad.finish(req);
     if(Pad.request(req,28,0)!=(1<<j))throw new AssertionError();
     req[27]^=1;if(Pad.request(req,28,0)!=-1)throw new AssertionError();
   }
   for(int mask=0;mask<256;mask++)for(int j=0;j<4;j++){
     Pad p=group[j];Arrays.fill(p.filtered,10.25f);
     java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(p.data(0,3500000,1,mask)).order(java.nio.ByteOrder.LITTLE_ENDIAN);
     if(b.getFloat(88)!=((mask&(16<<j))!=0?-10:10)||b.getFloat(92)!=((mask&(1<<j))!=0?-10:10)||b.getFloat(96)!=10)throw new AssertionError();
   }
   System.out.println("256 axis combinations x 4 slots OK");
   Cal.Rest r=new Cal.Rest();
   for(int n=0;n<150;n++)r.add(new int[]{-1990+n%3,-1944,-1768},new int[]{-2,-14,116});
   Cal cal=r.finish(true);if(cal==null||cal.flat[2]!=116)throw new AssertionError();
   if(Cal.direction(new float[]{1,4,30},2)!=1||Cal.direction(new float[]{-30,4,3},0)!=-1||Cal.direction(new float[]{20,25,0},0)!=0)throw new AssertionError();
   cal.signs=5;cal.cx=450;cal.cy=360;
   cal=Cal.read(cal.save());
   if(cal==null||Cal.mapped(cal.signs,0)!=5||Cal.mapped(cal.signs,1)!=0||Cal.read("bad")!=null)throw new AssertionError();
   cal.center(packet,new float[]{390,360,510,360});
   if((packet[52]&255)!=113||(packet[54]&255)!=142||(packet[53]&255)!=128)throw new AssertionError();
   for(int j=0;j<2;j++){
     Pad p=group[j];p.cal=cal;
     java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(p.data(0,3500000,1,0)).order(java.nio.ByteOrder.LITTLE_ENDIAN);
     if(b.getFloat(88)!=(j==0?-10:10)||b.getFloat(92)!=(j==0?-10:10))throw new AssertionError();
     p.cal=null;
   }
   for(int n=0;n<100;n++)r.add(new int[]{2000,-1900,4000},new int[]{50,-12,80});
   if(r.finish(true)!=null)throw new AssertionError();
   System.out.println("Rest, motion rejection, directions, persistence, slot changes, IR centering OK");
   Pad q=new Pad(1);q.reset(0);q.hasGyro=true;
   for(int t=8;t<=14000;t+=8){
     q.event(1,3,5,100,t);q.event(2,3,3,t>2500?140:0,t);q.update(t,1);
   }
   if(!q.rested||q.bias[0]<100||q.bias[0]>=140)throw new AssertionError("slow correction");
   float before=q.bias[0];
   for(int t=14008;t<=20000;t+=8){
     q.event(1,3,5,100,t);q.event(2,3,3,950,t);q.update(t,1);
   }
   if(q.bias[0]!=before)throw new AssertionError("movement absorbed");
   q.keys[257]=q.keys[258]=true;
   if(q.data(0,20000000,1,0)[39]!=0||q.data(0,20200000,1,0)[39]!=1)throw new AssertionError("shortcut");
   Pad.shortcut=3;if(q.data(0,20300000,1,0)[39]!=0)throw new AssertionError("off");
   System.out.println("Drift, preserved intentional motion, recenter OK");
   group[1]=null;
   for(int i:new int[]{0,2,3})if(group[i].data(0,3300000,1,false,false)[20]!=i)throw new AssertionError();
   System.out.println("PIN, IR, 4 DSU slots, per-player buttons, motion, ID/MAC routing and CRC tests passed");
 }
}
