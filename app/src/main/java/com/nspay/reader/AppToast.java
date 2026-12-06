package com.nspay.reader;

import android.content.Context;
import android.widget.Toast;

public final class AppToast {
    private AppToast() {}

    public static void show(Context context, String message) {
        Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }
}
