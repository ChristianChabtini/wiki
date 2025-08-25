-- Sample data for testing
INSERT INTO items (name, description, status, created_date, updated_date) VALUES
('Sample Item 1', 'This is a sample item for testing the list view', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Sample Item 2', 'Another sample item with different status', 'PENDING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Sample Item 3', 'Completed sample item', 'COMPLETED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Sample Item 4', 'Inactive sample item', 'INACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('Sample Item 5', 'Archived sample item', 'ARCHIVED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Insert more sample data for pagination testing
INSERT INTO items (name, description, status, created_date, updated_date) 
SELECT 
    'Generated Item ' || generate_series,
    'Auto-generated item for testing pagination and search functionality - ' || generate_series,
    CASE (generate_series % 5)
        WHEN 0 THEN 'ACTIVE'
        WHEN 1 THEN 'PENDING'
        WHEN 2 THEN 'COMPLETED'
        WHEN 3 THEN 'INACTIVE'
        ELSE 'ARCHIVED'
    END,
    CURRENT_TIMESTAMP - (generate_series || ' days')::INTERVAL,
    CURRENT_TIMESTAMP
FROM generate_series(1, 50);