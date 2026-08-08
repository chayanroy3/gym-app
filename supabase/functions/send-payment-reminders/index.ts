import { createClient } from "npm:@supabase/supabase-js@2";

function secretKey(): string {
  const legacy = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (legacy) return legacy;
  const values = Deno.env.get("SUPABASE_SECRET_KEYS");
  if (!values) throw new Error("Missing Supabase server key");
  return String(Object.values(JSON.parse(values))[0]);
}

Deno.serve(async (request) => {
  const expected = Deno.env.get("CRON_SECRET");
  if (expected && request.headers.get("x-cron-secret") !== expected) {
    return new Response("Forbidden", { status: 403 });
  }

  const url = Deno.env.get("SUPABASE_URL")!;
  const serviceRole = secretKey();
  const deliveryWebhook = Deno.env.get("REMINDER_WEBHOOK_URL");
  const admin = createClient(url, serviceRole, { auth: { autoRefreshToken: false, persistSession: false } });

  const { data: jobs, error } = await admin.from("reminder_jobs")
    .select("id, gym_id, member_id, subscriptions(ends_on), members(full_name, phone, whatsapp), gyms(name, gym_settings(reminder_template))")
    .eq("status", "pending")
    .lte("scheduled_for", new Date().toISOString().slice(0, 10))
    .limit(50);
  if (error) return Response.json({ error: error.message }, { status: 500 });
  if (!deliveryWebhook) return Response.json({ queued: jobs.length, delivered: 0, note: "REMINDER_WEBHOOK_URL is not configured" });

  let delivered = 0;
  for (const job of jobs) {
    const member = job.members as { full_name: string; phone: string; whatsapp?: string };
    const subscription = job.subscriptions as { ends_on: string };
    const gym = job.gyms as {
      name: string;
      gym_settings: { reminder_template: string } | Array<{ reminder_template: string }>;
    };
    const settings = Array.isArray(gym.gym_settings) ? gym.gym_settings[0] : gym.gym_settings;
    const template = settings?.reminder_template ?? "Hi {name}, your membership at {gym} is due on {date}.";
    const message = template
      .replaceAll("{name}", member.full_name)
      .replaceAll("{date}", subscription.ends_on)
      .replaceAll("{gym}", gym.name);
    try {
      const response = await fetch(deliveryWebhook, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ to: member.whatsapp ?? member.phone, message, jobId: job.id }),
      });
      if (!response.ok) throw new Error(`Provider returned ${response.status}`);
      await admin.from("reminder_jobs").update({ status: "sent", sent_at: new Date().toISOString() }).eq("id", job.id);
      delivered++;
    } catch (sendError) {
      await admin.from("reminder_jobs").update({
        status: "failed",
        last_error: sendError instanceof Error ? sendError.message : "Delivery failed",
      }).eq("id", job.id);
    }
  }
  return Response.json({ queued: jobs.length, delivered });
});
