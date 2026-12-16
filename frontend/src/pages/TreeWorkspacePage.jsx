import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Plus, Search, Share2, Trash2, Users } from 'lucide-react';
import { apiRequest } from '../api/client';
import { useLanguage } from '../context/LanguageContext';
import { getDisplayPersonName } from '../i18n/languages';
import { computeRelationsFrom } from '../utils/treeLayout';
import TreeCanvas from '../components/TreeCanvas';
import PersonDrawer from '../components/PersonDrawer';
import AddPersonModal from '../components/AddPersonModal';
import ShareInviteModal from '../components/ShareInviteModal';
import CollaborationModal from '../components/CollaborationModal';
import { ForbiddenPage, NotFoundPage } from './ErrorPages';

export default function TreeWorkspacePage() {
  const { treeId } = useParams();
  const navigate = useNavigate();
  const { lang, t } = useLanguage();

  const [tree, setTree] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorStatus, setErrorStatus] = useState(null);
  const [banner, setBanner] = useState('');
  const [errorBanner, setErrorBanner] = useState('');

  const [selectedPersonId, setSelectedPersonId] = useState(null);
  const [perspectivePersonId, setPerspectivePersonId] = useState('');
  const [searchQuery, setSearchQuery] = useState('');

  const [modalState, setModalState] = useState({ open: false, mode: 'create', person: null, anchor: null });
  const [showInviteModal, setShowInviteModal] = useState(false);
  const [showCollabModal, setShowCollabModal] = useState(false);

  const loadTree = useCallback(async () => {
    setErrorStatus(null);
    try {
      const data = await apiRequest(`/api/trees/${treeId}`);
      setTree(data);
      setPerspectivePersonId((prev) => {
        if (prev && data.people.some((p) => String(p.id) === String(prev))) {
          return prev;
        }
        return data.myLinkedPersonId ? String(data.myLinkedPersonId) : '';
      });
    } catch (err) {
      if (err.status === 403 || err.status === 404) {
        setErrorStatus(err.status);
      } else {
        setErrorBanner(err.message || 'Failed to load family tree.');
      }
    } finally {
      setLoading(false);
    }
  }, [treeId]);

  useEffect(() => {
    setLoading(true);
    loadTree();
  }, [loadTree]);

  const people = tree?.people || [];
  const relationships = tree?.relationships || [];

  const selectedPerson = useMemo(
    () => people.find((p) => p.id === selectedPersonId) || null,
    [people, selectedPersonId]
  );

  const relationMap = useMemo(() => {
    if (!perspectivePersonId) return new Map();
    return computeRelationsFrom(Number(perspectivePersonId), people, relationships);
  }, [perspectivePersonId, people, relationships]);

  const highlightedIds = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return new Set();
    return new Set(
      people
        .filter((p) => {
          const disp = getDisplayPersonName(p, lang).toLowerCase();
          return disp.includes(q) || (p.originalName || '').toLowerCase().includes(q);
        })
        .map((p) => p.id)
    );
  }, [searchQuery, people, lang]);

  if (errorStatus === 403) return <ForbiddenPage />;
  if (errorStatus === 404) return <NotFoundPage />;

  if (loading) {
    return (
      <main className="max-w-7xl mx-auto px-4 sm:px-6 py-8 space-y-4">
        <div className="h-14 rounded-2xl bg-cream-100 animate-pulse" />
        <div className="h-[60vh] rounded-3xl bg-cream-100 animate-pulse" />
      </main>
    );
  }

  if (!tree) return null;

  const canEdit = tree.myRole === 'OWNER' || tree.myRole === 'EDITOR';
  const isOwner = tree.myRole === 'OWNER';

  const handlePersonSubmit = async (payload) => {
    setBanner('');
    setErrorBanner('');
    if (payload.mode === 'create') {
      const created = await apiRequest(`/api/trees/${treeId}/people`, {
        method: 'POST',
        body: {
          originalName: payload.originalName,
          localizedNames: payload.localizedNames,
          gender: payload.gender,
          dateOfBirth: payload.dateOfBirth,
          notes: payload.notes
        }
      });
      await loadTree();
      setSelectedPersonId(created.id);
    } else if (payload.mode === 'add-relative') {
      const added = await apiRequest(`/api/trees/${treeId}/people/relative`, {
        method: 'POST',
        body: {
          anchorPersonId: payload.anchorPersonId,
          relationRole: payload.relationRole,
          existingRelativeId: payload.linkMode === 'existing' ? payload.existingRelativeId : null,
          viaPersonId: payload.viaPersonId,
          originalName: payload.linkMode === 'new' ? payload.originalName : null,
          localizedNames: payload.linkMode === 'new' ? payload.localizedNames : null,
          gender: payload.linkMode === 'new' ? payload.gender : null,
          dateOfBirth: payload.linkMode === 'new' ? payload.dateOfBirth : null,
          notes: payload.linkMode === 'new' ? payload.notes : null
        }
      });
      await loadTree();
      setSelectedPersonId(added.id);
    } else if (payload.mode === 'edit') {
      const result = await apiRequest(`/api/trees/${treeId}/people/${payload.personId}`, {
        method: 'PUT',
        body: {
          originalName: payload.originalName,
          localizedNames: payload.localizedNames,
          gender: payload.gender,
          dateOfBirth: payload.dateOfBirth,
          notes: payload.notes
        }
      });
      if (result.pendingApproval) {
        setBanner(result.message);
      }
      await loadTree();
    }
  };

  const handleUploadPhoto = async (personId, file) => {
    const formData = new FormData();
    formData.append('file', file);
    await apiRequest(`/api/trees/${treeId}/people/${personId}/photo`, {
      method: 'POST',
      body: formData
    });
    await loadTree();
  };

  const handleDeletePerson = async (personId) => {
    setErrorBanner('');
    try {
      await apiRequest(`/api/trees/${treeId}/people/${personId}`, { method: 'DELETE' });
      setSelectedPersonId(null);
      await loadTree();
    } catch (err) {
      setErrorBanner(err.message || 'Could not remove person.');
    }
  };

  const handleDeleteRelationship = async (relId) => {
    setErrorBanner('');
    try {
      await apiRequest(`/api/trees/${treeId}/relationships/${relId}`, { method: 'DELETE' });
      await loadTree();
    } catch (err) {
      setErrorBanner(err.message || 'Could not remove relationship.');
    }
  };

  const handleSetSelf = async (personId) => {
    await apiRequest(`/api/trees/${treeId}/members/me/link-person`, {
      method: 'PUT',
      body: { personId }
    });
    setPerspectivePersonId(String(personId));
    await loadTree();
  };

  const handleDeleteTree = async () => {
    if (!window.confirm(`Delete "${tree.name}" permanently?`)) return;
    await apiRequest(`/api/trees/${treeId}`, { method: 'DELETE' });
    navigate('/dashboard', { replace: true });
  };

  return (
    <main className="max-w-7xl mx-auto px-3 sm:px-6 py-5 sm:py-6 space-y-4">
      {/* Top Header & Actions */}
      <div className="bg-white rounded-3xl border border-cream-200 p-4 sm:p-5 shadow-sm space-y-4">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
          <div className="space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <Link
                to="/dashboard"
                className="inline-flex items-center gap-1 min-h-[38px] px-3 rounded-xl bg-cream-100 hover:bg-cream-200 text-xs font-bold text-slate-700"
              >
                <ArrowLeft className="w-3.5 h-3.5" />
                <span>{t('tree.backToList')}</span>
              </Link>
              <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-sage-50 text-sage-700 border border-sage-100">
                {t(`roles.${tree.myRole}`)}
              </span>
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900">{tree.name}</h1>
            {tree.description && <p className="text-sm text-slate-600">{tree.description}</p>}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {canEdit && (
              <button
                type="button"
                onClick={() => setModalState({ open: true, mode: 'create', person: null, anchor: null })}
                className="min-h-[46px] px-4 rounded-2xl bg-sage-600 hover:bg-sage-700 text-white text-sm font-bold flex items-center gap-1.5 shadow-sm"
              >
                <Plus className="w-4 h-4" />
                <span>{t('tree.addPerson')}</span>
              </button>
            )}

            {isOwner && (
              <>
                <button
                  type="button"
                  onClick={() => setShowInviteModal(true)}
                  className="min-h-[46px] px-4 rounded-2xl bg-skysoft-50 hover:bg-skysoft-100 text-skysoft-600 border border-skysoft-100 text-sm font-bold flex items-center gap-1.5"
                >
                  <Share2 className="w-4 h-4" />
                  <span>{t('tree.shareInvite')}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setShowCollabModal(true)}
                  className="min-h-[46px] px-4 rounded-2xl bg-peach-50 hover:bg-peach-100 text-peach-700 border border-peach-100 text-sm font-bold flex items-center gap-1.5"
                >
                  <Users className="w-4 h-4" />
                  <span>{t('tree.manageFamily')}</span>
                  {tree.pendingProposalsCount > 0 && (
                    <span className="ml-1 px-2 py-0.5 rounded-full bg-peach-500 text-white text-xs">
                      {tree.pendingProposalsCount}
                    </span>
                  )}
                </button>
                <button
                  type="button"
                  onClick={handleDeleteTree}
                  title={t('tree.deleteTree')}
                  aria-label={t('tree.deleteTree')}
                  className="min-w-[46px] min-h-[46px] px-3 rounded-2xl border border-cream-300 hover:bg-peach-50 text-peach-700 flex items-center justify-center"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </>
            )}
          </div>
        </div>

        {/* Search & Perspective Filters */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-2 border-t border-cream-200">
          <div className="relative flex items-center">
            <Search className="w-4 h-4 text-slate-500 absolute left-3.5 pointer-events-none" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder={t('tree.searchPlaceholder')}
              className="w-full min-h-[46px] pl-10 pr-4 rounded-2xl border border-cream-300 bg-cream-50 text-sm text-slate-900"
            />
          </div>

          <div className="flex flex-col sm:flex-row sm:items-center gap-2">
            <label htmlFor="perspective-select" className="text-xs sm:text-sm font-semibold text-slate-700 shrink-0">
              {t('tree.perspectiveLabel')}
            </label>
            <select
              id="perspective-select"
              value={perspectivePersonId}
              onChange={(e) => setPerspectivePersonId(e.target.value)}
              className="flex-1 min-h-[46px] px-3.5 rounded-2xl border border-cream-300 bg-cream-50 text-sm font-medium text-slate-900"
            >
              <option value="">{t('tree.perspectiveNone')}</option>
              {people.map((p) => (
                <option key={p.id} value={p.id}>
                  {getDisplayPersonName(p, lang)}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {banner && (
        <div className="p-4 rounded-2xl bg-sage-50 border border-sage-200 text-sm text-sage-700 font-semibold">
          {banner}
        </div>
      )}
      {errorBanner && (
        <div role="alert" className="p-4 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
          {errorBanner}
        </div>
      )}

      <TreeCanvas
        people={people}
        relationships={relationships}
        selectedPersonId={selectedPersonId}
        highlightedPersonIds={highlightedIds}
        linkedSelfPersonId={tree.myLinkedPersonId}
        relationMap={relationMap}
        onSelectPerson={(p) => setSelectedPersonId(p.id)}
      />

      <PersonDrawer
        person={selectedPerson}
        myRole={tree.myRole}
        isSelf={selectedPerson?.id === tree.myLinkedPersonId}
        people={people}
        relationships={relationships}
        relationKey={selectedPerson ? relationMap.get(selectedPerson.id) : null}
        onClose={() => setSelectedPersonId(null)}
        onEdit={(p) => setModalState({ open: true, mode: 'edit', person: p, anchor: null })}
        onAddRelative={(p) => setModalState({ open: true, mode: 'add-relative', person: null, anchor: p })}
        onUploadPhoto={handleUploadPhoto}
        onDeletePerson={handleDeletePerson}
        onDeleteRelationship={handleDeleteRelationship}
        onSetSelf={handleSetSelf}
      />

      <AddPersonModal
        open={modalState.open}
        mode={modalState.mode}
        initialPerson={modalState.person}
        anchorPerson={modalState.anchor}
        allPeople={people}
        relationships={relationships}
        onClose={() => setModalState({ open: false, mode: 'create', person: null, anchor: null })}
        onSubmit={handlePersonSubmit}
      />

      <ShareInviteModal
        open={showInviteModal}
        treeId={treeId}
        onClose={() => setShowInviteModal(false)}
      />

      <CollaborationModal
        open={showCollabModal}
        treeId={treeId}
        onClose={() => setShowCollabModal(false)}
        onDataChanged={loadTree}
      />
    </main>
  );
}
