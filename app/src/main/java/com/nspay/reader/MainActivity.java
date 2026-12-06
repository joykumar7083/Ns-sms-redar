package com.nspay.reader;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.android.volley.*;
import com.android.volley.toolbox.*;
import org.json.JSONObject;
import java.util.*;
public class MainActivity extends AppCompatActivity {
 private LinearLayout loginPanel,dashboardPanel; private EditText email,key; private LinearLayout list; private TextView pending,status; private android.widget.CheckBox consent;
 protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_main);
 loginPanel=findViewById(R.id.loginPanel);dashboardPanel=findViewById(R.id.dashboardPanel);email=findViewById(R.id.emailInput);key=findViewById(R.id.keyInput);list=findViewById(R.id.smsList);consent=findViewById(R.id.syncConsent);pending=findViewById(R.id.pendingLabel);status=findViewById(R.id.statusPill);
 findViewById(R.id.loginButton).setOnClickListener(v->login());consent.setChecked(AppPrefs.syncEnabled(this));consent.setOnCheckedChangeListener((buttonView,checked)->{AppPrefs.setSyncEnabled(this,checked);if(checked){SyncWorker.enqueue(this);AppToast.show(this,"Secure transaction sync enabled");}else AppToast.show(this,"Sync paused. New SMS will remain on device.");});findViewById(R.id.syncButton).setOnClickListener(v->{if(!AppPrefs.syncEnabled(this)){AppToast.show(this,"Enable sync consent first");return;}SyncWorker.enqueue(this);AppToast.show(this,"Sync queued");});findViewById(R.id.logoutButton).setOnClickListener(v->{AppPrefs.logout(this);render();});
 requestPermissionsIfNeeded();render();
 }
 private void requestPermissionsIfNeeded(){List<String> p=new ArrayList<>();if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECEIVE_SMS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.RECEIVE_SMS);if(android.os.Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.POST_NOTIFICATIONS);if(!p.isEmpty())ActivityCompat.requestPermissions(this,p.toArray(new String[0]),44);}
 private void login(){String e=email.getText().toString().trim(),k=key.getText().toString().trim();if(e.isEmpty()||k.isEmpty()){AppToast.show(this,"Enter email and device key");return;}
 StringRequest req=new StringRequest(Request.Method.POST,ApiConfig.LOGIN_URL,res->{try{JSONObject j=new JSONObject(res);if(j.optInt("status",0)==1){String n=j.optString("full_name","NS PAY user");AppPrefs.saveLogin(this,e,k,n);render();AppToast.show(this,"Account connected");}else AppToast.show(this,j.optString("message","Login failed"));}catch(Exception x){AppToast.show(this,"Invalid server response");}},err->Toast.makeText(this,"Connection failed. Check API route and internet.",Toast.LENGTH_LONG).show()){
 protected Map<String,String> getParams(){Map<String,String> m=new HashMap<>();m.put("user_email",e);m.put("device_key",k);m.put("device_ip",android.provider.Settings.Secure.getString(getContentResolver(),android.provider.Settings.Secure.ANDROID_ID));return m;}
 };req.setRetryPolicy(new DefaultRetryPolicy(15000,1,1.0f));Volley.newRequestQueue(this).add(req);
 }
 private void render(){
  boolean on=AppPrefs.loggedIn(this);
  loginPanel.setVisibility(on?android.view.View.GONE:android.view.View.VISIBLE);
  dashboardPanel.setVisibility(on?android.view.View.VISIBLE:android.view.View.GONE);
  if(!on)return;
  consent.setChecked(AppPrefs.syncEnabled(this));
  ((TextView)findViewById(R.id.accountLabel)).setText(AppPrefs.email(this));
  SmsStore store=new SmsStore(this);
  List<Map<String,String>> rows=store.recent();
  pending.setText(store.pending().size()+" messages waiting to sync");
  status.setText("● Connected");
  list.removeAllViews();
  if(rows.isEmpty()){TextView empty=new TextView(this);empty.setText("No payment SMS received yet.");empty.setTextColor(0xff78849A);empty.setTextSize(14);empty.setPadding(18,18,18,18);list.addView(empty);return;}
  for(Map<String,String> row:rows){
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(18,16,18,16);card.setBackgroundResource(R.drawable.bg_card);
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=12;list.addView(card,cp);
   TextView heading=new TextView(this);heading.setText("Payment received");heading.setTextColor(0xff10264F);heading.setTextSize(15);heading.setTypeface(null,android.graphics.Typeface.BOLD);card.addView(heading);
   TextView amount=new TextView(this);String a=row.get("amount");amount.setText("৳ "+(a==null||a.isEmpty()?"—":a));amount.setTextColor(0xff245BDB);amount.setTextSize(23);amount.setTypeface(null,android.graphics.Typeface.BOLD);amount.setPadding(0,8,0,3);card.addView(amount);
   TextView trx=new TextView(this);String tx=row.get("trx");trx.setText("TrxID: "+(tx==null||tx.isEmpty()?"—":tx));trx.setTextColor(0xff78849A);trx.setTextSize(12);card.addView(trx);
   TextView sync=new TextView(this);sync.setText("● "+("1".equals(row.get("synced"))?"Synced":"Waiting for sync"));sync.setTextColor("1".equals(row.get("synced"))?0xff15966B:0xffB47A1D);sync.setTextSize(12);sync.setPadding(0,10,0,0);card.addView(sync);
  }
 }
}
