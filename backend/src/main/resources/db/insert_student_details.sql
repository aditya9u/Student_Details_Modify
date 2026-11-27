-- Example dropdown options from the project brief. Add approved batch,
-- capacity, and qualification values when the institution provides them.
INSERT INTO domains (program, batch, capacity, qualification)
SELECT 'iM.Tech CSE', NULL, NULL, NULL
WHERE NOT EXISTS (
    SELECT 1 FROM domains WHERE program = 'iM.Tech CSE' AND batch IS NULL
);

INSERT INTO domains (program, batch, capacity, qualification)
SELECT 'M.Tech ECE', NULL, NULL, NULL
WHERE NOT EXISTS (
    SELECT 1 FROM domains WHERE program = 'M.Tech ECE' AND batch IS NULL
);

INSERT INTO specialisations (code, name, description, study_year, credits_required)
SELECT 'THEORY_SYSTEMS', 'Theory & Systems', NULL, NULL, NULL
WHERE NOT EXISTS (
    SELECT 1 FROM specialisations WHERE code = 'THEORY_SYSTEMS'
);

INSERT INTO specialisations (code, name, description, study_year, credits_required)
SELECT 'DATA_SCIENCE', 'Data Science', NULL, NULL, NULL
WHERE NOT EXISTS (
    SELECT 1 FROM specialisations WHERE code = 'DATA_SCIENCE'
);

-- Demo record. Replace its email with the Normal User Google account if needed.
INSERT INTO students (
    roll_number, first_name, last_name, email, cgpa, total_credits,
    graduation_year, domain_id, specialisation_id
)
SELECT
    'IMT20S0001', 'Demo', 'Student', 'student@example.com', 8.50, 24,
    2025,
    (SELECT domain_id FROM domains WHERE program = 'iM.Tech CSE' AND batch IS NULL),
    (SELECT specialisation_id FROM specialisations WHERE code = 'THEORY_SYSTEMS')
WHERE NOT EXISTS (
    SELECT 1 FROM students WHERE email = 'student@example.com'
);
