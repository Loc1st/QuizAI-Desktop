-- Catalog only: no users rows, credentials, hashes, tokens or HMAC material.
-- Invoke with psql -X -q -A -t -v ON_ERROR_STOP=1 -v expected_database=quizai_v2_dev|quizai_v2_test.
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SET LOCAL statement_timeout = '15s';
SET LOCAL lock_timeout = '3s';
SET LOCAL search_path = public, pg_catalog;

WITH identity AS (
    SELECT current_database() AS database_name, current_user AS current_role,
           session_user AS session_role, pg_get_userbyid(d.datdba) AS database_owner,
           current_schema() AS current_schema,
           current_setting('server_version_num')::int AS server_version_num,
           inet_server_addr()::text AS server_address, inet_server_port() AS server_port,
           current_database() = :'expected_database' AND current_user = :'expected_database'
             AND session_user = current_user AND pg_get_userbyid(d.datdba) = current_user
             AND current_schema() = 'public'
             AND current_setting('server_version_num')::int / 10000 = 18
             AND (inet_server_addr() <<= '127.0.0.0/8'::inet OR inet_server_addr() = '::1'::inet)
             AND inet_server_port() = 5432 AND NOT r.rolsuper AND NOT r.rolcreatedb
             AND NOT r.rolcreaterole AND NOT r.rolreplication AND NOT r.rolbypassrls AS identity_ok,
           r.rolsuper, r.rolcreatedb, r.rolcreaterole, r.rolreplication, r.rolbypassrls,
           has_database_privilege(current_user, d.oid, 'CONNECT') AS can_connect
    FROM pg_database d JOIN pg_roles r ON r.rolname = current_user
    WHERE d.datname = current_database()
), counts AS (
    SELECT count(*) FILTER (WHERE k.contype = 'p') AS pk,
           count(*) FILTER (WHERE k.contype = 'f') AS fk,
           count(*) FILTER (WHERE k.contype = 'u') AS uq,
           count(*) FILTER (WHERE k.contype = 'c') AS ck
    FROM pg_constraint k JOIN pg_class t ON t.oid = k.conrelid
    JOIN pg_namespace n ON n.oid = t.relnamespace
    WHERE n.nspname = 'public' AND t.relname <> 'flyway_schema_history'
)
SELECT json_build_object(
    'identity', (SELECT row_to_json(i) FROM identity i),
    'transaction_read_only', current_setting('transaction_read_only'),
    'schema_owner_ok', (SELECT pg_get_userbyid(nspowner) IN ('pg_database_owner', current_user)
                        FROM pg_namespace WHERE nspname = 'public'),
    'schema_owner', (SELECT pg_get_userbyid(nspowner) FROM pg_namespace WHERE nspname = 'public'),
    'schema_usage', has_schema_privilege(current_user, 'public', 'USAGE'),
    'schema_create', has_schema_privilege(current_user, 'public', 'CREATE'),
    'business_tables', (SELECT coalesce(json_agg(table_name ORDER BY table_name), '[]'::json)
                       FROM information_schema.tables WHERE table_schema = 'public'
                       AND table_type = 'BASE TABLE' AND table_name <> 'flyway_schema_history'),
    'foreign_owners', (SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                      WHERE n.nspname = 'public' AND pg_get_userbyid(c.relowner) <> current_user
                      AND c.relkind IN ('r', 'v', 'm', 'S', 'f')),
    'unexpected_schemas', (SELECT count(*) FROM pg_namespace
                          WHERE nspname NOT IN ('public', 'information_schema') AND nspname NOT LIKE 'pg_%'),
    'counts', (SELECT row_to_json(c) FROM counts c),
    'enabled_triggers', (SELECT count(*) FROM pg_trigger t JOIN pg_class c ON c.oid = t.tgrelid
                        JOIN pg_namespace n ON n.oid = c.relnamespace
                        WHERE n.nspname = 'public' AND NOT t.tgisinternal AND t.tgenabled = 'O'),
    'owned_functions', (SELECT count(*) FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
                        WHERE n.nspname = 'public' AND pg_get_userbyid(p.proowner) = current_user),
    'users_columns', (SELECT coalesce(json_agg(row_to_json(c) ORDER BY c.ordinal_position), '[]'::json)
                      FROM (SELECT column_name, data_type, is_nullable, column_default, ordinal_position
                            FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'users') c),
    'check_constraints', (SELECT coalesce(json_agg(row_to_json(c) ORDER BY c.table_name, c.constraint_name), '[]'::json)
                         FROM (SELECT t.relname AS table_name, k.conname AS constraint_name,
                                      k.convalidated AS validated, pg_get_constraintdef(k.oid, true) AS definition
                               FROM pg_constraint k JOIN pg_class t ON t.oid = k.conrelid
                               JOIN pg_namespace n ON n.oid = t.relnamespace
                               WHERE n.nspname = 'public' AND t.relname <> 'flyway_schema_history' AND k.contype = 'c') c),
    'users_indexes', (SELECT coalesce(json_agg(row_to_json(i) ORDER BY i.indexname), '[]'::json)
                     FROM (SELECT indexname, indexdef FROM pg_indexes
                           WHERE schemaname = 'public' AND tablename = 'users') i)
);

SELECT to_regclass('public.flyway_schema_history') IS NOT NULL AS has_history \gset
\if :has_history
SELECT json_build_object('history', coalesce(json_agg(row_to_json(h) ORDER BY h.installed_rank), '[]'::json))
FROM (SELECT installed_rank, version, type, script, checksum, success
      FROM public.flyway_schema_history ORDER BY installed_rank) h;
\else
SELECT json_build_object('history', NULL);
\endif
ROLLBACK;
