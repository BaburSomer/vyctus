-- auth.users.height is in centimetres, V15 inserted metres (1.68, 1.63) (GitHub issue #71).
-- 0 (no height) and heights already corrected by hand stay as they are.
UPDATE auth.users SET height = height * 100 WHERE height > 0 AND height < 3;
