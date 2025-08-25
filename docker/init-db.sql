-- Database initialization script

-- Create database if it doesn't exist
CREATE DATABASE IF NOT EXISTS listviewdb;

-- Create user if it doesn't exist
DO
$do$
BEGIN
   IF NOT EXISTS (
      SELECT FROM pg_catalog.pg_roles
      WHERE  rolname = 'listview_user') THEN

      CREATE ROLE listview_user LOGIN PASSWORD 'listview_pass';
   END IF;
END
$do$;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE listviewdb TO listview_user;

-- Connect to the database
\c listviewdb;

-- Grant schema privileges
GRANT ALL ON SCHEMA public TO listview_user;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO listview_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO listview_user;