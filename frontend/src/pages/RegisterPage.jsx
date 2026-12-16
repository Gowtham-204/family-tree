import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import PasswordStrengthMeter from '../components/PasswordStrengthMeter';
import { evaluatePasswordStrength, sanitizeRedirectPath } from '../utils/validation';

export default function RegisterPage() {
  const { register } = useAuth();
  const { lang, t } = useLanguage();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const redirectTarget = sanitizeRedirectPath(searchParams.get('redirect'));

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!evaluatePasswordStrength(password).valid) {
      setError(t('auth.passwordPolicy'));
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setSubmitting(true);
    try {
      await register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        preferredLanguage: lang
      });
      navigate(redirectTarget, { replace: true });
    } catch (err) {
      setError(err.message || 'Unable to create account.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="max-w-md mx-auto px-4 py-10 sm:py-12">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-8 space-y-6">
        <div className="space-y-1.5">
          <h1 className="text-2xl font-bold text-slate-900">{t('auth.registerTitle')}</h1>
          <p className="text-sm text-slate-600">{t('auth.registerSubtitle')}</p>
        </div>

        {error && (
          <div role="alert" className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="reg-name" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.fullName')}
            </label>
            <input
              id="reg-name"
              type="text"
              required
              minLength={2}
              maxLength={120}
              autoComplete="name"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <div>
            <label htmlFor="reg-email" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.email')}
            </label>
            <input
              id="reg-email"
              type="email"
              required
              maxLength={254}
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <div>
            <label htmlFor="reg-password" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.password')}
            </label>
            <input
              id="reg-password"
              type="password"
              required
              autoComplete="new-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
            <PasswordStrengthMeter password={password} />
          </div>

          <div>
            <label htmlFor="reg-confirm" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.confirmPassword')}
            </label>
            <input
              id="reg-confirm"
              type="password"
              required
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full min-h-[50px] rounded-2xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold text-base shadow-sm transition-colors"
          >
            {submitting ? '...' : t('auth.registerBtn')}
          </button>
        </form>

        <p className="text-sm text-center text-slate-600">
          {t('auth.haveAccount')}{' '}
          <Link
            to={searchParams.get('redirect') ? `/login?redirect=${encodeURIComponent(redirectTarget)}` : '/login'}
            className="font-bold text-sage-700 hover:underline"
          >
            {t('auth.signInBtn')}
          </Link>
        </p>
      </div>
    </main>
  );
}
