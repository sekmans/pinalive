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
