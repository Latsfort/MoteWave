package fr.thor.wiilien;
import java.util.Arrays;
final class IrPair {
 final int[] raw=new int[8];
 final float[] pos=new float[4];
 int visible, frames, pairs;
 boolean locked;
 long last=-1000;
 IrPair(){Arrays.fill(raw,1023);}
 boolean valid(int i){return raw[i]>=0&&raw[i]<=1023&&raw[i+1]>=0&&raw[i+1]<768;}
 void sample(long now){
   ++frames;visible=0;
   int a=-1,b=-1;float best=Float.MAX_VALUE;
   boolean recent=now-last<100;
   for(int i=0;i<8;i+=2)if(valid(i)){
     visible++;
     for(int j=i+2;j<8;j+=2)if(valid(j)){
       float dx=raw[i]-raw[j],dy=raw[i+1]-raw[j];
       float distance=(float)Math.sqrt(dx*dx+dy*dy);
       if(distance<24||distance>790)continue;
       int l=dx<=0?i:j,r=l==i?j:i;
       float score=recent?Math.abs(raw[l]-pos[0])+Math.abs(raw[l+1]-pos[1])+Math.abs(raw[r]-pos[2])+Math.abs(raw[r+1]-pos[3]):Math.abs(dy)+.1f*Math.abs(distance-120);
       if(score<best){best=score;a=l;b=r;}
     }
   }
   locked=a>=0;
   if(!locked)return;
   pairs++;
   for(int k=0;k<4;k++){
     float delta=raw[(k<2?a:b)+(k%2)]-pos[k];
     float factor=recent?(Math.abs(delta)>15?.87f:.5f):1;
     pos[k]+=factor*delta;
   }
   last=now;
 }
 boolean tracked(long now){return locked||(last>=0&&now-last<65);}
 void encode(byte[] out,long now){
   if(!tracked(now))return;
   out[40]=out[42]=(byte)170;
   for(int i=0;i<4;i++)out[52+i]=(byte)Math.round(pos[i]*255/(i%2==0?1023f:767f));
 }
}
