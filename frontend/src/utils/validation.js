export function evaluatePasswordStrength(password) {
  if (!password) {
    return { score: 0, valid: false, checks: { length: false, upper: false, lower: false, digit: false, symbol: false } };
  }
  const checks = {
    length: password.length >= 10 && password.length <= 128,
    upper: /[A-Z]/.test(password),
    lower: /[a-z]/.test(password),
    digit: /[0-9]/.test(password),
    symbol: /[^A-Za-z0-9\s]/.test(password)
  };
  const passed = Object.values(checks).filter(Boolean).length;
  return {
    score: passed,
    valid: passed === 5,
    checks
  };
}

export function sanitizeRedirectPath(rawPath) {
  if (!rawPath || typeof rawPath !== 'string') return '/dashboard';
  if (!rawPath.startsWith('/') || rawPath.startsWith('//') || rawPath.includes('\\')) {
    return '/dashboard';
  }
  return rawPath;
}
