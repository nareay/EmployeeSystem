-- MySQL schema for Zodiac Employee DB
CREATE DATABASE IF NOT EXISTS zodiacdb;
USE zodiacdb;

CREATE TABLE login (
  emp_number VARCHAR(20) PRIMARY KEY,
  email VARCHAR(100) NOT NULL,
  password VARCHAR(100) NOT NULL,
  role VARCHAR(20)
);

INSERT INTO login(emp_number,email,password,role) VALUES ('E1001','admin@zodiac.com','admin123','admin'),('E2001','narasimhan@example.com','password123','employee');

CREATE TABLE details (
  emp_number VARCHAR(20) PRIMARY KEY,
  first_name VARCHAR(50),
  last_name VARCHAR(50),
  gender VARCHAR(10),
  permanent_address TEXT,
  temporary_address TEXT,
  adhar_number VARCHAR(20),
  skillset TEXT,
  designation VARCHAR(100),
  salary_per_hour DOUBLE,
  employment_type VARCHAR(20),
  comments TEXT
);

CREATE TABLE attendance (
  emp_number VARCHAR(20),
  attendance_date DATE,
  in_time VARCHAR(10),
  out_time VARCHAR(10),
  total_hours DOUBLE,
  PRIMARY KEY(emp_number, attendance_date)
);
