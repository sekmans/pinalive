/**
 * pinalive lisans API (Cloudflare Worker + D1).
 *
 * Endpoints:
 *   GET  /v1/health              → { ok }
 *   POST /v1/license/verify      → { valid, tier } | { valid:false, reason }
 *
 * Not: foss build bu endpoint'e doğrular (Play build Play Billing kullanır).
 * Gumroad/Lemon Squeezy webhook'u lisans üretir (P5 sonraki adım).
 */

export interface Env {
  DB: D1Database;
  GUMROAD_WEBHOOK_TOKEN?: string;
}

interface VerifyRequest {
  key?: string;
  deviceId?: string;
}

const JSON_HEADERS = { 'content-type': 'application/json' };

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: JSON_HEADERS });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);

    if (request.method === 'GET' && url.pathname === '/v1/health') {
      return json({ ok: true, service: 'pinalive-license' });
    }

    if (request.method === 'POST' && url.pathname === '/v1/license/verify') {
      return handleVerify(request, env);
    }

    if (request.method === 'POST' && url.pathname === '/v1/webhook/gumroad') {
      return handleGumroad(request, env, url);
    }

    return json({ error: 'not_found' }, 404);
  },
};

async function handleVerify(request: Request, env: Env): Promise<Response> {
  let body: VerifyRequest;
  try {
    body = (await request.json()) as VerifyRequest;
  } catch {
    return json({ valid: false, reason: 'bad_request' }, 400);
  }

  const key = (body.key ?? '').trim();
  const deviceId = (body.deviceId ?? '').trim();
  if (!key || !deviceId) {
    return json({ valid: false, reason: 'missing_fields' }, 400);
  }

  const now = Date.now();
  const row = await env.DB.prepare(
    'SELECT key, tier, status, device_id FROM licenses WHERE key = ?',
  )
    .bind(key)
    .first<{ key: string; tier: string; status: string; device_id: string | null }>();

  await env.DB.prepare('INSERT INTO verify_log (key, device_id, result, at) VALUES (?, ?, ?, ?)')
    .bind(key, deviceId, row ? row.status : 'not_found', now)
    .run();

  if (!row) return json({ valid: false, reason: 'not_found' }, 404);
  if (row.status !== 'active') return json({ valid: false, reason: row.status }, 403);

  // Cihaz bağlama: ilk doğrulamada bu cihaza bağla; farklı cihaz reddedilir
  if (row.device_id && row.device_id !== deviceId) {
    return json({ valid: false, reason: 'device_mismatch' }, 409);
  }
  if (!row.device_id) {
    await env.DB.prepare(
      'UPDATE licenses SET device_id = ?, activated_at = ?, last_seen_at = ? WHERE key = ?',
    )
      .bind(deviceId, now, now, key)
      .run();
  } else {
    await env.DB.prepare('UPDATE licenses SET last_seen_at = ? WHERE key = ?').bind(now, key).run();
  }

  return json({ valid: true, tier: row.tier });
}

/**
 * Gumroad satış ping'i (form-encoded). Satın almada lisans anahtarını D1'e 'active' yazar,
 * iade/iptal durumunda 'refunded' yapar. Basit token doğrulaması (?token=...) ile korunur.
 */
async function handleGumroad(request: Request, env: Env, url: URL): Promise<Response> {
  const expected = env.GUMROAD_WEBHOOK_TOKEN;
  if (!expected || url.searchParams.get('token') !== expected) {
    return json({ error: 'unauthorized' }, 401);
  }

  const form = await request.formData();
  const key = String(form.get('license_key') ?? '').trim();
  const email = String(form.get('email') ?? '').trim();
  const refunded = String(form.get('refunded') ?? 'false') === 'true';
  const disputed = String(form.get('disputed') ?? 'false') === 'true';
  if (!key) return json({ error: 'missing_license_key' }, 400);

  const now = Date.now();
  if (refunded || disputed) {
    await env.DB.prepare("UPDATE licenses SET status = 'refunded' WHERE key = ?").bind(key).run();
    return json({ ok: true, status: 'refunded' });
  }

  await env.DB.prepare(
    `INSERT INTO licenses (key, channel, tier, status, email, created_at)
     VALUES (?, 'gumroad', 'pro', 'active', ?, ?)
     ON CONFLICT(key) DO UPDATE SET status = 'active', email = excluded.email`,
  )
    .bind(key, email, now)
    .run();

  return json({ ok: true, status: 'active' });
}
