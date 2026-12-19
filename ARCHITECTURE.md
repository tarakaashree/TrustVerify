# TrustVerify — Privacy-First Agentic Document Verification

**TrustVerify** is a production-grade, privacy-first document analysis and identity verification system engineered for Android (Kotlin + Jetpack Compose) with PostgreSQL / Supabase backend readiness and constrained Gemini Flash orchestration.

---

## 1. System Architecture Overview

```
                                      ┌────────────────────────────────────────────────┐
                                      │              TrustVerify Mobile App            │
                                      │         (Kotlin / Jetpack Compose)             │
                                      └───────────────────────┬────────────────────────┘
                                                              │
                                       Upload / Sample / Camera Capture
                                                              │
                                                              ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│                                           REAL VERIFICATION PIPELINE                                                 │
├──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┤
│ 1. File Validation     : Validates size (<10MB), magic bytes (JPEG/PNG/WEBP/PDF), header dimensions                 │
│ 2. CV Quality Check    : Real pixel analysis: discrete Laplacian gradient variance (blur), specular glare ratio,   │
│                          luminance exposure, and boundary cropping detection.                                        │
│ 3. Classification      : Aspect ratio ISO/IEC 7810 ID-1 standard (~1.586:1) + header typography matching.           │
│ 4. OCR Extraction      : Extracts Name, Doc Number, DOB, Expiry Date with field confidence; PII values masked.       │
│ 5. Layout Analysis     : Quadrant variance inspection of photo box, header band, and MRZ/barcode zone.              │
│ 6. Tamper Forensics    : Error Level Analysis (ELA) high-frequency residual disparity & edge halo boundary checks. │
│ 7. Biometrics/Liveness : Optional facial geometry proportion extraction, skin tone histogram & liveness challenge.  │
│ 8. Field Consistency   : Fuzzy cross-verification of user claims against extracted document metadata.               │
│ 9. Risk Engine         : DETERMINISTIC RULE ENGINE — Mathematical thresholds for 4 immutable outcomes:               │
│                          • VERIFIED (Trust Score ≥ 75, Low Risk, zero tamper, active expiry)                        │
│                          • STEP_UP_VERIFICATION (Blurry, glare, clipped borders — recapture requested)               │
│                          • NEEDS_REVIEW (Unknown document type or ambiguous layout — never assumed fraudulent)       │
│                          • REJECTED (Severe tamper, photo splicing, expired ID, or identity mismatch)                │
│ 10. Agentic AI Layer   : Constrained Gemini Flash (gemini-3.5-flash) explains evidence without overriding decisions│
└──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
                                                              │
                                            Local Room Vault + Supabase
                                                              ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│                                          PRIVACY & DATA PERSISTENCE                                                  │
├──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┤
│ • Registered Users     : SHA-256 hashed passwords, persistent sessions, verification history log.                   │
│ • Guest Users          : Autonomous 7-day retention expiry; automatic shredding job purges records and files.       │
│ • Secure Shredder      : Overwrites file content with random cryptographic bytes before OS unlinking.               │
│ • Supabase Schema      : Complete SQL DDL with Row Level Security (RLS) policies and pg_cron guest cleanup job.      │
│ • Government APIs      : Transparently reported as NOT CHECKED (Independent document forensics only).               │
└──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Core Modules & Implementation Details

### A. Real Computer Vision (Pixel-Level Algorithms)
1. **Blur Detection (Modified Laplacian Variance)**:
   Computes the discrete Laplacian operator $\Delta = |4 \cdot I(x,y) - I(x+1,y) - I(x-1,y) - I(x,y+1) - I(x,y-1)|$ on grayscale luminance pixels. Blurry captures exhibit minimal gradient variance ($< 15.0$), while crisp text yields variance $> 45.0$.
2. **Specular Glare Analysis**:
   Measures saturated specular reflection clusters ($Y > 240$ with chromatic delta $< 20$). Flags captures when reflection covers $> 4.5\%$ of document area.
3. **Framing & Boundary Cropping**:
   Samples the perimeter outer margins ($2\%$ margin border) to detect high contrast edges bleeding outside the frame.

### B. Image Forensics & Tamper Indicators
1. **Error Level Analysis (ELA) Simulation**:
   Calculates high-frequency noise variance in the portrait photo quadrant vs. the surrounding background substrate. A spliced photo or inserted digit exhibits significant compression artifact disparity.
2. **Edge Boundary Halos**:
   Measures luminance gradient jumps across the bounding perimeter of the photo box to identify sharp paste lines lacking physical guilloche substrate bleed.

### C. Deterministic Risk Engine Decision Matrix
The risk engine enforces **strict non-override invariants**:
* **High Trust Score Invariant**: A high score (e.g. 95) can **never** override a mandatory failure (such as an expired ID or photo splicing). In such cases, the outcome is forced to `REJECTED` and the score is clamped to $\le 35$.
* **Unknown Document Policy**: Documents with unindexed formats are routed to `NEEDS_REVIEW` rather than `REJECTED`, ensuring genuine foreign or novel credentials are not unfairly declared fraudulent.
* **Technical Quality vs Fraud Separation**: Blurry or dark captures route to `STEP_UP_VERIFICATION` for recapture rather than outright rejection.

### D. Constrained Agentic AI (Gemini Flash)
* Endpoint: `models/gemini-3.5-flash:generateContent` using `BuildConfig.GEMINI_API_KEY`.
* Guardrail Rules:
  1. Gemini acts as an **explanation layer only**; it cannot alter the risk engine verdict.
  2. Gemini receives minimized, masked structured signals (`A***n`, `F***432`, scores, indicators) and never receives raw PII.
  3. If offline or if API key is not supplied, the app gracefully falls back to deterministic rule-based explanations.

---

## 3. Privacy & 7-Day Guest Data Lifecycle

Guest sessions are governed by a strict lifecycle:
1. `GuestSessionEntity` is created with `expiresAt = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000)`.
2. On every app launch, `GuestLifecycleManager.purgeExpiredGuestSessions()` queries for expired sessions.
3. Any document associated with an expired guest is passed to `DocumentStorageManager.shredFile()`, which overwrites the file bytes with cryptographically random noise before deleting the file from disk.
4. Database records in `documents`, `verification_signals`, and `verification_sessions` are removed, leaving only an anonymized audit counter in `cleanup_jobs`.
5. Users can also trigger an immediate manual wipe via **"Purge & Shred My Session Data Now"** in the Settings screen.

---

## 4. Supabase Backend Integration

The project includes `/supabase/migrations/01_trustverify_schema.sql` providing:
* Tables: `profiles`, `guest_sessions`, `verification_sessions`, `documents`, `verification_signals`, `audit_events`, `cleanup_jobs`.
* Row Level Security (RLS): Enabled on all tables so users can only read/write their own records.
* Automated Scheduled Purge: PostgreSQL `pg_cron` function `purge_expired_guest_data()` for scheduled database-side cleanup.

---

## 5. Test Suite & Verification

The project includes comprehensive JVM unit tests in `TrustVerifyPipelineTest.kt`:
* Clean document $\rightarrow$ `VERIFIED` (score $\ge 75$)
* Blurry document $\rightarrow$ `STEP_UP_VERIFICATION` (medium risk)
* Unsupported document $\rightarrow$ `NEEDS_REVIEW` (not rejected)
* Spliced / tampered document $\rightarrow$ `REJECTED` (score clamped $\le 35$)
* Expired document $\rightarrow$ `REJECTED`
* OCR PII masking tests
* Guest 7-day retention timestamp calculations
