const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PATIENT_UID = "patient_alice_123";
const OTHER_PATIENT_UID = "patient_charlie_789";
const NURSE_UID = "nurse_priya_456";
const OTHER_NURSE_UID = "nurse_rohit_999";
const ADMIN_UID = "admin_siddhu_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "siddhubidh1@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_user", {
    email: "siddhubidh1@gmail.com",
    email_verified: false,
  });
}

// 1. Unauthenticated denial
test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(PATIENT_UID).get());
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("payments").get());
  await assertFails(unauthDb.collection("services").get());
  await assertFails(unauthDb.collection("caregiver_profiles").get());
});

// 2. Role escalation & self-admin prevention
test("Patients cannot self-register as ADMIN or change role/status; spoofed unverified email is denied", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const now = pastDate();

  // Cannot create ADMIN user
  await assertFails(
    patientDb.collection("users").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      fullName: "Hacker",
      email: "hacker@example.com",
      phone: "9999999999",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create admins/{uid} doc
  await assertFails(
    patientDb.collection("admins").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      email: "hacker@example.com",
      fullName: "Hacker",
      active: true,
      createdAt: now,
    })
  );

  // Email spoofing with email_verified: false is rejected
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("admins").doc("spoof_user").set({
      userId: "spoof_user",
      email: "siddhubidh1@gmail.com",
      fullName: "Spoof",
      active: true,
      createdAt: now,
    })
  );

  // Valid patient registration succeeds
  await assertSucceeds(
    patientDb.collection("users").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      fullName: "Anita Devi",
      email: "anita@example.com",
      phone: "9876543210",
      role: "PATIENT",
      accountStatus: "ACTIVE",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Patient cannot escalate own role to ADMIN or NURSE
  await assertFails(
    patientDb.collection("users").doc(PATIENT_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Patient can update own language and name
  await assertSucceeds(
    patientDb.collection("users").doc(PATIENT_UID).update({
      preferredLanguage: "hi",
      updatedAt: pastDate(500),
    })
  );
});

// 3. Patient profile & family members isolation
test("Patients can manage own profile and family members only; cross-patient reads/writes fail", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_PATIENT_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    patientDb.collection("patient_profiles").doc(PATIENT_UID).set({
      userId: PATIENT_UID,
      fullName: "Anita Devi",
      age: 58,
      gender: "Female",
      mobileNumber: "9876543210",
      email: "anita@example.com",
      fullAddress: "Harmu Housing Colony, Ranchi",
      state: "Jharkhand",
      district: "Ranchi",
      city: "Ranchi",
      pinCode: "834002",
      emergencyContact: "9876500000",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(otherDb.collection("patient_profiles").doc(PATIENT_UID).get());
  await assertFails(otherDb.collection("patient_profiles").get());

  await assertSucceeds(
    patientDb.collection("family_members").doc("fam_1").set({
      patientId: PATIENT_UID,
      fullName: "Ramesh Kumar",
      relation: "Father",
      age: 74,
      gender: "Male",
      medicalCondition: "Post knee surgery",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    patientDb.collection("family_members").where("patientId", "==", PATIENT_UID).get()
  );
  await assertFails(otherDb.collection("family_members").doc("fam_1").get());
  await assertFails(otherDb.collection("family_members").get());
});

// 4. Nurse registration & self-approval denial
test("Nurses must register as PENDING_VERIFICATION and cannot self-approve; Admin can verify", async () => {
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate();

  const baseProfile = {
    userId: NURSE_UID,
    fullName: "Priya Kumari",
    fatherName: "Suresh Prasad",
    dateOfBirth: "12/05/1995",
    gender: "Female",
    mobileNumber: "9123456780",
    email: "priya@example.com",
    address: "Kanke Road, Ranchi",
    city: "Ranchi",
    district: "Ranchi",
    pinCode: "834008",
    qualification: "GNM",
    specialization: "GNM",
    experienceYears: 4,
    languagesKnown: "Hindi, English",
    preferredWorkingArea: "Kanke Road, Lalpur",
    preferredShift: "12-Hour Day",
    expectedSalary: "18000",
    availability: "Immediate",
    verificationStatus: "PENDING_VERIFICATION",
    active: false,
    createdAt: now,
    updatedAt: now,
  };

  // Cannot create as VERIFIED directly
  await assertFails(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).set({
      ...baseProfile,
      verificationStatus: "VERIFIED",
      active: true,
    })
  );

  // Valid PENDING_VERIFICATION create succeeds
  await assertSucceeds(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).set(baseProfile)
  );

  // Nurse cannot approve themselves
  await assertFails(
    nurseDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      verificationStatus: "VERIFIED",
      active: true,
      updatedAt: pastDate(500),
    })
  );

  // Admin approves nurse
  await assertSucceeds(
    adminDb.collection("caregiver_profiles").doc(NURSE_UID).update({
      verificationStatus: "VERIFIED",
      active: true,
      rejectionRemarks: "",
      updatedAt: pastDate(500),
    })
  );
});

// 5. Booking lifecycle, nurse assignment visibility, and UPI payment verification rules
test("Booking, Nurse assignment privacy, and UPI Payment verification rules enforce zero-trust bounds", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const nurseDb = testEnv.authenticatedContext(NURSE_UID).firestore();
  const otherNurseDb = testEnv.authenticatedContext(OTHER_NURSE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate(5000);

  // Patient creates booking (PENDING_APPROVAL, UNPAID)
  await assertSucceeds(
    patientDb.collection("bookings").doc("bk_1").set({
      bookingCode: "HHH-20261130-1001",
      patientId: PATIENT_UID,
      patientName: "Anita Devi",
      patientPhone: "9876543210",
      forPersonName: "Ramesh Kumar",
      serviceId: "svc_nursing_care",
      serviceName: "Nursing Care at Home",
      medicalCondition: "Post-operative dressing",
      serviceAddress: "Harmu, Ranchi",
      preferredStartDate: "2026-12-02",
      preferredShift: "12-Hour Day",
      durationLabel: "7 Days",
      emergencyContact: "9876500000",
      status: "PENDING_APPROVAL",
      payableAmountInr: 1200,
      paymentStatus: "UNPAID",
      assignedNurseId: "",
      assignedNurseName: "",
      assignedNursePhone: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Nurse CANNOT read unassigned booking
  await assertFails(nurseDb.collection("bookings").doc("bk_1").get());
  await assertFails(nurseDb.collection("bookings").get());

  // Patient CANNOT approve own booking or mark PAID
  await assertFails(
    patientDb.collection("bookings").doc("bk_1").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves booking
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "APPROVED",
      payableAmountInr: 1200,
      adminRemarks: "Approved for Ranchi zone",
      updatedAt: pastDate(2000),
    })
  );

  // Patient submits UPI payment proof (must be PENDING_VERIFICATION)
  await assertFails(
    patientDb.collection("payments").doc("pay_cheat").set({
      bookingId: "bk_1",
      bookingCode: "HHH-20261130-1001",
      patientId: PATIENT_UID,
      patientName: "Anita Devi",
      serviceName: "Nursing Care at Home",
      amountInr: 1200,
      companyUpiId: "8210540780@ybl",
      utrNumber: "432198765432",
      paymentDate: "2026-11-30",
      status: "PAID",
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  await assertSucceeds(
    patientDb.collection("payments").doc("pay_1").set({
      bookingId: "bk_1",
      bookingCode: "HHH-20261130-1001",
      patientId: PATIENT_UID,
      patientName: "Anita Devi",
      serviceName: "Nursing Care at Home",
      amountInr: 1200,
      companyUpiId: "8210540780@ybl",
      utrNumber: "432198765432",
      paymentDate: "2026-11-30",
      status: "PENDING_VERIFICATION",
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Patient updates booking paymentStatus -> PENDING_VERIFICATION (allowed), NOT PAID (denied)
  await assertFails(
    patientDb.collection("bookings").doc("bk_1").update({
      paymentStatus: "PAID",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    patientDb.collection("bookings").doc("bk_1").update({
      paymentStatus: "PENDING_VERIFICATION",
      updatedAt: pastDate(1000),
    })
  );

  // Patient CANNOT mark own payment PAID
  await assertFails(
    patientDb.collection("payments").doc("pay_1").update({
      status: "PAID",
      updatedAt: pastDate(800),
    })
  );

  // Admin rejects payment -> Patient can resubmit -> Admin marks PAID
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      status: "REJECTED",
      rejectionReason: "Unclear UTR",
      adminRemarks: "Please re-enter 12 digit UTR",
      verifiedByAdminId: ADMIN_UID,
      updatedAt: pastDate(700),
    })
  );

  await assertSucceeds(
    patientDb.collection("payments").doc("pay_1").update({
      utrNumber: "432198769999",
      paymentDate: "2026-11-30",
      status: "PENDING_VERIFICATION",
      rejectionReason: "",
      updatedAt: pastDate(600),
    })
  );

  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      status: "PAID",
      rejectionReason: "",
      adminRemarks: "Verified in YBL statement",
      verifiedByAdminId: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );

  // Once PAID, patient cannot modify payment record
  await assertFails(
    patientDb.collection("payments").doc("pay_1").update({
      utrNumber: "TAMPERED999",
      updatedAt: pastDate(300),
    })
  );

  // Admin assigns verified nurse
  await assertSucceeds(
    adminDb.collection("bookings").doc("bk_1").update({
      status: "NURSE_ASSIGNED",
      assignedNurseId: NURSE_UID,
      assignedNurseName: "Priya Kumari",
      assignedNursePhone: "9123456780",
      updatedAt: pastDate(400),
    })
  );

  // Assigned nurse can read & query assigned bookings; unassigned nurse cannot
  await assertSucceeds(nurseDb.collection("bookings").doc("bk_1").get());
  await assertSucceeds(
    nurseDb
      .collection("bookings")
      .where("assignedNurseId", "==", NURSE_UID)
      .where("status", "in", ["NURSE_ASSIGNED", "IN_PROGRESS", "COMPLETED"])
      .get()
  );
  await assertFails(otherNurseDb.collection("bookings").doc("bk_1").get());
});

// 6. Chat isolation between patients, nurses, and Admin
test("Conversations and messages are strictly isolated to participants", async () => {
  const patientDb = testEnv.authenticatedContext(PATIENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_PATIENT_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate(2000);

  const convId = `support_patient_${PATIENT_UID}`;
  await assertSucceeds(
    patientDb.collection("conversations").doc(convId).set({
      participantIds: [PATIENT_UID, "ADMIN"],
      initiatorId: PATIENT_UID,
      initiatorName: "Anita Devi",
      initiatorRole: "PATIENT",
      otherPartyId: "ADMIN",
      otherPartyName: "Healthy Home Admin Support",
      otherPartyRole: "ADMIN",
      lastMessage: "Need help with booking",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    patientDb.collection("messages").doc("msg_1").set({
      conversationId: convId,
      participantIds: [PATIENT_UID, "ADMIN"],
      senderId: PATIENT_UID,
      senderName: "Anita Devi",
      senderRole: "PATIENT",
      text: "Hello Admin, please verify my booking.",
      createdAt: pastDate(1000),
    })
  );

  // Patient and Admin can query conversation and messages
  await assertSucceeds(
    patientDb
      .collection("conversations")
      .where("participantIds", "array-contains", PATIENT_UID)
      .get()
  );
  await assertSucceeds(
    adminDb
      .collection("messages")
      .where("conversationId", "==", convId)
      .where("participantIds", "array-contains", "ADMIN")
      .get()
  );

  // Other patient is completely blocked
  await assertFails(otherDb.collection("conversations").doc(convId).get());
  await assertFails(otherDb.collection("messages").doc("msg_1").get());
  await assertFails(
    otherDb.collection("messages").doc("msg_evil").set({
      conversationId: convId,
      participantIds: [PATIENT_UID, "ADMIN"],
      senderId: OTHER_PATIENT_UID,
      senderName: "Snooper",
      senderRole: "PATIENT",
      text: "Sneaking in",
      createdAt: pastDate(500),
    })
  );
});
