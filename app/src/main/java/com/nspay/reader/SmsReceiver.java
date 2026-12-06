package com.nspay.reader;
import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import java.security.MessageDigest;
public class SmsReceiver extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(i.getAction()))return;for(SmsMessage sms:Telephony.Sms.Intents.getMessagesFromIntent(i)){String body=sms.getMessageBody(),sender=sms.getOriginatingAddress();PaymentParser.Parsed p=PaymentParser.parse(body);if(!p.valid)continue;long at=sms.getTimestampMillis();String fp=hash((sender==null?"":sender)+"|"+body+"|"+at);new SmsStore(c).save(fp,sender,body,p.amount,p.trx,at);notify(c,sender,p.amount,p.trx);if(AppPrefs.loggedIn(c)&&AppPrefs.syncEnabled(c))SyncWorker.enqueue(c);}}
 private String hash(String s){try{byte[] d=MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));StringBuilder b=new StringBuilder();for(byte x:d)b.append(String.format("%02x",x));return b.toString();}catch(Exception e){return String.valueOf(s.hashCode());}}
 private void notify(Context c,String sender,String amount,String trx){String channel="ns_pay_sms";NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(channel,"Payment SMS",NotificationManager.IMPORTANCE_DEFAULT));String detail="Amount: "+(amount.isEmpty()?"—":amount)+" | TrxID: "+(trx.isEmpty()?"—":trx);NotificationCompat.Builder b=new NotificationCompat.Builder(c,channel).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("NS PAY · Payment SMS").setContentText(detail).setStyle(new NotificationCompat.BigTextStyle().bigText("From: "+sender+"\n"+detail+"\nSaved on this device.")).setPriority(NotificationCompat.PRIORITY_DEFAULT).setAutoCancel(true);try{NotificationManagerCompat.from(c).notify((int)(System.currentTimeMillis()%100000),b.build());}catch(SecurityException ignored){}}
}
