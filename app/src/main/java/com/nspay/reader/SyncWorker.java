package com.nspay.reader;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.*;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.util.*;
public class SyncWorker extends Worker {
 public SyncWorker(@NonNull Context c,@NonNull WorkerParameters p){super(c,p);}
 public Result doWork(){Context c=getApplicationContext();if(!AppPrefs.loggedIn(c)||!AppPrefs.syncEnabled(c))return Result.success();for(Map<String,String> row:new SmsStore(c).pending()){HttpURLConnection h=null;try{
 URL url=new URL(ApiConfig.ADD_DATA_URL);h=(HttpURLConnection)url.openConnection();h.setRequestMethod("POST");h.setConnectTimeout(15000);h.setReadTimeout(20000);h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json; charset=utf-8");h.setRequestProperty("Accept","application/json");
 JSONObject j=new JSONObject();j.put("user_email",AppPrefs.email(c));j.put("device_key",AppPrefs.deviceKey(c));j.put("device_ip",android.provider.Settings.Secure.getString(c.getContentResolver(),android.provider.Settings.Secure.ANDROID_ID));j.put("amount",row.get("amount"));j.put("trx_id",row.get("trx"));j.put("received_at",row.get("received_at"));byte[] data=j.toString().getBytes("UTF-8");try(OutputStream os=h.getOutputStream()){os.write(data);}
 int code=h.getResponseCode();InputStream is=code>=200&&code<300?h.getInputStream():h.getErrorStream();ByteArrayOutputStream b=new ByteArrayOutputStream();if(is!=null){byte[] buf=new byte[2048];int n;while((n=is.read(buf))>0)b.write(buf,0,n);}JSONObject response=new JSONObject(b.toString("UTF-8"));if(code>=200&&code<300&&response.optInt("status",0)==1)new SmsStore(c).markSynced(Long.parseLong(row.get("id")));else return Result.retry();
 }catch(Exception e){return Result.retry();}finally{if(h!=null)h.disconnect();}}return Result.success();}
 public static void enqueue(Context c){if(!AppPrefs.syncEnabled(c))return;Constraints cs=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();OneTimeWorkRequest r=new OneTimeWorkRequest.Builder(SyncWorker.class).setConstraints(cs).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,20,java.util.concurrent.TimeUnit.SECONDS).build();WorkManager.getInstance(c).enqueueUniqueWork("ns_pay_sms_sync",ExistingWorkPolicy.KEEP,r);}
}
