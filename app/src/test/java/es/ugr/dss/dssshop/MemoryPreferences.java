package es.ugr.dss.dssshop;
import android.content.SharedPreferences;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Doble de almacenamiento SOLO para pruebas unitarias; no sustituye al backend en la app. */
class MemoryPreferences implements SharedPreferences {
    private final Map<String,Object> values=new ConcurrentHashMap<>();
    boolean failNextCommit;
    public Map<String,?> getAll() { return new HashMap<>(values); }
    public String getString(String k,String fallback) { return (String)values.getOrDefault(k,fallback); }
    @SuppressWarnings("unchecked") public Set<String> getStringSet(String k,Set<String> fallback) { return (Set<String>)values.getOrDefault(k,fallback); }
    public int getInt(String k,int f) { return (Integer)values.getOrDefault(k,f); }
    public long getLong(String k,long f) { return (Long)values.getOrDefault(k,f); }
    public float getFloat(String k,float f) { return (Float)values.getOrDefault(k,f); }
    public boolean getBoolean(String k,boolean f) { return (Boolean)values.getOrDefault(k,f); }
    public boolean contains(String k) { return values.containsKey(k); }
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
    public Editor edit() { return new MemoryEditor(); }
    private class MemoryEditor implements Editor {
        Map<String,Object> changes=new HashMap<>(); boolean clear;
        public Editor putString(String k,String v) { changes.put(k,v); return this; }
        public Editor putStringSet(String k,Set<String> v) { changes.put(k,v); return this; }
        public Editor putInt(String k,int v) { changes.put(k,v); return this; }
        public Editor putLong(String k,long v) { changes.put(k,v); return this; }
        public Editor putFloat(String k,float v) { changes.put(k,v); return this; }
        public Editor putBoolean(String k,boolean v) { changes.put(k,v); return this; }
        public Editor remove(String k) { changes.put(k,null); return this; }
        public Editor clear() { clear=true; return this; }
        public boolean commit() {
            if(failNextCommit) { failNextCommit=false; return false; }
            if(clear) values.clear();
            changes.forEach((k,v)->{if(v==null) values.remove(k);else values.put(k,v);}); return true;
        }
        public void apply() { commit(); }
    }
}
