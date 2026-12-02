-- Bounded context learning: the topic of the knowledge of the area a path belongs to, inside the
-- library (decided by Rafael on 2-12-2026). It is the slug of a section that hangs from the library
-- (mainframe, distributed, tools, ...), or NULL for a path that is only in the catalog.
-- Reversible: ALTER TABLE learning_paths DROP COLUMN topic.

ALTER TABLE learning_paths ADD COLUMN topic VARCHAR(50);

CREATE INDEX ix_learning_paths_topic ON learning_paths (topic);

-- The official courses, which are part of the repository. The courses of the area get their topic
-- from the manifest of the documentation, outside the repository.
UPDATE learning_paths SET topic = 'lifecycle' WHERE slug IN ('fundamentos-qa', 'qa-avanzado');
UPDATE learning_paths SET topic = 'procedures' WHERE slug = 'certificacion-requerimiento';
