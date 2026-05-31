-- Run in MySQL Workbench (or mysql CLI) when Hibernate fails with:
-- "Tablespace for table 'gaming_lounge.<table>' exists. Please DISCARD the tablespace before IMPORT"
--
-- Cause: orphaned InnoDB files after create-drop / partial drops. This fully resets the schema.

DROP DATABASE IF EXISTS gaming_lounge;
CREATE DATABASE gaming_lounge
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
