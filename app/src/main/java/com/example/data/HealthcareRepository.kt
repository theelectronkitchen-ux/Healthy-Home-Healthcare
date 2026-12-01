package com.example.data

import android.content.Context
import com.example.R
import com.example.core.CompanyDefaults
import com.example.core.UpiHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HealthcareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.handleStreamErrors(uid: String, operationType: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, operationType, path)
            }
            throw error
        }

    // --- USER ACCOUNT & ADMIN RESOLUTION ---

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .handleStreamErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAdminRecord(userId: String): Flow<AdminRecord?> = flow {
        require(userId.isNotBlank())
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .handleStreamErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureBootstrappedAdminDocument(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!AuthHelper.isBootstrappedAdmin(user)) return Result.success(Unit)
        val uid = user.uid
        return try {
            val adminRef = db.collection("admins").document(uid)
            val snap = adminRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: CompanyDefaults.EMAIL),
                    "fullName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Healthcare Admin"),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                adminRef.set(payload).await()
            }
            val userRef = db.collection("users").document(uid)
            if (!userRef.get().await().exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Healthcare Admin"),
                        "email" to (user.email ?: ""),
                        "phone" to CompanyDefaults.CONTACT_NUMBER,
                        "role" to UserRole.ADMIN.wireValue,
                        "accountStatus" to AccountStatus.ACTIVE.wireValue,
                        "preferredLanguage" to "en",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            seedDefaultServicesAndSettingsIfMissing()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(languageCode: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val lang = if (languageCode == "hi") "hi" else "en"
        return try {
            val userRef = db.collection("users").document(uid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "preferredLanguage" to lang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val patientRef = db.collection("patient_profiles").document(uid)
            if (patientRef.get().await().exists()) {
                patientRef.update(
                    mapOf(
                        "preferredLanguage" to lang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- PATIENT REGISTRATION & PROFILE ---

    fun observePatientProfile(userId: String): Flow<PatientProfile?> = flow {
        require(userId.isNotBlank())
        val path = "patient_profiles/$userId"
        emitAll(
            db.collection("patient_profiles").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PatientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .handleStreamErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun registerOrUpdatePatient(profile: PatientProfile, isNewRegistration: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to profile.fullName.trim(),
                        "email" to profile.email.trim(),
                        "phone" to profile.mobileNumber.trim(),
                        "role" to UserRole.PATIENT.wireValue,
                        "accountStatus" to AccountStatus.ACTIVE.wireValue,
                        "preferredLanguage" to profile.preferredLanguage,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "fullName" to profile.fullName.trim(),
                        "phone" to profile.mobileNumber.trim(),
                        "preferredLanguage" to profile.preferredLanguage,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val profileRef = db.collection("patient_profiles").document(uid)
            val existingProfile = profileRef.get().await()
            val commonFields = mutableMapOf<String, Any>(
                "fullName" to profile.fullName.trim(),
                "age" to profile.age.coerceIn(0, 130),
                "gender" to profile.gender.trim().ifBlank { "Other" },
                "mobileNumber" to profile.mobileNumber.trim(),
                "email" to profile.email.trim(),
                "fullAddress" to profile.fullAddress.trim(),
                "state" to profile.state.trim(),
                "district" to profile.district.trim(),
                "city" to profile.city.trim(),
                "pinCode" to profile.pinCode.trim(),
                "emergencyContact" to profile.emergencyContact.trim(),
                "preferredLanguage" to profile.preferredLanguage,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profile.alternateMobile.isNotBlank()) {
                commonFields["alternateMobile"] = profile.alternateMobile.trim()
            }
            if (!existingProfile.exists()) {
                commonFields["userId"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                profileRef.set(commonFields).await()
            } else {
                profileRef.update(commonFields).await()
            }

            if (isNewRegistration) {
                createNotification(
                    recipientId = "ADMIN",
                    title = "New Patient Registered",
                    message = "${profile.fullName.trim()} (${profile.city.trim()}) created a patient account.",
                    type = "PATIENT_REGISTERED",
                    referenceId = uid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "patient_profiles/$uid")
            Result.failure(e)
        }
    }

    // --- FAMILY MEMBERS ---

    fun observeFamilyMembers(patientId: String): Flow<List<FamilyMember>> = flow {
        require(patientId.isNotBlank())
        emitAll(
            db.collection("family_members")
                .whereEqualTo("patientId", patientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(patientId, OperationType.LIST, "family_members")
        )
    }

    suspend fun saveFamilyMember(member: FamilyMember): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val isUpdate = member.id.isNotBlank()
        val docRef = if (isUpdate) db.collection("family_members").document(member.id)
        else db.collection("family_members").document()
        return try {
            val fields = mutableMapOf<String, Any>(
                "fullName" to member.fullName.trim(),
                "relation" to member.relation.trim(),
                "age" to member.age.coerceIn(0, 130),
                "gender" to member.gender.trim().ifBlank { "Other" },
                "medicalCondition" to member.medicalCondition.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (member.notes.isNotBlank()) {
                fields["notes"] = member.notes.trim()
            }
            if (isUpdate) {
                docRef.update(fields).await()
            } else {
                fields["patientId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyMember(memberId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            require(memberId.isNotBlank() && uid.isNotBlank())
            db.collection("family_members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "family_members/$memberId")
            Result.failure(e)
        }
    }

    // --- NURSE / CAREGIVER PROFILE ---

    fun observeCaregiverProfile(userId: String): Flow<CaregiverProfile?> = flow {
        require(userId.isNotBlank())
        val path = "caregiver_profiles/$userId"
        emitAll(
            db.collection("caregiver_profiles").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(CaregiverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .handleStreamErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun registerOrUpdateCaregiver(profile: CaregiverProfile, isNewRegistration: Boolean, resubmitAfterRejection: Boolean = false): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to profile.fullName.trim(),
                        "email" to profile.email.trim(),
                        "phone" to profile.mobileNumber.trim(),
                        "role" to UserRole.NURSE.wireValue,
                        "accountStatus" to AccountStatus.PENDING_VERIFICATION.wireValue,
                        "preferredLanguage" to "en",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "fullName" to profile.fullName.trim(),
                        "phone" to profile.mobileNumber.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val docRef = db.collection("caregiver_profiles").document(uid)
            val existing = docRef.get().await()
            val fields = mutableMapOf<String, Any>(
                "fullName" to profile.fullName.trim(),
                "fatherName" to profile.fatherName.trim(),
                "dateOfBirth" to profile.dateOfBirth.trim(),
                "gender" to profile.gender.trim(),
                "mobileNumber" to profile.mobileNumber.trim(),
                "address" to profile.address.trim(),
                "city" to profile.city.trim(),
                "district" to profile.district.trim(),
                "pinCode" to profile.pinCode.trim(),
                "qualification" to profile.qualification.trim(),
                "specialization" to profile.specialization.trim(),
                "experienceYears" to profile.experienceYears.coerceIn(0, 60),
                "languagesKnown" to profile.languagesKnown.trim(),
                "preferredWorkingArea" to profile.preferredWorkingArea.trim(),
                "preferredShift" to profile.preferredShift.trim(),
                "expectedSalary" to profile.expectedSalary.trim(),
                "availability" to profile.availability.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profile.alternateNumber.isNotBlank()) fields["alternateNumber"] = profile.alternateNumber.trim()
            if (profile.registrationNumber.isNotBlank()) fields["registrationNumber"] = profile.registrationNumber.trim()
            if (profile.profilePhotoUrl.isNotBlank()) fields["profilePhotoUrl"] = profile.profilePhotoUrl
            if (profile.govIdUrl.isNotBlank()) fields["govIdUrl"] = profile.govIdUrl
            if (profile.qualificationCertUrl.isNotBlank()) fields["qualificationCertUrl"] = profile.qualificationCertUrl
            if (profile.experienceCertUrl.isNotBlank()) fields["experienceCertUrl"] = profile.experienceCertUrl
            if (profile.nursingRegCertUrl.isNotBlank()) fields["nursingRegCertUrl"] = profile.nursingRegCertUrl

            if (!existing.exists()) {
                fields["userId"] = uid
                fields["email"] = profile.email.trim()
                fields["verificationStatus"] = VerificationStatus.PENDING_VERIFICATION.wireValue
                fields["active"] = false
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                if (resubmitAfterRejection) {
                    fields["verificationStatus"] = VerificationStatus.PENDING_VERIFICATION.wireValue
                }
                docRef.update(fields).await()
            }

            if (isNewRegistration || resubmitAfterRejection) {
                createNotification(
                    recipientId = "ADMIN",
                    title = if (resubmitAfterRejection) "Nurse Resubmitted Verification" else "New Nurse Registration",
                    message = "${profile.fullName.trim()} (${profile.qualification.trim()}) is awaiting document verification.",
                    type = "NURSE_REGISTERED",
                    referenceId = uid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "caregiver_profiles/$uid")
            Result.failure(e)
        }
    }

    // --- SERVICES & COMPANY SETTINGS ---

    fun observeServices(userId: String): Flow<List<HealthcareService>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("services")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(HealthcareService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                    if (list.isEmpty()) DefaultServicesCatalog.all else list
                }
                .handleStreamErrors(userId, OperationType.LIST, "services")
        )
    }

    fun observeCompanySettings(userId: String): Flow<CompanySettings> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("company_settings").document("default")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CompanySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: CompanySettings()
                    } else {
                        CompanySettings()
                    }
                }
                .handleStreamErrors(userId, OperationType.GET, "company_settings/default")
        )
    }

    suspend fun seedDefaultServicesAndSettingsIfMissing(): Result<Unit> {
        return try {
            val existingServices = db.collection("services").get().await()
            if (existingServices.isEmpty) {
                val batch = db.batch()
                DefaultServicesCatalog.all.forEach { svc ->
                    val ref = db.collection("services").document(svc.id)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to svc.name,
                            "nameHi" to svc.nameHi,
                            "description" to svc.description,
                            "descriptionHi" to svc.descriptionHi,
                            "category" to svc.category,
                            "priceInr" to svc.priceInr,
                            "quotationRequired" to svc.quotationRequired,
                            "durationLabel" to svc.durationLabel,
                            "available" to svc.available,
                            "sortOrder" to svc.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            val settingsRef = db.collection("company_settings").document("default")
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "companyName" to CompanyDefaults.COMPANY_NAME,
                        "tagline" to CompanyDefaults.TAGLINE,
                        "contactNumber" to CompanyDefaults.CONTACT_NUMBER,
                        "email" to CompanyDefaults.EMAIL,
                        "officeAddress" to CompanyDefaults.OFFICE_ADDRESS,
                        "upiId" to CompanyDefaults.OFFICIAL_UPI_ID,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "services")
            Result.failure(e)
        }
    }

    suspend fun adminSaveService(service: HealthcareService): Result<Unit> {
        return try {
            requireUserId()
            val isUpdate = service.id.isNotBlank() && db.collection("services").document(service.id).get().await().exists()
            val docRef = if (service.id.isNotBlank()) db.collection("services").document(service.id)
            else db.collection("services").document()
            val fields = mutableMapOf<String, Any>(
                "name" to service.name.trim(),
                "description" to service.description.trim(),
                "category" to service.category.trim(),
                "priceInr" to service.priceInr.coerceAtLeast(0.0),
                "quotationRequired" to service.quotationRequired,
                "durationLabel" to service.durationLabel.trim(),
                "available" to service.available,
                "sortOrder" to service.sortOrder.coerceIn(0, 1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (service.nameHi.isNotBlank()) fields["nameHi"] = service.nameHi.trim()
            if (service.descriptionHi.isNotBlank()) fields["descriptionHi"] = service.descriptionHi.trim()
            if (isUpdate) {
                docRef.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "services/${service.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSaveCompanySettings(settings: CompanySettings): Result<Unit> {
        return try {
            requireUserId()
            val ref = db.collection("company_settings").document("default")
            val payload = mapOf(
                "companyName" to settings.companyName.trim(),
                "tagline" to settings.tagline.trim(),
                "contactNumber" to settings.contactNumber.trim(),
                "email" to settings.email.trim(),
                "officeAddress" to settings.officeAddress.trim(),
                "upiId" to settings.upiId.trim().ifBlank { CompanyDefaults.OFFICIAL_UPI_ID },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (ref.get().await().exists()) {
                ref.update(payload).await()
            } else {
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "company_settings/default")
            Result.failure(e)
        }
    }

    // --- BOOKINGS ---

    fun observePatientBookings(patientId: String): Flow<List<Booking>> = flow {
        require(patientId.isNotBlank())
        emitAll(
            db.collection("bookings")
                .whereEqualTo("patientId", patientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(patientId, OperationType.LIST, "bookings")
        )
    }

    fun observeNurseAssignedBookings(nurseId: String): Flow<List<Booking>> = flow {
        require(nurseId.isNotBlank())
        emitAll(
            db.collection("bookings")
                .whereEqualTo("assignedNurseId", nurseId)
                .whereIn("status", listOf("NURSE_ASSIGNED", "IN_PROGRESS", "COMPLETED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(nurseId, OperationType.LIST, "bookings")
        )
    }

    suspend fun createBooking(
        patientName: String,
        patientPhone: String,
        forFamilyMemberId: String,
        forPersonName: String,
        service: HealthcareService,
        medicalCondition: String,
        serviceAddress: String,
        preferredStartDate: String,
        preferredShift: String,
        durationLabel: String,
        additionalInstructions: String,
        emergencyContact: String
    ): Result<Booking> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("bookings").document()
        val code = UpiHelper.generateBookingCode()
        return try {
            val payload = mutableMapOf<String, Any>(
                "bookingCode" to code,
                "patientId" to uid,
                "patientName" to patientName.trim(),
                "patientPhone" to patientPhone.trim(),
                "forPersonName" to forPersonName.trim(),
                "serviceId" to service.id.ifBlank { "custom_service" },
                "serviceName" to service.name.trim(),
                "medicalCondition" to medicalCondition.trim(),
                "serviceAddress" to serviceAddress.trim(),
                "preferredStartDate" to preferredStartDate.trim(),
                "preferredShift" to preferredShift.trim(),
                "durationLabel" to durationLabel.trim(),
                "emergencyContact" to emergencyContact.trim(),
                "status" to BookingStatus.PENDING_APPROVAL.wireValue,
                "payableAmountInr" to service.priceInr.coerceAtLeast(0.0),
                "paymentStatus" to PaymentStatus.UNPAID.wireValue,
                "assignedNurseId" to "",
                "assignedNurseName" to "",
                "assignedNursePhone" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (forFamilyMemberId.isNotBlank()) payload["forFamilyMemberId"] = forFamilyMemberId
            if (additionalInstructions.isNotBlank()) payload["additionalInstructions"] = additionalInstructions.trim()

            docRef.set(payload).await()

            createNotification(
                recipientId = "ADMIN",
                title = "New Service Booking ($code)",
                message = "${patientName.trim()} booked ${service.name} starting $preferredStartDate.",
                type = "NEW_BOOKING",
                referenceId = docRef.id
            )

            Result.success(
                Booking(
                    id = docRef.id,
                    bookingCode = code,
                    patientId = uid,
                    patientName = patientName.trim(),
                    patientPhone = patientPhone.trim(),
                    forFamilyMemberId = forFamilyMemberId,
                    forPersonName = forPersonName.trim(),
                    serviceId = service.id,
                    serviceName = service.name,
                    medicalCondition = medicalCondition.trim(),
                    serviceAddress = serviceAddress.trim(),
                    preferredStartDate = preferredStartDate.trim(),
                    preferredShift = preferredShift.trim(),
                    durationLabel = durationLabel.trim(),
                    additionalInstructions = additionalInstructions.trim(),
                    emergencyContact = emergencyContact.trim(),
                    status = BookingStatus.PENDING_APPROVAL.wireValue,
                    payableAmountInr = service.priceInr,
                    paymentStatus = PaymentStatus.UNPAID.wireValue
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelBookingByPatient(bookingId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to BookingStatus.CANCELLED.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookings/$bookingId")
            Result.failure(e)
        }
    }

    // --- PAYMENTS (DIRECT UPI INTENT + MANUAL ADMIN VERIFICATION) ---

    fun observePatientPayments(patientId: String): Flow<List<PaymentRecord>> = flow {
        require(patientId.isNotBlank())
        emitAll(
            db.collection("payments")
                .whereEqualTo("patientId", patientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(patientId, OperationType.LIST, "payments")
        )
    }

    suspend fun submitPaymentProof(
        booking: Booking,
        companyUpiId: String,
        utrNumber: String,
        paymentDate: String,
        screenshotUrl: String,
        existingRejectedPaymentId: String? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanUtr = utrNumber.trim()
        if (cleanUtr.length < 4) {
            return Result.failure(IllegalArgumentException("Please enter a valid UPI Transaction ID / UTR (at least 4 characters)."))
        }
        val cleanDate = paymentDate.trim().ifBlank { UpiHelper.todayIsoDate() }
        return try {
            val paymentDocRef = if (!existingRejectedPaymentId.isNullOrBlank()) {
                db.collection("payments").document(existingRejectedPaymentId)
            } else {
                db.collection("payments").document()
            }

            if (!existingRejectedPaymentId.isNullOrBlank()) {
                val updateMap = mutableMapOf<String, Any>(
                    "utrNumber" to cleanUtr,
                    "paymentDate" to cleanDate,
                    "status" to PaymentStatus.PENDING_VERIFICATION.wireValue,
                    "rejectionReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (screenshotUrl.isNotBlank()) updateMap["screenshotUrl"] = screenshotUrl
                paymentDocRef.update(updateMap).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "bookingId" to booking.id,
                    "bookingCode" to booking.bookingCode,
                    "patientId" to uid,
                    "patientName" to booking.patientName,
                    "serviceName" to booking.serviceName,
                    "amountInr" to booking.payableAmountInr.coerceAtLeast(1.0),
                    "companyUpiId" to companyUpiId.trim().ifBlank { CompanyDefaults.OFFICIAL_UPI_ID },
                    "utrNumber" to cleanUtr,
                    "paymentDate" to cleanDate,
                    "status" to PaymentStatus.PENDING_VERIFICATION.wireValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (screenshotUrl.isNotBlank()) payload["screenshotUrl"] = screenshotUrl
                paymentDocRef.set(payload).await()
            }

            // Update related booking paymentStatus to PENDING_VERIFICATION (NEVER PAID)
            db.collection("bookings").document(booking.id)
                .update(
                    mapOf(
                        "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            createNotification(
                recipientId = "ADMIN",
                title = "Payment Proof Submitted (${booking.bookingCode})",
                message = "${booking.patientName} submitted UTR $cleanUtr for ${UpiHelper.formatInr(booking.payableAmountInr)}. Manual verification required.",
                type = "PAYMENT_SUBMITTED",
                referenceId = paymentDocRef.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "payments")
            Result.failure(e)
        }
    }

    // --- ADMIN STREAMS & OPERATIONS ---

    fun observeAllUsersForAdmin(adminUid: String): Flow<List<UserAccount>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(adminUid, OperationType.LIST, "users")
        )
    }

    fun observeAllPatientsForAdmin(adminUid: String): Flow<List<PatientProfile>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("patient_profiles").snapshots()
                .map { snap ->
                    snap.toObjects(PatientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(adminUid, OperationType.LIST, "patient_profiles")
        )
    }

    fun observeAllFamilyMembersForAdmin(adminUid: String): Flow<List<FamilyMember>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("family_members").snapshots()
                .map { snap -> snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(adminUid, OperationType.LIST, "family_members")
        )
    }

    fun observeAllCaregiversForAdmin(adminUid: String): Flow<List<CaregiverProfile>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("caregiver_profiles").snapshots()
                .map { snap ->
                    snap.toObjects(CaregiverProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(adminUid, OperationType.LIST, "caregiver_profiles")
        )
    }

    fun observeAllBookingsForAdmin(adminUid: String): Flow<List<Booking>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("bookings").snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(adminUid, OperationType.LIST, "bookings")
        )
    }

    fun observeAllPaymentsForAdmin(adminUid: String): Flow<List<PaymentRecord>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("payments").snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(adminUid, OperationType.LIST, "payments")
        )
    }

    suspend fun adminUpdateUserAccountStatus(targetUserId: String, status: AccountStatus): Result<Unit> {
        return try {
            requireUserId()
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "accountStatus" to status.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }
    }

    suspend fun adminReviewCaregiver(
        caregiverUid: String,
        newStatus: VerificationStatus,
        active: Boolean,
        remarks: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val update = mutableMapOf<String, Any>(
                "verificationStatus" to newStatus.wireValue,
                "active" to active,
                "rejectionRemarks" to remarks.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("caregiver_profiles").document(caregiverUid).update(update).await()

            val userStatus = when (newStatus) {
                VerificationStatus.VERIFIED -> if (active) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
                VerificationStatus.REJECTED -> AccountStatus.REJECTED
                VerificationStatus.PENDING_VERIFICATION -> AccountStatus.PENDING_VERIFICATION
            }
            val userRef = db.collection("users").document(caregiverUid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "accountStatus" to userStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val title = when (newStatus) {
                VerificationStatus.VERIFIED -> if (active) "Profile Verified & Active" else "Account Deactivated"
                VerificationStatus.REJECTED -> "Verification Rejected"
                VerificationStatus.PENDING_VERIFICATION -> "Verification Status Updated"
            }
            val msg = when (newStatus) {
                VerificationStatus.VERIFIED -> if (active) "Congratulations! Your caregiver profile is verified. You can now receive booking assignments." else "Your caregiver account was deactivated by Admin."
                VerificationStatus.REJECTED -> "Your verification was rejected. Remarks: ${remarks.ifBlank { "Please recheck your documents." }}"
                VerificationStatus.PENDING_VERIFICATION -> "Your verification status is pending review."
            }
            createNotification(caregiverUid, title, msg, "NURSE_VERIFICATION", caregiverUid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "caregiver_profiles/$caregiverUid")
            Result.failure(e)
        }
    }

    suspend fun adminApproveOrRejectBooking(
        booking: Booking,
        approved: Boolean,
        finalAmountInr: Double,
        remarks: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val status = if (approved) BookingStatus.APPROVED else BookingStatus.REJECTED
            db.collection("bookings").document(booking.id)
                .update(
                    mapOf(
                        "status" to status.wireValue,
                        "payableAmountInr" to finalAmountInr.coerceAtLeast(0.0),
                        "adminRemarks" to remarks.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val title = if (approved) "Booking Approved (${booking.bookingCode})" else "Booking Rejected (${booking.bookingCode})"
            val msg = if (approved) {
                "Your booking for ${booking.serviceName} is approved. Payable amount: ${UpiHelper.formatInr(finalAmountInr)}. You can now pay via UPI."
            } else {
                "Your booking for ${booking.serviceName} was rejected. ${remarks.trim()}"
            }
            createNotification(booking.patientId, title, msg, "BOOKING_STATUS", booking.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookings/${booking.id}")
            Result.failure(e)
        }
    }

    suspend fun adminAssignNurseToBooking(booking: Booking, nurse: CaregiverProfile): Result<Unit> {
        return try {
            requireUserId()
            db.collection("bookings").document(booking.id)
                .update(
                    mapOf(
                        "status" to BookingStatus.NURSE_ASSIGNED.wireValue,
                        "assignedNurseId" to nurse.userId,
                        "assignedNurseName" to nurse.fullName,
                        "assignedNursePhone" to nurse.mobileNumber,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            createNotification(
                recipientId = booking.patientId,
                title = "Nurse Assigned (${booking.bookingCode})",
                message = "${nurse.fullName} (${nurse.qualification}) has been assigned to your ${booking.serviceName} booking.",
                type = "NURSE_ASSIGNED",
                referenceId = booking.id
            )
            createNotification(
                recipientId = nurse.userId,
                title = "New Booking Assigned (${booking.bookingCode})",
                message = "You are assigned to ${booking.serviceName} for ${booking.forPersonName} starting ${booking.preferredStartDate} (${booking.preferredShift}).",
                type = "NURSE_ASSIGNED",
                referenceId = booking.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookings/${booking.id}")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateBookingStatus(booking: Booking, status: BookingStatus): Result<Unit> {
        return try {
            requireUserId()
            db.collection("bookings").document(booking.id)
                .update(
                    mapOf(
                        "status" to status.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            createNotification(
                recipientId = booking.patientId,
                title = "Booking Status: ${status.wireValue.replace('_', ' ')}",
                message = "Booking ${booking.bookingCode} (${booking.serviceName}) is now ${status.wireValue.replace('_', ' ')}.",
                type = if (status == BookingStatus.COMPLETED) "BOOKING_COMPLETED" else "BOOKING_STATUS",
                referenceId = booking.id
            )
            if (booking.assignedNurseId.isNotBlank()) {
                createNotification(
                    recipientId = booking.assignedNurseId,
                    title = "Booking ${booking.bookingCode} Updated",
                    message = "Status updated to ${status.wireValue.replace('_', ' ')}.",
                    type = "BOOKING_STATUS",
                    referenceId = booking.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "bookings/${booking.id}")
            Result.failure(e)
        }
    }

    suspend fun adminVerifyOrRejectPayment(
        payment: PaymentRecord,
        verifiedPaid: Boolean,
        reasonOrRemarks: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val newStatus = if (verifiedPaid) PaymentStatus.PAID else PaymentStatus.REJECTED
            val paymentUpdate = mapOf(
                "status" to newStatus.wireValue,
                "rejectionReason" to if (verifiedPaid) "" else reasonOrRemarks.trim(),
                "adminRemarks" to reasonOrRemarks.trim(),
                "verifiedByAdminId" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("payments").document(payment.id).update(paymentUpdate).await()
            db.collection("bookings").document(payment.bookingId)
                .update(
                    mapOf(
                        "paymentStatus" to newStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val title = if (verifiedPaid) "Payment Verified (PAID)" else "Payment Rejected"
            val msg = if (verifiedPaid) {
                "Your payment of ${UpiHelper.formatInr(payment.amountInr)} (UTR: ${payment.utrNumber}) for ${payment.bookingCode} is verified and marked PAID."
            } else {
                "Payment proof for ${payment.bookingCode} was rejected. Reason: ${reasonOrRemarks.ifBlank { "UTR could not be matched" }}. Please submit proof again."
            }
            createNotification(payment.patientId, title, msg, "PAYMENT_STATUS", payment.bookingId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payments/${payment.id}")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    fun observeNotifications(recipientId: String, viewerUid: String): Flow<List<AppNotification>> = flow {
        require(recipientId.isNotBlank() && viewerUid.isNotBlank())
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", recipientId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(viewerUid, OperationType.LIST, "notifications")
        )
    }

    suspend fun createNotification(
        recipientId: String,
        title: String,
        message: String,
        type: String,
        referenceId: String = ""
    ): Result<Unit> {
        return try {
            requireUserId()
            val ref = db.collection("notifications").document()
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "title" to title.take(160),
                "message" to message.take(500),
                "type" to type.take(60),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (referenceId.isNotBlank()) payload["referenceId"] = referenceId.take(128)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    // --- SECURE IN-APP CHAT & SUPPORT ---

    fun observeConversationsForParticipant(participantKey: String, viewerUid: String): Flow<List<Conversation>> = flow {
        require(participantKey.isNotBlank() && viewerUid.isNotBlank())
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", participantKey)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(viewerUid, OperationType.LIST, "conversations")
        )
    }

    fun observeMessages(conversationId: String, participantKey: String, viewerUid: String): Flow<List<ChatMessage>> = flow {
        require(conversationId.isNotBlank() && participantKey.isNotBlank() && viewerUid.isNotBlank())
        emitAll(
            db.collection("messages")
                .whereEqualTo("conversationId", conversationId)
                .whereArrayContains("participantIds", participantKey)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors(viewerUid, OperationType.LIST, "messages")
        )
    }

    suspend fun openOrCreateAdminSupportConversation(
        initiatorName: String,
        initiatorRole: UserRole
    ): Result<Conversation> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val convId = "support_${initiatorRole.wireValue.lowercase()}_$uid"
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val participants = listOf(uid, "ADMIN")
            val payload = mapOf(
                "participantIds" to participants,
                "initiatorId" to uid,
                "initiatorName" to initiatorName.trim().ifBlank { "User" },
                "initiatorRole" to initiatorRole.wireValue,
                "otherPartyId" to "ADMIN",
                "otherPartyName" to "Healthy Home Admin Support",
                "otherPartyRole" to UserRole.ADMIN.wireValue,
                "lastMessage" to "Support conversation started",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                Conversation(
                    id = convId,
                    participantIds = participants,
                    initiatorId = uid,
                    initiatorName = initiatorName.trim().ifBlank { "User" },
                    initiatorRole = initiatorRole.wireValue,
                    otherPartyId = "ADMIN",
                    otherPartyName = "Healthy Home Admin Support",
                    otherPartyRole = UserRole.ADMIN.wireValue,
                    lastMessage = "Support conversation started"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun openOrCreateBookingNurseConversation(
        booking: Booking,
        initiatorRole: UserRole
    ): Result<Conversation> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (booking.assignedNurseId.isBlank()) {
            return Result.failure(IllegalStateException("A nurse must be assigned before starting chat."))
        }
        val convId = "booking_${booking.id}"
        return try {
            val ref = db.collection("conversations").document(convId)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val participants = listOf(booking.patientId, booking.assignedNurseId, "ADMIN").distinct()
            val isPatient = initiatorRole == UserRole.PATIENT
            val otherId = if (isPatient) booking.assignedNurseId else booking.patientId
            val otherName = if (isPatient) booking.assignedNurseName else booking.patientName
            val otherRole = if (isPatient) UserRole.NURSE.wireValue else UserRole.PATIENT.wireValue
            val initiatorName = if (isPatient) booking.patientName else booking.assignedNurseName

            val payload = mapOf(
                "participantIds" to participants,
                "initiatorId" to uid,
                "initiatorName" to initiatorName.ifBlank { "User" },
                "initiatorRole" to initiatorRole.wireValue,
                "otherPartyId" to otherId,
                "otherPartyName" to otherName.ifBlank { "Care Partner" },
                "otherPartyRole" to otherRole,
                "bookingId" to booking.id,
                "lastMessage" to "Booking chat started (${booking.bookingCode})",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                Conversation(
                    id = convId,
                    participantIds = participants,
                    initiatorId = uid,
                    initiatorName = initiatorName,
                    initiatorRole = initiatorRole.wireValue,
                    otherPartyId = otherId,
                    otherPartyName = otherName,
                    otherPartyRole = otherRole,
                    bookingId = booking.id,
                    lastMessage = "Booking chat started (${booking.bookingCode})"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        senderRole: UserRole,
        text: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        return try {
            val msgRef = db.collection("messages").document()
            msgRef.set(
                mapOf(
                    "conversationId" to conversation.id,
                    "participantIds" to conversation.participantIds,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "User" },
                    "senderRole" to senderRole.wireValue,
                    "text" to cleanText.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("conversations").document(conversation.id)
                .update(
                    mapOf(
                        "lastMessage" to cleanText.take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "messages")
            Result.failure(e)
        }
    }
}
