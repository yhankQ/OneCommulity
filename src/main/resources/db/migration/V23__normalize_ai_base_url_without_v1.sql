UPDATE oc_ai_provider_config
SET base_url = REPLACE(TRIM(TRAILING '/' FROM base_url), '/v1', ''),
    updated_at = NOW(3)
WHERE LOWER(TRIM(TRAILING '/' FROM base_url)) LIKE '%/v1';
