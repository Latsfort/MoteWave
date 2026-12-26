package fr.thor.wiilien;
import java.util.*;

final class RemotePrefsTest {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    static void run(){
        Map<String,Object> settings=new HashMap<>();
        settings.put("slot0","old");
        settings.put("axes14",0);
        settings.put("axes",0);
        settings.put("pitch",false);
        settings.put("yaw",false);
        settings.put("host","host");
        settings.put("known","known");
        settings.put(RemotePrefs.axes("old"),0);
        settings.put(RemotePrefs.mode("old"),Aim.IR);
        Cal c=new Cal();
        c.flat[2]=100;
        c.signs=4;c.tiltSigns=1;
        settings.put(RemotePrefs.calibration("old"),c.save());
        Pad first=new Pad(0);
        RemotePrefs profiles=new RemotePrefs();
        profiles.load(first,"old",settings,100,false);
        check(first.signs()==4&&first.aim.mode==Aim.IR,"original profile");
        profiles.load(first,"third",settings,200,false);
        check(first.cal==null&&first.signs()==5&&first.aim.mode==Aim.AUTO,"third remote in J1");
        settings.put(RemotePrefs.axes("third"),RemotePrefs.set(first.signs(),1,false));
        settings.put(RemotePrefs.tilt("third"),1);
        Pad fourth=new Pad(3);
        new RemotePrefs().load(fourth,"third",settings,300,false);
        check(fourth.signs()==4,"manual follows physical remote");
        check(fourth.manualTilt==1,"tilt per remote");
        fourth.reset(0);fourth.na=1;fourth.lastAcc=4000;
        fourth.smoothAccel[0]=.4f;
        fourth.point(4000,1,false);fourth.point(4030,1,false);
        check(fourth.aim.x<0&&fourth.aim.source==Aim.TILT,"no gyro, reversed tilt");
        profiles.load(first,"old",settings,320,false);
        check(first.cal!=null&&first.cal.tiltSigns==1,"calibration restored");
        settings.remove(RemotePrefs.axes("old"));
        settings.remove(RemotePrefs.calibration("old"));
        settings.remove(RemotePrefs.mode("old"));
        first.aim.x=.8f;first.bias[0]=50;
        profiles.load(first,"old",settings,400,true);
        check(first.aim.x==0&&first.bias[0]==0&&first.cal==null&&first.signs()==5,"reset one");
        check(RemotePrefs.manual(settings,"third")==4,"other remote preserved");
        settings.keySet().removeIf(RemotePrefs::remoteData);
        check(settings.size()==1&&settings.containsKey("host"),"forget all, preserve local address");
        check(Cal.tiltDirection(new int[]{0,-36,93},c,1)==-1,"raise nose");
        check(Cal.tiltDirection(new int[]{36,0,93},c,2)==1,"lower right edge");
        check(Cal.tiltDirection(new int[]{0,0,100},c,1)==0,"no false tilt");
        check(Cal.tiltDirection(new int[]{39,39,80},c,1)==0,"reject diagonals");
        String old=c.save().substring(0,c.save().lastIndexOf(','));
        check(Cal.read(old).tiltSigns==0&&Cal.read(old).signs==4,"0.14 compatibility");
        System.out.println("Per-remote settings, third remote in J1, two resets, tilt and migration passed");
    }
}
