import React, { useEffect, useState } from 'react';
import { Ban, Check, Copy, Link2, RefreshCw, X } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useLanguage } from '../context/LanguageContext';

export default function ShareInviteModal({ open, treeId, onClose }) {
  const { t } = useLanguage();
  const [role, setRole] = useState('EDITOR');
  const [expiresInHours, setExpiresInHours] = useState(168);
  const [label, setLabel] = useState('');
  const [invites, setInvites] = useState([]);
  const [latestUrl, setLatestUrl] = useState('');
  const [copied, setCopied] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const loadInvites = async () => {
    try {
      const list = await apiRequest(`/api/trees/${treeId}/invites`);
      setInvites(list || []);
    } catch (err) {
      setError(err.message || 'Unable to load invites.');
    }
  };

  useEffect(() => {
    if (open && treeId) {
      setError('');
      setLatestUrl('');
      setCopied(false);
      loadInvites();
    }
  }, [open, treeId]);

  if (!open) return null;

  const handleGenerate = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setCopied(false);
    try {
      const created = await apiRequest(`/api/trees/${treeId}/invites`, {
        method: 'POST',
        body: { role, expiresInHours: Number(expiresInHours), label: label.trim() || null }
      });
      setLatestUrl(created.inviteUrl);
      setLabel('');
      await loadInvites();
    } catch (err) {
      setError(err.message || 'Unable to create invite link.');
    } finally {
      setLoading(false);
    }
  };

  const handleRegenerate = async (inviteId) => {
    setError('');
    setCopied(false);
    try {
      const regen = await apiRequest(`/api/trees/${treeId}/invites/${inviteId}/regenerate`, {
        method: 'POST'
      });
      setLatestUrl(regen.inviteUrl);
      await loadInvites();
    } catch (err) {
      setError(err.message || 'Unable to regenerate link.');
    }
  };

  const handleRevoke = async (inviteId) => {
    setError('');
    try {
      await apiRequest(`/api/trees/${treeId}/invites/${inviteId}/revoke`, {
        method: 'POST'
      });
      await loadInvites();
    } catch (err) {
      setError(err.message || 'Unable to revoke invite.');
    }
  };

  const copyLink = async () => {
    if (!latestUrl) return;
    try {
      await navigator.clipboard.writeText(latestUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2500);
    } catch {
      // Fallback handled by readonly input
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/35 backdrop-blur-xs flex items-center justify-center p-3 sm:p-4">
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-xl max-h-[90vh] overflow-y-auto bg-white rounded-3xl border border-cream-200 shadow-xl p-5 sm:p-7 space-y-5"
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="w-10 h-10 rounded-xl bg-sage-50 flex items-center justify-center text-sage-700">
              <Link2 className="w-5 h-5" />
            </span>
            <h2 className="text-xl font-bold text-slate-900">{t('invite.title')}</h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('person.cancel')}
            className="min-w-[44px] min-h-[44px] rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-600"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <p className="text-xs sm:text-sm text-slate-600 bg-cream-50 border border-cream-200 rounded-2xl p-3.5">
          {t('invite.onceWarning')}
        </p>

        {error && (
          <div className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleGenerate} className="space-y-4 p-4 rounded-2xl bg-cream-50 border border-cream-200">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                {t('invite.roleLabel')}
              </label>
              <select
                value={role}
                onChange={(e) => setRole(e.target.value)}
                className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900 font-medium"
              >
                <option value="EDITOR">{t('roles.EDITOR')} — {t('roles.EDITOR_DESC')}</option>
                <option value="VIEWER">{t('roles.VIEWER')} — {t('roles.VIEWER_DESC')}</option>
              </select>
            </div>
            <div>
              <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                {t('invite.expiryLabel')}
              </label>
              <select
                value={expiresInHours}
                onChange={(e) => setExpiresInHours(Number(e.target.value))}
                className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900 font-medium"
              >
                <option value={24}>{t('invite.hours24')}</option>
                <option value={168}>{t('invite.days7')}</option>
                <option value={720}>{t('invite.days30')}</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-sm font-semibold text-slate-800 mb-1.5">
              {t('invite.labelField')}
            </label>
            <input
              type="text"
              maxLength={100}
              value={label}
              onChange={(e) => setLabel(e.target.value)}
              placeholder="e.g., Cousins in Bengaluru"
              className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full min-h-[48px] rounded-xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-semibold"
          >
            {loading ? '...' : t('invite.generateBtn')}
          </button>
        </form>

        {latestUrl && (
          <div className="p-4 rounded-2xl bg-sage-50 border-2 border-sage-500 space-y-2.5">
            <p className="text-xs font-bold uppercase tracking-wide text-sage-700">
              New Invite Link (Copy Now)
            </p>
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                type="text"
                readOnly
                value={latestUrl}
                onClick={(e) => e.target.select()}
                className="flex-1 min-h-[44px] px-3 rounded-xl border border-sage-200 bg-white text-xs sm:text-sm text-slate-900 font-mono"
              />
              <button
                type="button"
                onClick={copyLink}
                className="min-h-[44px] px-4 rounded-xl bg-sage-600 hover:bg-sage-700 text-white text-sm font-semibold flex items-center justify-center gap-1.5 shrink-0"
              >
                {copied ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
                <span>{copied ? t('invite.copied') : t('invite.copyBtn')}</span>
              </button>
            </div>
          </div>
        )}

        <div className="space-y-2.5">
          <h3 className="text-sm font-bold text-slate-800">{t('invite.activeLinks')}</h3>
          {invites.length === 0 ? (
            <p className="text-sm text-slate-500">No invite links created yet.</p>
          ) : (
            <ul className="space-y-2">
              {invites.map((inv) => {
                const isExpired = new Date(inv.expiresAt).getTime() < Date.now();
                const statusLabel = inv.revoked
                  ? t('invite.revoked')
                  : isExpired
                  ? t('invite.expired')
                  : t('invite.active');
                const badgeClass = inv.revoked || isExpired
                  ? 'bg-cream-200 text-slate-700'
                  : 'bg-sage-50 text-sage-700 border border-sage-200';
                return (
                  <li
                    key={inv.id}
                    className="p-3.5 rounded-2xl border border-cream-200 bg-white flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                  >
                    <div className="space-y-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-sm text-slate-900">
                          {inv.label || `${t(`roles.${inv.role}`)} Invite`}
                        </span>
                        <span className={`px-2 py-0.5 rounded-full text-xs font-bold ${badgeClass}`}>
                          {statusLabel}
                        </span>
                        <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-skysoft-50 text-skysoft-600">
                          {t(`roles.${inv.role}`)}
                        </span>
                      </div>
                      <p className="text-xs text-slate-600">
                        {t('invite.uses')}: {inv.useCount} · Expires: {new Date(inv.expiresAt).toLocaleDateString()}
                      </p>
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleRegenerate(inv.id)}
                        className="min-h-[40px] px-3 rounded-xl border border-cream-300 hover:bg-cream-100 text-xs font-semibold text-slate-800 flex items-center gap-1"
                      >
                        <RefreshCw className="w-3.5 h-3.5" />
                        <span>{t('invite.regenerate')}</span>
                      </button>
                      {!inv.revoked && (
                        <button
                          type="button"
                          onClick={() => handleRevoke(inv.id)}
                          className="min-h-[40px] px-3 rounded-xl border border-peach-500 text-peach-700 bg-peach-50 hover:bg-peach-100 text-xs font-semibold flex items-center gap-1"
                        >
                          <Ban className="w-3.5 h-3.5" />
                          <span>{t('invite.revoke')}</span>
                        </button>
                      )}
                    </div>
                  </li>
                );
              })}
            </ul>
          )}
        </div>
      </div>
    </div>
  );
}
