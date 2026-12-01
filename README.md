# Healthy Home Healthcare — Phase 1 Android App

**Tagline:** Your Health Comes First!  
**Location:** Raj Complex, Kanke Road, Ranchi, Jharkhand, India  
**Contact:** +91 8210540780 | healthyhomehealthcare24@gmail.com  
**Official UPI ID:** `8210540780@ybl`

## Implemented Phase 1 Features

### 1. Three Role-Based Portals (Single App)
- **Patient / Customer Portal:**
  - Google Sign-In + complete patient profile registration (Full Name, Age, Gender, Mobile, Alternate Mobile, Email, Address, State, District, City, PIN Code, Emergency Contact, English/Hindi language).
  - Manage multiple **Family Member** profiles (add, edit, delete).
  - Browse all 8 healthcare services and submit new service bookings with unique Booking IDs (`HHH-YYYYMMDD-XXXX`).
  - Track real-time booking statuses (`Pending Approval`, `Approved`, `Nurse Assigned`, `In Progress`, `Completed`, `Rejected`, `Cancelled`).
  - **Direct UPI Payment Flow:** Opens installed UPI apps (Google Pay, PhonePe, Paytm, BHIM) using `upi://pay?pa=8210540780@ybl&pn=Healthy%20Home%20Healthcare&tn=Healthcare%20Service%20Payment&am=AMOUNT&cu=INR`, supports one-tap Copy UPI ID, manual fallback instructions, UTR/Transaction ID submission, Payment Date, and Payment Screenshot upload via zero-permission Android Photo Picker.
  - Payment history & resubmission if rejected, notifications, in-app support chat (with Admin & assigned Nurse), one-tap Call/Email support, and About Us.
- **Nurse / Caregiver Portal:**
  - Personal, professional, and document upload registration (Profile Photo, Government ID, Qualification Certificate, Experience Certificate, Nursing Registration Certificate).
  - New registrations start as `PENDING_VERIFICATION` until verified and activated by Admin.
  - Clear verification status banners (`Pending Verification`, `Verified & Active`, `Rejected` with remarks & resubmit).
  - View assigned bookings (strictly scoped to own assigned cases), service history, and chat with assigned patients or Admin.
- **Admin Dashboard (No Self-Registration Allowed):**
  - Authorized Admins (`siddhubidh1@gmail.com`, `healthyhomehealthcare24@gmail.com`, or records in `admins/{uid}`) get automatic Admin access plus a top workspace switcher to inspect Admin, Patient, and Nurse views.
  - Overview summary cards (Patients, Nurses, Pending Nurse Approvals, Total & Pending Bookings, Pending UPI Verifications, Verified Collections).
  - Approve/reject bookings with custom final amount, assign verified active nurses, update booking status (`In Progress`, `Completed`, `Cancelled`).
  - Manual UPI Payment Verification screen: view UTR, payment date, and payment screenshot preview, then **Verify Payment (PAID)** or **Reject Payment** with reason.
  - Caregiver verification & activation/deactivation, user management, service catalog editor (manage names, Hindi labels, descriptions, prices, availability), company settings editor, and support inbox.

### 2. Bilingual Support
- Instant **English & Hindi (हिंदी)** language switching saved via Jetpack DataStore and synced to user profile.

### 3. Firebase Setup Notes
- **Provisioned automatically:** Firebase Project, Cloud Firestore (`ai-studio-android-healthyh-5a0b2192-5dfb-457d-b4ea-4e653efc2e0a`), Firebase Authentication (Google Sign-In), and deployed zero-trust `firestore.rules`.
- **Optional Firebase Console upgrades (for full production scale):**
  1. **Firebase Storage:** Enable Storage in Firebase Console and deploy `storage.rules` for full-resolution document/payment screenshot hosting (until enabled, the app uses a compact inline JPEG fallback automatically so uploads still work in Phase 1).
  2. **Firebase Cloud Messaging (FCM):** Enable Cloud Messaging in Firebase Console if you add push delivery via Cloud Functions later (in-app real-time Firestore notifications already work out of the box).
  3. **Email/Password Auth (Optional):** Google Sign-In is enabled and wired via Jetpack Credential Manager. If you want traditional Email/Password login in addition to Google Sign-In, enable the Email/Password provider in Firebase Console -> Authentication -> Sign-in method.
