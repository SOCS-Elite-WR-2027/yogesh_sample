package com.chittrack.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object WhatsAppHelper {

    sealed interface LaunchResult {
        data object OpenedWhatsApp : LaunchResult
        data object OpenedShareChooser : LaunchResult
        data class Failed(val reason: String) : LaunchResult
    }

    fun openWhatsAppReminder(
        context: Context,
        mobileNumber: String,
        message: String
    ): LaunchResult {
        val waNumber = Validators.formatWhatsAppNumber(mobileNumber)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$waNumber?text=$encoded")

        // Prefer WhatsApp or WhatsApp Business directly so admin can review & press Send
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return LaunchResult.OpenedWhatsApp
            } catch (_: ActivityNotFoundException) {
                // Try next package
            } catch (_: Exception) {
                // Fall through
            }
        }

        // Fallback to browser/handler for wa.me link
        val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(browserIntent)
            return LaunchResult.OpenedWhatsApp
        } catch (_: Exception) {
            // Fall through to generic share sheet
        }

        // Final fallback: Android share sheet (admin still manually picks app and sends)
        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(shareIntent, "Send reminder via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            LaunchResult.OpenedShareChooser
        } catch (e: Exception) {
            LaunchResult.Failed(e.message ?: "No app available to open reminder")
        }
    }
}
