-- Rewrites the stored specs to the spec format of 3.0.0:
--   * "pathMappings" becomes "mappings", and each mapping's "lookupTable" becomes "lookup";
--   * "lookupTables", a list of {"tableName": N, "tableData": T}, becomes "lookups", an object
--     with each table under its name: {N: T}.
CREATE FUNCTION PG_TEMP.RENAME_LOOKUP_FIELD(MAPPING JSONB) RETURNS JSONB AS
$$
SELECT CASE
           WHEN JSONB_TYPEOF(MAPPING) = 'object' AND MAPPING ? 'lookupTable'
               THEN (MAPPING - 'lookupTable') || JSONB_BUILD_OBJECT('lookup', MAPPING -> 'lookupTable')
           ELSE MAPPING
           END
$$ LANGUAGE SQL IMMUTABLE;

CREATE FUNCTION PG_TEMP.RENAME_SPEC_FIELDS(SPEC JSONB) RETURNS JSONB AS
$$
SELECT (SPEC - 'pathMappings' - 'lookupTables')
           || CASE
                  WHEN JSONB_TYPEOF(SPEC -> 'pathMappings') = 'array' THEN JSONB_BUILD_OBJECT(
                          'mappings',
                          (SELECT COALESCE(JSONB_AGG(PG_TEMP.RENAME_LOOKUP_FIELD(M.MAPPING) ORDER BY M.POSITION), '[]')
                           FROM JSONB_ARRAY_ELEMENTS(SPEC -> 'pathMappings') WITH ORDINALITY AS M(MAPPING, POSITION)))
                  ELSE '{}'
           END
           || CASE
                  WHEN JSONB_TYPEOF(SPEC -> 'lookupTables') = 'array' THEN JSONB_BUILD_OBJECT(
                          'lookups',
                          (SELECT COALESCE(JSONB_OBJECT_AGG(T.LOOKUP ->> 'tableName',
                                                            COALESCE(T.LOOKUP -> 'tableData', '{}')
                                                            ORDER BY T.POSITION), '{}')
                           FROM JSONB_ARRAY_ELEMENTS(SPEC -> 'lookupTables') WITH ORDINALITY AS T(LOOKUP, POSITION)
                           WHERE T.LOOKUP ->> 'tableName' IS NOT NULL))
                  ELSE '{}'
           END
$$ LANGUAGE SQL IMMUTABLE;

UPDATE SPECIFICATION
SET SPECIFICATION = PG_TEMP.RENAME_SPEC_FIELDS(SPECIFICATION::JSONB)::JSON
WHERE JSONB_TYPEOF(SPECIFICATION::JSONB) = 'object';

-- Flyway runs every migration in one session, where pg_temp functions outlive their script.
DROP FUNCTION PG_TEMP.RENAME_SPEC_FIELDS(JSONB);
DROP FUNCTION PG_TEMP.RENAME_LOOKUP_FIELD(JSONB);
