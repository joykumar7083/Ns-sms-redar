package com.nspay.reader;
import android.content.Context;
import android.content.SharedPreferences;
public final class AppPrefs {
 private static final String P="ns_pay_secure_prefs";
 private AppPrefs(){}
 private static SharedPreferences p(Context c){return c.getSharedPreferences(P,Context.MODE_PRIVATE);}
 public static void saveLogin(Context c,String email,String key,String name){p(c).edit().putString("email",email).putString("device_key",key).putString("name",name).putBoolean("logged_in",true).apply();}
 public static boolean loggedIn(Context c){return p(c).getBoolean("logged_in",false);}
 public static String email(Context c){return p(c).getString("email","");}
 public static String deviceKey(Context c){return p(c).getString("device_key","");}
 public static String name(Context c){return p(c).getString("name","");}
 public static boolean syncEnabled(Context c){return p(c).getBoolean("sync_enabled",false);}
 public static void setSyncEnabled(Context c,boolean enabled){p(c).edit().putBoolean("sync_enabled",enabled).apply();}
 public static void logout(Context c){p(c).edit().clear().apply();}
}