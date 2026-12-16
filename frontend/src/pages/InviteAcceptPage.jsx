import React, { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { TreePine, UserPlus } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';

export default function InviteAcceptPage() {
  const { token } = useParams();
  const { user } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();

  const [joining, setJoining] = useState(false);
  const [error, setError] = useState('');

  const safeRedirect = `/invite/${encodeURIComponent(token || '')}`;

  const handleJoin = async () => {
    setError('');
    setJoining(true);
    try {
      const res = await apiRequest('/api/invites/accept', {
        method: 'POST',
        body: { token }
      });
      navigate(`/trees/${res.treeId}`, { replace: true });
    } catch (err) {
      setError(err.message || 'This invite link is invalid or expired.');
      setJoining(false);
    }
  };

  return (
    <main className="max-w-lg mx-auto px-4 py-12">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-8 text-center space-y-6">
        <div className="w-16 h-16 mx-auto rounded-2xl bg-sage-50 border border-sage-100 flex items-center justify-center text-sage-600">
          <TreePine className="w-8 h-8" aria-hidden="true" />
        </div>

        <div className="space-y-2">
          <h1 className="text-2xl font-bold text-slate-900">{t('invite.acceptTitle')}</h1>
          <p className="text-sm sm:text-base text-slate-600">
            {user ? t('invite.acceptSubtitle') : t('auth.inviteNotice')}
          </p>
        </div>

        {error && (
          <div role="alert" className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        {user ? (
          <div className="space-y-3">
            <p className="text-xs font-medium text-slate-500">
              Signed in as <strong className="text-slate-800">{user.email}</strong>
            </p>
            <button
              type="button"
              disabled={joining}
              onClick={handleJoin}
              className="w-full min-h-[52px] rounded-2xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold text-base shadow-sm flex items-center justify-center gap-2"
            >
              <UserPlus className="w-5 h-5" />
              <span>{joining ? t('invite.joining') : t('invite.acceptBtn')}</span>
            </button>
          </div>
        ) : (
          <div className="flex flex-col sm:flex-row gap-3">
            <Link
              to={`/login?redirect=${encodeURIComponent(safeRedirect)}`}
              className="flex-1 min-h-[50px] rounded-2xl border-2 border-cream-300 bg-cream-50 hover:bg-cream-100 text-slate-900 font-bold flex items-center justify-center"
            >
              {t('auth.signInBtn')}
            </Link>
            <Link
              to={`/register?redirect=${encodeURIComponent(safeRedirect)}`}
              className="flex-1 min-h-[50px] rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold flex items-center justify-center"
            >
              {t('auth.registerBtn')}
            </Link>
          </div>
        )}
      </div>
    </main>
  );
}
