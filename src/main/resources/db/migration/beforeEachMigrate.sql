-- Flyway callback, runs in the transaction of each migration (GitHub issue #71).
-- V15 has dates as DD.MM.YYYY; PostgreSQL's default order is MDY. LOCAL: the setting ends with the transaction,
-- so it does not stay on a connection of the application's pool.
SET LOCAL datestyle TO DMY;
