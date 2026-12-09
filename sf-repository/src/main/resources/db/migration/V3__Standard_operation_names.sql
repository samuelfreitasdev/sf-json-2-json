-- Rewrites the stored specs to the spec format of 1.1.0:
--   * a constant mapping ({"additionalTransform": {"constantSourceValue": X}}) becomes {"constant": X};
--   * any other additionalTransform becomes "operation", with "constantSourceValue" as "operand"
--     and "sourcePath" as "operandPath";
--   * operators get their standard names (RHS_SUB is SUBTRACT, LHS_SUB is SUBTRACT_FROM, ...).
CREATE FUNCTION PG_TEMP.MIGRATE_MAPPING(MAPPING JSONB) RETURNS JSONB AS
$$
SELECT CASE
           WHEN T IS NULL OR JSONB_TYPEOF(T) <> 'object' THEN MAPPING - 'additionalTransform'
           WHEN COALESCE(T ->> 'operator', '') = '' THEN
               (MAPPING - 'additionalTransform')
                   || JSONB_STRIP_NULLS(JSONB_BUILD_OBJECT('constant', T -> 'constantSourceValue'))
           ELSE
               (MAPPING - 'additionalTransform')
                   || JSONB_BUILD_OBJECT('operation', JSONB_STRIP_NULLS(JSONB_BUILD_OBJECT(
                       'operator', CASE T ->> 'operator'
                                       WHEN 'RHS_STRING_CONCAT' THEN 'CONCAT'
                                       WHEN 'LHS_STRING_CONCAT' THEN 'PREPEND'
                                       WHEN 'RHS_SUB' THEN 'SUBTRACT'
                                       WHEN 'LHS_SUB' THEN 'SUBTRACT_FROM'
                                       WHEN 'MUL' THEN 'MULTIPLY'
                                       WHEN 'RHS_DIV' THEN 'DIVIDE'
                                       WHEN 'LHS_DIV' THEN 'DIVIDE_INTO'
                                       WHEN 'TO_ISO8601' THEN 'TO_ISO_8601'
                                       WHEN 'TO_EPOCHMILLIS' THEN 'TO_EPOCH_MILLIS'
                                       ELSE T ->> 'operator'
                           END,
                       'operand', T -> 'constantSourceValue',
                       'operandPath', T -> 'sourcePath')))
           END
FROM (SELECT MAPPING -> 'additionalTransform' AS T) AS TRANSFORM
$$ LANGUAGE SQL IMMUTABLE;

UPDATE SPECIFICATION
SET SPECIFICATION = JSONB_SET(
        SPECIFICATION::JSONB, '{pathMappings}',
        (SELECT COALESCE(JSONB_AGG(PG_TEMP.MIGRATE_MAPPING(M.MAPPING) ORDER BY M.POSITION), '[]')
         FROM JSONB_ARRAY_ELEMENTS(SPECIFICATION::JSONB -> 'pathMappings')
                  WITH ORDINALITY AS M(MAPPING, POSITION)))::JSON
WHERE JSONB_TYPEOF(SPECIFICATION::JSONB -> 'pathMappings') = 'array';
