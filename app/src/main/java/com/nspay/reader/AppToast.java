package com.nspay.reader;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
public final class AppToast {
 private AppToast(){}
 public static void show(Context c,String message){TextView v=new TextView(c);v.setText(message);v.setTextColor(Color.WHITE);v.setTextSize(13);v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);v.setGravity(Gravity.CENTER);v.setPadding(22,14,22,14);GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(25,55,110));bg.setCornerRadius(42);v.setBackground(bg);v.setElevation(12);Toast t=Toast.makeText(c,message,Toast.LENGTH_SHORT);t.setView(v);t.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL,0,90);t.show();}
}
