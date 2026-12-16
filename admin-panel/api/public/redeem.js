import { getCodes, getProDevices, saveCodes, saveProDevices } from '../_store.js';

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'Method not allowed' });

  const body = req.body || {};
  const inputCode = String(body.code || '').trim().toUpperCase();
  const deviceId = String(body.deviceId || '').trim();
  if (!inputCode || !deviceId) {
    return res.status(400).json({ error: 'Code and deviceId are required' });
  }

  const codes = await getCodes();
  const found = codes.find((c) => c.code === inputCode && c.active);
  if (!found) {
    return res.status(404).json({ error: 'Invalid or expired Pro code' });
  }
  if (found.usedCount >= found.maxUses) {
    return res.status(410).json({ error: 'This code has already reached its usage limit' });
  }

  const now = Date.now();
  const expiresAt = found.plan === 'lifetime'
    ? 0
    : found.plan === 'yearly'
      ? now + 365 * 24 * 3600 * 1000
      : now + 30 * 24 * 3600 * 1000;

  found.usedCount += 1;
  if (found.usedCount >= found.maxUses) found.active = false;
  await saveCodes(codes);

  const devices = await getProDevices();
  devices[deviceId] = {
    plan: found.plan,
    code: found.code,
    activatedAt: now,
    expiresAt
  };
  await saveProDevices(devices);

  return res.status(200).json({
    ok: true,
    plan: found.plan,
    expiresAt
  });
}
