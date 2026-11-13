-- MySQL 8.0.16+ (8.4 recommended). This script does not drop existing data.
CREATE DATABASE IF NOT EXISTS hospital_management
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hospital_management;

CREATE TABLE IF NOT EXISTS Users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_salt VARCHAR(44) NOT NULL,
    password_hash VARCHAR(44) NOT NULL,
    role ENUM('ADMIN', 'RECEPTIONIST') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Patients (
    patient_id INT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    age INT NOT NULL CHECK (age BETWEEN 0 AND 120),
    gender ENUM('Female', 'Male', 'Other') NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address VARCHAR(250) NOT NULL DEFAULT ''
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Doctors (
    doctor_id INT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    available_from TIME NOT NULL,
    available_until TIME NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    consultation_fee DECIMAL(8,2) NOT NULL CHECK (consultation_fee > 0),
    CHECK (available_from >= '00:00:00' AND available_until < '24:00:00'
           AND available_from < available_until)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Appointments (
    appointment_id INT PRIMARY KEY AUTO_INCREMENT,
    patient_id INT NOT NULL,
    doctor_id INT NOT NULL,
    appointment_at DATETIME NOT NULL,
    status ENUM('BOOKED', 'CANCELLED') NOT NULL DEFAULT 'BOOKED',
    reason VARCHAR(250) NOT NULL DEFAULT '',
    created_by INT NOT NULL,
    -- MySQL allows multiple NULLs in a unique index. Cancellation frees the slot
    -- while keeping the old appointment as a record.
    active_slot TINYINT GENERATED ALWAYS AS
        (CASE WHEN status = 'BOOKED' THEN 1 ELSE NULL END) STORED,
    UNIQUE KEY uq_doctor_slot (doctor_id, appointment_at, active_slot),
    UNIQUE KEY uq_patient_slot (patient_id, appointment_at, active_slot),
    CHECK (MINUTE(appointment_at) IN (0, 30) AND SECOND(appointment_at) = 0),
    FOREIGN KEY (patient_id) REFERENCES Patients(patient_id),
    FOREIGN KEY (doctor_id) REFERENCES Doctors(doctor_id),
    FOREIGN KEY (created_by) REFERENCES Users(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS Bills (
    bill_id INT PRIMARY KEY AUTO_INCREMENT,
    appointment_id INT NOT NULL UNIQUE,
    -- Store the names and fee as they appeared when this bill was issued.
    patient_name VARCHAR(100) NOT NULL,
    doctor_name VARCHAR(100) NOT NULL,
    amount DECIMAL(8,2) NOT NULL CHECK (amount > 0),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by INT NOT NULL,
    FOREIGN KEY (appointment_id) REFERENCES Appointments(appointment_id),
    FOREIGN KEY (created_by) REFERENCES Users(user_id)
) ENGINE=InnoDB;
