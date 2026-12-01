package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object UpiHelper {
    /**
     * Builds the standard Android UPI payment URI:
     * upi://pay?pa=8210540780@ybl&pn=Healthy%20Home%20Healthcare&tn=Healthcare%20Service%20Payment&am=AMOUNT&cu=INR
     */
    fun buildUpiPaymentUri(
        upiId: String = CompanyDefaults.OFFICIAL_UPI_ID,
        payeeName: String = CompanyDefaults.PAYEE_NAME,
        transactionNote: String = CompanyDefaults.PAYMENT_NOTE,
        amountInr: Double,
        transactionRef: String = ""
    ): Uri {
        val cleanUpi = upiId.trim().ifBlank { CompanyDefaults.OFFICIAL_UPI_ID }
        val formattedAmount = String.format(Locale.US, "%.2f", amountInr.coerceAtLeast(1.0))
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", payeeName.ifBlank { CompanyDefaults.PAYEE_NAME })
            .appendQueryParameter("tn", transactionNote.ifBlank { CompanyDefaults.PAYMENT_NOTE })
            .appendQueryParameter("am", formattedAmount)
            .appendQueryParameter("cu", "INR")
        if (transactionRef.isNotBlank()) {
            builder.appendQueryParameter("tr", transactionRef.trim())
        }
        return builder.build()
    }

    /**
     * Launches installed UPI apps (GPay, PhonePe, Paytm, BHIM, etc.) via Intent chooser.
     * Returns true if a UPI app chooser was launched, or false if no compatible UPI app is installed.
     */
    fun launchUpiPayment(
        context: Context,
        upiId: String = CompanyDefaults.OFFICIAL_UPI_ID,
        payeeName: String = CompanyDefaults.PAYEE_NAME,
        transactionNote: String = CompanyDefaults.PAYMENT_NOTE,
        amountInr: Double,
        transactionRef: String = ""
    ): Boolean {
        val uri = buildUpiPaymentUri(
            upiId = upiId,
            payeeName = payeeName,
            transactionNote = transactionNote,
            amountInr = amountInr,
            transactionRef = transactionRef
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        val resolved = context.packageManager.queryIntentActivities(intent, 0)
        if (resolved.isEmpty()) {
            return false
        }
        val chooser = Intent.createChooser(intent, "Pay with UPI App")
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun generateBookingCode(now: Date = Date()): String {
        val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(now)
        val randomPart = Random.nextInt(1000, 9999)
        return "HHH-$datePart-$randomPart"
    }

    fun todayIsoDate(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

    fun formatInr(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        return formatter.format(amount)
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.trim().replace(" ", "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // No dialer available
        }
    }

    fun sendEmail(context: Context, email: String, subject: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${email.trim()}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // No email client available
        }
    }
}
