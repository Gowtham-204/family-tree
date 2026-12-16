import React, { useEffect, useState } from 'react';
import { CheckCircle2, ClipboardList, ShieldAlert, Trash2, Users, X, XCircle } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';

export default function CollaborationModal({ open, treeId, onClose, onDataChanged }) {
  const { user } = useAuth();
  const { t } = useLanguage();
  const [tab, setTab] = useState('members');
  const [members, setMembers] = useState([]);
  const [proposals, setProposals] = useState([]);
  const [logs, setLogs] = useState([]);
  const [error, setError] = useState('');

  const loadAll = async () => {
    setError('');
    try {
      const [m, p, a] = await Promise.all([
        apiRequest(`/api/trees/${treeId}/members`),
        apiRequest(`/api/trees/${treeId}/proposals`),
        apiRequest(`/api/trees/${treeId}/audit-logs`)
      ]);
      setMembers(m || []);
      setProposals(p || []);
      setLogs(a || []);
    } catch (err) {
      setError(err.message || 'Unable to load collaboration data.');
    }
  };

  useEffect(() => {
    if (open && treeId) {
      loadAll();
    }
  }, [open, treeId]);

  if (!open) return null;

  const handleRoleChange = async (memberId, newRole) => {
    setError('');
    try {
      await apiRequest(`/api/trees/${treeId}/members/${memberId}/role`, {
        method: 'PATCH',
        body: { role: newRole }
      });
      await loadAll();
    } catch (err) {
      setError(err.message || 'Could not update role.');
    }
  };

  const handleRemoveMember = async (memberId) => {
    setError('');
    try {
      await apiRequest(`/api/trees/${treeId}/members/${memberId}`, { method: 'DELETE' });
      await loadAll();
    } catch (err) {
      setError(err.message || 'Could not remove member.');
    }
  };

  const handleReviewProposal = async (proposalId, action) => {
    setError('');
    try {
      await apiRequest(`/api/trees/${treeId}/proposals/${proposalId}/${action}`, {
        method: 'POST',
        body: {}
      });
      await loadAll();
      if (onDataChanged) await onDataChanged();
    } catch (err) {
      setError(err.message || 'Could not review proposal.');
    }
  };

  const pendingProposals = proposals.filter((p) => p.status === 'PENDING');

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/35 backdrop-blur-xs flex items-center justify-center p-3 sm:p-4">
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-2xl max-h-[90vh] overflow-y-auto bg-white rounded-3xl border border-cream-200 shadow-xl p-5 sm:p-7 space-y-5"
      >
        <div className="flex items-start justify-between gap-3">
          <h2 className="text-xl font-bold text-slate-900">{t('collab.title')}</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('person.cancel')}
            className="min-w-[44px] min-h-[44px] rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-600"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex flex-wrap gap-2 p-1.5 rounded-2xl bg-cream-100 border border-cream-200">
          <button
            type="button"
            onClick={() => setTab('members')}
            className={`flex-1 min-h-[44px] px-3 rounded-xl text-sm font-semibold flex items-center justify-center gap-1.5 ${
              tab === 'members' ? 'bg-white text-sage-700 shadow-sm' : 'text-slate-700'
            }`}
          >
            <Users className="w-4 h-4" />
            <span>{t('collab.membersTab')} ({members.length})</span>
          </button>
          <button
            type="button"
            onClick={() => setTab('approvals')}
            className={`flex-1 min-h-[44px] px-3 rounded-xl text-sm font-semibold flex items-center justify-center gap-1.5 ${
              tab === 'approvals' ? 'bg-white text-sage-700 shadow-sm' : 'text-slate-700'
            }`}
          >
            <ClipboardList className="w-4 h-4" />
            <span>{t('collab.approvalsTab')} ({pendingProposals.length})</span>
          </button>
          <button
            type="button"
            onClick={() => setTab('audit')}
            className={`flex-1 min-h-[44px] px-3 rounded-xl text-sm font-semibold flex items-center justify-center gap-1.5 ${
              tab === 'audit' ? 'bg-white text-sage-700 shadow-sm' : 'text-slate-700'
            }`}
          >
            <ShieldAlert className="w-4 h-4" />
            <span>{t('collab.auditTab')}</span>
          </button>
        </div>

        {error && (
          <div className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        {tab === 'members' && (
          <ul className="space-y-2.5">
            {members.map((m) => (
              <li
                key={m.memberId}
                className="p-4 rounded-2xl border border-cream-200 bg-cream-50/40 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div>
                  <p className="font-bold text-slate-900">
                    {m.fullName} {m.userId === user?.id ? `(${t('tree.youBadge')})` : ''}
                  </p>
                  <p className="text-xs text-slate-600">{m.email}</p>
                </div>
                <div className="flex items-center gap-2">
                  <select
                    aria-label={`Role for ${m.fullName}`}
                    value={m.role}
                    onChange={(e) => handleRoleChange(m.memberId, e.target.value)}
                    className="min-h-[44px] px-3 rounded-xl border border-cream-300 bg-white text-sm font-semibold text-slate-800"
                  >
                    <option value="OWNER">{t('roles.OWNER')}</option>
                    <option value="EDITOR">{t('roles.EDITOR')}</option>
                    <option value="VIEWER">{t('roles.VIEWER')}</option>
                  </select>
                  {m.userId !== user?.id && (
                    <button
                      type="button"
                      onClick={() => handleRemoveMember(m.memberId)}
                      className="min-h-[44px] px-3 rounded-xl border border-peach-500 text-peach-700 bg-peach-50 hover:bg-peach-100 text-sm font-semibold flex items-center gap-1"
                    >
                      <Trash2 className="w-4 h-4" />
                      <span>{t('collab.removeMember')}</span>
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}

        {tab === 'approvals' && (
          <div className="space-y-3">
            {proposals.length === 0 ? (
              <p className="text-sm text-slate-500 py-4 text-center">{t('collab.noApprovals')}</p>
            ) : (
              proposals.map((p) => (
                <div key={p.id} className="p-4 rounded-2xl border border-cream-200 bg-cream-50/40 space-y-2.5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <span className="font-bold text-slate-900">
                        {t('collab.forPerson')}: {p.currentPersonName}
                      </span>
                      <p className="text-xs text-slate-600">
                        {t('collab.proposedBy')}: {p.proposedByName} · {new Date(p.createdAt).toLocaleString()}
                      </p>
                    </div>
                    <span
                      className={`px-2.5 py-1 rounded-full text-xs font-bold ${
                        p.status === 'PENDING'
                          ? 'bg-amber-100 text-amber-800'
                          : p.status === 'APPROVED'
                          ? 'bg-sage-100 text-sage-700'
                          : 'bg-peach-100 text-peach-700'
                      }`}
                    >
                      {p.status}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl bg-white border border-cream-200 text-xs sm:text-sm space-y-1">
                    <p><strong>{t('person.originalName')}:</strong> {p.proposedChanges?.originalName}</p>
                    <p><strong>{t('person.gender')}:</strong> {p.proposedChanges?.gender}</p>
                    {p.proposedChanges?.dateOfBirth && (
                      <p><strong>{t('person.dateOfBirth')}:</strong> {p.proposedChanges.dateOfBirth}</p>
                    )}
                    {p.proposedChanges?.notes && (
                      <p><strong>{t('person.notes')}:</strong> {p.proposedChanges.notes}</p>
                    )}
                    {p.proposedChanges?.localizedNames && Object.keys(p.proposedChanges.localizedNames).length > 0 && (
                      <p>
                        <strong>{t('person.localizedNames')}:</strong>{' '}
                        {Object.entries(p.proposedChanges.localizedNames)
                          .map(([k, v]) => `${k}: ${v}`)
                          .join(', ')}
                      </p>
                    )}
                  </div>

                  {p.status === 'PENDING' && (
                    <div className="flex gap-2 justify-end">
                      <button
                        type="button"
                        onClick={() => handleReviewProposal(p.id, 'reject')}
                        className="min-h-[44px] px-4 rounded-xl border border-peach-500 text-peach-700 bg-peach-50 hover:bg-peach-100 text-sm font-semibold flex items-center gap-1.5"
                      >
                        <XCircle className="w-4 h-4" />
                        <span>{t('collab.reject')}</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleReviewProposal(p.id, 'approve')}
                        className="min-h-[44px] px-4 rounded-xl bg-sage-600 hover:bg-sage-700 text-white text-sm font-semibold flex items-center gap-1.5"
                      >
                        <CheckCircle2 className="w-4 h-4" />
                        <span>{t('collab.approve')}</span>
                      </button>
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        )}

        {tab === 'audit' && (
          <div className="space-y-2">
            {logs.length === 0 ? (
              <p className="text-sm text-slate-500 py-4 text-center">{t('collab.noAudit')}</p>
            ) : (
              <ul className="space-y-2 max-h-[380px] overflow-y-auto pr-1">
                {logs.map((log) => (
                  <li key={log.id} className="p-3 rounded-2xl border border-cream-200 bg-cream-50/40 text-xs sm:text-sm">
                    <div className="flex flex-wrap items-center justify-between gap-1">
                      <span className="font-bold text-sage-700">{log.action}</span>
                      <span className="text-xs text-slate-500">{new Date(log.createdAt).toLocaleString()}</span>
                    </div>
                    <p className="text-slate-800 mt-0.5">{log.details}</p>
                    {log.actorEmail && <p className="text-xs text-slate-500">{log.actorEmail}</p>}
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
