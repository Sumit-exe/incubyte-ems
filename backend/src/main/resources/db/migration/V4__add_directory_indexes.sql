-- Serves the first pages of the directory in order, without sorting everyone.
CREATE INDEX employee_name_idx ON employee (full_name, id);
CREATE INDEX employee_hire_date_idx ON employee (hire_date, id);

-- Finds text anywhere in a value; an ordinary index only helps with the start of it.
-- fastupdate is off so the index is ready right after a bulk load, not only after a vacuum.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX employee_search_idx ON employee
    USING gin (full_name gin_trgm_ops, email gin_trgm_ops, employee_code gin_trgm_ops)
    WITH (fastupdate = off);
