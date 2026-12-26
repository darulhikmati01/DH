# DARUL HIKAM01 — Supabase PostgreSQL + RLS Setup Guide

This directory contains the SQL schema and Row Level Security (RLS) policies for connecting the DARUL HIKAM01 Android application to your Supabase project.

## Required Configuration (AI Studio Secrets Panel)

Add the following two entries in **AI Studio → Settings → Secrets** (never use `local.properties` and never commit real values to `.env.example`):

1. `SUPABASE_URL` — Your Supabase Project URL (for example: `https://<your-project-ref>.supabase.co`).
2. `SUPABASE_PUBLISHABLE_KEY` — Your Supabase Publishable key (or legacy `anon` public key).

> **SECURITY RULE:** Never place a Supabase `service_role` or `sb_secret_*` key in `.env`, `BuildConfig`, source code, assets, or the Android APK. Any privileged server-side operation must run in a Supabase Edge Function.

## Applying the Database Schema & RLS Policies

1. Open your Supabase Dashboard → **SQL Editor**.
2. Paste and run `supabase/migrations/0001_darul_hikam01_schema_and_rls.sql`.
3. Next, paste and run `supabase/migrations/0002_master_v1_complete_schema_and_rls.sql` (adds all 8 roles, invoices, examinations, grading scales, guardians, and approved devices with RLS).
4. Verify in **Authentication → Providers** that **Email** sign-in is enabled.
5. Verify in **Storage** that the two private buckets (`student-photos` and `restricted-documents`) exist with `Public = false`.
6. Rebuild the Android app — the **Database Backup, Sync & Audit** screen will automatically switch from *Awaiting Supabase Configuration* to *Connected to Supabase PostgreSQL (RLS Protected)*.
