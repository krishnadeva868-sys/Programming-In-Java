-- Local test database only (created for this assignment)
CREATE TABLE IF NOT EXISTS users (
    username VARCHAR(30) PRIMARY KEY,
    password VARCHAR(40) NOT NULL,
    role     VARCHAR(10) NOT NULL
);
DELETE FROM users;
INSERT INTO users VALUES ('admin','admin123','ADMIN'), ('student','stud456','STUDENT');
