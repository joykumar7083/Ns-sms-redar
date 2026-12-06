package com.nspay.reader

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val blue=0xff285bdb.toInt()
    private val navy=0xff142343.toInt()
    private val muted=0xff77849a.toInt()
    private val bg=0xfff5f7fc.toInt()
    private lateinit var content:LinearLayout
    private var tab="home"
    private fun d(v:Int)=(v*resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.statusBarColor=0xfff7f9fd.toInt()
        window.navigationBarColor=Color.WHITE
        window.decorView.systemUiVisibility=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        val p=mutableListOf<String>()
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.RECEIVE_SMS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.RECEIVE_SMS)
        if(android.os.Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)p.add(Manifest.permission.POST_NOTIFICATIONS)
        if(p.isNotEmpty())ActivityCompat.requestPermissions(this,p.toTypedArray(),44)
        render()
    }

    private fun render(){
        if(!AppPrefs.loggedIn(this)){loginScreen();return}
        SmsStore(this).repairMultipartFragments()
        val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg)}
        val scroll=ScrollView(this)
        content=LinearLayout(this).apply{orientation=1;setPadding(d(20),d(18),d(20),d(22))}
        scroll.addView(content)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav=LinearLayout(this).apply{gravity=Gravity.CENTER;setBackgroundColor(Color.WHITE);elevation=d(10).toFloat();setPadding(d(8),d(8),d(8),d(8))}
        root.addView(nav,LinearLayout.LayoutParams(-1,d(66)))
        setContentView(root)
        listOf(Triple("home","⌂","Home"),Triple("all","▤","All SMS"),Triple("account","◉","Account")).forEach{(id,ic,title)->
            val selected=tab==id
            val item=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;background=shape(if(selected)0xffedf2ff.toInt() else Color.TRANSPARENT,16);setPadding(d(12),d(3),d(12),d(3));setOnClickListener{tab=id;render()}}
            item.addView(text(ic,19,if(selected)blue else muted,true).apply{gravity=Gravity.CENTER})
            item.addView(text(title,11,if(selected)blue else muted,selected).apply{gravity=Gravity.CENTER})
            nav.addView(item,LinearLayout.LayoutParams(0,-1,1f))
        }
        when(tab){"all"->allMessages();"account"->account();else->home()}
        content.alpha=0f;content.translationY=d(9).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(280).start()
    }

    private fun loginScreen(){
        val root=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(d(24),d(24),d(24),d(24));setBackgroundColor(bg)}
        root.addView(text("NS PAY",32,navy,true).apply{gravity=Gravity.CENTER})
        root.addView(text("Smart payment SMS reader",14,muted,false).apply{gravity=Gravity.CENTER;setPadding(0,d(5),0,d(24))})
        val card=card()
        card.addView(text("Welcome back",23,navy,true))
        card.addView(text("Connect your NS PAY account",13,muted,false).apply{setPadding(0,d(6),0,d(18))})
        val email=field("Email address",33);val key=field("Device key",129)
        card.addView(email,LinearLayout.LayoutParams(-1,d(52)).apply{bottomMargin=d(12)})
        card.addView(key,LinearLayout.LayoutParams(-1,d(52)))
        val b=button("Connect account")
        card.addView(b,LinearLayout.LayoutParams(-1,d(52)).apply{topMargin=d(18)})
        b.setOnClickListener{login(email.text.toString().trim(),key.text.toString().trim(),b)}
        root.addView(card);root.addView(text("Your SMS stays on this device until you enable syncing.",12,muted,false).apply{gravity=Gravity.CENTER;setPadding(d(12),d(18),d(12),0)})
        setContentView(root)
    }

    private fun login(mail:String,key:String,b:Button){
        if(mail.isBlank()||key.isBlank()){toast("Enter email and device key");return}
        b.isEnabled=false;b.text="Connecting…"
        val req=object:StringRequest(Request.Method.POST,ApiConfig.LOGIN_URL,{response->
            b.isEnabled=true;b.text="Connect account"
            try{
                val j=JSONObject(response)
                if(j.optInt("status")==1){
                    AppPrefs.saveLogin(this,mail,key,j.optString("full_name","NS PAY user"))
                    tab="home";render();welcome(j.optString("full_name","NS PAY user"),mail);toast("Login successful")
                }else toast(j.optString("message","Login failed"))
            }catch(_:Exception){toast("Invalid server response")}
        },{b.isEnabled=true;b.text="Connect account";toast("Connection failed. Check internet or API.")}){
            override fun getParams():MutableMap<String,String> = hashMapOf("user_email" to mail,"device_key" to key,"device_ip" to (Settings.Secure.getString(contentResolver,Settings.Secure.ANDROID_ID)?: ""))
        }
        req.retryPolicy=DefaultRetryPolicy(12000,1,1f);Volley.newRequestQueue(applicationContext).add(req)
    }

    private fun welcome(name:String,email:String){
        val dialog=BottomSheetDialog(this)
        val box=LinearLayout(this).apply{orientation=1;setPadding(d(24),d(25),d(24),d(28));setBackgroundColor(Color.WHITE)}
        box.addView(text("✓",34,0xff1ba675.toInt(),true).apply{gravity=Gravity.CENTER})
        box.addView(text("You're all set!",23,navy,true).apply{gravity=Gravity.CENTER;setPadding(0,d(8),0,d(4))})
        box.addView(text("Welcome to NS PAY, $name",14,muted,false).apply{gravity=Gravity.CENTER})
        box.addView(text(email,13,blue,true).apply{gravity=Gravity.CENTER;setPadding(0,d(4),0,d(18))})
        box.addView(button("Continue to dashboard").apply{setOnClickListener{dialog.dismiss()}},LinearLayout.LayoutParams(-1,d(50)))
        dialog.setContentView(box);dialog.show()
    }

    private fun home(){
        content.addView(header("Good day, "+AppPrefs.name(this).ifBlank{"there"},"Here’s your payment activity"))
        val rows=SmsStore(this).recent();val waiting=SmsStore(this).pending().size
        val hero=card().apply{background=shape(blue,23)}
        hero.addView(text("TOTAL MESSAGES",11,0xffdce6ff.toInt(),true))
        hero.addView(text(rows.size.toString(),36,Color.WHITE,true).apply{setPadding(0,d(5),0,d(3))})
        hero.addView(text("Payment SMS captured on this device",12,0xffe3eaff.toInt(),false))
        content.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(14)})
        val stats=LinearLayout(this).apply{orientation=0}
        stats.addView(stat("Waiting to sync",waiting.toString()),LinearLayout.LayoutParams(0,d(100),1f))
        stats.addView(stat("Synced",(rows.size-waiting).coerceAtLeast(0).toString()),LinearLayout.LayoutParams(0,d(100),1f).apply{leftMargin=d(10)})
        content.addView(stats)
        val sync=card();sync.addView(text("Cloud synchronization",17,navy,true))
        sync.addView(text("Choose whether payment amount and TrxID can be sent to your account.",12,muted,false).apply{setPadding(0,d(5),0,d(8))})
        val consent=CheckBox(this).apply{text="Allow payment data sync";setTextColor(navy);isChecked=AppPrefs.syncEnabled(this@MainActivity)}
        consent.setOnCheckedChangeListener{_,v->AppPrefs.setSyncEnabled(this,v);if(v)SyncWorker.enqueue(this);toast(if(v)"Sync enabled" else "Sync paused")}
        sync.addView(consent);sync.addView(button("Sync now").apply{setOnClickListener{if(AppPrefs.syncEnabled(this@MainActivity)){SyncWorker.enqueue(this@MainActivity);toast("Sync queued")}else toast("Enable sync first")}},LinearLayout.LayoutParams(-1,d(48)).apply{topMargin=d(8)})
        content.addView(sync,LinearLayout.LayoutParams(-1,-2).apply{topMargin=d(14)})
        section("Recent messages","See all"){tab="all";render()}
        messageCards(rows.take(4))
    }

    private fun allMessages(){
        val rows=SmsStore(this).recent()
        content.addView(header("All messages",rows.size.toString()+" payment SMS saved"))
        val intro=card();intro.addView(text("Captured payment notifications",14,navy,true));intro.addView(text("Provider, Sender ID, amount and TrxID",12,muted,false))
        content.addView(intro,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(14)})
        if(rows.isEmpty())empty("No messages yet","Payment SMS will appear here.") else messageCards(rows)
    }

    private fun messageCards(rows:List<Map<String,String>>){
        if(rows.isEmpty()){empty("No payment messages","Incoming payment SMS will appear here automatically.");return}
        rows.forEach{r->
            val sender=r["sender"].orEmpty().ifBlank{"Unknown sender"};val provider=provider(sender);val c=card()
            val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
            top.addView(text(provider.take(1).uppercase(),17,blue,true).apply{gravity=Gravity.CENTER;background=shape(0xffedf2ff.toInt(),13)},LinearLayout.LayoutParams(d(42),d(42)))
            val info=LinearLayout(this).apply{orientation=1;setPadding(d(11),0,0,0)}
            info.addView(text(provider,15,navy,true));info.addView(text("Sender ID: $sender",11,muted,false).apply{setPadding(0,d(3),0,0)})
            top.addView(info,LinearLayout.LayoutParams(0,-2,1f))
            val synced=r["synced"]=="1"
            top.addView(text(if(synced)"SYNCED" else "PENDING",9,if(synced)0xff16845d.toInt() else 0xffa8731b.toInt(),true).apply{background=shape(if(synced)0xffe8f7f0.toInt() else 0xfffff4df.toInt(),18);setPadding(d(9),d(6),d(9),d(6))})
            c.addView(top)
            c.addView(text(r["amount"]?.takeIf{it.isNotBlank()}?.let{"৳ $it"}?:"Payment alert",24,blue,true).apply{setPadding(0,d(14),0,d(3))})
            c.addView(text("TRANSACTION ID",10,muted,true))
            c.addView(text(r["trx"].orEmpty().ifBlank{"Not detected"},13,navy,true).apply{setPadding(0,d(3),0,d(8))})
            val date=r["received_at"]?.toLongOrNull()?.let{SimpleDateFormat("dd MMM yyyy, hh:mm a",Locale.getDefault()).format(Date(it))}?: "Date unavailable"
            c.addView(text(date,11,muted,false))
            content.addView(c,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=d(12)})
            c.alpha=0f;c.translationY=d(12).toFloat()
            c.animate().alpha(1f).translationY(0f).setStartDelay((content.childCount*35L).coerceAtMost(180L)).setDuration(260).start()
        }
    }

    private fun account(){
        content.addView(header("Account","Manage your NS PAY connection"))
        val c=card();c.addView(text(AppPrefs.name(this).ifBlank{"NS PAY user"},21,navy,true))
        c.addView(text(AppPrefs.email(this),13,muted,false).apply{setPadding(0,d(5),0,d(14))})
        c.addView(text("DEVICE STATUS",10,muted,true));c.addView(text("Connected",15,0xff16845d.toInt(),true).apply{setPadding(0,d(4),0,d(12))})
        c.addView(text("SYNC PREFERENCE",10,muted,true));c.addView(text(if(AppPrefs.syncEnabled(this))"Enabled" else "Disabled",15,navy,true).apply{setPadding(0,d(4),0,0)})
        content.addView(c)
        content.addView(button("Disconnect account").apply{setTextColor(0xffcb414c.toInt());background=shape(0xffffeeee.toInt(),15);setOnClickListener{
            MaterialAlertDialogBuilder(this@MainActivity).setTitle("Disconnect NS PAY?").setMessage("Locally saved SMS records will remain on this device. Cloud syncing will stop.").setNegativeButton("Cancel",null).setPositiveButton("Disconnect"){_,_->AppPrefs.logout(this@MainActivity);tab="home";render();toast("Account disconnected")}.show()
        }},LinearLayout.LayoutParams(-1,d(52)).apply{topMargin=d(18)})
    }

    private fun provider(s:String):String{val v=s.lowercase(Locale.ROOT);return when{"bkash" in v||"b-kash" in v->"bKash";"nagad" in v->"Nagad";"rocket" in v||"dbbl" in v->"Rocket";"upay" in v->"upay";"grameenphone" in v||v=="gp"->"Grameenphone";"robi" in v->"Robi";"airtel" in v->"Airtel";"banglalink" in v->"Banglalink";"teletalk" in v->"Teletalk";else->"SMS Alert"}}
    private fun header(t:String,s:String)=LinearLayout(this).apply{orientation=1;setPadding(0,d(8),0,d(20));addView(text(t,27,navy,true));addView(text(s,13,muted,false).apply{setPadding(0,d(4),0,0)})}
    private fun section(t:String,a:String,action:()->Unit){val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(0,d(22),0,d(12))};row.addView(text(t,18,navy,true),LinearLayout.LayoutParams(0,-2,1f));row.addView(text(a,12,blue,true).apply{setOnClickListener{action()}});content.addView(row)}
    private fun stat(t:String,v:String)=card().apply{addView(text(t,11,muted,false));addView(text(v,25,navy,true).apply{setPadding(0,d(5),0,d(2))});addView(text("Payment SMS",10,muted,false))}
    private fun card()=LinearLayout(this).apply{orientation=1;setPadding(d(17),d(17),d(17),d(17));background=shape(Color.WHITE,22,0xffe9eef7.toInt());elevation=d(2).toFloat()}
    private fun text(s:String,size:Int,color:Int,bold:Boolean)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);if(bold)setTypeface(typeface,Typeface.BOLD)}
    private fun button(s:String)=Button(this).apply{text=s;textSize=14f;isAllCaps=false;setTextColor(Color.WHITE);setTypeface(typeface,Typeface.BOLD);background=shape(blue,15)}
    private fun field(h:String,type:Int)=EditText(this).apply{hint=h;textSize=15f;setSingleLine(true);inputType=type;setPadding(d(14),0,d(14),0);background=shape(0xfff6f8fc.toInt(),14)}
    private fun shape(color:Int,r:Int,stroke:Int?=null)=GradientDrawable().apply{setColor(color);cornerRadius=d(r).toFloat();if(stroke!=null)setStroke(d(1),stroke)}
    private fun empty(t:String,s:String){val c=card().apply{gravity=Gravity.CENTER};c.addView(text("▤",30,blue,true).apply{gravity=Gravity.CENTER});c.addView(text(t,17,navy,true).apply{gravity=Gravity.CENTER;setPadding(0,d(8),0,d(4))});c.addView(text(s,12,muted,false).apply{gravity=Gravity.CENTER});content.addView(c)}
    private fun toast(s:String){val v=TextView(this).apply{text=s;textSize=13f;setTextColor(Color.WHITE);setPadding(d(18),d(12),d(18),d(12));background=shape(0xff202b42.toInt(),24)};Toast(this).apply{duration=Toast.LENGTH_SHORT;view=v}.show()}
}
