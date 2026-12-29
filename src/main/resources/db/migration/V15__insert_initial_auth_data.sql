
INSERT INTO auth.users (first_name, last_name, birthdate, height, created_by) VALUES ('Ada', 'Example', '15.01.1980', 1.68, 'ADMIN');
INSERT INTO auth.users (first_name, last_name, birthdate, height, created_by) VALUES ('Grace', 'Example', '02.03.1985', 1.63, 'ADMIN');
INSERT INTO auth.users (first_name, last_name, birthdate, height, created_by) VALUES ('Administrator', '---', '01.01.1970', 0.0, 'ADMIN');


INSERT INTO auth.user_roles (user_oid, role_oid, created_by) VALUES ((SELECT oid from auth.users WHERE first_name = 'Administrator'), 
                                                                     (SELECT oid from auth.roles WHERE name = 'ADMIN'), 'ADMIN');
INSERT INTO auth.user_roles (user_oid, role_oid, created_by) VALUES ((SELECT oid from auth.users WHERE first_name = 'Ada'), 
                                                                     (SELECT oid from auth.roles WHERE name = 'ADMIN'), 'ADMIN');
INSERT INTO auth.user_roles (user_oid, role_oid, created_by) VALUES ((SELECT oid from auth.users WHERE first_name = 'Ada'), 
                                                                     (SELECT oid from auth.roles WHERE name = 'USER'), 'USER');
INSERT INTO auth.user_roles (user_oid, role_oid, created_by) VALUES ((SELECT oid from auth.users WHERE first_name = 'Grace'), 
                                                                     (SELECT oid from auth.roles WHERE name = 'USER'), 'ADMIN');

INSERT INTO auth.user_preferences(user_oid, locale, timezone, measurement_system, energy_unit, created_by)
                    VALUES ((SELECT oid from auth.users WHERE first_name = 'Ada'), 
                            (SELECT locale from localization.locales WHERE name = 'English'), 'GMT+0', 'imperial', 'kJ', 'ADMIN');
INSERT INTO auth.user_preferences(user_oid, locale, timezone, measurement_system, energy_unit, created_by)
                    VALUES ((SELECT oid from auth.users WHERE first_name = 'Ada'), 
                            (SELECT locale from localization.locales WHERE name = 'Turkish'), 'GMT+3', 'metric', 'kcal', 'ADMIN');
INSERT INTO auth.user_preferences(user_oid, locale, timezone, measurement_system, energy_unit, created_by)
                    VALUES ((SELECT oid from auth.users WHERE first_name = 'Grace'), 
                            (SELECT locale from localization.locales WHERE name = 'Turkish'), 'GMT+3', 'metric', 'kcal', 'ADMIN');
INSERT INTO auth.user_preferences(user_oid, locale, timezone, measurement_system, energy_unit, created_by)
                    VALUES ((SELECT oid from auth.users WHERE first_name = 'Grace'), 
                            (SELECT locale from localization.locales WHERE name = 'German'), 'GMT+1', 'metric', 'kcal', 'ADMIN');