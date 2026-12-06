package com.nspay.reader;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import java.security.MessageDigest;

public class SmsReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0) return;

        StringBuilder fullBody = new StringBuilder();
        String sender = parts[0].getOriginatingAddress();
        long receivedAt = parts[0].getTimestampMillis();
        for (SmsMessage part : parts) {
            if (part == null) continue;
            if (fullBody.length() > 0 && part.getMessageBody() != null) fullBody.append("");
            if (part.getMessageBody() != null) fullBody.append(part.getMessageBody());
            receivedAt = Math.min(receivedAt, part.getTimestampMillis());
        }

        String body = fullBody.toString();
        PaymentParser.Parsed parsed = PaymentParser.parse(body);
        if (!parsed.valid) return;

        String fingerprint = hash((sender == null ? "" : sender) + "|" + body + "|" + receivedAt);
        new SmsStore(context).save(fingerprint, sender, body, parsed.amount, parsed.trx, receivedAt);
        notifyUser(context, sender, parsed.amount, parsed.trx);
        if (AppPrefs.loggedIn(context) && AppPrefs.syncEnabled(context)) SyncWorker.enqueue(context);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes("UTF-8"));
            StringBuilder out = new StringBuilder();
            for (byte b : digest) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Exception e) { return String.valueOf(value.hashCode()); }
    }

    private void notifyUser(Context context, String sender, String amount, String trx) {
        String channel = "ns_pay_sms";
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            manager.createNotificationChannel(new NotificationChannel(channel, "Payment SMS", NotificationManager.IMPORTANCE_DEFAULT));
        String detail = "Amount: " + (amount.isEmpty() ? "—" : amount) + " | TrxID: " + (trx.isEmpty() ? "—" : trx);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, channel)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("NS PAY · Payment SMS")
                .setContentText(detail)
                .setStyle(new NotificationCompat.BigTextStyle().bigText("From: " + sender + "\n" + detail + "\nSaved on this device."))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT).setAutoCancel(true);
        try { NotificationManagerCompat.from(context).notify((int)(System.currentTimeMillis() % 100000), notification.build()); }
        catch (SecurityException ignored) { }
    }
}
