import crypto from 'node:crypto';

const TOKEN_TTL_MS = 1000 * 60 * 60 * 24 * 7; // 7 days

function getSecret() {
  return process.env.ADMIN_JWT_SECRET || process.env.ADMIN_PASSWORD || '';
}

export function verifyPassword(inputPassword) {
  const expected = process.env.ADMIN_PASSWORD || '';
  if (!expected || typeof inputPassword !== 'string') return false;
  const a = Buffer.from(inputPassword);
  const b = Buffer.from(expected);
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

export function issueAdminToken() {
  const secret = getSecret();
  if (!secret) throw new Error('ADMIN_PASSWORD not configured on Vercel');
  const payload = Buffer.from(JSON.stringify({
    role: 'admin',
    exp: Date.now() + TOKEN_TTL_MS
  })).toString('base64url');
  const sig = crypto.createHmac('sha256', secret).update(payload).digest('base64url');
  return `${payload}.${sig}`;
}

export function requireAdmin(req, res) {
  const secret = getSecret();
  if (!secret) {
    res.status(500).json({ error: 'Server ADMIN_PASSWORD is not configured in Vercel Environment Variables.' });
    return false;
  }
  const authHeader = req.headers.authorization || '';
  const token = authHeader.startsWith('Bearer ') ? authHeader.slice(7).trim() : '';
  const parts = token.split('.');
  if (parts.length !== 2) {
    res.status(401).json({ error: 'Unauthorized' });
    return false;
  }
  const [payloadB64, sig] = parts;
  const expectedSig = crypto.createHmac('sha256', secret).update(payloadB64).digest('base64url');
  const a = Buffer.from(sig);
  const b = Buffer.from(expectedSig);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
    res.status(401).json({ error: 'Invalid admin token' });
    return false;
  }
  try {
    const payload = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8'));
    if (payload.role !== 'admin' || Date.now() > payload.exp) {
      res.status(401).json({ error: 'Session expired' });
      return false;
    }
    return true;
  } catch {
    res.status(401).json({ error: 'Invalid token payload' });
    return false;
  }
}
