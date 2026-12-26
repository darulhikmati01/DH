-- =============================================================================
-- DARUL HIKAM01 (دار الحكم) — Master v1.0 Complete Normalized PostgreSQL Schema & RLS
-- Additive Migration 0002 (Run AFTER 0001_darul_hikam01_schema_and_rls.sql)
-- Covers all 30 normalized entities, 8 primary roles, invoices, approved devices,
-- examinations, grading scales, guardians, and strict Supabase RLS policies.
-- =============================================================================

-- 1. Expand profile role constraint to all 8 official Master v1.0 roles
ALTER TABLE public.profiles DROP CONSTRAINT IF EXISTS profiles_role_check;
ALTER TABLE public.profiles
    ADD CONSTRAINT profiles_role_check
    CHECK (role IN (
        'SUPER_ADMIN',
        'ADMIN',
        'ACADEMIC_MANAGER',
        'TEACHER',
        'ACCOUNTANT',
        'REGISTRAR',
        'PARENT',
        'GUARDIAN',
        'STUDENT'
    ));

-- Add configurable registration number format (never invented; blank until Admin sets it)
ALTER TABLE public.school_config
    ADD COLUMN IF NOT EXISTS registration_number_format TEXT NOT NULL DEFAULT '';

-- 2. Normalized Roles & Permissions Catalog
CREATE TABLE IF NOT EXISTS public.user_roles (
    id BIGSERIAL PRIMARY KEY,
    role_key TEXT NOT NULL UNIQUE,
    display_name TEXT NOT NULL,
    hierarchy_rank INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO public.user_roles (role_key, display_name, hierarchy_rank) VALUES
    ('SUPER_ADMIN', 'Super Administrator (Owner)', 6),
    ('ADMIN', 'Administrator', 5),
    ('ACADEMIC_MANAGER', 'Academic Manager', 4),
    ('ACCOUNTANT', 'Accountant', 4),
    ('REGISTRAR', 'Registrar', 4),
    ('TEACHER', 'Teacher', 3),
    ('PARENT', 'Parent', 2),
    ('GUARDIAN', 'Guardian', 2),
    ('STUDENT', 'Student', 1)
ON CONFLICT (role_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.role_permissions (
    id BIGSERIAL PRIMARY KEY,
    role_key TEXT NOT NULL REFERENCES public.user_roles(role_key) ON DELETE CASCADE,
    permission_key TEXT NOT NULL,
    is_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (role_key, permission_key)
);

-- 3. Academic Sessions
CREATE TABLE IF NOT EXISTS public.academic_sessions (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    hijri_label TEXT NOT NULL DEFAULT '',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Guardians & Normalized Student-Guardian Links
CREATE TABLE IF NOT EXISTS public.guardians (
    id BIGSERIAL PRIMARY KEY,
    profile_id UUID UNIQUE REFERENCES public.profiles(id) ON DELETE SET NULL,
    full_name TEXT NOT NULL,
    phone TEXT NOT NULL,
    email TEXT NOT NULL DEFAULT '',
    address TEXT NOT NULL DEFAULT '',
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.student_guardians (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    guardian_id BIGINT NOT NULL REFERENCES public.guardians(id) ON DELETE CASCADE,
    relationship TEXT NOT NULL DEFAULT 'PARENT',
    is_primary BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, guardian_id)
);

-- 5. Teachers, Classes, Enrollments & Level Promotion History
CREATE TABLE IF NOT EXISTS public.teachers (
    id BIGSERIAL PRIMARY KEY,
    profile_id UUID UNIQUE REFERENCES public.profiles(id) ON DELETE SET NULL,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    full_name TEXT NOT NULL,
    email TEXT NOT NULL DEFAULT '',
    phone TEXT NOT NULL DEFAULT '',
    employment_date DATE,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'SUSPENDED', 'INACTIVE')),
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.classes (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    learning_level_id BIGINT REFERENCES public.quran_levels(id),
    teacher_id BIGINT REFERENCES public.teachers(id) ON DELETE SET NULL,
    academic_session_id BIGINT REFERENCES public.academic_sessions(id) ON DELETE SET NULL,
    name TEXT NOT NULL,
    capacity INT NOT NULL DEFAULT 25 CHECK (capacity > 0),
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.class_enrollments (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    class_id BIGINT NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    academic_session_id BIGINT REFERENCES public.academic_sessions(id) ON DELETE SET NULL,
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status TEXT NOT NULL DEFAULT 'ACTIVE',
    UNIQUE (student_id, class_id, academic_session_id)
);

CREATE TABLE IF NOT EXISTS public.student_level_history (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    previous_level_id BIGINT REFERENCES public.quran_levels(id),
    new_level_id BIGINT NOT NULL REFERENCES public.quran_levels(id),
    approved_by UUID NOT NULL REFERENCES public.profiles(id),
    remarks TEXT NOT NULL DEFAULT '',
    effective_date DATE NOT NULL DEFAULT CURRENT_DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 6. Subjects, Examinations, Configurable Grading Scales & Marks
CREATE TABLE IF NOT EXISTS public.subjects (
    id BIGSERIAL PRIMARY KEY,
    code TEXT NOT NULL,
    name TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Qur''an & Islamic Studies',
    class_id BIGINT REFERENCES public.classes(id) ON DELETE SET NULL,
    teacher_id BIGINT REFERENCES public.teachers(id) ON DELETE SET NULL,
    max_score INT NOT NULL DEFAULT 100 CHECK (max_score > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.grading_scales (
    id BIGSERIAL PRIMARY KEY,
    grade_letter TEXT NOT NULL,
    min_score INT NOT NULL CHECK (min_score BETWEEN 0 AND 100),
    max_score INT NOT NULL CHECK (max_score BETWEEN 0 AND 100 AND max_score >= min_score),
    remark TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.examinations (
    id BIGSERIAL PRIMARY KEY,
    title TEXT NOT NULL,
    exam_type TEXT NOT NULL DEFAULT 'Term Examination',
    academic_session_id BIGINT REFERENCES public.academic_sessions(id) ON DELETE SET NULL,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    exam_date DATE,
    is_published BOOLEAN NOT NULL DEFAULT FALSE,
    published_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.examination_marks (
    id BIGSERIAL PRIMARY KEY,
    examination_id BIGINT NOT NULL REFERENCES public.examinations(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL REFERENCES public.subjects(id) ON DELETE CASCADE,
    score NUMERIC(5,2) NOT NULL CHECK (score >= 0),
    grade_letter TEXT NOT NULL DEFAULT '',
    teacher_remark TEXT NOT NULL DEFAULT '',
    recorded_by UUID REFERENCES public.profiles(id),
    approved_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (examination_id, student_id, subject_id)
);

-- 7. Attendance Sessions (Weekend <= 12:30 Africa/Lagos enforced at DB level)
CREATE TABLE IF NOT EXISTS public.attendance_sessions (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    day_group TEXT NOT NULL CHECK (day_group IN ('MON_WED', 'THU_FRI', 'SAT_SUN')),
    session_slot TEXT NOT NULL,
    start_time_label TEXT NOT NULL,
    end_time TIME,
    is_morning_only BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (day_group <> 'SAT_SUN' OR end_time IS NULL OR end_time <= TIME '12:30:00')
);

-- 8. Fee Types, Student Fee Accounts & Monthly/Annual Invoices
CREATE TABLE IF NOT EXISTS public.fee_types (
    id BIGSERIAL PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    amount_ngn INT NOT NULL CHECK (amount_ngn >= 0),
    frequency TEXT NOT NULL,
    is_policy_approved BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO public.fee_types (code, name, amount_ngn, frequency, is_policy_approved) VALUES
    ('ADMISSION', 'Admission / Entry Fee', 5000, 'ONE_TIME', TRUE),
    ('MONTHLY', 'Monthly School Fee', 1000, 'MONTHLY', TRUE),
    ('WALIMA_SAUKA', 'Walima / Sauka Fee', 1000, 'BIANNUAL', TRUE),
    ('ANNUAL', 'Annual End-of-Year Fee', 1000, 'ANNUAL', TRUE),
    ('KHATMUL', 'Graduation / Khatmul Qur''an Fee (Under Review)', 50000, 'COMPLETION', FALSE)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS public.student_fee_accounts (
    student_id BIGINT PRIMARY KEY REFERENCES public.students(id) ON DELETE CASCADE,
    total_billed_ngn INT NOT NULL DEFAULT 0,
    total_paid_ngn INT NOT NULL DEFAULT 0,
    arrears_balance_ngn INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.invoices (
    id BIGSERIAL PRIMARY KEY,
    invoice_number TEXT NOT NULL UNIQUE,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    fee_type_code TEXT NOT NULL REFERENCES public.fee_types(code),
    fee_period_key TEXT NOT NULL,
    amount_due_ngn INT NOT NULL CHECK (amount_due_ngn > 0),
    amount_paid_ngn INT NOT NULL DEFAULT 0 CHECK (amount_paid_ngn >= 0),
    status TEXT NOT NULL DEFAULT 'UNPAID' CHECK (status IN ('UNPAID', 'PARTIAL', 'PAID', 'VOIDED')),
    due_date DATE NOT NULL,
    issued_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, fee_type_code, fee_period_key)
);

-- 9. School Calendar Events, Approved Devices & Persistent Application Settings
CREATE TABLE IF NOT EXISTS public.school_events (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT REFERENCES public.branches(id) ON DELETE SET NULL,
    title TEXT NOT NULL,
    event_type TEXT NOT NULL,
    gregorian_date DATE NOT NULL,
    hijri_display TEXT NOT NULL DEFAULT '',
    duration_days INT NOT NULL DEFAULT 1,
    description TEXT NOT NULL DEFAULT '',
    created_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.approved_devices (
    device_id TEXT PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    device_name TEXT NOT NULL,
    is_approved BOOLEAN NOT NULL DEFAULT FALSE,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by UUID REFERENCES public.profiles(id),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.application_settings (
    setting_key TEXT PRIMARY KEY,
    setting_value JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_by UUID REFERENCES public.profiles(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 10. Indexes for Performance
CREATE INDEX IF NOT EXISTS idx_invoices_student_status ON public.invoices(student_id, status);
CREATE INDEX IF NOT EXISTS idx_exam_marks_student ON public.examination_marks(student_id, examination_id);
CREATE INDEX IF NOT EXISTS idx_approved_devices_profile ON public.approved_devices(profile_id, is_approved);
CREATE INDEX IF NOT EXISTS idx_school_events_date ON public.school_events(gregorian_date);
CREATE INDEX IF NOT EXISTS idx_student_guardians_guardian ON public.student_guardians(guardian_id);

-- 11. Enable Row Level Security (RLS) on ALL newly created tables
ALTER TABLE public.user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.academic_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.guardians ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_guardians ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.teachers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.classes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.class_enrollments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_level_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.subjects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.grading_scales ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.examinations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.examination_marks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.fee_types ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_fee_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invoices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.school_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.approved_devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.application_settings ENABLE ROW LEVEL SECURITY;

-- Helper predicates for specialized staff roles
CREATE OR REPLACE FUNCTION public.is_finance_staff()
RETURNS BOOLEAN LANGUAGE sql STABLE SECURITY DEFINER AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles
        WHERE id = auth.uid() AND role IN ('SUPER_ADMIN', 'ADMIN', 'ACCOUNTANT') AND is_active = TRUE
    );
$$;

CREATE OR REPLACE FUNCTION public.is_academic_staff()
RETURNS BOOLEAN LANGUAGE sql STABLE SECURITY DEFINER AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles
        WHERE id = auth.uid() AND role IN ('SUPER_ADMIN', 'ADMIN', 'ACADEMIC_MANAGER', 'TEACHER') AND is_active = TRUE
    );
$$;

CREATE OR REPLACE FUNCTION public.is_registrar_or_admin()
RETURNS BOOLEAN LANGUAGE sql STABLE SECURITY DEFINER AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles
        WHERE id = auth.uid() AND role IN ('SUPER_ADMIN', 'ADMIN', 'REGISTRAR') AND is_active = TRUE
    );
$$;

-- RLS Policies for Finance (Invoices & Fee Accounts): Finance staff full access; Parents/Students read own only
DROP POLICY IF EXISTS "invoices_select_scoped" ON public.invoices;
CREATE POLICY "invoices_select_scoped" ON public.invoices
    FOR SELECT TO authenticated
    USING (
        public.is_finance_staff()
        OR EXISTS (SELECT 1 FROM public.students s WHERE s.id = student_id AND s.user_id = auth.uid())
        OR EXISTS (SELECT 1 FROM public.parent_student_links p WHERE p.student_id = invoices.student_id AND p.parent_user_id = auth.uid() AND p.is_verified = TRUE)
    );

DROP POLICY IF EXISTS "invoices_write_finance" ON public.invoices;
CREATE POLICY "invoices_write_finance" ON public.invoices
    FOR ALL TO authenticated
    USING (public.is_finance_staff())
    WITH CHECK (public.is_finance_staff());

DROP POLICY IF EXISTS "fee_accounts_select_scoped" ON public.student_fee_accounts;
CREATE POLICY "fee_accounts_select_scoped" ON public.student_fee_accounts
    FOR SELECT TO authenticated
    USING (
        public.is_finance_staff()
        OR EXISTS (SELECT 1 FROM public.students s WHERE s.id = student_id AND s.user_id = auth.uid())
        OR EXISTS (SELECT 1 FROM public.parent_student_links p WHERE p.student_id = student_fee_accounts.student_id AND p.parent_user_id = auth.uid() AND p.is_verified = TRUE)
    );

-- RLS Policies for Examination Marks: Academic staff write; Parents/Students see published results for linked children/self
DROP POLICY IF EXISTS "exam_marks_select_scoped" ON public.examination_marks;
CREATE POLICY "exam_marks_select_scoped" ON public.examination_marks
    FOR SELECT TO authenticated
    USING (
        public.is_academic_staff()
        OR (
            EXISTS (SELECT 1 FROM public.examinations e WHERE e.id = examination_id AND e.is_published = TRUE)
            AND (
                EXISTS (SELECT 1 FROM public.students s WHERE s.id = student_id AND s.user_id = auth.uid())
                OR EXISTS (SELECT 1 FROM public.parent_student_links p WHERE p.student_id = examination_marks.student_id AND p.parent_user_id = auth.uid() AND p.is_verified = TRUE)
            )
        )
    );

DROP POLICY IF EXISTS "exam_marks_write_academic" ON public.examination_marks;
CREATE POLICY "exam_marks_write_academic" ON public.examination_marks
    FOR ALL TO authenticated
    USING (public.is_academic_staff())
    WITH CHECK (public.is_academic_staff());

-- RLS Policies for Approved Devices: Admins govern all; users see own device only
DROP POLICY IF EXISTS "approved_devices_select_self_or_admin" ON public.approved_devices;
CREATE POLICY "approved_devices_select_self_or_admin" ON public.approved_devices
    FOR SELECT TO authenticated
    USING (profile_id = auth.uid() OR public.is_admin());

DROP POLICY IF EXISTS "approved_devices_manage_admin" ON public.approved_devices;
CREATE POLICY "approved_devices_manage_admin" ON public.approved_devices
    FOR ALL TO authenticated
    USING (public.is_admin())
    WITH CHECK (public.is_admin());

-- RLS Policies for Reference/School-Wide Read Tables (Admin-writable only)
DROP POLICY IF EXISTS "school_events_read_auth" ON public.school_events;
CREATE POLICY "school_events_read_auth" ON public.school_events FOR SELECT TO authenticated USING (TRUE);
DROP POLICY IF EXISTS "school_events_write_admin" ON public.school_events;
CREATE POLICY "school_events_write_admin" ON public.school_events FOR ALL TO authenticated USING (public.is_admin()) WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "fee_types_read_auth" ON public.fee_types;
CREATE POLICY "fee_types_read_auth" ON public.fee_types FOR SELECT TO authenticated USING (TRUE);
DROP POLICY IF EXISTS "fee_types_write_admin" ON public.fee_types;
CREATE POLICY "fee_types_write_admin" ON public.fee_types FOR ALL TO authenticated USING (public.is_admin()) WITH CHECK (public.is_admin());

DROP POLICY IF EXISTS "settings_admin_only" ON public.application_settings;
CREATE POLICY "settings_admin_only" ON public.application_settings FOR ALL TO authenticated USING (public.is_admin()) WITH CHECK (public.is_admin());
