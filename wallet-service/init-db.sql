-- =============================================================================
-- Wallet Service - Database Initialization Script
-- =============================================================================
-- This script is executed when the PostgreSQL container is first created.
-- It sets up the database schema and initial configuration.

-- Create extension for UUID generation (if not using Java-generated UUIDs)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Grant all privileges to the application user
GRANT ALL PRIVILEGES ON DATABASE walletdb TO postgres;

-- Log initialization
DO $$
BEGIN
    RAISE NOTICE 'Database initialization completed successfully';
END $$;
