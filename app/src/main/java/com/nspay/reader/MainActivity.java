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
 private LinearLayout loginPanel,dashboardPanel; private EditText email,key; private TextView list,pending,status; private android.widget.CheckBox consent;
 protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_main);
 loginPanel=findViewById(R.id.loginPanel);dashboardPanel=findViewById(R.id.dashboardPanel);email=findViewById(R.id.emailInput);key=findViewById(R.id.keyInput);list=findViewById(R.id.smsList);consent=findViewById(R.id.syncConsent);pending=findViewById(R.id.pendingLabel);status=findViewById(R.id.statusPill);
 findViewById(R.id.loginButton).setOnClickListener(v->login());consent.setChecked(AppPrefs.syncEnabled(this));consent.setOnCheckedChangeListener((b,checked)->{AppPrefs.setSyncEnabled(this,checked);if(checked){SyncWorker.enqueue(this);Toast.makeText(this,"Secure transaction sync enabled",Toast.LENGTH_SHORT).show();}else Toast.makeText(this,"Sync paused. New SMS will remain on device.",Toast.LENGTH_SHORT).show();});findViewById(R.id.syncButton).setOnClickListener(v->{if(!AppPrefs.syncEnabled(this)){Toast.makeText(this,"Enable sync consent first",Toast.LENGTH_LONG).show();return;}SyncWorker.enqueue(this);Toast.makeText(this,"Sync queued",Toast.LENGTH_SHORT).show();});findViewById(R.id.logoutButton).setOnClickListener(v->{AppPrefs.logout(this);render();});
 requestPermissionsIfNeeded();render();
 }
 private void requestPermissionsIfNeeded(){List<String> p=new ArrayList<>();if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECEIVE_SMS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.RECEIVE_SMS);if(android.os.Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.POST_NOTIFICATIONS);if(!p.isEmpty())ActivityCompat.requestPermissions(this,p.toArray(new String[0]),44);}
 private void login(){String e=email.getText().toString().trim(),k=key.getText().toString().trim();if(e.isEmpty()||k.isEmpty()){Toast.makeText(this,"Enter email and device key",Toast.LENGTH_SHORT).show();return;}
 StringRequest req=new StringRequest(Request.Method.POST,ApiConfig.LOGIN_URL,res->{try{JSONObject j=new JSONObject(res);if(j.optInt("status",0)==1){String n=j.optString("full_name","NS PAY user");AppPrefs.saveLogin(this,e,k,n);render();Toast.makeText(this,"Account connected",Toast.LENGTH_SHORT).show();}else Toast.makeText(this,j.optString("message","Login failed"),Toast.LENGTH_LONG).show();}catch(Exception x){Toast.makeText(this,"Invalid server response",Toast.LENGTH_LONG).show();}},err->Toast.makeText(this,"Connection failed. Check API route and internet.",Toast.LENGTH_LONG).show()){
 protected Map<String,String> getParams(){Map<String,String> m=new HashMap<>();m.put("user_email",e);m.put("device_key",k);m.put("device_ip",android.provider.Settings.Secure.getString(getContentResolver(),android.provider.Settings.Secure.ANDROID_ID));return m;}
 };req.setRetryPolicy(new DefaultRetryPolicy(15000,1,1.0f));Volley.newRequestQueue(this).add(req);
 }
 private void render(){boolean on=AppPrefs.loggedIn(this);loginPanel.setVisibility(on?android.view.View.GONE:android.view.View.VISIBLE);dashboardPanel.setVisibility(on?android.view.View.VISIBLE:android.view.View.GONE);if(on){consent.setChecked(AppPrefs.syncEnabled(this));((TextView)findViewById(R.id.accountLabel)).setText(AppPrefs.email(this));List<Map<String,String>> rows=new SmsStore(this).recent();int queued=new SmsStore(this).pending().size();pending.setText(queued+" messages waiting to sync");status.setText("● Connected");StringBuilder s=new StringBuilder();for(Map<String,String> r:rows){s.append("Payment alert\n").append("Amount: ").append(r.get("amount")).append("   TrxID: ").append(r.get("trx")).append("\n").append("Sync: ").append("1".equals(r.get("synced"))?"Completed":"Waiting").append("\n\n");}list.setText(s.length()==0?"No payment SMS received yet.":s.toString());}}
}
