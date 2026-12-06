package com.nspay.reader

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class MainActivity : AppCompatActivity() {
    private lateinit var loginPanel: LinearLayout
    private lateinit var dashboardPanel: LinearLayout
    private lateinit var email: EditText
    private lateinit var key: EditText
    private lateinit var list: LinearLayout
    private lateinit var consent: CheckBox
    private lateinit var pending: TextView
    private lateinit var status: TextView

    private fun prefs() = getSharedPreferences("ns_pay_secure_prefs", MODE_PRIVATE)
    private fun toast(message: String) = Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)
            loginPanel = findViewById(R.id.loginPanel)
            dashboardPanel = findViewById(R.id.dashboardPanel)
            email = findViewById(R.id.emailInput)
            key = findViewById(R.id.keyInput)
            list = findViewById(R.id.smsList)
            consent = findViewById(R.id.syncConsent)
            pending = findViewById(R.id.pendingLabel)
            status = findViewById(R.id.statusPill)

            findViewById<View>(R.id.loginButton).setOnClickListener { login() }
            findViewById<View>(R.id.logoutButton).setOnClickListener { AppPrefs.logout(this); render() }
            findViewById<View>(R.id.syncButton).setOnClickListener {
                if (AppPrefs.syncEnabled(this)) { SyncWorker.enqueue(this); toast("Sync queued") }
                else toast("Enable sync consent first")
            }
            consent.setOnCheckedChangeListener { _, checked ->
                AppPrefs.setSyncEnabled(this, checked)
                if (checked) SyncWorker.enqueue(this)
                toast(if (checked) "Payment sync enabled" else "Sync paused")
            }
            requestPermissionsIfNeeded()
            render()
        } catch (error: Exception) {
            android.util.Log.e("NSPAY_STARTUP", "Startup failed", error)
            Toast.makeText(this, "Startup error: " + (error.message ?: "unknown"), Toast.LENGTH_LONG).show()
        }
    }

    private fun requestPermissionsIfNeeded() {
        val permissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.RECEIVE_SMS)
        if (android.os.Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        if (permissions.isNotEmpty()) ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 44)
    }

    private fun login() {
        val mail = email.text.toString().trim()
        val deviceKey = key.text.toString().trim()
        if (mail.isEmpty() || deviceKey.isEmpty()) { toast("Enter email and device key"); return }
        val request = object : StringRequest(Request.Method.POST, ApiConfig.LOGIN_URL,
            { response ->
                try {
                    val json = JSONObject(response)
                    if (json.optInt("status", 0) == 1) {
                        AppPrefs.saveLogin(this, mail, deviceKey, json.optString("full_name", "NS PAY user"))
                        render()
                        toast("Account connected")
                    } else toast(json.optString("message", "Login failed"))
                } catch (_: Exception) { toast("Invalid server response") }
            },
            { toast("Connection failed. Check API and internet.") }) {
            override fun getParams(): MutableMap<String, String> = hashMapOf(
                "user_email" to mail,
                "device_key" to deviceKey,
                "device_ip" to (Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: "")
            )
        }
        request.retryPolicy = DefaultRetryPolicy(12000, 1, 1f)
        Volley.newRequestQueue(applicationContext).add(request)
    }

    private fun render() {
        val logged = AppPrefs.loggedIn(this)
        loginPanel.visibility = if (logged) View.GONE else View.VISIBLE
        dashboardPanel.visibility = if (logged) View.VISIBLE else View.GONE
        if (!logged) return
        consent.setOnCheckedChangeListener(null)
        consent.isChecked = AppPrefs.syncEnabled(this)
        consent.setOnCheckedChangeListener { _, checked ->
            AppPrefs.setSyncEnabled(this, checked)
            if (checked) SyncWorker.enqueue(this)
            toast(if (checked) "Payment sync enabled" else "Sync paused")
        }
        findViewById<TextView>(R.id.accountLabel).text = AppPrefs.email(this)
        val store = SmsStore(this)
        val rows = store.recent()
        pending.text = "${store.pending().size} messages waiting to sync"
        status.text = "Connected"
        list.removeAllViews()
        if (rows.isEmpty()) {
            list.addView(TextView(this).apply { text = "No payment SMS received yet."; setPadding(18,18,18,18) })
            return
        }
        rows.forEach { row ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(18,16,18,16)
                setBackgroundResource(R.drawable.bg_card)
            }
            list.addView(card, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = 12 })
            card.addView(TextView(this).apply { text = "Payment received"; textSize = 15f; setTextColor(0xff10264f.toInt()) })
            val amount = row["amount"].orEmpty()
            card.addView(TextView(this).apply { text = "৳ " + if (amount.isBlank()) "—" else amount; textSize = 22f; setTextColor(0xff245bdb.toInt()) })
            card.addView(TextView(this).apply { text = "TrxID: " + row["trx"].orEmpty(); textSize = 12f })
            card.addView(TextView(this).apply { text = if (row["synced"] == "1") "Synced" else "Waiting for sync"; textSize = 12f })
        }
    }
}
