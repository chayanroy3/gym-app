-- Run after deploying `send-payment-reminders` and setting CRON_SECRET in Vault.
-- 03:30 UTC = 09:00 Asia/Kolkata.
select cron.schedule(
  'forge-gym-queue-reminders',
  '25 3 * * *',
  $$ select public.queue_due_payment_reminders(); $$
);

-- Store these once in Vault before scheduling delivery:
-- select vault.create_secret('https://PROJECT_REF.supabase.co', 'project_url');
-- select vault.create_secret('YOUR_PUBLISHABLE_KEY', 'publishable_key');
-- select vault.create_secret('A_LONG_RANDOM_VALUE', 'cron_secret');
select cron.schedule(
  'forge-gym-send-reminders',
  '30 3 * * *',
  $$
    select net.http_post(
      url := (select decrypted_secret from vault.decrypted_secrets where name = 'project_url') || '/functions/v1/send-payment-reminders',
      headers := jsonb_build_object(
        'Content-Type', 'application/json',
        'Authorization', 'Bearer ' || (select decrypted_secret from vault.decrypted_secrets where name = 'publishable_key'),
        'x-cron-secret', (select decrypted_secret from vault.decrypted_secrets where name = 'cron_secret')
      ),
      body := '{}'::jsonb
    );
  $$
);

