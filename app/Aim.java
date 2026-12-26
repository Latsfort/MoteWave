package fr.thor.wiilien;

// One instance per remote, updated on the sensor thread independently of UDP traffic.
// Screen space is normalized, right/down positive. The camera mirrors horizontal positions.
final class Aim {
    static final int AUTO=0, IR=1, GYRO=2, TILT=3, OFF=4;
    static final String[] names={"Automatique","Barre IR","MotionPlus","Inclinaison","Désactivée"};
    static final float CENTER_X=511.5f, CENTER_Y=383.5f, WIDTH=270, HEIGHT=192;
    final float[] points=new float[4];
    int mode=AUTO, source=OFF;
    boolean valid;
    float x,y,tiltX,tiltY;
    long last=-1, seen=-1, lost=-1;
    int previous=-1;

    static float limit(float f){return Math.max(-1,Math.min(1,f));}
    static float tilt(float g){
        return Math.copySign(Math.max(0,Math.abs(g)-.045f)/.46f,g);
    }
    void reset(){
        valid=false; x=y=tiltX=tiltY=0; last=seen=lost=-1; source=OFF; previous=-1;
    }
    void step(long now, boolean camera, float[] raw, Cal cal, boolean gyro, boolean accel,
              float right, float up, float ax, float ay, boolean center){
        if(mode!=previous || (last>=0 && now-last>500)){
            reset(); previous=mode;
        }
        float dt=last<0?0:Math.min(.04f,Math.max(0,now-last)*.001f);
        last=now;
        if(camera){
            lost=-1;
            if(seen<0)seen=now;
        }else{
            seen=-1;
            if(lost<0)lost=now;
        }
        int next=mode;
        if(mode==AUTO){
            if(camera&&(source==IR||now-seen>=100))next=IR;
            else if(!camera&&source==IR&&now-lost<180)return;
            else next=gyro?GYRO:accel?TILT:OFF;
        }
        source=next;
        valid=false;
        if(source==OFF)return;
        if(source==IR){
            if(!camera)return;
            for(int j=0;j<2;j++){
                float mid=(raw[j]+raw[j+2])*.5f, half=(raw[j+2]-raw[j])*.5f;
                float full=j==0?1023:767;
                if(cal!=null)mid=full/2+(mid-(j==0?cal.cx:cal.cy))*(j==0?cal.sx:cal.sy);
                mid=Math.max(Math.abs(half),Math.min(full-Math.abs(half),mid));
                points[j]=mid-half;points[j+2]=mid+half;
                if(j==0)x=limit((CENTER_X-mid)/WIDTH);
                else y=limit((mid-CENTER_Y)/HEIGHT);
            }
        }else{
            if(source==GYRO){
                if(!gyro)return;
                x=center?0:limit(x+right*dt/12.5f);
                // Allow the pointer to travel below the nominal screen edge.
                // Wii games offset the frame according to sensor bar placement.
                y=center?0:Math.max(-1f,Math.min(1.86f,y-up*dt/8.75f));
            }else{
                if(!accel)return;
                if(center){tiltX=ax;tiltY=ay;x=y=0;}
                float k=dt/(dt+.075f);
                x+=k*(limit(tilt(ax-tiltX))-x);
                y+=k*(Math.max(-1f,Math.min(1.86f,-tilt(ay-tiltY)))-y);
            }
            float u=CENTER_X-WIDTH*x,v=CENTER_Y+HEIGHT*y;
            points[0]=u-62;points[2]=u+62;points[1]=points[3]=v;
        }
        valid=true;
    }
    void encode(byte[] out){
        if(!valid)return;
        out[40]=out[42]=(byte)170;
        for(int i=0;i<4;i++)out[52+i]=(byte)Math.round(points[i]*255/(i%2==0?1023f:767f));
    }
}
