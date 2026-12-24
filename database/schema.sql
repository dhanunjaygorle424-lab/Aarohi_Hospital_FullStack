CREATE DATABASE IF NOT EXISTS hospital_diagnostics CHARACTER SET utf8mb4;
USE hospital_diagnostics;
CREATE TABLE IF NOT EXISTS test_results (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    patient_id INT NOT NULL,
                    patient_name VARCHAR(255) NOT NULL,
                    organ VARCHAR(64) NOT NULL,
                    test_name VARCHAR(255) NOT NULL,
                    test_value DOUBLE NOT NULL,
                    normal_min DOUBLE NOT NULL,
                    normal_max DOUBLE NOT NULL,
                    INDEX idx_test_results_patient (patient_id)
                );
CREATE TABLE IF NOT EXISTS app_migrations (
                    migration_key VARCHAR(100) NOT NULL PRIMARY KEY,
                    completed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
CREATE TABLE IF NOT EXISTS hospital_events (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    patient_id INT NOT NULL,
                    category VARCHAR(32) NOT NULL,
                    event_type VARCHAR(16) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_hospital_events_category_type (category, event_type),
                    INDEX idx_hospital_events_patient (patient_id)
                );