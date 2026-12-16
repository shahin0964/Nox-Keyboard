import { requireAdmin } from '../_auth.js';
import { getNotice, saveNotice } from '../_store.js';

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (!requireAdmin(req, res)) return;

  if (req.method === 'GET') {
    const notice = await getNotice();
    return res.status(200).json({ notice });
  }

  if (req.method === 'POST') {
    const body = req.body || {};
    const notice = {
      enabled: Boolean(body.enabled),
      title: String(body.title || '').trim(),
      message: String(body.message || '').trim(),
      updatedAt: Date.now()
    };
    await saveNotice(notice);
    return res.status(200).json({ ok: true, notice });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
