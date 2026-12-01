package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.CompanyDefaults
import com.example.core.UpiHelper
import com.example.core.stringsFor
import com.example.data.BookingStatus
import com.example.data.DefaultServicesCatalog
import com.example.data.PaymentStatus
import com.example.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesCompanyBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Healthy Home Healthcare", appName)
    }

    @Test
    fun upiPaymentUriContainsOfficialCompanyDetailsAndDynamicAmount() {
        val uri = UpiHelper.buildUpiPaymentUri(
            upiId = CompanyDefaults.OFFICIAL_UPI_ID,
            payeeName = CompanyDefaults.PAYEE_NAME,
            transactionNote = CompanyDefaults.PAYMENT_NOTE,
            amountInr = 1400.0,
            transactionRef = "HHH-20261130-1234"
        )
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.authority)
        assertEquals("8210540780@ybl", uri.getQueryParameter("pa"))
        assertEquals("Healthy Home Healthcare", uri.getQueryParameter("pn"))
        assertEquals("Healthcare Service Payment", uri.getQueryParameter("tn"))
        assertEquals("1400.00", uri.getQueryParameter("am"))
        assertEquals("INR", uri.getQueryParameter("cu"))
        assertEquals("HHH-20261130-1234", uri.getQueryParameter("tr"))
    }

    @Test
    fun defaultServicesCatalogContainsAllEightRequiredServices() {
        assertEquals(8, DefaultServicesCatalog.all.size)
        val names = DefaultServicesCatalog.all.map { it.name }.toSet()
        assertTrue(names.contains("Nursing Care at Home"))
        assertTrue(names.contains("Patient Attendant at Home"))
        assertTrue(names.contains("Elderly Care at Home"))
        assertTrue(names.contains("Pregnancy Care at Home"))
        assertTrue(names.contains("Rehabilitation Therapy"))
        assertTrue(names.contains("Post-Hospitalization Care"))
        assertTrue(names.contains("12-Hour Care Service"))
        assertTrue(names.contains("24-Hour Care Service"))
    }

    @Test
    fun bilingualStringsAndBookingCodeWorkCorrectly() {
        val en = stringsFor(AppLanguage.EN)
        val hi = stringsFor(AppLanguage.HI)
        assertEquals("Your Health Comes First!", en.tagline)
        assertTrue(hi.tagline.isNotBlank())
        assertTrue(UpiHelper.generateBookingCode().startsWith("HHH-"))
        assertEquals(UserRole.PATIENT, UserRole.fromWire("PATIENT"))
        assertEquals(BookingStatus.PENDING_APPROVAL, BookingStatus.fromWire("PENDING_APPROVAL"))
        assertEquals(PaymentStatus.PENDING_VERIFICATION, PaymentStatus.fromWire("PENDING_VERIFICATION"))
    }
}
