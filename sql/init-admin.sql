-- Run manually only when initializing a new database. Existing accounts are not changed.
-- ERP login: admin / Erp@123456 (separate from MySQL root).
INSERT INTO app_user(username,display_name,password_hash,role,active,auth_version)
SELECT 'admin','Administrator','$2a$10$SMiWAuO6JEyuwM4OJgIYLubckG7DX/6O8pqpNf7CpRUEMqKU7pNb.','ADMIN',TRUE,1
WHERE NOT EXISTS (SELECT 1 FROM app_user WHERE username='admin');
