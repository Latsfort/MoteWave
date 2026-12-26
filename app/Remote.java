package fr.thor.wiilien;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.os.SystemClock;
final class Remote extends View {
 static final int[] colors={0xff49e6da,0xffac9aff,0xffffb871,0xffff839e};
 final Paint p=new Paint(3);
 final int slot,accent;
 final Matrix warp=new Matrix();
 final float[] src={-27,-104,27,-104,27,104,-27,104};
 final float[] dst=new float[8];
 float roll=0,pitch=0,turn=0;
 long last;
 boolean online;
 String keys="";
 Remote(Context c,int i){super(c);slot=i;accent=colors[i];setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 void fill(int col){p.setShader(null);p.setColor(col);p.setStyle(Paint.Style.FILL);}
 void gradient(float a,float b,int left,int right){
   p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
   p.setShader(new LinearGradient(a,0,b,0,left,right,Shader.TileMode.CLAMP));
 }
 void round(Canvas c,float x,float y,float x2,float y2,float r){c.drawRoundRect(x,y,x2,y2,r,r,p);}
 void button(Canvas c,float x,float y,float r,String label){
   boolean active=keys.contains(label+" ");
   fill(0xff8894aa);c.drawCircle(x,y+1,r+.7f,p);
   fill(0xffc7cfdf);c.drawCircle(x,y,r,p);
   gradient(x-r,x+r,active?accent:0xffffffff,active?accent:0xffe6ecf5);c.drawCircle(x,y-.8f,r-.6f,p);
   fill(0xff33485f);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(r*1.14f);p.setFakeBoldText(true);
   c.drawText(label,x,y+.31f*r,p);
 }
 void face(Canvas c){
   gradient(-27,27,0xffe6edf7,0xffafbfd0);round(c,-27,-104,27,104,8);
   gradient(-26,26,0xffffffff,0xffe2e8f0);round(c,-26,-103,25,102,7);
   fill(0xffed6465);c.drawCircle(-15,-92,3.8f,p);
   fill(0xff8595ac);round(c,-17,-74,17,-61,2);round(c,-6.5f,-85,6.5f,-50,2);
   fill(keys.matches(".*[↑↓←→].*")?accent:0xff324359);
   round(c,-16,-74,16,-63,1.3f);round(c,-5.5f,-85,5.5f,-52,1.3f);
   fill(0xff172c42);c.drawCircle(0,-68.5f,3.2f,p);
   button(c,0,-31,12,"A");
   button(c,-16,-5,5.4f,"−");button(c,16,-5,5.4f,"+");
   fill(keys.contains("HOME")?accent:0xff7188aa);c.drawCircle(0,-5,6,p);
   fill(0xffffffff);round(c,-2.5f,-6,2.5f,-2,.7f);c.save();c.translate(0,-6);c.rotate(45);c.drawRect(-2,-2,2,2,p);c.restore();
   fill(0xff8998aa);
   for(int a=-2;a<=2;a++)for(int b=0;b<4;b++)c.drawCircle(4*a,12+4*b,1,p);
   button(c,0,45,8.5f,"1");button(c,0,69,8.5f,"2");
   for(int j=0;j<4;j++){fill(online&&j==slot?accent:0xff9faebd);round(c,-18+10*j,89,-12+10*j,93,1);}
 }
 void project(float z){
   double r=roll+.32,t=pitch-.19;
   for(int i=0;i<8;i+=2){
     double x=src[i]*Math.cos(r)+z*Math.sin(r),d=z*Math.cos(r)-src[i]*Math.sin(r);
     double y=src[i+1]*Math.cos(t)-d*Math.sin(t);
     double scale=475/(475-src[i+1]*Math.sin(t)-d*Math.cos(t));
     dst[i]=(float)(x*scale);dst[i+1]=(float)(y*scale);
   }
   warp.setPolyToPoly(src,0,dst,0,4);
 }
 protected void onDraw(Canvas c){
   Cal.Frame f=Bridge.active?Bridge.live.get(slot):null;online=f!=null;
   keys=online?f.buttons:"";
   long now=SystemClock.elapsedRealtime();
   float mix=Math.min(1,(now-last)/88f);last=now;
   float x=online?f.a[0]/100f:0,y=online?f.a[1]/100f:0;
   roll+=mix*(Math.max(-1,Math.min(1,x))*.83f-roll);
   pitch+=mix*(Math.max(-1,Math.min(1,y))*.79f-pitch);
   turn+=mix*((online?Math.max(-16,Math.min(16,f.rate[0]*.32f)):0)-turn);
   c.translate(getWidth()*.51f,getHeight()*.49f);
   float s=Math.min(getWidth()/145f,getHeight()/250f);c.scale(s,s);
   int col=online?accent:0xff95a7c7;
   fill(-1);p.setShader(new RadialGradient(0,0,106,(col&0xffffff)|(online?0x51000000:0x16000000),0,Shader.TileMode.CLAMP));
   c.drawCircle(0,0,106,p);
   fill((col&0xffffff)|0x2a000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);
   for(int i=0;i<3;i++)c.drawCircle(0,0,49+i*17,p);
   c.rotate(14+turn);
   if(!online)c.saveLayerAlpha(-145,-160,145,160,65);
   c.save();c.translate(-8,10);fill(0x39000000);round(c,-33,-104,25,110,12);c.restore();
   for(int z=-22;z<0;z+=2){
     project(z);c.save();c.concat(warp);fill(Color.rgb(118+3*(z+22),137+3*(z+22),165+2*(z+22)));
     round(c,-27,-104,27,104,8);
     if(keys.contains("B ")) {fill(accent);round(c,-29,-48,-23,-24,2);}
     c.restore();
   }
   project(0);c.save();c.concat(warp);face(c);c.restore();
   if(!online)c.restore();
   if(isShown()&&hasWindowFocus()&&online)postInvalidateDelayed(30);
 }
}
