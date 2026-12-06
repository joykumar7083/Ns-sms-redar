package com.nspay.reader;
import android.content.*;
import androidx.work.*;
import java.util.concurrent.TimeUnit;
public class BootReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){if(AppPrefs.loggedIn(c)&&AppPrefs.syncEnabled(c)){PeriodicWorkRequest p=new PeriodicWorkRequest.Builder(SyncWorker.class,15,TimeUnit.MINUTES).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build();WorkManager.getInstance(c).enqueueUniquePeriodicWork("ns_pay_periodic_sync",ExistingPeriodicWorkPolicy.KEEP,p);SyncWorker.enqueue(c);}}
}
