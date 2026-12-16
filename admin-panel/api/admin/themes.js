import { requireAdmin } from '../_auth.js';
import { getThemes, saveThemes } from '../_store.js';

function normalizeTheme(body, idx = 0) {
  const name = String(body.name || '').trim();
  if (!name) return null;
  const id = String(body.id || `cloud_${Date.now()}_${idx}`).replace(/[^a-zA-Z0-9_-]/g, '');
  return {
    id: id.startsWith('cloud_') ? id : `cloud_${id}`,
    name,
    isPro: Boolean(body.isPro),
    keyboardBg: String(body.keyboardBg || '#0B1024'),
    topBarBg: String(body.topBarBg || body.keyboardBg || '#0E1530'),
    keyBg: String(body.keyBg || '#1D274D'),
    keyPressedBg: String(body.keyPressedBg || body.actionKeyBg || '#3B82F6'),
    functionalKeyBg: String(body.functionalKeyBg || body.keyBg || '#161E3D'),
    actionKeyBg: String(body.actionKeyBg || '#06B6D4'),
    actionKeyText: String(body.actionKeyText || '#FFFFFF'),
    keyText: String(body.keyText || '#F8FAFC'),
    hintText: String(body.hintText || '#93C5FD'),
    dividerColor: String(body.dividerColor || body.actionKeyBg || '#38BDF8'),
    isDark: body.isDark !== false,
    is3d: body.is3d !== false,
    isPure3dGlossy: body.isPure3dGlossy !== false,
    animatedStyle: body.animatedStyle ? String(body.animatedStyle) : null,
    createdAt: Date.now()
  };
}

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (!requireAdmin(req, res)) return;

  if (req.method === 'GET') {
    const themes = await getThemes();
    return res.status(200).json({ themes });
  }

  if (req.method === 'POST') {
    const body = req.body || {};
    const incomingRaw = Array.isArray(body)
      ? body
      : Array.isArray(body.themes)
        ? body.themes
        : [body];

    const normalized = incomingRaw
      .map((item, idx) => normalizeTheme(item || {}, idx))
      .filter(Boolean);

    if (normalized.length === 0) {
      return res.status(400).json({ error: 'Valid theme name is required' });
    }

    const existing = await getThemes();
    const incomingIds = new Set(normalized.map((t) => t.id));
    const merged = [...normalized, ...existing.filter((t) => !incomingIds.has(t.id))];
    await saveThemes(merged);
    return res.status(200).json({ ok: true, added: normalized.length, themes: merged });
  }

  if (req.method === 'DELETE') {
    const id = String(req.query.id || (req.body && req.body.id) || '').trim();
    if (!id) return res.status(400).json({ error: 'Theme id required' });
    const themes = await getThemes();
    const next = themes.filter((t) => t.id !== id);
    await saveThemes(next);
    return res.status(200).json({ ok: true, themes: next });
  }

  return res.status(405).json({ error: 'Method not allowed' });
}
