-- Fictional demonstration records. Import after schema.sql into a fresh database.
-- Safe to re-run: existing records with these IDs are left unchanged.
USE hospital_management;
INSERT INTO Users (user_id, username, password_salt, password_hash, role)
SELECT 1, 'admin', 'aG1zLWRlbW8tYWRtaW4wMQ==', 'pe6DgihRxEdfxiJ4S7hOSWVyDK2bgJ93q65ezLzj5Qc=', 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM Users WHERE user_id=1 OR username='admin');
INSERT INTO Users (user_id, username, password_salt, password_hash, role)
SELECT 2, 'reception', 'aG1zLWRlbW8tcmVjZXB0MQ==', 'KHhkQRFqfuPNNLwIk/dmZyNdL3h7yM/rqO5Q26vfShU=', 'RECEPTIONIST'
WHERE NOT EXISTS (SELECT 1 FROM Users WHERE user_id=2 OR username='reception');

INSERT INTO Patients (patient_id, full_name, age, gender, phone, address)
SELECT 1, 'Anaya Deshmukh', 24, 'Female', '9000000001', 'Pune, Maharashtra'
WHERE NOT EXISTS (SELECT 1 FROM Patients WHERE patient_id=1);
INSERT INTO Patients (patient_id, full_name, age, gender, phone, address)
SELECT 2, 'Rohan Patil', 32, 'Male', '9000000002', 'Nashik, Maharashtra'
WHERE NOT EXISTS (SELECT 1 FROM Patients WHERE patient_id=2);

INSERT INTO Doctors (doctor_id, full_name, specialization, phone, available_from, available_until, available, consultation_fee)
SELECT 1, 'Dr. Meera Joshi', 'General Medicine', '9000000011', '09:00', '17:00', TRUE, 500.00
WHERE NOT EXISTS (SELECT 1 FROM Doctors WHERE doctor_id=1);
INSERT INTO Doctors (doctor_id, full_name, specialization, phone, available_from, available_until, available, consultation_fee)
SELECT 2, 'Dr. Arjun Shah', 'Dermatology', '9000000012', '10:00', '16:00', TRUE, 700.00
WHERE NOT EXISTS (SELECT 1 FROM Doctors WHERE doctor_id=2);

INSERT INTO Appointments (appointment_id, patient_id, doctor_id, appointment_at, status, reason, created_by)
SELECT 1, 1, 1, TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00:00'), 'BOOKED', 'General consultation', 2
WHERE NOT EXISTS (SELECT 1 FROM Appointments WHERE appointment_id=1);
INSERT INTO Appointments (appointment_id, patient_id, doctor_id, appointment_at, status, reason, created_by)
SELECT 2, 2, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'), 'BOOKED', 'Skin consultation', 2
WHERE NOT EXISTS (SELECT 1 FROM Appointments WHERE appointment_id=2);
INSERT INTO Bills (bill_id, appointment_id, patient_name, doctor_name, amount, created_by)
SELECT 1, 2, 'Rohan Patil', 'Dr. Arjun Shah', 700.00, 2
WHERE NOT EXISTS (SELECT 1 FROM Bills WHERE bill_id=1 OR appointment_id=2);
