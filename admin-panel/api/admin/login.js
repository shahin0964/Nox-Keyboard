import { issueAdminToken, verifyPassword } from '../_auth.js';
import { isPersistentStorageConfigured } from '../_store.js';

export default async function handler(req, res) {
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'Method not allowed' });

  const { password } = req.body || {};
  if (!verifyPassword(password)) {
    return res.status(401).json({ error: 'Wrong admin password' });
  }
  const token = issueAdminToken();
  return res.status(200).json({
    ok: true,
    token,
    persistentStorage: isPersistentStorageConfigured()
  });
}
