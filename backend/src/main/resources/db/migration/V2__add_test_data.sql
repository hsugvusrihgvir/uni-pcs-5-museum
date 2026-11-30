INSERT INTO visitor (name, last_name, patronymic, birth_date, email, password_hash)
VALUES
    ('Анна', 'Соколова', 'Игоревна', '1998-04-12', 'anna.sokolova@example.org', 'not-used-for-login'),
    ('Максим', 'Волков', 'Олегович', '1994-08-23', 'maxim.volkov@example.org', 'not-used-for-login'),
    ('Елена', 'Морозова', 'Андреевна', '2001-01-18', 'elena.morozova@example.org', 'not-used-for-login'),
    ('Илья', 'Петров', 'Сергеевич', '1988-11-05', 'ilya.petrov@example.org', 'not-used-for-login'),
    ('Мария', 'Кузнецова', NULL, '1996-06-30', 'maria.kuznetsova@example.org', 'not-used-for-login')
ON CONFLICT (email) DO NOTHING;

INSERT INTO exhibitions (title, description, photo_url, start_date, end_date, hall_number, active)
VALUES
    ('Русский авангард', 'Живопись и графика начала XX века.', NULL, '2026-09-01', '2027-03-31', 1, TRUE),
    ('Море в искусстве', 'Работы художников-маринистов.', NULL, '2026-10-01', '2027-04-30', 2, TRUE),
    ('Современная фотография', 'Фотографические проекты современных авторов.', NULL, '2026-11-01', '2027-05-31', 3, TRUE)
ON CONFLICT DO NOTHING;

INSERT INTO booking (
    id_visitor, id_exhibition, visit_date, status, price,
    public_id, booking_code, paid, priority, created_at, updated_at, archived
)
SELECT visitor.id, exhibitions.id, data.visit_date, data.status::booking_status, data.price,
       gen_random_uuid(), data.code, data.paid, data.priority, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, FALSE
FROM (VALUES
    ('anna.sokolova@example.org', 'Русский авангард', '2026-11-25'::date, 'CONFIRMED', 650.0, TRUE, 'UPCOMING', 'BKG-DEMO-001'),
    ('maxim.volkov@example.org', 'Море в искусстве', '2026-11-28'::date, 'CREATED', NULL, FALSE, 'UPCOMING', 'BKG-DEMO-002'),
    ('elena.morozova@example.org', 'Современная фотография', '2026-12-03'::date, 'CONFIRMED', 500.0, TRUE, 'NORMAL', 'BKG-DEMO-003'),
    ('ilya.petrov@example.org', 'Русский авангард', '2026-10-10'::date, 'COMPLETED', 650.0, TRUE, 'NORMAL', 'BKG-DEMO-004'),
    ('maria.kuznetsova@example.org', 'Море в искусстве', '2026-10-15'::date, 'CANCELLED', NULL, FALSE, 'NORMAL', 'BKG-DEMO-005'),
    ('anna.sokolova@example.org', 'Современная фотография', '2027-01-12'::date, 'CREATED', NULL, FALSE, 'NORMAL', 'BKG-DEMO-006'),
    ('maxim.volkov@example.org', 'Русский авангард', '2027-02-18'::date, 'CONFIRMED', 700.0, TRUE, 'NORMAL', 'BKG-DEMO-007'),
    ('elena.morozova@example.org', 'Море в искусстве', '2026-12-20'::date, 'CREATED', NULL, FALSE, 'NORMAL', 'BKG-DEMO-008'),
    ('ilya.petrov@example.org', 'Современная фотография', '2027-03-05'::date, 'CONFIRMED', 550.0, TRUE, 'NORMAL', 'BKG-DEMO-009'),
    ('maria.kuznetsova@example.org', 'Русский авангард', '2026-11-26'::date, 'CONFIRMED', 650.0, TRUE, 'UPCOMING', 'BKG-DEMO-010')
) AS data(email, exhibition_title, visit_date, status, price, paid, priority, code)
JOIN visitor ON visitor.email = data.email
JOIN exhibitions ON exhibitions.title = data.exhibition_title
ON CONFLICT (booking_code) DO NOTHING;

INSERT INTO booking_tags (booking_id, tag)
SELECT id, 'онлайн' FROM booking WHERE booking_code IN ('BKG-DEMO-001', 'BKG-DEMO-003', 'BKG-DEMO-006')
ON CONFLICT DO NOTHING;

INSERT INTO booking_tags (booking_id, tag)
SELECT id, 'группа' FROM booking WHERE booking_code IN ('BKG-DEMO-007', 'BKG-DEMO-010')
ON CONFLICT DO NOTHING;
