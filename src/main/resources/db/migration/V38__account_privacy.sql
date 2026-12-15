ALTER TABLE users ADD COLUMN age_eligibility_confirmed_at TIMESTAMPTZ;

ALTER TABLE comments DROP CONSTRAINT comments_parent_id_fkey,
    ADD FOREIGN KEY (parent_id) REFERENCES comments(id) ON DELETE SET NULL;

ALTER TABLE teacher_students DROP CONSTRAINT teacher_students_student_id_fkey,
    ADD FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE homework_assignments DROP CONSTRAINT homework_assignments_student_id_fkey,
    ADD FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE exam_assignments DROP CONSTRAINT exam_assignments_student_id_fkey,
    ADD FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE exam_attempts DROP CONSTRAINT exam_attempts_assignment_id_fkey,
    ADD FOREIGN KEY (assignment_id) REFERENCES exam_assignments(id) ON DELETE CASCADE;

-- Retain payment and dispute records for bookkeeping without an account link.
ALTER TABLE payments ALTER COLUMN user_id DROP NOT NULL,
    DROP CONSTRAINT payments_user_id_fkey,
    ADD FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE payment_entitlement_ledger ALTER COLUMN user_id DROP NOT NULL,
    DROP CONSTRAINT payment_entitlement_ledger_user_id_fkey,
    ADD FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE paddle_checkout_orders ALTER COLUMN user_id DROP NOT NULL,
    DROP CONSTRAINT paddle_checkout_orders_user_id_fkey,
    ADD FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE email_outbox ADD COLUMN user_id BIGINT REFERENCES users(id) ON DELETE CASCADE;
CREATE INDEX idx_email_outbox_user ON email_outbox(user_id);
