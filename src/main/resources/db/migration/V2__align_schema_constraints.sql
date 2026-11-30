
-- ==========================================
-- V2 - ALIGN SCHEMA CONSTRAINTS
-- BerberApp Backend
-- ==========================================

-- ==========================================
-- 1. USER ACCOUNT CONSTRAINTS
-- ==========================================

ALTER TABLE public.users
    ALTER COLUMN password SET NOT NULL,
    ALTER COLUMN role SET NOT NULL;


-- ==========================================
-- 2. NOTIFICATION CONSISTENCY CHECK
-- ==========================================

ALTER TABLE public.notifications
    ADD CONSTRAINT chk_notification_consistency
    CHECK (
        (
            (is_read = true AND read_at IS NOT NULL)
            OR
            (is_read = false AND read_at IS NULL)
        )
        AND
        (
            (deleted = true AND deleted_at IS NOT NULL)
            OR
            (deleted = false AND deleted_at IS NULL)
        )
        AND
        (
            (reference_type IS NULL AND reference_id IS NULL)
            OR
            (
                reference_type IS NOT NULL
                AND reference_id IS NOT NULL
                AND reference_id > 0
            )
        )
    );
