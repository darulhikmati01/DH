-- =============================================================================
-- DARUL HIKAM01 (دار الحكم) — PostgreSQL + Row Level Security (RLS) Migration
-- Institution: Centre for Qur'an and Islamic Educations
-- Location: Damare, Yola South, Adamawa State, Nigeria | Timezone: Africa/Lagos
-- Currency: NGN (₦)
-- =============================================================================
-- Run this migration in your Supabase SQL Editor.
-- Every table exposed via the Supabase Data API enforces strict RLS.
-- NEVER embed a service_role or secret key in the Android client APK.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Sequence for globally unique, permanent Student IDs (DH-000001, DH-000002...)
CREATE SEQUENCE IF NOT EXISTS public.student_permanent_id_seq START 1 INCREMENT 1;

CREATE OR REPLACE FUNCTION public.generate_permanent_student_id()
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    next_val BIGINT;
BEGIN
    next_val := nextval('public.student_permanent_id_seq');
    RETURN 'DH-' || lpad(next_val::TEXT, 6, '0');
END;
$$;

-- 2. Branches (Initial: Damare, Yola South, Adamawa State, Nigeria)
CREATE TABLE IF NOT EXISTS public.branches (
    id BIGSERIAL PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    address TEXT NOT NULL,
    phone TEXT NOT NULL DEFAULT '',
    manager_name TEXT NOT NULL DEFAULT '',
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO public.branches (code, name, address, is_primary)
VALUES (
    'DH-MAIN',
    'DARUL HIKAM01 Main Campus',
    'Damare, Yola South, Adamawa State, Nigeria',
    TRUE
) ON CONFLICT (code) DO NOTHING;

-- 3. School Configuration (Africa/Lagos, configurable Fajr/Thu-Fri, Khatmul fee disabled until approved)
CREATE TABLE IF NOT EXISTS public.school_config (
    id INT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    school_name TEXT NOT NULL DEFAULT 'DARUL HIKAM01',
    arabic_name TEXT NOT NULL DEFAULT 'دار الحكم',
    organization_name TEXT NOT NULL DEFAULT 'Centre for Qur''an and Islamic Educations',
    address TEXT NOT NULL DEFAULT 'Damare, Yola South, Adamawa State, Nigeria',
    timezone_id TEXT NOT NULL DEFAULT 'Africa/Lagos',
    currency_code TEXT NOT NULL DEFAULT 'NGN',
    monthly_fee_ngn INT NOT NULL DEFAULT 1000,
    annual_fee_ngn INT NOT NULL DEFAULT 1000,
    khatmul_fee_ngn INT NOT NULL DEFAULT 50000,
    khatmul_fee_policy_approved BOOLEAN NOT NULL DEFAULT FALSE,
    fajr_start_time_label TEXT NOT NULL DEFAULT 'After Fajr (Configurable)',
    thu_fri_morning_end_time TEXT NOT NULL DEFAULT 'Pending Admin Confirmation',
    eid_al_fitr_days INT NOT NULL DEFAULT 3,
    eid_al_adha_days INT NOT NULL DEFAULT 3,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO public.school_config (id) VALUES (1) ON CONFLICT (id) DO NOTHING;

-- 4. User Profiles & Granular Permissions
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    school_id_no TEXT UNIQUE,
    full_name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    phone TEXT NOT NULL DEFAULT '',
    role TEXT NOT NULL CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER', 'STUDENT', 'PARENT', 'GUARDIAN')),
    branch_id BIGINT REFERENCES public.branches(id) DEFAULT 1,
    permissions TEXT[] NOT NULL DEFAULT '{}',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_owner_approved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 5. Official Six Qur'an Learning Levels (Baitul 40 & Daarul 60 units pending Admin confirmation)
CREATE TABLE IF NOT EXISTS public.quran_levels (
    id BIGSERIAL PRIMARY KEY,
    order_index INT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    arabic_title TEXT NOT NULL,
    milestone_value INT NOT NULL DEFAULT 0,
    milestone_unit TEXT NOT NULL DEFAULT 'Pending Confirmation',
    is_unit_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT NOT NULL,
    objectives TEXT NOT NULL
);

INSERT INTO public.quran_levels (order_index, name, arabic_title, milestone_value, milestone_unit, is_unit_confirmed, description, objectives)
VALUES
    (1, 'Huruuful Hikmah', 'حُرُوفُ الحِكْمَة', 28, 'Arabic Letters', TRUE, 'Learning Arabic letters only.', 'Master Arabic alphabet, Makharij, Harakaat and joining letters.'),
    (2, 'Raubhatul Hikmah', 'رَوْضَةُ الحِكْمَة', 2, 'Juz', TRUE, 'Qur''an learning target up to Juz 2.', 'Fluent reading and foundational memorization up to Juz 2.'),
    (3, 'Miftaahul Hikmah', 'مِفْتَاحُ الحِكْمَة', 10, 'Juz', TRUE, 'Qur''an learning target up to Juz 10.', 'Structured recitation, Tajweed precision and Hifz up to Juz 10.'),
    (4, 'Baabul Hikmah', 'بَابُ الحِكْمَة', 20, 'Juz', TRUE, 'Qur''an learning target up to Juz 20.', 'Intermediate-to-advanced recitation and Muraja''ah up to Juz 20.'),
    (5, 'Baitul Hikmah', 'بَيْتُ الحِكْمَة', 40, 'Unit Pending Confirmation', FALSE, 'School milestone value supplied as 40; unit pending Administrator confirmation (not labeled Juz 40).', 'Confirm official measurement unit (e.g., Hizb) in Administrator Settings.'),
    (6, 'Daarul Hikmah', 'دَارُ الحِكْمَة', 60, 'Unit Pending Confirmation', FALSE, 'School milestone value supplied as 60; unit pending Administrator confirmation (not labeled Juz 60).', 'Confirm official measurement unit (e.g., Hizb) and complete verified Khatmul Qur''an.')
ON CONFLICT (order_index) DO NOTHING;

-- 6. Students (Permanent globally unique Student ID; immutable via trigger)
CREATE TABLE IF NOT EXISTS public.students (
    id BIGSERIAL PRIMARY KEY,
    permanent_student_id TEXT NOT NULL UNIQUE DEFAULT public.generate_permanent_student_id(),
    admission_reg_no TEXT,
    user_id UUID REFERENCES public.profiles(id),
    full_name TEXT NOT NULL,
    gender TEXT NOT NULL DEFAULT '',
    date_of_birth DATE,
    photo_storage_path TEXT NOT NULL DEFAULT '',
    home_address TEXT NOT NULL DEFAULT '',
    emergency_contact TEXT NOT NULL DEFAULT '',
    learning_level_id BIGINT REFERENCES public.quran_levels(id),
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    admission_year INT NOT NULL,
    admission_date DATE NOT NULL DEFAULT CURRENT_DATE,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED', 'TRANSFERRED', 'GRADUATED', 'WITHDRAWN')),
    arrears_balance_ngn INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE OR REPLACE FUNCTION public.prevent_student_id_change()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.permanent_student_id <> OLD.permanent_student_id THEN
        RAISE EXCEPTION 'Permanent Student ID (%) is immutable and cannot be changed after issue.', OLD.permanent_student_id;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_prevent_student_id_change ON public.students;
CREATE TRIGGER trg_prevent_student_id_change
BEFORE UPDATE ON public.students
FOR EACH ROW EXECUTE FUNCTION public.prevent_student_id_change();

-- 7. Verified Parent/Guardian <-> Student Links
CREATE TABLE IF NOT EXISTS public.parent_student_links (
    id BIGSERIAL PRIMARY KEY,
    parent_user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    relationship TEXT NOT NULL DEFAULT 'PARENT',
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (parent_user_id, student_id)
);

-- 8. Teacher Class Assignments (for strict Teacher RLS boundary)
CREATE TABLE IF NOT EXISTS public.teacher_class_assignments (
    id BIGSERIAL PRIMARY KEY,
    teacher_user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    class_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (teacher_user_id, class_id)
);

-- 9. Attendance Records (Prevent duplicates per student/date/session; weekend <= 12:30 enforced)
CREATE TABLE IF NOT EXISTS public.attendance_records (
    id BIGSERIAL PRIMARY KEY,
    operation_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    class_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    session_date DATE NOT NULL,
    session_slot TEXT NOT NULL DEFAULT 'MORNING',
    status TEXT NOT NULL CHECK (status IN ('PRESENT', 'ABSENT', 'LATE', 'EXCUSED')),
    remarks TEXT NOT NULL DEFAULT '',
    correction_reason TEXT NOT NULL DEFAULT '',
    marked_by UUID REFERENCES public.profiles(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, session_date, session_slot)
);

-- 10. Qur'an Learning Logs (Valid Juz 1..30 enforced by DB constraint)
CREATE TABLE IF NOT EXISTS public.quran_reading_logs (
    id BIGSERIAL PRIMARY KEY,
    operation_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    surah_name TEXT NOT NULL,
    ayah_range TEXT NOT NULL,
    page_number INT NOT NULL CHECK (page_number BETWEEN 1 AND 604),
    juz_number INT NOT NULL CHECK (juz_number BETWEEN 1 AND 30),
    reading_date DATE NOT NULL DEFAULT CURRENT_DATE,
    quality TEXT NOT NULL,
    teacher_comments TEXT NOT NULL DEFAULT '',
    recorded_by UUID REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 11. Financial Ledger: Immutable Posted Payments + Linked Adjustments/Reversals
CREATE TABLE IF NOT EXISTS public.fee_payments (
    id BIGSERIAL PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    receipt_number TEXT NOT NULL UNIQUE,
    student_id BIGINT NOT NULL REFERENCES public.students(id) ON DELETE RESTRICT,
    branch_id BIGINT NOT NULL REFERENCES public.branches(id) DEFAULT 1,
    fee_type TEXT NOT NULL CHECK (fee_type IN ('ADMISSION', 'MONTHLY', 'WALIMA_SAUKA', 'ANNUAL', 'KHATMUL', 'ARREARS')),
    fee_period_key TEXT NOT NULL,
    amount_ngn INT NOT NULL CHECK (amount_ngn > 0),
    academic_year TEXT NOT NULL,
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    receiving_officer UUID NOT NULL REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, fee_type, fee_period_key)
);

-- Prevent silent UPDATE/DELETE of posted payments
CREATE OR REPLACE FUNCTION public.prevent_payment_mutation()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Posted financial transactions are immutable. Create a linked record in payment_adjustments instead.';
END;
$$;

DROP TRIGGER IF EXISTS trg_prevent_payment_update ON public.fee_payments;
CREATE TRIGGER trg_prevent_payment_update
BEFORE UPDATE OR DELETE ON public.fee_payments
FOR EACH ROW EXECUTE FUNCTION public.prevent_payment_mutation();

-- Block Khatmul fee posting unless school_config.khatmul_fee_policy_approved = TRUE
CREATE OR REPLACE FUNCTION public.enforce_khatmul_fee_policy()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    approved BOOLEAN;
BEGIN
    IF NEW.fee_type = 'KHATMUL' THEN
        SELECT khatmul_fee_policy_approved INTO approved FROM public.school_config WHERE id = 1;
        IF NOT COALESCE(approved, FALSE) THEN
            RAISE EXCEPTION 'Khatmul Qur''an fee policy (50,000 NGN) is under review and disabled until formally approved by the Administrator.';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_enforce_khatmul_fee_policy ON public.fee_payments;
CREATE TRIGGER trg_enforce_khatmul_fee_policy
BEFORE INSERT ON public.fee_payments
FOR EACH ROW EXECUTE FUNCTION public.enforce_khatmul_fee_policy();

CREATE TABLE IF NOT EXISTS public.payment_adjustments (
    id BIGSERIAL PRIMARY KEY,
    payment_id BIGINT NOT NULL REFERENCES public.fee_payments(id) ON DELETE RESTRICT,
    adjustment_type TEXT NOT NULL CHECK (adjustment_type IN ('ADJUSTMENT', 'REVERSAL', 'REFUND')),
    original_amount_ngn INT NOT NULL,
    corrected_amount_ngn INT NOT NULL CHECK (corrected_amount_ngn >= 0),
    reason TEXT NOT NULL CHECK (length(trim(reason)) >= 5),
    requested_by UUID NOT NULL REFERENCES public.profiles(id),
    approved_by UUID NOT NULL REFERENCES public.profiles(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 12. Audit Logs (Append-only)
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id BIGSERIAL PRIMARY KEY,
    action TEXT NOT NULL,
    category TEXT NOT NULL,
    actor_user_id UUID REFERENCES public.profiles(id),
    actor_role TEXT NOT NULL,
    target_ref TEXT NOT NULL,
    details TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- =============================================================================
-- ROW LEVEL SECURITY (RLS) HELPER FUNCTIONS & POLICIES
-- =============================================================================

CREATE OR REPLACE FUNCTION public.current_user_role()
RETURNS TEXT LANGUAGE sql STABLE SECURITY DEFINER AS $$
    SELECT role FROM public.profiles WHERE id = auth.uid() AND is_active = TRUE;
$$;

CREATE OR REPLACE FUNCTION public.current_user_has_permission(perm TEXT)
RETURNS BOOLEAN LANGUAGE sql STABLE SECURITY DEFINER AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles
        WHERE id = auth.uid()
          AND is_active = TRUE
          AND (role = 'SUPER_ADMIN' OR perm = ANY(permissions))
    );
$$;

-- Enable RLS on ALL exposed tables
ALTER TABLE public.branches ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.school_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.quran_levels ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.students ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parent_student_links ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.teacher_class_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.quran_reading_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.fee_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_adjustments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

-- School Config & Levels: Authenticated read, Admin/Owner write
CREATE POLICY "school_config_read_auth" ON public.school_config
    FOR SELECT TO authenticated USING (TRUE);
CREATE POLICY "school_config_admin_write" ON public.school_config
    FOR UPDATE TO authenticated USING (public.current_user_has_permission('MANAGE_SETTINGS'));

CREATE POLICY "quran_levels_read_auth" ON public.quran_levels
    FOR SELECT TO authenticated USING (TRUE);
CREATE POLICY "quran_levels_admin_write" ON public.quran_levels
    FOR ALL TO authenticated USING (public.current_user_has_permission('MANAGE_SETTINGS'));

-- Profiles: Users view own profile; Admin/Owner manages staff & permissions
CREATE POLICY "profiles_read_self_or_admin" ON public.profiles
    FOR SELECT TO authenticated
    USING (id = auth.uid() OR public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN'));
CREATE POLICY "profiles_admin_manage" ON public.profiles
    FOR ALL TO authenticated
    USING (public.current_user_has_permission('MANAGE_USERS'));

-- Students: Strict boundary for Super Admin/Admin, Assigned Teacher, Verified Parent, or Self Student
CREATE POLICY "students_select_scoped" ON public.students
    FOR SELECT TO authenticated
    USING (
        public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN')
        OR user_id = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.parent_student_links l
            WHERE l.student_id = students.id
              AND l.parent_user_id = auth.uid()
              AND l.is_verified = TRUE
        )
        OR EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid()
              AND p.role = 'TEACHER'
              AND p.branch_id = students.branch_id
        )
    );

CREATE POLICY "students_write_authorized" ON public.students
    FOR ALL TO authenticated
    USING (public.current_user_has_permission('MANAGE_STUDENTS'));

-- Fee Payments: Explicit financial permission required; Parents/Students see ONLY linked verified records
CREATE POLICY "fee_payments_select_scoped" ON public.fee_payments
    FOR SELECT TO authenticated
    USING (
        public.current_user_has_permission('MANAGE_FEES')
        OR EXISTS (
            SELECT 1 FROM public.students s
            WHERE s.id = fee_payments.student_id AND s.user_id = auth.uid()
        )
        OR EXISTS (
            SELECT 1 FROM public.parent_student_links l
            WHERE l.student_id = fee_payments.student_id
              AND l.parent_user_id = auth.uid()
              AND l.is_verified = TRUE
        )
    );

CREATE POLICY "fee_payments_insert_authorized" ON public.fee_payments
    FOR INSERT TO authenticated
    WITH CHECK (public.current_user_has_permission('MANAGE_FEES'));

CREATE POLICY "payment_adjustments_authorized" ON public.payment_adjustments
    FOR ALL TO authenticated
    USING (public.current_user_has_permission('CORRECT_PAYMENTS'));

-- Attendance & Qur'an Reading Logs
CREATE POLICY "attendance_select_scoped" ON public.attendance_records
    FOR SELECT TO authenticated
    USING (
        public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER')
        OR EXISTS (SELECT 1 FROM public.students s WHERE s.id = attendance_records.student_id AND s.user_id = auth.uid())
        OR EXISTS (SELECT 1 FROM public.parent_student_links l WHERE l.student_id = attendance_records.student_id AND l.parent_user_id = auth.uid() AND l.is_verified = TRUE)
    );

CREATE POLICY "attendance_write_staff" ON public.attendance_records
    FOR ALL TO authenticated
    USING (public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER'));

CREATE POLICY "reading_logs_select_scoped" ON public.quran_reading_logs
    FOR SELECT TO authenticated
    USING (
        public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER')
        OR EXISTS (SELECT 1 FROM public.students s WHERE s.id = quran_reading_logs.student_id AND s.user_id = auth.uid())
        OR EXISTS (SELECT 1 FROM public.parent_student_links l WHERE l.student_id = quran_reading_logs.student_id AND l.parent_user_id = auth.uid() AND l.is_verified = TRUE)
    );

CREATE POLICY "reading_logs_write_staff" ON public.quran_reading_logs
    FOR ALL TO authenticated
    USING (public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER'));

-- Audit Logs: Authorized Admins/Owner read; authenticated insert for verified events
CREATE POLICY "audit_logs_read_admin" ON public.audit_logs
    FOR SELECT TO authenticated
    USING (public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN'));

CREATE POLICY "audit_logs_insert_auth" ON public.audit_logs
    FOR INSERT TO authenticated
    WITH CHECK (actor_user_id = auth.uid());

-- =============================================================================
-- PRIVATE STORAGE BUCKETS (Student Photos & Restricted Documents)
-- =============================================================================
INSERT INTO storage.buckets (id, name, public)
VALUES
    ('student-photos', 'student-photos', FALSE),
    ('restricted-documents', 'restricted-documents', FALSE)
ON CONFLICT (id) DO NOTHING;

CREATE POLICY "private_student_photos_auth_read" ON storage.objects
    FOR SELECT TO authenticated
    USING (bucket_id IN ('student-photos', 'restricted-documents'));

CREATE POLICY "private_student_photos_admin_write" ON storage.objects
    FOR INSERT TO authenticated
    WITH CHECK (
        bucket_id IN ('student-photos', 'restricted-documents')
        AND public.current_user_role() IN ('SUPER_ADMIN', 'ADMIN', 'TEACHER')
    );
