/**
 * Persistent Cloud Store using Vercel KV / Upstash Redis REST API
 * (Free 1-click add-on in Vercel Storage -> Upstash Redis).
 * Falls back to in-memory store for local preview if KV env vars are not yet set.
 */
const KEY_THEMES = 'nox:cloud_themes';
const KEY_CODES = 'nox:pro_codes';
const KEY_PRO_DEVICES = 'nox:pro_devices';
const KEY_NOTICE = 'nox:app_notice';

const memoryFallback = new Map();

function hasKv() {
  return Boolean(process.env.KV_REST_API_URL && process.env.KV_REST_API_TOKEN);
}

async function kvGet(key, defaultValue) {
  if (!hasKv()) {
    return memoryFallback.has(key) ? memoryFallback.get(key) : defaultValue;
  }
  const res = await fetch(`${process.env.KV_REST_API_URL}/get/${encodeURIComponent(key)}`, {
    headers: { Authorization: `Bearer ${process.env.KV_REST_API_TOKEN}` }
  });
  if (!res.ok) return defaultValue;
  const data = await res.json();
  if (data.result == null) return defaultValue;
  try {
    return typeof data.result === 'string' ? JSON.parse(data.result) : data.result;
  } catch {
    return defaultValue;
  }
}

async function kvSet(key, value) {
  if (!hasKv()) {
    memoryFallback.set(key, value);
    return;
  }
  const serialized = JSON.stringify(value);
  await fetch(`${process.env.KV_REST_API_URL}/set/${encodeURIComponent(key)}`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${process.env.KV_REST_API_TOKEN}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(serialized)
  });
}

export async function getThemes() {
  return kvGet(KEY_THEMES, []);
}

export async function saveThemes(themes) {
  await kvSet(KEY_THEMES, themes);
}

export async function getCodes() {
  return kvGet(KEY_CODES, []);
}

export async function saveCodes(codes) {
  await kvSet(KEY_CODES, codes);
}

export async function getProDevices() {
  return kvGet(KEY_PRO_DEVICES, {});
}

export async function saveProDevices(map) {
  await kvSet(KEY_PRO_DEVICES, map);
}

export async function getNotice() {
  return kvGet(KEY_NOTICE, { enabled: false, title: '', message: '' });
}

export async function saveNotice(notice) {
  await kvSet(KEY_NOTICE, notice);
}

export function isPersistentStorageConfigured() {
  return hasKv();
}
