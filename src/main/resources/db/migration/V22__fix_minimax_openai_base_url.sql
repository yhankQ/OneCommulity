UPDATE oc_ai_provider_config
SET base_url = 'https://api.minimaxi.com/v1',
    updated_at = NOW(3)
WHERE provider_code = 'MINIMAX'
  AND (
    base_url IS NULL
    OR TRIM(base_url) = ''
    OR base_url = 'https://api.minimax.chat/v1'
    OR base_url = 'https://api.minimax.io/v1'
  );
