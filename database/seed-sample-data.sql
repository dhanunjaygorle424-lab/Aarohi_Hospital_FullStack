-- Demonstration-only records. These are fictional and are not clinical guidance.
-- Re-running this script does not add duplicate sample rows.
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

INSERT INTO test_results
    (patient_id, patient_name, organ, test_name, test_value, normal_min, normal_max)
SELECT seed.patient_id, seed.patient_name, seed.organ, seed.test_name,
       seed.test_value, seed.normal_min, seed.normal_max
FROM (
    SELECT 1001 AS patient_id, 'Demo Patient A' AS patient_name,
           'Heart' AS organ, 'Pulse' AS test_name,
           72.0 AS test_value, 60.0 AS normal_min, 100.0 AS normal_max
    UNION ALL
    SELECT 1001, 'Demo Patient A', 'Lungs', 'Oxygen saturation', 98.0, 95.0, 100.0
    UNION ALL
    SELECT 1002, 'Demo Patient B', 'Heart', 'Pulse', 108.0, 60.0, 100.0
    UNION ALL
    SELECT 1002, 'Demo Patient B', 'Kidney', 'Creatinine', 1.0, 0.6, 1.2
    UNION ALL
    SELECT 1003, 'Demo Patient C', 'Liver', 'ALT', 46.0, 7.0, 40.0
    UNION ALL
    SELECT 1003, 'Demo Patient C', 'Lungs', 'Oxygen saturation', 97.0, 95.0, 100.0
    UNION ALL
    SELECT 1004, 'Demo Patient D', 'Heart', 'Pulse', 64.0, 60.0, 100.0
    UNION ALL
    SELECT 1004, 'Demo Patient D', 'Liver', 'ALT', 22.0, 7.0, 40.0
    UNION ALL
    SELECT 1005, 'Demo Patient E', 'Lungs', 'Oxygen saturation', 93.0, 95.0, 100.0
    UNION ALL
    SELECT 1005, 'Demo Patient E', 'Kidney', 'Creatinine', 0.9, 0.6, 1.2
    UNION ALL
    SELECT 1006, 'Demo Patient F', 'Heart', 'Pulse', 84.0, 60.0, 100.0
    UNION ALL
    SELECT 1006, 'Demo Patient F', 'Kidney', 'Creatinine', 1.3, 0.6, 1.2
    UNION ALL
    SELECT 1007, 'Demo Patient G', 'Liver', 'ALT', 35.0, 7.0, 40.0
    UNION ALL
    SELECT 1007, 'Demo Patient G', 'Lungs', 'Oxygen saturation', 99.0, 95.0, 100.0
    UNION ALL
    SELECT 1008, 'Demo Patient H', 'Heart', 'Pulse', 104.0, 60.0, 100.0
    UNION ALL
    SELECT 1008, 'Demo Patient H', 'Liver', 'ALT', 52.0, 7.0, 40.0
    UNION ALL
    SELECT 1009, 'Demo Patient I', 'Kidney', 'Creatinine', 0.8, 0.6, 1.2
    UNION ALL
    SELECT 1009, 'Demo Patient I', 'Lungs', 'Oxygen saturation', 96.0, 95.0, 100.0
) AS seed
WHERE NOT EXISTS (
    SELECT 1
    FROM test_results existing
    WHERE existing.patient_id = seed.patient_id
      AND existing.patient_name = seed.patient_name
      AND existing.organ = seed.organ
      AND existing.test_name = seed.test_name
      AND existing.test_value = seed.test_value
      AND existing.normal_min = seed.normal_min
      AND existing.normal_max = seed.normal_max
);
