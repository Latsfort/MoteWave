package fr.thor.wiilien;

import java.util.Map;
import java.util.Objects;

// No player number is part of a remote's motion settings.
final class RemotePrefs {
    static final int DEFAULT_SIGNS = 5; // previous fresh-install pitch and yaw
    static String axes(String id) { return "manual15." + id; }
    static String tilt(String id) { return "tilt15." + id; }
    static String mode(String id) { return "aim14." + id; }
    static String calibration(String id) { return "cal11." + id; }

    static boolean legacy(String key) {
        return key.equals("axes14") || key.equals("axes") || key.equals("pitch") || key.equals("yaw");
    }

    static boolean remoteData(String key) {
        return legacy(key) || key.startsWith("slot") || key.startsWith("cal11.") ||
               key.startsWith("aim14.") || key.startsWith("manual15.") || key.startsWith("tilt15.") || key.equals("known");
    }

    static int integer(Map<String,?> prefs, String key, int fallback) {
        Object value = prefs.get(key);
        return value instanceof Integer ? (int)value : fallback;
    }

    static int manual(Map<String,?> prefs,String id) {
        return integer(prefs, axes(id), DEFAULT_SIGNS) & 5;
    }

    static int set(int bits,int flag,boolean inverted) {
        return inverted ? bits | flag : bits & ~flag;
    }

    private String previous;
    private String owner;

    void load(Pad p, String id, Map<String,?> prefs, long now, boolean reset) {
        Object raw = prefs.get(calibration(id));
        String encoded = raw instanceof String ? (String)raw : null;
        int mode = integer(prefs, mode(id), Aim.AUTO);
        int manual = manual(prefs,id);
        int tilt = integer(prefs, tilt(id), 0) & 5;
        if(p.manualSigns != manual || p.manualTilt != tilt)p.aim.reset();
        p.manualTilt = tilt;
        p.manualSigns = manual;
        p.aim.mode = mode >= Aim.AUTO && mode <= Aim.OFF ? mode : Aim.AUTO;
        boolean changed = owner != null && !owner.equals(id);
        if(reset || changed || !Objects.equals(previous,encoded)){
            previous = encoded;
            p.cal = Cal.read(encoded);
            p.aim.reset();
            if(reset || changed || p.cal == null) p.reset(now);
            else if(p.checked) {
                System.arraycopy(p.cal.zero,0,p.bias,0,3);
                java.util.Arrays.fill(p.filtered,0);
            }
        }
        owner = id;
    }
}
