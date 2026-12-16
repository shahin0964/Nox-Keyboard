import crypto from 'node:crypto';
import { requireAdmin } from '../_auth.js';
import { getCodes, saveCodes } from '../_store.js';

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (!requireAdmin(req, res)) return;

  if (req.method === 'GET') {
    const codes = await getCodes();
    return res.status(200).json({ codes });
  }

  if (req.method === 'POST') {
    const body = req.body || {};
    const plan = ['monthly', 'yearly', 'lifetime'].includes(body.plan) ? body.plan : 'monthly';
    const maxUses = Math.max(1, Math.min(500, Number(body.maxUses) || 1));
    const customCode = String(body.code || '').trim().toUpperCase();
    const rand = crypto.randomBytes(3).toString('hex').toUpperCase();
    const code = customCode || `NOX-PRO-${rand}`;

    const codes = await getCodes();
    if (codes.some((c) => c.code === code)) {
      return res.status(409).json({ error: 'Code already exists' });
    }

    const entry = {
      code,
      plan,
      maxUses,
      usedCount: 0,
      active: true,
      createdAt: Date.now()
    };
    codes.unshift(entry);
    await saveCodes(codes);
    return res.status(200).json({ ok: true, entry, codes });
  }

  if (req.method === 'DELETE') {
    const code = String(req.query.code || (req.body && req.body.code) || '').trim().toUpperCase();
    if (!code) return res.status(400).json({ error: 'Code required' });
    const codes = await getCodes();
    const next = codes.filter((c) => c.code !== code);
    await saveCodes(next);
    return res.status(200).json({ ok: true, codes: next });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
