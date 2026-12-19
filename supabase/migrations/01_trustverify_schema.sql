-- ====================================================================
-- TrustVerify — Privacy-First Agentic Document Verification
-- Database Migration & Security Schema for PostgreSQL / Supabase
-- ====================================================================

-- 1. EXTENSIONS
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 2. USERS & PROFILES TABLE
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN', 'AUDITOR')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. GUEST SESSIONS TABLE (Strict 7-Day Retention Policy)
CREATE TABLE IF NOT EXISTS public.guest_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    device_fingerprint_hash TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '7 days'),
    is_expired BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_guest_expiry ON public.guest_sessions (expires_at) WHERE is_expired = FALSE;

-- 4. VERIFICATION SESSIONS TABLE
CREATE TABLE IF NOT EXISTS public.verification_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    guest_id UUID REFERENCES public.guest_sessions(id) ON DELETE CASCADE,
    document_type TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),
    result_status TEXT CHECK (result_status IN ('VERIFIED', 'STEP_UP_VERIFICATION', 'NEEDS_REVIEW', 'REJECTED')),
    trust_score INTEGER CHECK (trust_score BETWEEN 0 AND 100),
    risk_level TEXT CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    extracted_name_masked TEXT,
    extracted_doc_number_masked TEXT,
    extracted_dob TEXT,
    extracted_expiry TEXT,
    summary_reasons TEXT,
    gemini_explanation TEXT,
    official_issuer_checked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT check_actor CHECK (
        (user_id IS NOT NULL AND guest_id IS NULL) OR
        (user_id IS NULL AND guest_id IS NOT NULL)
    )
);

CREATE INDEX IF NOT EXISTS idx_session_user ON public.verification_sessions (user_id);
CREATE INDEX IF NOT EXISTS idx_session_guest ON public.verification_sessions (guest_id);

-- 5. DOCUMENTS TABLE (Encrypted Vault Storage References)
CREATE TABLE IF NOT EXISTS public.documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    session_id UUID NOT NULL REFERENCES public.verification_sessions(id) ON DELETE CASCADE,
    file_name TEXT NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    mime_type TEXT NOT NULL,
    storage_path TEXT NOT NULL,
    document_type TEXT NOT NULL,
    quality_score REAL,
    blur_score REAL,
    glare_score REAL,
    is_sample_document BOOLEAN NOT NULL DEFAULT FALSE,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. VERIFICATION SIGNALS TABLE
CREATE TABLE IF NOT EXISTS public.verification_signals (
    id BIGSERIAL PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES public.verification_sessions(id) ON DELETE CASCADE,
    signal_key TEXT NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('QUALITY', 'OCR', 'LAYOUT', 'TAMPER', 'BIOMETRICS', 'CONSISTENCY')),
    value TEXT NOT NULL,
    score REAL NOT NULL,
    confidence REAL NOT NULL,
    is_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. AUDIT EVENTS TABLE (Privacy-Preserving Audit Trail)
CREATE TABLE IF NOT EXISTS public.audit_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    session_id UUID REFERENCES public.verification_sessions(id) ON DELETE SET NULL,
    actor_id TEXT NOT NULL,
    actor_type TEXT NOT NULL CHECK (actor_type IN ('REGISTERED_USER', 'GUEST', 'SYSTEM_CLEANUP')),
    action TEXT NOT NULL,
    details TEXT,
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. CLEANUP JOBS AUDIT TABLE
CREATE TABLE IF NOT EXISTS public.cleanup_jobs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    executed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    guest_sessions_purged INTEGER NOT NULL DEFAULT 0,
    documents_deleted INTEGER NOT NULL DEFAULT 0,
    files_deleted INTEGER NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'SUCCESS'
);

-- ====================================================================
-- ROW LEVEL SECURITY (RLS) POLICIES
-- ====================================================================

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.guest_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.verification_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.verification_signals ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cleanup_jobs ENABLE ROW LEVEL SECURITY;

-- Profiles: Users can only read and update their own profile
CREATE POLICY "Users can view own profile"
    ON public.profiles FOR SELECT
    USING (auth.uid() = id);

CREATE POLICY "Users can update own profile"
    ON public.profiles FOR UPDATE
    USING (auth.uid() = id);

-- Verification Sessions: Users can view their own sessions
CREATE POLICY "Users can view own verification sessions"
    ON public.verification_sessions FOR SELECT
    USING (auth.uid() = user_id);

CREATE POLICY "Users can insert own verification sessions"
    ON public.verification_sessions FOR INSERT
    WITH CHECK (auth.uid() = user_id);

-- Documents: Users can only access documents linked to their own sessions
CREATE POLICY "Users can access own documents"
    ON public.documents FOR SELECT
    USING (
        session_id IN (
            SELECT id FROM public.verification_sessions WHERE user_id = auth.uid()
        )
    );

-- Audit Events: Users can view their own audit logs
CREATE POLICY "Users can view own audit logs"
    ON public.audit_events FOR SELECT
    USING (actor_id = auth.uid()::text);

-- ====================================================================
-- AUTOMATED 7-DAY GUEST RETENTION PURGE FUNCTION (pg_cron)
-- ====================================================================

CREATE OR REPLACE FUNCTION purge_expired_guest_data()
RETURNS void AS $$
DECLARE
    purged_guests_count INTEGER;
    deleted_docs_count INTEGER;
BEGIN
    -- 1. Identify expired guest documents
    WITH expired_guests AS (
        SELECT id FROM public.guest_sessions
        WHERE expires_at <= NOW() AND is_expired = FALSE
    ),
    deleted_docs AS (
        DELETE FROM public.documents
        WHERE session_id IN (
            SELECT id FROM public.verification_sessions
            WHERE guest_id IN (SELECT id FROM expired_guests)
        )
        RETURNING id
    ),
    deleted_sessions AS (
        DELETE FROM public.verification_sessions
        WHERE guest_id IN (SELECT id FROM expired_guests)
        RETURNING id
    )
    DELETE FROM public.guest_sessions
    WHERE id IN (SELECT id FROM expired_guests);

    GET DIAGNOSTICS purged_guests_count = ROW_COUNT;

    -- Record cleanup audit record
    INSERT INTO public.cleanup_jobs (
        executed_at, guest_sessions_purged, documents_deleted, files_deleted, status
    ) VALUES (
        NOW(), purged_guests_count, 0, 0, 'SUCCESS'
    );
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;
