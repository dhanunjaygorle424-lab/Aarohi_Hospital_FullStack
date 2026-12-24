-- Run as MySQL root after schema.sql. Change the example password first.
CREATE USER IF NOT EXISTS 'hospital_app'@'localhost' IDENTIFIED BY 'ChangeThisLocalPassword123!';
ALTER USER 'hospital_app'@'localhost' IDENTIFIED BY 'ChangeThisLocalPassword123!';
GRANT SELECT, INSERT, CREATE, INDEX ON hospital_diagnostics.* TO 'hospital_app'@'localhost';
