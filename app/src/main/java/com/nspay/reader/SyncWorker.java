package com.nspay.reader;

import android.content.Context;
import android.provider.Settings;
import androidx.annotation.NonNull;
import androidx.work.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class SyncWorker extends Worker {
    public SyncWorker(@NonNull Context c, @NonNull WorkerParameters p) { super(c,p); }

    @NonNull @Override public Result doWork() {
        Context c=getApplicationContext();
        if(!AppPrefs.loggedIn(c)||!AppPrefs.syncEnabled(c)) return Result.success();

        SmsStore store=new SmsStore(c);
        for(Map<String,String> row:store.pending()) {
            HttpURLConnection connection=null;
            try {
                URL url=new URL(ApiConfig.ADD_DATA_URL);
                connection=(HttpURLConnection)url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8");
                connection.setRequestProperty("Accept","application/json");

                Map<String,String> fields=new LinkedHashMap<>();
                fields.put("user_email",AppPrefs.email(c));
                fields.put("device_key",AppPrefs.deviceKey(c));
                fields.put("device_ip",Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ANDROID_ID));
                fields.put("address",row.get("sender"));
                fields.put("message",row.get("body"));
                StringBuilder form=new StringBuilder();
                for(Map.Entry<String,String> entry:fields.entrySet()) {
                    if(form.length()>0) form.append('&');
                    form.append(URLEncoder.encode(entry.getKey(),"UTF-8"));
                    form.append('=');
                    form.append(URLEncoder.encode(entry.getValue()==null?"":entry.getValue(),"UTF-8"));
                }
                try(OutputStream out=connection.getOutputStream()) {
                    out.write(form.toString().getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }
                int statusCode=connection.getResponseCode();
                InputStream stream=statusCode>=200&&statusCode<300?connection.getInputStream():connection.getErrorStream();
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                if(stream!=null) {
                    try(InputStream in=stream) {
                        byte[] buffer=new byte[2048]; int n;
                        while((n=in.read(buffer))!=-1) bytes.write(buffer,0,n);
                    }
                }
                JSONObject response=new JSONObject(bytes.toString("UTF-8"));
                if(statusCode>=200&&statusCode<300&&"1".equals(response.optString("status"))) {
                    store.markSynced(Long.parseLong(row.get("id")));
                } else {
                    return Result.retry();
                }
            } catch(Exception e) {
                return Result.retry();
            } finally {
                if(connection!=null) connection.disconnect();
            }
        }
        return Result.success();
    }

    public static void enqueue(Context c) {
        if(!AppPrefs.loggedIn(c)||!AppPrefs.syncEnabled(c)) return;
        Constraints constraints=new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED).build();
        OneTimeWorkRequest request=new OneTimeWorkRequest.Builder(SyncWorker.class)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,20,java.util.concurrent.TimeUnit.SECONDS)
            .build();
        WorkManager.getInstance(c).enqueueUniqueWork("ns_pay_sms_sync",ExistingWorkPolicy.KEEP,request);
    }
}