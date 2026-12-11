-- Add location and TIRA fields to branches table
ALTER TABLE branches ADD COLUMN IF NOT EXISTS region VARCHAR(100);
ALTER TABLE branches ADD COLUMN IF NOT EXISTS district VARCHAR(100);
ALTER TABLE branches ADD COLUMN IF NOT EXISTS tira_sales_point_code VARCHAR(20);
ALTER TABLE branches ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE branches ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;

-- Create indexes for common queries
CREATE INDEX IF NOT EXISTS idx_branches_region ON branches(region);
CREATE INDEX IF NOT EXISTS idx_branches_tira_code ON branches(tira_sales_point_code);
CREATE INDEX IF NOT EXISTS idx_branches_coordinates ON branches(latitude, longitude) WHERE latitude IS NOT NULL AND longitude IS NOT NULL;