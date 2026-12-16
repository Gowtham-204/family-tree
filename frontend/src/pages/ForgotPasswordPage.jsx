import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api/client';
import { useLanguage } from '../context/LanguageContext';

export default function ForgotPasswordPage() {
  const { t } = useLanguage();
  const [email, setEmail] = useState('');
  const [statusMessage, setStatusMessage] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setStatusMessage('');
    setSubmitting(true);
    try {
      const res = await apiRequest('/api/auth/forgot-password', {
        method: 'POST',
        body: { email: email.trim() }
      });
      setStatusMessage(res.message);
    } catch (err) {
      setError(err.message || 'Unable to process request.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="max-w-md mx-auto px-4 py-12">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-8 space-y-6">
        <div className="space-y-1.5">
          <h1 className="text-2xl font-bold text-slate-900">{t('auth.forgotTitle')}</h1>
          <p className="text-sm text-slate-600">{t('auth.forgotSubtitle')}</p>
        </div>

        {statusMessage && (
          <div className="p-4 rounded-2xl bg-sage-50 border border-sage-200 text-sm text-sage-700 font-semibold">
            {statusMessage}
          </div>
        )}
        {error && (
          <div role="alert" className="p-4 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="forgot-email" className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('auth.email')}
            </label>
            <input
              id="forgot-email"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full min-h-[50px] rounded-2xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold"
          >
            {submitting ? '...' : t('auth.sendReset')}
          </button>
        </form>

        <div className="text-center">
          <Link to="/login" className="text-sm font-bold text-sage-700 hover:underline">
            {t('auth.backToLogin')}
          </Link>
        </div>
      </div>
    </main>
  );
}
