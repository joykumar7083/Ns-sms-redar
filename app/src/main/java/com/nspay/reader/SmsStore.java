package com.nspay.reader;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;
public class SmsStore extends SQLiteOpenHelper {
 public SmsStore(Context c){super(c,"ns_pay_sms.db",null,1);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE sms(id INTEGER PRIMARY KEY AUTOINCREMENT, fingerprint TEXT UNIQUE, sender TEXT, body TEXT, amount TEXT, trx TEXT, received_at INTEGER, synced INTEGER DEFAULT 0)");}
 public void onUpgrade(SQLiteDatabase d,int oldV,int newV){ /* Keep queued financial messages during upgrades. */ }
 public synchronized void save(String fingerprint,String sender,String body,String amount,String trx,long at){SQLiteDatabase d=getWritableDatabase();ContentValues v=new ContentValues();v.put("fingerprint",fingerprint);v.put("sender",sender);v.put("body",body);v.put("amount",amount);v.put("trx",trx);v.put("received_at",at);d.insertWithOnConflict("sms",null,v,SQLiteDatabase.CONFLICT_IGNORE);}
 public synchronized List<Map<String,String>> pending(){List<Map<String,String>> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT id,sender,body,amount,trx,received_at FROM sms WHERE synced=0 ORDER BY id ASC LIMIT 50",null)){while(c.moveToNext()){Map<String,String> m=new HashMap<>();for(String k:new String[]{"id","sender","body","amount","trx","received_at"})m.put(k,c.getString(c.getColumnIndexOrThrow(k)));out.add(m);}}return out;}
 public synchronized List<Map<String,String>> recent(){List<Map<String,String>> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT sender,body,amount,trx,received_at,synced FROM sms ORDER BY id DESC LIMIT 100",null)){while(c.moveToNext()){Map<String,String> m=new HashMap<>();for(String k:new String[]{"sender","body","amount","trx","received_at","synced"})m.put(k,c.getString(c.getColumnIndexOrThrow(k)));out.add(m);}}return out;}
 public synchronized void markSynced(long id){ContentValues v=new ContentValues();v.put("synced",1);getWritableDatabase().update("sms",v,"id=?",new String[]{String.valueOf(id)});}
}
