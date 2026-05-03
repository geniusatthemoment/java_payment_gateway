insert into merchants (id, name, api_key, webhook_url, webhook_secret, active, created_at)
values (
    '7f3530d8-5fb8-4e38-8ec6-68f3ddf7e48a',
    'Demo Merchant',
    'demo-merchant-api-key-123',
    'http://localhost:8080/api/v1/demo/merchant/webhooks',
    'demo-webhook-secret-123',
    true,
    now()
);
