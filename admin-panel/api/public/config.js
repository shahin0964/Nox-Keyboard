import { getNotice, getThemes } from '../_store.js';

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'GET') return res.status(405).json({ error: 'Method not allowed' });

  const [themes, notice] = await Promise.all([getThemes(), getNotice()]);
  res.setHeader('Cache-Control', 's-maxage=60, stale-while-revalidate=300');
  return res.status(200).json({
    app: 'com.nox.keyboard',
    updatedAt: Date.now(),
    themes,
    notice
  });
}
