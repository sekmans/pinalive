-- pinalive lisans veritabanı (Cloudflare D1)

CREATE TABLE IF NOT EXISTS licenses (
  key           TEXT PRIMARY KEY,      -- lisans anahtarı (Gumroad/Lemon Squeezy'den)
  channel       TEXT NOT NULL,         -- 'gumroad' | 'lemonsqueezy' | 'manual'
  tier          TEXT NOT NULL DEFAULT 'pro',
  status        TEXT NOT NULL DEFAULT 'active',  -- 'active' | 'refunded' | 'disabled'
  email         TEXT,
  created_at    INTEGER NOT NULL,
  -- Cihaz bağlama (tek lisans = sınırlı cihaz): ilk doğrulamada yazılır
  device_id     TEXT,
  activated_at  INTEGER,
  last_seen_at  INTEGER
);

CREATE INDEX IF NOT EXISTS idx_licenses_status ON licenses(status);

-- Doğrulama denemesi günlüğü (kötüye kullanım tespiti)
CREATE TABLE IF NOT EXISTS verify_log (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  key        TEXT,
  device_id  TEXT,
  result     TEXT,
  at         INTEGER NOT NULL
);
