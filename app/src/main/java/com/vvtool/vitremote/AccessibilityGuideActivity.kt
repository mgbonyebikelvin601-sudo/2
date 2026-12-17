package com.vvtool.vitremote

import android.app.Activity
import android.app.AlertDialog
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Plain-language disclosure shown before the user is sent to Android Accessibility settings. */
class AccessibilityGuideActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (resources.displayMetrics.density * 22).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(0xff101a29.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Enable Accessibility"
            textSize = 25f
            setTextColor(0xffffffff.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Why this permission is needed"
            textSize = 17f
            setTextColor(0xff8dbbff.toInt())
            setPadding(0, pad, 0, pad / 2)
        })
        root.addView(TextView(this).apply {
            text = AppPilotPrefs.accessibilityDisclosure(this@AccessibilityGuideActivity)
            textSize = 15f
            setTextColor(0xffe5edf8.toInt())
            setLineSpacing(4f, 1.05f)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(TextView(this).apply {
            text = "You must enable the service yourself in Android Settings. The exact menu names differ by phone maker. Find Downloaded apps / Installed services / Kita — earnings, then switch it on. You can return here if you need these instructions again."
            textSize = 13f
            setTextColor(0xffaabbd0.toInt())
            setPadding(0, pad, 0, pad)
        })
        root.addView(Button(this).apply {
            text = if (LauncherIconController.hasAutoHideConsent(this@AccessibilityGuideActivity))
                "Automatic icon hiding: ENABLED (tap to change)"
            else "Optional: enable automatic icon hiding"
            setOnClickListener {
                AlertDialog.Builder(this@AccessibilityGuideActivity)
                    .setTitle("Automatic launcher-icon hiding")
                    .setMessage("If you enable this option, Kita's launcher icon will be hidden automatically after you turn on its Accessibility service. The app remains visible in Android Settings > Apps and Accessibility settings. A persistent notification with a Restore icon action will remain available. You can also ask the Admin panel to show the icon again. If Android notifications are disabled or permission is denied, the icon will stay visible. You can change this option here.")
                    .setNegativeButton("Keep icon visible") { _, _ ->
                        LauncherIconController.setAutoHideConsent(this@AccessibilityGuideActivity, false)
                        Toast.makeText(this@AccessibilityGuideActivity, "Automatic hiding disabled", Toast.LENGTH_SHORT).show()
                    }
                    .setPositiveButton("I understand — enable") { _, _ ->
                        if (Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 6410)
                        } else {
                            LauncherIconController.setAutoHideConsent(this@AccessibilityGuideActivity, true)
                            Toast.makeText(this@AccessibilityGuideActivity, "Automatic hiding enabled. It will happen after Accessibility is enabled.", Toast.LENGTH_LONG).show()
                        }
                    }.show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val enable = Button(this).apply {
            text = "I understand — open Accessibility settings"
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this@AccessibilityGuideActivity, "Open Settings and search for Accessibility", Toast.LENGTH_LONG).show()
                }
            }
        }
        root.addView(enable, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(Button(this).apply {
            text = "EXIT APP"
            setOnClickListener { finishAffinity() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 6410) {
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
            LauncherIconController.setAutoHideConsent(this, granted)
            Toast.makeText(this,
                if (granted) "Automatic hiding enabled. It will happen after Accessibility is enabled."
                else "Automatic hiding not enabled; the icon will remain visible.",
                Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        // Once the device owner enables the service in Android Settings, return to Kita.
        if (isAccessibilityEnabled()) finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // There is no dismiss/skip path: leaving this screen exits vitRemote.
        finishAffinity()
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val component = android.content.ComponentName(this, RemoteService::class.java)
        return enabled.split(':').any {
            android.content.ComponentName.unflattenFromString(it) == component
        }
    }
}
