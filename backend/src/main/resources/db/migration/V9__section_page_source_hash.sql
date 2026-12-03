-- Bounded context content: hash of the file each theory page was loaded from (load_pages).
-- A file that did not change since the last load is not written again. Empty for pages that
-- were never loaded from a file. Reversible: ALTER TABLE section_pages DROP COLUMN source_hash.

ALTER TABLE section_pages ADD COLUMN source_hash VARCHAR(64) NOT NULL DEFAULT '';
