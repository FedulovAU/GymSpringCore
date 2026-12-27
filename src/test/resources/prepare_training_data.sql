INSERT INTO users (id, first_name, last_name, base_username, username_suffix, username, role, is_active, password)
OVERRIDING SYSTEM VALUE
VALUES
    (1, 'John', 'Smith',  'John_Smith',  0, 'John_Smith',   'TRAINEE',  TRUE,
    '{bcrypt}$2a$10$ZMBreLcvSiI.dTUDVaAhyu8de5j/3a8IxKkO1NEpcN0WOA9viVPma'),
    (2, 'Mia',  'Wong',   'Mia_Wong',    0, 'Mia_Wong',     'TRAINER',  TRUE,
    '{bcrypt}$2a$10$1xSv8UVNJVpR3C8XoTeSEuQUQBKz6HsAnYlOS2/SgvSuNDWocBMem');

INSERT INTO authentication_state (user_id, token_version)
SELECT id, 1 FROM users;

INSERT INTO trainee (id, date_of_birth, address, user_id)
OVERRIDING SYSTEM VALUE
SELECT v.trainee_id, v.date_of_birth, v.address, u.id
FROM (VALUES
    (10, 'John_Smith',   DATE '1990-05-17', '12 Oak St')
) AS v (trainee_id, username, date_of_birth, address)
JOIN users u ON u.username = v.username;

INSERT INTO trainer (id, specialization_id, user_id)
OVERRIDING SYSTEM VALUE
SELECT v.trainer_id, tt.id, u.id
FROM (VALUES
    (20, 'Mia_Wong',    'CROSSFIT')
) AS v (trainer_id, username, specialization)
JOIN users u          ON u.username = v.username
JOIN training_type tt ON tt.training_type_name = v.specialization;


INSERT INTO training (trainee_id, trainer_id, training_name, training_type_id, training_date, training_duration)
SELECT te.id, tr.id, v.training_name, tt.id, v.training_date, v.duration_minutes
FROM (VALUES
    ('John_Smith',   'Mia_Wong',    'Morning WOD', 'CROSSFIT',      TIMESTAMP '2099-12-01 09:00', 60)
) AS v (trainee_username, trainer_username, training_name, training_type, training_date, duration_minutes)
JOIN users ute        ON ute.username = v.trainee_username
JOIN trainee te       ON te.user_id = ute.id
JOIN users utr        ON utr.username = v.trainer_username
JOIN trainer tr       ON tr.user_id = utr.id
JOIN training_type tt ON tt.training_type_name = v.training_type;


INSERT INTO assigned_trainers (trainee_id, trainer_id)
SELECT te.id, tr.id
FROM (VALUES
    ('John_Smith',   'Mia_Wong')
) AS v (trainee_username, trainer_username)
JOIN users ute  ON ute.username = v.trainee_username
JOIN trainee te ON te.user_id = ute.id
JOIN users utr  ON utr.username = v.trainer_username
JOIN trainer tr ON tr.user_id = utr.id;
