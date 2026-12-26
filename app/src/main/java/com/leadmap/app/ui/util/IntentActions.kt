package com.leadmap.app.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentActions {
    fun dialPhone(context: Context, phone: String?) {
        if (phone.isNullOrBlank()) {
            Toast.makeText(context, "ธุรกิจนี้ยังไม่มีเบอร์โทรศัพท์", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}"))
        launchSafely(context, intent, "ไม่พบแอปโทรศัพท์ในเครื่อง")
    }

    fun openWebsite(context: Context, url: String?) {
        if (url.isNullOrBlank()) {
            Toast.makeText(context, "ธุรกิจนี้ยังไม่มีเว็บไซต์", Toast.LENGTH_SHORT).show()
            return
        }
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        launchSafely(context, intent, "ไม่พบเบราว์เซอร์สำหรับเปิดเว็บไซต์")
    }

    fun openNavigation(context: Context, lat: Double, lng: Double, label: String) {
        val encoded = Uri.encode(label)
        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
        val intent = Intent(Intent.ACTION_VIEW, geoUri)
        launchSafely(context, intent, "ไม่พบแอปแผนที่สำหรับนำทาง")
    }

    private fun launchSafely(context: Context, intent: Intent, errorMsg: String) {
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
        }
    }
}
