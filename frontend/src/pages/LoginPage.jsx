import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { sanitizeRedirectPath } from '../utils/validation';

export default function LoginPage() {
  const { login } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const redirectTarget = sanitizeRedirectPath(searchParams.get('redirect'));

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(email.trim(), password);
      navigate(redirectTarget, { replace: true });
    } catch (err) {
      setError(err.message || 'Sign in failed. Please verify your credentials.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="max-w-md mx-auto px-4 py-10 sm:py-14">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-8 space-y-6">
        <div className="space-y-1.5">
          <h1 className="text-2xl font-bold text-slate-900">{t('auth.loginTitle')}</h1>
          <p className="text-sm text-slate-600">{t('auth.loginSubtitle')}</p>
        </div>

        {error && (
          <div role="alert" className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="login-email" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.email')}
            </label>
            <input
              id="login-email"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label htmlFor="login-password" className="block text-sm font-semibold text-slate-800">
                {t('auth.password')}
              </label>
              <Link to="/forgot-password" className="text-xs font-semibold text-sage-700 hover:underline">
                {t('auth.forgotLink')}
              </Link>
            </div>
            <input
              id="login-password"
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full min-h-[50px] rounded-2xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold text-base shadow-sm transition-colors"
          >
            {submitting ? '...' : t('auth.signInBtn')}
          </button>
        </form>

        <p className="text-sm text-center text-slate-600">
          {t('auth.noAccount')}{' '}
          <Link
            to={searchParams.get('redirect') ? `/register?redirect=${encodeURIComponent(redirectTarget)}` : '/register'}
            className="font-bold text-sage-700 hover:underline"
          >
            {t('auth.registerBtn')}
          </Link>
        </p>
      </div>
    </main>
  );
}
