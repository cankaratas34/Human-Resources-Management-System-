/* HRMS Database Script - MS SQL Server (SSMS) Version
   Bu script hr_db veritaban�n� s�f�rdan olu�turur ve tablolar� kurar.
*/

USE master;
GO

-- 1. Veri Tabanını Baştan oluşturma
IF EXISTS (SELECT name FROM sys.databases WHERE name = N'hr_db')
BEGIN
    ALTER DATABASE hr_db SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE hr_db;
END
GO

CREATE DATABASE hr_db;
GO

USE hr_db;
GO

-- 2. Tablo oluşturma (Bağımlılık sırasına göre)

CREATE TABLE departments (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(100) NOT NULL UNIQUE,
    location NVARCHAR(150),
    budget_code NVARCHAR(50) UNIQUE,
    manager_id BIGINT DEFAULT NULL,
    is_active BIT NOT NULL DEFAULT 1 -- MS SQL'de tinyint(1) yerine BIT kullanalar
);

CREATE TABLE roles (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    title NVARCHAR(100) NOT NULL,
    department_id BIGINT NOT NULL,
    base_salary_min DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    base_salary_max DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    job_description NVARCHAR(MAX), -- Text yerine NVARCHAR(MAX)
    is_active BIT NOT NULL DEFAULT 1,
    CONSTRAINT chk_salary_range CHECK (base_salary_max >= base_salary_min)
);

CREATE TABLE employees (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    first_name NVARCHAR(800) NOT NULL,
    last_name NVARCHAR(800) NOT NULL,
    national_id NVARCHAR(11) NOT NULL UNIQUE,
    email NVARCHAR(150) NOT NULL UNIQUE,
    phone NVARCHAR(20),
    gender NVARCHAR(20) NOT NULL CHECK (gender IN ('MALE','FEMALE','OTHER','PREFER_NOT_TO_SAY')),
    birth_date DATE NOT NULL,
    blood_type NVARCHAR(5) CHECK (blood_type IN ('A+','A-','B+','B-','AB+','AB-','0+','0-')),
    address NVARCHAR(MAX),
    profile_image_path NVARCHAR(255),
    hire_date DATE NOT NULL,
    base_salary DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    employment_status NVARCHAR(20) NOT NULL DEFAULT 'FULL_TIME' CHECK (employment_status IN ('FULL_TIME','PART_TIME','INTERN','CONTRACTOR')),
    department_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    manager_id BIGINT DEFAULT NULL,
    username NVARCHAR(60) NOT NULL UNIQUE,
    password_hash NVARCHAR(255) NOT NULL,
    system_role NVARCHAR(20) NOT NULL DEFAULT 'EMPLOYEE' CHECK (system_role IN ('ADMIN','HR','MANAGER','EMPLOYEE')),
    is_active BIT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3.Foreign Key Tanımları (Tablolar oluştuktan sonra)
ALTER TABLE roles ADD CONSTRAINT fk_role_dept FOREIGN KEY (department_id) REFERENCES departments(id);
ALTER TABLE employees ADD CONSTRAINT fk_emp_dept FOREIGN KEY (department_id) REFERENCES departments(id);
ALTER TABLE employees ADD CONSTRAINT fk_emp_role FOREIGN KEY (role_id) REFERENCES roles(id);
ALTER TABLE departments ADD CONSTRAINT fk_dept_mgr FOREIGN KEY (manager_id) REFERENCES employees(id);
GO

-- 4. Diğer Tablolar
CREATE TABLE internships (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE,
    university_name NVARCHAR(200) NOT NULL,
    department_name NVARCHAR(150),
    student_number NVARCHAR(50),
    supervisor_id BIGINT DEFAULT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status NVARCHAR(20) NOT NULL DEFAULT 'active',
    performance_note NVARCHAR(MAX),
    CONSTRAINT fk_intern_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT chk_intern_dates CHECK (end_date >= start_date)
);

CREATE TABLE attendance (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    check_in TIME DEFAULT NULL,
    check_out TIME DEFAULT NULL,
    entry_type NVARCHAR(20) NOT NULL DEFAULT 'office',
    status NVARCHAR(20) NOT NULL DEFAULT 'present',
    CONSTRAINT uq_emp_date UNIQUE (employee_id, work_date),
    CONSTRAINT fk_att_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE leave_balances (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    leave_type NVARCHAR(50) NOT NULL,
    total_days INT NOT NULL DEFAULT 0,
    used_days INT NOT NULL DEFAULT 0,
    available_days AS (total_days - used_days), -- Computed column
    CONSTRAINT fk_lb_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE leave_requests (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    leave_type NVARCHAR(50) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason NVARCHAR(500),
    status NVARCHAR(20) NOT NULL DEFAULT 'pending',
    approved_by BIGINT DEFAULT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_leave_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE projects (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    title NVARCHAR(150) NOT NULL,
    description NVARCHAR(MAX),
    start_date DATE NOT NULL,
    deadline DATE NOT NULL,
    budget DECIMAL(15,2) DEFAULT 0.00,
    department_id BIGINT NOT NULL,
    status NVARCHAR(20) NOT NULL DEFAULT 'pending',
    is_active BIT NOT NULL DEFAULT 1,
    CONSTRAINT fk_proj_dept FOREIGN KEY (department_id) REFERENCES departments(id)
);

CREATE TABLE performance_reviews (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    review_period NVARCHAR(20) NOT NULL,
    technical_score TINYINT NOT NULL CHECK (technical_score BETWEEN 1 AND 5),
    soft_skills_score TINYINT NOT NULL CHECK (soft_skills_score BETWEEN 1 AND 5),
    overall_rating AS CAST((CAST(technical_score AS DECIMAL(10,2)) + CAST(soft_skills_score AS DECIMAL(10,2))) / 2.0 AS DECIMAL(10,2)),
    feedback NVARCHAR(MAX),
    review_date DATE NOT NULL,
    CONSTRAINT fk_perf_emp FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE audit_logs (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT DEFAULT NULL,
    action_type NVARCHAR(20) NOT NULL,
    table_name NVARCHAR(50),
    details NVARCHAR(MAX),
    ip_address NVARCHAR(45),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
GO

-- 5. Veri Ekleme (INSERT)
INSERT INTO departments (name, location, budget_code) VALUES
('Software Development', 'B Blok Kat 3', 'DEV-001'),
('Human Resources', 'A Blok Kat 1', 'HR-001');

INSERT INTO roles (title, department_id, base_salary_min, base_salary_max) VALUES
('System Administrator', 2, 40000.00, 70000.00),
('Senior Developer', 1, 30000.00, 60000.00),
('HR Manager', 2, 25000.00, 50000.00);

-- System Admin kullanıcısı (şifre: admin123)
INSERT INTO employees (first_name, last_name, national_id, email, gender, birth_date, hire_date, base_salary, employment_status, department_id, role_id, username, password_hash, system_role)
VALUES ('System', 'Admin', '00000000000', 'admin@hrms.com', 'other', '1990-01-01', '2020-01-01', 35000.00, 'FULL_TIME', 2, 1, 'admin', 'admin123', 'ADMIN');

-- Can kullanıcısı (şifre: can123)
INSERT INTO employees (first_name, last_name, national_id, email, gender, birth_date, hire_date, base_salary, employment_status, department_id, role_id, username, password_hash, system_role)
VALUES ('Can', 'Demir', '22222222222', 'can@hrms.com', 'male', '2002-09-20', '2025-02-01', 7500.00, 'INTERN', 1, 2, 'can.demir', 'can123', 'EMPLOYEE');
GO

/* ============================================================
   Ek Tablolar
   ============================================================ */

/* ============================================================
   1) Worktype
   ============================================================ */
IF COL_LENGTH('dbo.departments', 'work_type') IS NULL
BEGIN
    ALTER TABLE dbo.departments ADD work_type NVARCHAR(20) NULL;
END;
GO

UPDATE dbo.departments
SET    work_type = 'HYBRID'
WHERE  work_type IS NULL;
GO

IF EXISTS (
    SELECT 1
    FROM   sys.columns
    WHERE  object_id = OBJECT_ID('dbo.departments')
      AND  name = 'work_type'
      AND  is_nullable = 1
)
BEGIN
    ALTER TABLE dbo.departments ALTER COLUMN work_type NVARCHAR(20) NOT NULL;
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM   sys.default_constraints dc
    JOIN   sys.columns c
           ON c.object_id = dc.parent_object_id
          AND c.column_id = dc.parent_column_id
    WHERE  dc.parent_object_id = OBJECT_ID('dbo.departments')
      AND  c.name = 'work_type'
)
BEGIN
    ALTER TABLE dbo.departments
    ADD CONSTRAINT DF_departments_work_type DEFAULT 'HYBRID' FOR work_type;
END;
GO

/* ============================================================
   2) Shift Modülü
   ============================================================ */
IF OBJECT_ID('dbo.shifts', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.shifts (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        name VARCHAR(100) NOT NULL,
        start_time TIME NOT NULL,
        end_time TIME NOT NULL,
        break_minutes INT NOT NULL CONSTRAINT DF_shifts_break DEFAULT 60,
        grace_minutes INT NOT NULL CONSTRAINT DF_shifts_grace DEFAULT 15,
        work_type VARCHAR(20) NOT NULL CONSTRAINT DF_shifts_work_type DEFAULT 'OFFICE',
        is_active BIT NOT NULL CONSTRAINT DF_shifts_is_active DEFAULT 1,
        created_at DATETIME2 NOT NULL CONSTRAINT DF_shifts_created_at DEFAULT SYSDATETIME(),
        CONSTRAINT CK_shifts_work_type CHECK (work_type IN ('OFFICE', 'REMOTE', 'FIELD', 'HYBRID'))
    );
END;
GO

/* ============================================================
   3) Shift Modülü2
   ============================================================ */
IF OBJECT_ID('dbo.employee_shifts', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.employee_shifts (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        employee_id BIGINT NOT NULL,
        shift_id BIGINT NOT NULL,
        effective_from DATE NOT NULL,
        effective_to DATE NULL,
        is_active BIT NOT NULL CONSTRAINT DF_employee_shifts_is_active DEFAULT 1,
        created_at DATETIME2 NOT NULL CONSTRAINT DF_employee_shifts_created_at DEFAULT SYSDATETIME(),
        CONSTRAINT FK_employee_shifts_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(id),
        CONSTRAINT FK_employee_shifts_shift FOREIGN KEY (shift_id) REFERENCES dbo.shifts(id),
        CONSTRAINT CK_employee_shifts_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IX_employee_shifts_employee_dates'
      AND object_id = OBJECT_ID('dbo.employee_shifts')
)
BEGIN
    CREATE INDEX IX_employee_shifts_employee_dates
        ON dbo.employee_shifts(employee_id, effective_from DESC, effective_to);
END;
GO

-- Insert default shifts
IF NOT EXISTS (SELECT 1 FROM dbo.shifts WHERE name = 'Standard Office')
BEGIN
    INSERT INTO dbo.shifts (name, start_time, end_time, break_minutes, grace_minutes, work_type, is_active)
    VALUES ('Standard Office', '09:00', '18:00', 60, 15, 'OFFICE', 1);
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.shifts WHERE name = 'Early Shift')
BEGIN
    INSERT INTO dbo.shifts (name, start_time, end_time, break_minutes, grace_minutes, work_type, is_active)
    VALUES ('Early Shift', '08:00', '17:00', 60, 10, 'OFFICE', 1);
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.shifts WHERE name = 'Remote Flex')
BEGIN
    INSERT INTO dbo.shifts (name, start_time, end_time, break_minutes, grace_minutes, work_type, is_active)
    VALUES ('Remote Flex', '10:00', '19:00', 60, 20, 'REMOTE', 1);
END;
GO

/* ============================================================
   4) Masraf Harcama Modülleri
   ============================================================ */
IF OBJECT_ID('dbo.expenses', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.expenses (
        id BIGINT IDENTITY(1,1) PRIMARY KEY,
        employee_id BIGINT NOT NULL,
        description VARCHAR(500) NOT NULL,
        amount DECIMAL(10, 2) NOT NULL,
        expense_date DATE NOT NULL,
        category VARCHAR(50) NOT NULL CONSTRAINT DF_expenses_category DEFAULT 'OTHER',
        status VARCHAR(20) NOT NULL CONSTRAINT DF_expenses_status DEFAULT 'PENDING',
        approver_notes TEXT NULL,
        created_at DATETIME2 NOT NULL CONSTRAINT DF_expenses_created_at DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NULL,
        CONSTRAINT FK_expenses_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(id),
        CONSTRAINT CK_expenses_category CHECK (category IN ('TRAVEL', 'MEAL', 'SUPPLIES', 'ACCOMMODATION', 'OTHER')),
        CONSTRAINT CK_expenses_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'REIMBURSED')),
        CONSTRAINT CK_expenses_amount CHECK (amount > 0)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IX_expenses_employee_status'
      AND object_id = OBJECT_ID('dbo.expenses')
)
BEGIN
    CREATE INDEX IX_expenses_employee_status
        ON dbo.expenses(employee_id, status, expense_date DESC);
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IX_expenses_status_date'
      AND object_id = OBJECT_ID('dbo.expenses')
)
BEGIN
    CREATE INDEX IX_expenses_status_date
        ON dbo.expenses(status, expense_date DESC);
END;
GO

/* ============================================================
   5) Proje Modülleri
   ============================================================ */
IF OBJECT_ID('dbo.employee_projects', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.employee_projects (
        project_id BIGINT NOT NULL,
        employee_id BIGINT NOT NULL,
        assigned_role VARCHAR(100) NULL,
        assigned_date DATE NOT NULL CONSTRAINT DF_employee_projects_assigned_date DEFAULT CAST(GETDATE() AS DATE),
        CONSTRAINT PK_employee_projects PRIMARY KEY (project_id, employee_id),
        CONSTRAINT FK_employee_projects_project FOREIGN KEY (project_id) REFERENCES dbo.projects(id),
        CONSTRAINT FK_employee_projects_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IX_employee_projects_employee'
      AND object_id = OBJECT_ID('dbo.employee_projects')
)
BEGIN
    CREATE INDEX IX_employee_projects_employee ON dbo.employee_projects(employee_id);
END;
GO

/* ============================================================
   6) İzin Columnları
   ============================================================ */
IF COL_LENGTH('dbo.leave_requests', 'total_days') IS NULL
BEGIN
    ALTER TABLE dbo.leave_requests ADD total_days INT NULL;
END;
GO

UPDATE dbo.leave_requests
SET    total_days = DATEDIFF(DAY, start_date, end_date) + 1
WHERE  total_days IS NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'first_approver_id') IS NULL
    ALTER TABLE dbo.leave_requests ADD first_approver_id BIGINT NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'first_approval_date') IS NULL
    ALTER TABLE dbo.leave_requests ADD first_approval_date DATETIME NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'first_approval_status') IS NULL
    ALTER TABLE dbo.leave_requests ADD first_approval_status NVARCHAR(20) NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'second_approver_id') IS NULL
    ALTER TABLE dbo.leave_requests ADD second_approver_id BIGINT NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'second_approval_date') IS NULL
    ALTER TABLE dbo.leave_requests ADD second_approval_date DATETIME NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'second_approval_status') IS NULL
    ALTER TABLE dbo.leave_requests ADD second_approval_status NVARCHAR(20) NULL;
GO

IF COL_LENGTH('dbo.leave_requests', 'overall_status') IS NULL
    ALTER TABLE dbo.leave_requests ADD overall_status NVARCHAR(20) NULL;
GO

UPDATE dbo.leave_requests
SET    overall_status = COALESCE(overall_status, status, 'PENDING')
WHERE  overall_status IS NULL;
GO

IF EXISTS (
    SELECT 1
    FROM   sys.columns
    WHERE  object_id = OBJECT_ID('dbo.leave_requests')
      AND  name = 'overall_status'
      AND  is_nullable = 1
)
BEGIN
    ALTER TABLE dbo.leave_requests ALTER COLUMN overall_status NVARCHAR(20) NOT NULL;
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM   sys.default_constraints dc
    JOIN   sys.columns c
           ON c.object_id = dc.parent_object_id
          AND c.column_id = dc.parent_column_id
    WHERE  dc.parent_object_id = OBJECT_ID('dbo.leave_requests')
      AND  c.name = 'overall_status'
)
BEGIN
    ALTER TABLE dbo.leave_requests
    ADD CONSTRAINT DF_leave_requests_overall_status DEFAULT 'PENDING' FOR overall_status;
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'fk_leave_first_approver')
   AND COL_LENGTH('dbo.leave_requests', 'first_approver_id') IS NOT NULL
BEGIN
    ALTER TABLE dbo.leave_requests
        ADD CONSTRAINT fk_leave_first_approver
        FOREIGN KEY (first_approver_id) REFERENCES dbo.employees(id);
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'fk_leave_second_approver')
   AND COL_LENGTH('dbo.leave_requests', 'second_approver_id') IS NOT NULL
BEGIN
    ALTER TABLE dbo.leave_requests
        ADD CONSTRAINT fk_leave_second_approver
        FOREIGN KEY (second_approver_id) REFERENCES dbo.employees(id);
END;
GO

/* ============================================================
   7) İzin Tablo Modülü
   ============================================================ */
IF OBJECT_ID('dbo.leave_approval_workflow', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.leave_approval_workflow (
        id BIGINT PRIMARY KEY IDENTITY(1,1),
        leave_request_id BIGINT NOT NULL,
        approver_id BIGINT NOT NULL,
        approval_level INT NOT NULL,
        action NVARCHAR(20) NOT NULL,
        reason NVARCHAR(MAX) NULL,
        created_at DATETIME NOT NULL CONSTRAINT DF_leave_approval_workflow_created_at DEFAULT GETDATE(),
        CONSTRAINT fk_wf_leave_request FOREIGN KEY (leave_request_id) REFERENCES dbo.leave_requests(id),
        CONSTRAINT fk_wf_approver FOREIGN KEY (approver_id) REFERENCES dbo.employees(id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'idx_wf_leave_request'
      AND object_id = OBJECT_ID('dbo.leave_approval_workflow')
)
BEGIN
    CREATE INDEX idx_wf_leave_request ON dbo.leave_approval_workflow(leave_request_id);
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'idx_wf_approver'
      AND object_id = OBJECT_ID('dbo.leave_approval_workflow')
)
BEGIN
    CREATE INDEX idx_wf_approver ON dbo.leave_approval_workflow(approver_id);
END;
GO

/* ============================================================
   8) Yönetici Bildirimleri
   ============================================================ */
IF OBJECT_ID('dbo.manager_notifications', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.manager_notifications (
        id BIGINT PRIMARY KEY IDENTITY(1,1),
        manager_id BIGINT NOT NULL,
        leave_request_id BIGINT NOT NULL,
        notification_type NVARCHAR(50) NOT NULL,
        is_read BIT NOT NULL CONSTRAINT DF_manager_notifications_is_read DEFAULT 0,
        created_at DATETIME NOT NULL CONSTRAINT DF_manager_notifications_created_at DEFAULT GETDATE(),
        CONSTRAINT fk_notif_manager FOREIGN KEY (manager_id) REFERENCES dbo.employees(id),
        CONSTRAINT fk_notif_leave_request FOREIGN KEY (leave_request_id) REFERENCES dbo.leave_requests(id)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'idx_notif_manager'
      AND object_id = OBJECT_ID('dbo.manager_notifications')
)
BEGIN
    CREATE INDEX idx_notif_manager ON dbo.manager_notifications(manager_id);
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'idx_notif_leave_request'
      AND object_id = OBJECT_ID('dbo.manager_notifications')
)
BEGIN
    CREATE INDEX idx_notif_leave_request ON dbo.manager_notifications(leave_request_id);
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'idx_notif_unread'
      AND object_id = OBJECT_ID('dbo.manager_notifications')
)
BEGIN
    CREATE INDEX idx_notif_unread ON dbo.manager_notifications(manager_id, is_read);
END;
GO

/* ============================================================
   9) Çalışma Alanı tetikleyicileri
   ============================================================ */
IF OBJECT_ID('dbo.trg_create_dept_manager_notification', 'TR') IS NOT NULL
    DROP TRIGGER dbo.trg_create_dept_manager_notification;
GO

CREATE TRIGGER dbo.trg_create_dept_manager_notification
ON dbo.leave_requests
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO dbo.manager_notifications (manager_id, leave_request_id, notification_type)
    SELECT e.manager_id, i.id, 'NEW_REQUEST'
    FROM   inserted i
    JOIN   dbo.employees e ON e.id = i.employee_id
    WHERE  e.manager_id IS NOT NULL;
END;
GO

IF OBJECT_ID('dbo.trg_first_approval', 'TR') IS NOT NULL
    DROP TRIGGER dbo.trg_first_approval;
GO

CREATE TRIGGER dbo.trg_first_approval
ON dbo.leave_approval_workflow
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;

    DECLARE @leave_id       BIGINT;
    DECLARE @action         NVARCHAR(20);
    DECLARE @approver_id    BIGINT;
    DECLARE @approval_level INT;
    DECLARE @hr_manager_id  BIGINT;

    SELECT TOP 1
        @leave_id       = leave_request_id,
        @action         = action,
        @approver_id    = approver_id,
        @approval_level = approval_level
    FROM inserted;

    IF @approval_level = 1
    BEGIN
        UPDATE dbo.leave_requests
        SET first_approver_id     = @approver_id,
            first_approval_date   = GETDATE(),
            first_approval_status = @action,
            overall_status        = CASE WHEN @action = 'REJECTED' THEN 'REJECTED'
                                         ELSE overall_status END
        WHERE id = @leave_id;

        IF @action = 'APPROVED'
        BEGIN
            SELECT TOP 1 @hr_manager_id = e.id
            FROM   dbo.employees e
            JOIN   dbo.departments d ON e.department_id = d.id
            WHERE  d.name = 'Human Resources'
              AND  e.system_role IN ('HR', 'ADMIN', 'MANAGER');

            IF @hr_manager_id IS NULL
                SELECT TOP 1 @hr_manager_id = id
                FROM   dbo.employees
                WHERE  system_role = 'ADMIN';

            IF @hr_manager_id IS NOT NULL
                INSERT INTO dbo.manager_notifications (manager_id, leave_request_id, notification_type)
                VALUES (@hr_manager_id, @leave_id, 'FORWARDED');
        END;

        IF @action = 'REJECTED'
            UPDATE dbo.leave_requests
            SET status = 'REJECTED', overall_status = 'REJECTED'
            WHERE id = @leave_id;
    END;

    IF @approval_level = 2
    BEGIN
        UPDATE dbo.leave_requests
        SET second_approver_id     = @approver_id,
            second_approval_date   = GETDATE(),
            second_approval_status = @action,
            overall_status         = CASE WHEN @action = 'APPROVED' THEN 'APPROVED'
                                          WHEN @action = 'REJECTED' THEN 'REJECTED'
                                          ELSE overall_status END,
            status                 = CASE WHEN @action = 'APPROVED' THEN 'APPROVED'
                                          WHEN @action = 'REJECTED' THEN 'REJECTED'
                                          ELSE status END
        WHERE id = @leave_id;
    END;
END;
GO

IF OBJECT_ID('dbo.trg_update_overall_status', 'TR') IS NOT NULL
    DROP TRIGGER dbo.trg_update_overall_status;
GO

CREATE TRIGGER dbo.trg_update_overall_status
ON dbo.leave_requests
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE lr
    SET    lr.overall_status = i.status
    FROM   dbo.leave_requests lr
    JOIN   inserted i ON lr.id = i.id
    WHERE  lr.overall_status <> i.status
      AND  lr.second_approval_status IS NULL;
END;
GO

PRINT '============================================';
PRINT 'Başarıyla Oluşturuldu!';
PRINT '============================================';
