package com.example.data

import androidx.annotation.Keep
import com.example.core.CompanyDefaults
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val wireValue: String) {
    PATIENT("PATIENT"),
    NURSE("NURSE"),
    ADMIN("ADMIN");

    companion object {
        fun fromWire(value: String?): UserRole =
            entries.firstOrNull { it.wireValue == value } ?: PATIENT
    }
}

enum class AccountStatus(val wireValue: String) {
    ACTIVE("ACTIVE"),
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    SUSPENDED("SUSPENDED"),
    REJECTED("REJECTED");

    companion object {
        fun fromWire(value: String?): AccountStatus =
            entries.firstOrNull { it.wireValue == value } ?: ACTIVE
    }
}

enum class VerificationStatus(val wireValue: String) {
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    VERIFIED("VERIFIED"),
    REJECTED("REJECTED");

    companion object {
        fun fromWire(value: String?): VerificationStatus =
            entries.firstOrNull { it.wireValue == value } ?: PENDING_VERIFICATION
    }
}

enum class BookingStatus(val wireValue: String) {
    PENDING_APPROVAL("PENDING_APPROVAL"),
    APPROVED("APPROVED"),
    NURSE_ASSIGNED("NURSE_ASSIGNED"),
    IN_PROGRESS("IN_PROGRESS"),
    COMPLETED("COMPLETED"),
    REJECTED("REJECTED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromWire(value: String?): BookingStatus =
            entries.firstOrNull { it.wireValue == value } ?: PENDING_APPROVAL
    }
}

enum class PaymentStatus(val wireValue: String) {
    UNPAID("UNPAID"),
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    PAID("PAID"),
    REJECTED("REJECTED");

    companion object {
        fun fromWire(value: String?): PaymentStatus =
            entries.firstOrNull { it.wireValue == value } ?: UNPAID
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.PATIENT.wireValue,
    val accountStatus: String = AccountStatus.ACTIVE.wireValue,
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PatientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val age: Int = 0,
    val gender: String = "Male",
    val mobileNumber: String = "",
    val alternateMobile: String = "",
    val email: String = "",
    val fullAddress: String = "",
    val state: String = CompanyDefaults.DEFAULT_STATE,
    val district: String = CompanyDefaults.DEFAULT_DISTRICT,
    val city: String = CompanyDefaults.DEFAULT_CITY,
    val pinCode: String = "",
    val emergencyContact: String = "",
    val preferredLanguage: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val patientId: String = "",
    val fullName: String = "",
    val relation: String = "",
    val age: Int = 0,
    val gender: String = "Male",
    val medicalCondition: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CaregiverProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val fatherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Female",
    val mobileNumber: String = "",
    val alternateNumber: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = CompanyDefaults.DEFAULT_CITY,
    val district: String = CompanyDefaults.DEFAULT_DISTRICT,
    val pinCode: String = "",
    val qualification: String = "GNM",
    val specialization: String = "GNM",
    val registrationNumber: String = "",
    val experienceYears: Int = 0,
    val languagesKnown: String = "Hindi, English",
    val preferredWorkingArea: String = "Ranchi",
    val preferredShift: String = "12-Hour Day",
    val expectedSalary: String = "",
    val availability: String = "Immediate",
    val profilePhotoUrl: String = "",
    val govIdUrl: String = "",
    val qualificationCertUrl: String = "",
    val experienceCertUrl: String = "",
    val nursingRegCertUrl: String = "",
    val verificationStatus: String = VerificationStatus.PENDING_VERIFICATION.wireValue,
    val rejectionRemarks: String = "",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HealthcareService(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameHi: String = "",
    val description: String = "",
    val descriptionHi: String = "",
    val category: String = "",
    val priceInr: Double = 0.0,
    val quotationRequired: Boolean = false,
    val durationLabel: String = "",
    val available: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanySettings(
    @DocumentId val id: String = "default",
    val companyName: String = CompanyDefaults.COMPANY_NAME,
    val tagline: String = CompanyDefaults.TAGLINE,
    val contactNumber: String = CompanyDefaults.CONTACT_NUMBER,
    val email: String = CompanyDefaults.EMAIL,
    val officeAddress: String = CompanyDefaults.OFFICE_ADDRESS,
    val upiId: String = CompanyDefaults.OFFICIAL_UPI_ID,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val bookingCode: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientPhone: String = "",
    val forFamilyMemberId: String = "",
    val forPersonName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val medicalCondition: String = "",
    val serviceAddress: String = "",
    val preferredStartDate: String = "",
    val preferredShift: String = "",
    val durationLabel: String = "",
    val additionalInstructions: String = "",
    val emergencyContact: String = "",
    val status: String = BookingStatus.PENDING_APPROVAL.wireValue,
    val payableAmountInr: Double = 0.0,
    val paymentStatus: String = PaymentStatus.UNPAID.wireValue,
    val assignedNurseId: String = "",
    val assignedNurseName: String = "",
    val assignedNursePhone: String = "",
    val adminRemarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val serviceName: String = "",
    val amountInr: Double = 0.0,
    val companyUpiId: String = CompanyDefaults.OFFICIAL_UPI_ID,
    val utrNumber: String = "",
    val paymentDate: String = "",
    val screenshotUrl: String = "",
    val status: String = PaymentStatus.PENDING_VERIFICATION.wireValue,
    val rejectionReason: String = "",
    val adminRemarks: String = "",
    val verifiedByAdminId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "GENERAL",
    val referenceId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val initiatorId: String = "",
    val initiatorName: String = "",
    val initiatorRole: String = UserRole.PATIENT.wireValue,
    val otherPartyId: String = "ADMIN",
    val otherPartyName: String = CompanyDefaults.COMPANY_NAME,
    val otherPartyRole: String = UserRole.ADMIN.wireValue,
    val bookingId: String = "",
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.PATIENT.wireValue,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object DefaultServicesCatalog {
    val all: List<HealthcareService> = listOf(
        HealthcareService(
            id = "svc_nursing_care",
            name = "Nursing Care at Home",
            nameHi = "घर पर नर्सिंग केयर",
            description = "Qualified ANM/GNM/BSc nurses for injections, IV drips, wound dressing, catheter care, and vital monitoring.",
            descriptionHi = "इंजेक्शन, आईवी ड्रिप, ड्रेसिंग, कैथेटर और वाइटल्स निगरानी के लिए प्रशिक्षित नर्स।",
            category = "Clinical Nursing",
            priceInr = 1200.0,
            quotationRequired = false,
            durationLabel = "Per Visit / Shift",
            available = true,
            sortOrder = 1
        ),
        HealthcareService(
            id = "svc_patient_attendant",
            name = "Patient Attendant at Home",
            nameHi = "घर पर पेशेंट अटेंडेंट",
            description = "Trained bedside caregiver for hygiene assistance, feeding, mobility support, and medication reminders.",
            descriptionHi = "रोगी की स्वच्छता, भोजन, चलने-फिरने और दवा समय पर देने में प्रशिक्षित सहायक।",
            category = "Bedside Care",
            priceInr = 800.0,
            quotationRequired = false,
            durationLabel = "12 Hours",
            available = true,
            sortOrder = 2
        ),
        HealthcareService(
            id = "svc_elderly_care",
            name = "Elderly Care at Home",
            nameHi = "घर पर बुजुर्ग देखभाल",
            description = "Compassionate companionship, daily routine assistance, fall prevention, and chronic health monitoring for seniors.",
            descriptionHi = "वरिष्ठ नागरिकों के लिए दैनिक देखभाल, सहारा और नियमित स्वास्थ्य निगरानी।",
            category = "Senior Care",
            priceInr = 900.0,
            quotationRequired = false,
            durationLabel = "12 Hours",
            available = true,
            sortOrder = 3
        ),
        HealthcareService(
            id = "svc_pregnancy_care",
            name = "Pregnancy Care at Home",
            nameHi = "घर पर गर्भावस्था देखभाल",
            description = "Dedicated prenatal and postnatal mother & newborn care by experienced female nurses and caregivers.",
            descriptionHi = "अनुभवी महिला नर्सों द्वारा प्रसव पूर्व एवं प्रसवोत्तर माँ और शिशु की देखभाल।",
            category = "Maternity Care",
            priceInr = 1100.0,
            quotationRequired = false,
            durationLabel = "12 Hours",
            available = true,
            sortOrder = 4
        ),
        HealthcareService(
            id = "svc_rehab_therapy",
            name = "Rehabilitation Therapy",
            nameHi = "रिहैबिलिटेशन थेरेपी",
            description = "In-home physiotherapy and mobility rehabilitation for stroke recovery, orthopedic surgery, and joint pain.",
            descriptionHi = "स्ट्रोक, सर्जरी के बाद रिकवरी और जोड़ों के दर्द के लिए घर पर फिजियोथेरेपी।",
            category = "Physiotherapy",
            priceInr = 1000.0,
            quotationRequired = false,
            durationLabel = "Per Session (60 min)",
            available = true,
            sortOrder = 5
        ),
        HealthcareService(
            id = "svc_post_hospitalization",
            name = "Post-Hospitalization Care",
            nameHi = "अस्पताल के बाद घर पर देखभाल",
            description = "Structured recovery monitoring after surgery or ICU discharge including vitals, dressing, and doctor follow-ups.",
            descriptionHi = "सर्जरी या अस्पताल से छुट्टी के बाद नियमित नर्सिंग और रिकवरी देखभाल।",
            category = "Recovery Care",
            priceInr = 1400.0,
            quotationRequired = false,
            durationLabel = "12 Hours",
            available = true,
            sortOrder = 6
        ),
        HealthcareService(
            id = "svc_12_hour_care",
            name = "12-Hour Care Service",
            nameHi = "12 घंटे की देखभाल सेवा",
            description = "Dedicated 12-hour day or night home nursing/attendant shift tailored to your family's schedule.",
            descriptionHi = "आपके परिवार के समय अनुसार दिन या रात की 12 घंटे की समर्पित देखभाल सेवा।",
            category = "Shift Care",
            priceInr = 1000.0,
            quotationRequired = false,
            durationLabel = "12 Hours (Day/Night)",
            available = true,
            sortOrder = 7
        ),
        HealthcareService(
            id = "svc_24_hour_care",
            name = "24-Hour Care Service",
            nameHi = "24 घंटे की देखभाल सेवा",
            description = "Round-the-clock home healthcare with full day and night caregiver coverage for continuous patient support.",
            descriptionHi = "निरंतर देखभाल के लिए दिन-रात 24 घंटे की पूर्ण होम हेल्थकेयर सेवा।",
            category = "Full-Time Care",
            priceInr = 1800.0,
            quotationRequired = false,
            durationLabel = "24 Hours",
            available = true,
            sortOrder = 8
        )
    )
}
