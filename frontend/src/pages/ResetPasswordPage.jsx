import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { apiRequest } from '../api/client';
import { useLanguage } from '../context/LanguageContext';
import PasswordStrengthMeter from '../components/PasswordStrengthMeter';
import { evaluatePasswordStrength } from '../utils/validation';

export default function ResetPasswordPage() {
  const { t } = useLanguage();
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') || '';

  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [doneMessage, setDoneMessage] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!token) {
      setError('Missing reset token in the URL.');
      return;
    }
    if (!evaluatePasswordStrength(newPassword).valid) {
      setError(t('auth.passwordPolicy'));
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setSubmitting(true);
    try {
      const res = await apiRequest('/api/auth/reset-password', {
        method: 'POST',
        body: { token, newPassword }
      });
      setDoneMessage(res.message);
    } catch (err) {
      setError(err.message || 'Invalid or expired reset link.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="max-w-md mx-auto px-4 py-12">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-8 space-y-6">
        <h1 className="text-2xl font-bold text-slate-900">{t('auth.resetTitle')}</h1>

        {doneMessage ? (
          <div className="space-y-4">
            <div className="p-4 rounded-2xl bg-sage-50 border border-sage-200 text-sm text-sage-700 font-semibold">
              {doneMessage}
            </div>
            <Link
              to="/login"
              className="w-full min-h-[48px] rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold flex items-center justify-center"
            >
              {t('auth.signInBtn')}
            </Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-4">
            {error && (
              <div role="alert" className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
                {error}
              </div>
            )}

            <div>
              <label htmlFor="reset-pwd" className="block text-sm font-semibold text-slate-800 mb-1.5">
                {t('auth.newPassword')}
              </label>
              <input
                id="reset-pwd"
                type="password"
                required
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
              />
              <PasswordStrengthMeter password={newPassword} />
            </div>

            <div>
              <label htmlFor="reset-confirm" className="block text-sm font-semibold text-slate-800 mb-1.5">
                {t('auth.confirmPassword')}
              </label>
              <input
                id="reset-confirm"
                type="password"
                required
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="w-full min-h-[50px] rounded-2xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold"
            >
              {submitting ? '...' : t('auth.updatePassword')}
            </button>
          </form>
        )}
      </div>
    </main>
  );
}
