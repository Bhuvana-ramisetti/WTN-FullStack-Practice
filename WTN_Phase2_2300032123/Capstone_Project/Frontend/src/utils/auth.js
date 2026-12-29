export const VALID_ROLES = ['ADMIN', 'MANAGER', 'EMPLOYEE'];

/**
 * Normalizes a role string (e.g. "ROLE_MANAGER", "manager", "MANAGER") to a canonical
 * role constant ("ADMIN" | "MANAGER" | "EMPLOYEE"), or null if invalid.
 * Never silently defaults to EMPLOYEE.
 */
export const normalizeRole = (rawRole) => {
  if (!rawRole) return null;
  const cleaned = String(rawRole).trim().toUpperCase().replace(/^ROLE_/, '');
  return VALID_ROLES.includes(cleaned) ? cleaned : null;
};

/**
 * Decodes the JWT payload client-side (for display/role cross-check only;
 * authorization is always enforced by the backend).
 */
export const decodeJwtPayload = (token) => {
  try {
    if (!token || typeof token !== 'string') return null;
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    return JSON.parse(atob(padded));
  } catch {
    return null;
  }
};

/**
 * Returns the canonical dashboard path for an authenticated backend role.
 */
export const getDashboardPath = (rawRole) => {
  const role = normalizeRole(rawRole);
  if (role === 'ADMIN') return '/admin/dashboard';
  if (role === 'MANAGER') return '/manager/dashboard';
  if (role === 'EMPLOYEE') return '/employee/dashboard';
  return '/login';
};
