-- Test data for Admin Workflow Sprint 4
-- Run this in your PostgreSQL database

-- Create applications table if not exists (should already exist)
CREATE TABLE IF NOT EXISTS applications (
    id VARCHAR(255) PRIMARY KEY,
    applicant_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    assigned_agent VARCHAR(255),
    priority_score FLOAT,
    is_urgent BOOLEAN DEFAULT false,
    fields_completed INTEGER DEFAULT 0,
    total_fields INTEGER DEFAULT 10,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Create audit_logs table if not exists (should already exist)
CREATE TABLE IF NOT EXISTS audit_logs (
    id VARCHAR(255) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    actor_id VARCHAR(255) NOT NULL,
    action VARCHAR(255) NOT NULL,
    target_type VARCHAR(255) NOT NULL,
    target_id VARCHAR(255) NOT NULL,
    data TEXT,
    timestamp TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Insert test applications
INSERT INTO applications (id, applicant_name, email, phone, status, priority_score, is_urgent, fields_completed, total_fields, created_at, updated_at) VALUES 
('app-001', 'John Doe', 'john@example.com', '+1234567890', 'PENDING', 0.75, false, 8, 10, NOW(), NOW()),
('app-002', 'Jane Smith', 'jane@example.com', '+0987654321', 'PENDING', 0.82, true, 9, 10, NOW(), NOW()),
('app-003', 'Bob Johnson', 'bob@example.com', '+1122334455', 'IN_REVIEW', 0.65, false, 7, 10, NOW() - INTERVAL '2 days', NOW()),
('app-004', 'Alice Brown', 'alice@example.com', '+5566778899', 'PENDING', 0.45, false, 5, 10, NOW() - INTERVAL '5 days', NOW()),
('app-005', 'Charlie Wilson', 'charlie@example.com', '+9988776655', 'ACCEPTED', 0.92, true, 10, 10, NOW() - INTERVAL '1 day', NOW())
ON CONFLICT (id) DO UPDATE SET
    applicant_name = EXCLUDED.applicant_name,
    email = EXCLUDED.email,
    phone = EXCLUDED.phone,
    status = EXCLUDED.status,
    priority_score = EXCLUDED.priority_score,
    is_urgent = EXCLUDED.is_urgent,
    fields_completed = EXCLUDED.fields_completed,
    total_fields = EXCLUDED.total_fields,
    updated_at = NOW();

-- Update app-003 to be assigned to agent1
UPDATE applications SET assigned_agent = 'agent1' WHERE id = 'app-003';
UPDATE applications SET assigned_agent = 'agent2' WHERE id = 'app-005';

-- Insert some audit log entries
INSERT INTO audit_logs (actor_id, action, target_type, target_id, data) VALUES 
('agent1', 'CLAIM', 'APPLICATION', 'app-003', '{"previousAgent": "none"}'),
('agent1', 'ACCEPT', 'APPLICATION', 'app-005', '{"previousStatus": "IN_REVIEW", "newStatus": "ACCEPTED", "note": "All documents verified"}'),
('system', 'CREATE', 'APPLICATION', 'app-001', '{"source": "web_form"}'),
('system', 'CREATE', 'APPLICATION', 'app-002', '{"source": "web_form", "urgent": true}');

-- Verify the data
SELECT 'Applications created:' as info, COUNT(*) as count FROM applications;
SELECT 'Audit logs created:' as info, COUNT(*) as count FROM audit_logs;

-- Show sample data
SELECT id, applicant_name, status, priority_score, is_urgent, assigned_agent FROM applications ORDER BY priority_score DESC;
