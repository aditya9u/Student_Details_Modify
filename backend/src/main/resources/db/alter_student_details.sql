ALTER TABLE domains
    ADD CONSTRAINT uq_domains_program_batch UNIQUE (program, batch);
ALTER TABLE domains
    ADD CONSTRAINT ck_domains_capacity CHECK (capacity IS NULL OR capacity > 0);

ALTER TABLE specialisations
    ADD CONSTRAINT uq_specialisations_code UNIQUE (code);
ALTER TABLE specialisations
    ADD CONSTRAINT ck_specialisations_credits CHECK (credits_required IS NULL OR credits_required >= 0);

ALTER TABLE students
    ADD CONSTRAINT uq_students_roll_number UNIQUE (roll_number);
ALTER TABLE students
    ADD CONSTRAINT uq_students_email UNIQUE (email);
ALTER TABLE students
    ADD CONSTRAINT uq_students_google_subject UNIQUE (google_subject);
ALTER TABLE students
    ADD CONSTRAINT ck_students_cgpa CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 10));
ALTER TABLE students
    ADD CONSTRAINT ck_students_total_credits CHECK (total_credits >= 0);
ALTER TABLE students
    ADD CONSTRAINT fk_students_domain FOREIGN KEY (domain_id) REFERENCES domains (domain_id);
ALTER TABLE students
    ADD CONSTRAINT fk_students_specialisation FOREIGN KEY (specialisation_id)
        REFERENCES specialisations (specialisation_id);
ALTER TABLE students
    ADD CONSTRAINT fk_students_placement FOREIGN KEY (placement_id) REFERENCES placements (id);

ALTER TABLE courses
    ADD CONSTRAINT uq_courses_code UNIQUE (course_code);
ALTER TABLE grades
    ADD CONSTRAINT uq_grades_letter UNIQUE (letter_grade);
ALTER TABLE bills
    ADD CONSTRAINT ck_bills_amount CHECK (amount >= 0);

ALTER TABLE student_courses
    ADD CONSTRAINT fk_student_courses_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE student_courses
    ADD CONSTRAINT fk_student_courses_course FOREIGN KEY (course_id) REFERENCES courses (course_id);
ALTER TABLE student_courses
    ADD CONSTRAINT fk_student_courses_grade FOREIGN KEY (grade_id) REFERENCES grades (grade_id);
ALTER TABLE student_courses
    ADD CONSTRAINT uq_student_courses_student_course UNIQUE (student_id, course_id);

ALTER TABLE course_ta
    ADD CONSTRAINT fk_course_ta_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE course_ta
    ADD CONSTRAINT fk_course_ta_course FOREIGN KEY (course_id) REFERENCES courses (course_id);
ALTER TABLE course_ta
    ADD CONSTRAINT uq_course_ta_course_student UNIQUE (course_id, student_id);

ALTER TABLE hostel
    ADD CONSTRAINT fk_hostel_student FOREIGN KEY (student_id) REFERENCES students (student_id);

ALTER TABLE student_bills
    ADD CONSTRAINT fk_student_bills_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE student_bills
    ADD CONSTRAINT fk_student_bills_bill FOREIGN KEY (bill_id) REFERENCES bills (id);
ALTER TABLE student_bills
    ADD CONSTRAINT uq_student_bills_student_bill UNIQUE (student_id, bill_id);

ALTER TABLE student_payment
    ADD CONSTRAINT fk_student_payment_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE student_payment
    ADD CONSTRAINT fk_student_payment_bill FOREIGN KEY (bill_id) REFERENCES bills (id);
ALTER TABLE student_payment
    ADD CONSTRAINT ck_student_payment_amount CHECK (amount >= 0);

ALTER TABLE alumni
    ADD CONSTRAINT fk_alumni_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE alumni
    ADD CONSTRAINT uq_alumni_student UNIQUE (student_id);

ALTER TABLE placement_student
    ADD CONSTRAINT fk_placement_student_student FOREIGN KEY (student_id) REFERENCES students (student_id);
ALTER TABLE placement_student
    ADD CONSTRAINT fk_placement_student_placement FOREIGN KEY (placement_id) REFERENCES placements (id);
ALTER TABLE placement_student
    ADD CONSTRAINT uq_placement_student_application UNIQUE (placement_id, student_id);

CREATE INDEX IF NOT EXISTS ix_students_domain_id ON students (domain_id);
CREATE INDEX IF NOT EXISTS ix_students_specialisation_id ON students (specialisation_id);
CREATE INDEX IF NOT EXISTS ix_students_placement_id ON students (placement_id);
CREATE INDEX IF NOT EXISTS ix_student_courses_student_id ON student_courses (student_id);
CREATE INDEX IF NOT EXISTS ix_course_ta_student_id ON course_ta (student_id);
CREATE INDEX IF NOT EXISTS ix_hostel_student_id ON hostel (student_id);
CREATE INDEX IF NOT EXISTS ix_student_bills_student_id ON student_bills (student_id);
CREATE INDEX IF NOT EXISTS ix_student_payment_student_id ON student_payment (student_id);
CREATE INDEX IF NOT EXISTS ix_placement_student_student_id ON placement_student (student_id);
