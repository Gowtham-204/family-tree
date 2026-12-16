import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Plus, TreePine, Users, X } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useLanguage } from '../context/LanguageContext';

export default function DashboardPage() {
  const { t } = useLanguage();
  const navigate = useNavigate();

  const [trees, setTrees] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [creating, setCreating] = useState(false);

  const loadTrees = async () => {
    setLoading(true);
    setError('');
    try {
      const list = await apiRequest('/api/trees');
      setTrees(list || []);
    } catch (err) {
      setError(err.message || 'Unable to load your family trees.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTrees();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreating(true);
    setError('');
    try {
      const created = await apiRequest('/api/trees', {
        method: 'POST',
        body: { name: name.trim(), description: description.trim() || null }
      });
      setShowCreate(false);
      setName('');
      setDescription('');
      navigate(`/trees/${created.id}`);
    } catch (err) {
      setError(err.message || 'Could not create family tree.');
    } finally {
      setCreating(false);
    }
  };

  return (
    <main className="max-w-6xl mx-auto px-4 sm:px-6 py-8 sm:py-10 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold text-slate-900">{t('dashboard.title')}</h1>
          <p className="text-sm sm:text-base text-slate-600 mt-1">{t('dashboard.subtitle')}</p>
        </div>

        <button
          type="button"
          onClick={() => setShowCreate(true)}
          className="min-h-[48px] px-5 rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold text-sm sm:text-base shadow-sm flex items-center justify-center gap-2 shrink-0"
        >
          <Plus className="w-5 h-5" />
          <span>{t('dashboard.createTree')}</span>
        </button>
      </div>

      {error && (
        <div role="alert" className="p-4 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-44 rounded-3xl bg-cream-100 border border-cream-200 animate-pulse" />
          ))}
        </div>
      ) : trees.length === 0 ? (
        <div className="bg-white rounded-3xl border border-cream-200 p-10 text-center space-y-4">
          <div className="w-16 h-16 mx-auto rounded-2xl bg-sage-50 flex items-center justify-center text-sage-600">
            <TreePine className="w-8 h-8" />
          </div>
          <h2 className="text-xl font-bold text-slate-900">{t('dashboard.emptyTitle')}</h2>
          <p className="text-sm text-slate-600 max-w-md mx-auto">{t('dashboard.emptyDesc')}</p>
          <button
            type="button"
            onClick={() => setShowCreate(true)}
            className="min-h-[48px] px-6 rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold inline-flex items-center gap-2"
          >
            <Plus className="w-5 h-5" />
            <span>{t('dashboard.createTree')}</span>
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {trees.map((tree) => (
            <Link
              key={tree.id}
              to={`/trees/${tree.id}`}
              className="group bg-white rounded-3xl border border-cream-200 hover:border-sage-500 p-6 shadow-sm hover:shadow-md transition-all flex flex-col justify-between gap-4"
            >
              <div className="space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <span className="px-3 py-1 rounded-full text-xs font-bold bg-sage-50 text-sage-700 border border-sage-100">
                    {t(`roles.${tree.myRole}`)}
                  </span>
                  {tree.pendingProposalsCount > 0 && (
                    <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-peach-100 text-peach-700">
                      {tree.pendingProposalsCount} {t('dashboard.pendingCount')}
                    </span>
                  )}
                </div>
                <h2 className="text-xl font-bold text-slate-900 group-hover:text-sage-700 transition-colors">
                  {tree.name}
                </h2>
                {tree.description && (
                  <p className="text-sm text-slate-600 line-clamp-2">{tree.description}</p>
                )}
              </div>

              <div className="pt-3 border-t border-cream-200 flex items-center justify-between text-xs sm:text-sm font-semibold text-slate-700">
                <span className="flex items-center gap-1.5">
                  <Users className="w-4 h-4 text-sage-600" />
                  {tree.personCount} {t('dashboard.peopleCount')} · {tree.memberCount} {t('dashboard.membersCount')}
                </span>
                <span className="inline-flex items-center gap-1 text-sage-700">
                  {t('dashboard.openTree')}
                  <ArrowRight className="w-4 h-4" />
                </span>
              </div>
            </Link>
          ))}
        </div>
      )}

      {showCreate && (
        <div className="fixed inset-0 z-50 bg-slate-900/35 backdrop-blur-xs flex items-center justify-center p-4">
          <div role="dialog" aria-modal="true" className="w-full max-w-md bg-white rounded-3xl border border-cream-200 shadow-xl p-6 space-y-5">
            <div className="flex items-center justify-between">
              <h2 className="text-xl font-bold text-slate-900">{t('dashboard.createTree')}</h2>
              <button
                type="button"
                onClick={() => setShowCreate(false)}
                className="min-w-[44px] min-h-[44px] rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreate} className="space-y-4">
              <div>
                <label htmlFor="new-tree-name" className="block text-sm font-semibold text-slate-800 mb-1.5">
                  {t('dashboard.treeName')} *
                </label>
                <input
                  id="new-tree-name"
                  type="text"
                  required
                  minLength={2}
                  maxLength={120}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g., Rao Family Tree"
                  className="w-full min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white text-slate-900"
                />
              </div>

              <div>
                <label htmlFor="new-tree-desc" className="block text-sm font-semibold text-slate-800 mb-1.5">
                  {t('dashboard.treeDesc')}
                </label>
                <textarea
                  id="new-tree-desc"
                  rows={3}
                  maxLength={500}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  className="w-full p-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                />
              </div>

              <div className="flex gap-2 justify-end">
                <button
                  type="button"
                  onClick={() => setShowCreate(false)}
                  className="min-h-[48px] px-5 rounded-xl border border-cream-300 text-slate-800 font-semibold"
                >
                  {t('person.cancel')}
                </button>
                <button
                  type="submit"
                  disabled={creating}
                  className="min-h-[48px] px-6 rounded-xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-bold"
                >
                  {creating ? '...' : t('dashboard.createBtn')}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </main>
  );
}
