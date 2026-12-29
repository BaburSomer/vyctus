-- First and last name no longer identify a user (GitHub issue #72): two people can have the same name.
DROP INDEX auth.idx_users_2;

-- E-mail and user name stay empty for existing users; the application requires the e-mail and generates the user name.
ALTER TABLE auth.users ADD COLUMN middle_name varchar(50);
ALTER TABLE auth.users ADD COLUMN username    varchar(110);
ALTER TABLE auth.users ADD COLUMN email       varchar(254);

-- Unique without regard to case. COLLATE "und-x-icu": in a database with a Turkish locale lower('INFO') would be ınfo.
CREATE UNIQUE INDEX idx_users_username ON auth.users (lower(username COLLATE "und-x-icu"));
CREATE UNIQUE INDEX idx_users_email    ON auth.users (lower(email COLLATE "und-x-icu"));
