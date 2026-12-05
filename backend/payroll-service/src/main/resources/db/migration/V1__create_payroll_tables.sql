CREATE TABLE salary_records (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    base_salary NUMERIC(15, 2) NOT NULL CHECK (base_salary > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'MAD',
    start_date DATE NOT NULL,
    end_date DATE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_salary_dates CHECK (end_date IS NULL OR end_date >= start_date)
);
CREATE INDEX idx_salary_employee ON salary_records(employee_id);
CREATE INDEX idx_salary_status_dates ON salary_records(status, start_date, end_date);

CREATE TABLE payroll_runs (
    id BIGSERIAL PRIMARY KEY,
    period VARCHAR(7) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    employee_count INTEGER NOT NULL DEFAULT 0,
    total_gross NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_bonuses NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_deductions NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_absence_deductions NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_net NUMERIC(18, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL DEFAULT 'MAD',
    created_by VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    calculated_at TIMESTAMPTZ,
    validated_at TIMESTAMPTZ,
    validated_by VARCHAR(160),
    published_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE payslips (
    id BIGSERIAL PRIMARY KEY,
    payroll_run_id BIGINT NOT NULL REFERENCES payroll_runs(id) ON DELETE CASCADE,
    employee_id BIGINT NOT NULL,
    period VARCHAR(7) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    base_salary NUMERIC(15, 2) NOT NULL,
    gross_salary NUMERIC(15, 2) NOT NULL,
    bonuses NUMERIC(15, 2) NOT NULL DEFAULT 0,
    deductions NUMERIC(15, 2) NOT NULL DEFAULT 0,
    absence_deductions NUMERIC(15, 2) NOT NULL DEFAULT 0,
    net_salary NUMERIC(15, 2) NOT NULL,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL,
    employee_snapshot TEXT NOT NULL,
    CONSTRAINT uk_payslip_payroll_employee UNIQUE(payroll_run_id, employee_id)
);
CREATE INDEX idx_payslip_employee_period ON payslips(employee_id, period DESC);
CREATE INDEX idx_payslip_payroll ON payslips(payroll_run_id);

CREATE TABLE payroll_absences (
    id BIGSERIAL PRIMARY KEY,
    source_type VARCHAR(20) NOT NULL,
    source_record_id VARCHAR(100) NOT NULL,
    source_event_id UUID NOT NULL,
    employee_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    paid BOOLEAN NOT NULL,
    deduction_eligible BOOLEAN NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_payroll_absence_source UNIQUE (source_type, source_record_id),
    CONSTRAINT uk_payroll_absence_event UNIQUE (source_event_id),
    CONSTRAINT ck_payroll_absence_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_payroll_absence_source CHECK (source_type IN ('LEAVE', 'ABSENCE'))
);
CREATE INDEX idx_payroll_absence_employee_dates
    ON payroll_absences(employee_id, start_date, end_date, active, paid);
