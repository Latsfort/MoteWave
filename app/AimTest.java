package fr.thor.wiilien;
import java.util.Arrays;

final class AimTest {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    static void run(){
        Pad p=new Pad(0);
        p.reset(0);p.hasGyro=true;p.ng=p.na=1;
        p.lastGyro=p.lastAcc=3000;
        p.point(3000,1,0,false);
        check(p.aim.source==Aim.GYRO&&p.aim.valid,"fallback to gyro");
        Arrays.fill(p.filtered,40);
        for(int t=3008;t<=3096;t+=8)p.point(t,1,0,false);
        Cal.Frame f=new Cal.Frame(p,"test",3096);
        byte[] b=p.data(0,3096000,1,0);
        check(f.px>0&&f.py<0&&f.pointing,"preview");
        check((b[40]&255)==170&&(b[42]&255)==170,"two points");
        float u=((b[52]&255)+(b[54]&255))*.5f*1023/255;
        float v=((b[53]&255)+(b[55]&255))*.5f*767/255;
        check(Math.abs(u-(Aim.CENTER_X-Aim.WIDTH*f.px))<2.1&&Math.abs(v-(Aim.CENTER_Y+Aim.HEIGHT*f.py))<1.6,"packet matches preview");
        p.point(3100,1,0,true);
        check(p.aim.x==0&&p.aim.y==0,"center");
        p.aim.mode=Aim.OFF;p.keys[304]=true;p.point(3110,1,0,false);
        b=p.data(0,3110000,1,0);
        check((b[40]&255)==128&&(b[42]&255)==128&&(b[49]&255)==255&&!p.aim.valid,"off keeps buttons");
        p.aim.mode=Aim.IR;p.point(3120,1,0,false);
        check(!p.aim.valid,"IR only");
        p.hasIR=true;p.ir.raw[0]=390;p.ir.raw[1]=360;p.ir.raw[2]=510;p.ir.raw[3]=360;p.ir.sample(3130);
        p.cal=new Cal();p.cal.cx=450;p.cal.cy=360;p.point(3130,1,0,false);
        b=p.data(0,3130000,1,0);
        check((b[52]&255)==113&&(b[54]&255)==142&&(b[53]&255)==128,"IR center");
        p.aim.mode=Aim.AUTO;p.point(3140,1,0,false);p.point(3250,1,0,false);
        check(p.aim.source==Aim.IR,"IR wins");
        p.hasIR=false;p.point(3260,1,0,false);p.point(3370,1,0,false);
        check(p.aim.source==Aim.IR,"brief dropout");
        p.lastGyro=3500;p.point(3500,1,0,false);
        check(p.aim.source==Aim.GYRO,"lost bar");
        p.hasGyro=false;p.lastAcc=3600;p.point(3600,1,0,false);
        check(p.aim.source==Aim.TILT,"no gyro");
        p.smoothAccel[0]=.4f;p.smoothAccel[1]=.3f;
        p.point(3620,1,0,false);
        check(p.aim.x>0&&p.aim.y<0,"tilt");
        p.point(3630,1,0,true);
        check(p.aim.x==0&&p.aim.y==0,"tilt neutral");
        p.aim.mode=Aim.GYRO;p.point(3650,1,0,false);
        check(!p.aim.valid,"missing gyro");
        p.hasGyro=true;p.filtered[0]=900;p.filtered[2]=-900;
        p.point(3690,1,0,false);
        check(p.aim.x==1&&p.aim.y==1.86f,"bounds");
        b=p.data(0,3690000,1,0);
        check((b[53]&255)>=245&&b[53]==b[55],"lower edge");
        p.filtered[2]=30;p.point(3710,1,0,false);
        check(p.aim.y<1.86f,"leave lower edge");
        check(new Pad(1).aim.x==0,"isolated");
        System.out.println("Aim tests passed");
    }
}
