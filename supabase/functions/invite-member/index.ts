import { createClient } from "npm:@supabase/supabase-js@2";

function firstKey(single: string, plural: string): string {
  const direct = Deno.env.get(single);
  if (direct) return direct;
  const values = Deno.env.get(plural);
  if (!values) throw new Error(`Missing ${single}`);
  return String(Object.values(JSON.parse(values))[0]);
}

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: cors });
  try {
    const url = Deno.env.get("SUPABASE_URL")!;
    const publishable = firstKey("SUPABASE_ANON_KEY", "SUPABASE_PUBLISHABLE_KEYS");
    const serviceRole = firstKey("SUPABASE_SERVICE_ROLE_KEY", "SUPABASE_SECRET_KEYS");
    const authorization = request.headers.get("Authorization");
    if (!authorization) throw new Error("Missing authorization header");

    const caller = createClient(url, publishable, { global: { headers: { Authorization: authorization } } });
    const admin = createClient(url, serviceRole, { auth: { autoRefreshToken: false, persistSession: false } });
    const { data: { user }, error: userError } = await caller.auth.getUser();
    if (userError || !user) throw new Error("Invalid session");

    const { gymId, memberId, email, fullName } = await request.json();
    const { data: membership } = await caller
      .from("gym_users")
      .select("role")
      .eq("gym_id", gymId)
      .eq("user_id", user.id)
      .single();
    if (membership?.role !== "owner") return new Response("Forbidden", { status: 403, headers: cors });

    const { data: invited, error: inviteError } = await admin.auth.admin.inviteUserByEmail(email, {
      data: { full_name: fullName },
      redirectTo: "forgegym://auth",
    });
    if (inviteError) throw inviteError;

    const userId = invited.user.id;
    const { error: memberError } = await admin.from("members")
      .update({ auth_user_id: userId })
      .eq("id", memberId)
      .eq("gym_id", gymId);
    if (memberError) throw memberError;

    const { error: roleError } = await admin.from("gym_users")
      .upsert({ gym_id: gymId, user_id: userId, role: "member" });
    if (roleError) throw roleError;

    await admin.from("member_invites").upsert({
      gym_id: gymId,
      member_id: memberId,
      email,
      invited_by: user.id,
    }, { onConflict: "gym_id,email" });

    return Response.json({ invited: true }, { headers: cors });
  } catch (error) {
    return Response.json({ error: error instanceof Error ? error.message : "Invite failed" }, { status: 400, headers: cors });
  }
});
