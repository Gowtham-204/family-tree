import React, { useEffect, useState } from 'react';
import { ChevronDown, ChevronUp, X } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { getDisplayPersonName, SUPPORTED_LANGUAGES } from '../i18n/languages';

const RELATION_OPTIONS = [
  'FATHER',
  'MOTHER',
  'SPOUSE',
  'SON',
  'DAUGHTER',
  'BROTHER',
  'SISTER',
  'GRANDFATHER',
  'GRANDMOTHER',
  'UNCLE',
  'AUNT',
  'COUSIN',
  'GRANDSON',
  'GRANDDAUGHTER',
  'NEPHEW',
  'NIECE'
];

export default function AddPersonModal({
  open,
  mode, // 'create' | 'edit' | 'add-relative'
  initialPerson,
  anchorPerson,
  allPeople,
  relationships,
  onClose,
  onSubmit
}) {
  const { lang, t } = useLanguage();
  const [originalName, setOriginalName] = useState('');
  const [localizedNames, setLocalizedNames] = useState({});
  const [gender, setGender] = useState('PREFER_NOT_TO_SAY');
  const [dateOfBirth, setDateOfBirth] = useState('');
  const [notes, setNotes] = useState('');
  const [relationRole, setRelationRole] = useState('SON');
  const [linkMode, setLinkMode] = useState('new'); // 'new' | 'existing'
  const [existingRelativeId, setExistingRelativeId] = useState('');
  const [viaPersonId, setViaPersonId] = useState('');
  const [showTranslations, setShowTranslations] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!open) return;
    setError('');
    setSaving(false);
    setLinkMode('new');
    setExistingRelativeId('');
    setViaPersonId('');
    if (mode === 'edit' && initialPerson) {
      setOriginalName(initialPerson.originalName || '');
      setLocalizedNames(initialPerson.localizedNames || {});
      setGender(initialPerson.gender || 'PREFER_NOT_TO_SAY');
      setDateOfBirth(initialPerson.dateOfBirth || '');
      setNotes(initialPerson.notes || '');
      setShowTranslations(Object.keys(initialPerson.localizedNames || {}).length > 0);
    } else {
      setOriginalName('');
      setLocalizedNames({});
      setGender('PREFER_NOT_TO_SAY');
      setDateOfBirth('');
      setNotes('');
      setRelationRole('FATHER');
      setShowTranslations(false);
    }
  }, [open, mode, initialPerson]);

  if (!open) return null;

  const anchorParents = anchorPerson
    ? relationships
        .filter((r) => r.relationType === 'PARENT_CHILD' && r.personBId === anchorPerson.id)
        .map((r) => allPeople.find((p) => p.id === r.personAId))
        .filter(Boolean)
    : [];

  const needsViaParentHint =
    mode === 'add-relative' &&
    anchorParents.length > 0 &&
    ['GRANDFATHER', 'GRANDMOTHER', 'UNCLE', 'AUNT'].includes(relationRole);

  const availableExisting = anchorPerson
    ? allPeople.filter((p) => p.id !== anchorPerson.id)
    : [];

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      const cleanedLocalized = {};
      for (const [k, v] of Object.entries(localizedNames)) {
        if (v && v.trim()) cleanedLocalized[k] = v.trim();
      }
      await onSubmit({
        mode,
        personId: initialPerson?.id,
        anchorPersonId: anchorPerson?.id,
        relationRole,
        linkMode,
        existingRelativeId: existingRelativeId ? Number(existingRelativeId) : null,
        viaPersonId: viaPersonId ? Number(viaPersonId) : null,
        originalName: originalName.trim(),
        localizedNames: cleanedLocalized,
        gender,
        dateOfBirth: dateOfBirth || null,
        notes: notes.trim() || null
      });
      onClose();
    } catch (err) {
      setError(err.message || 'Unable to save details.');
    } finally {
      setSaving(false);
    }
  };

  const title =
    mode === 'edit'
      ? t('tree.editPerson')
      : mode === 'add-relative'
      ? `${t('tree.addRelative')} (${getDisplayPersonName(anchorPerson, lang)})`
      : t('tree.addPerson');

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/35 backdrop-blur-xs flex items-center justify-center p-3 sm:p-4">
      <div
        role="dialog"
        aria-modal="true"
        className="w-full max-w-lg max-h-[90vh] overflow-y-auto bg-white rounded-3xl border border-cream-200 shadow-xl p-5 sm:p-7 space-y-5"
      >
        <div className="flex items-start justify-between gap-3">
          <h2 className="text-xl font-bold text-slate-900">{title}</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('person.cancel')}
            className="min-w-[44px] min-h-[44px] rounded-xl hover:bg-cream-100 flex items-center justify-center text-slate-600"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {mode === 'edit' && initialPerson && !initialPerson.canDirectEdit && (
          <div className="p-3.5 rounded-2xl bg-peach-50 border border-peach-100 text-sm text-peach-700 font-medium">
            {t('tree.pendingNotice')}
          </div>
        )}

        {error && (
          <div className="p-3.5 rounded-2xl bg-peach-50 border border-peach-500 text-sm text-peach-700 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          {mode === 'add-relative' && (
            <>
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                  {t('person.relationRole')} {getDisplayPersonName(anchorPerson, lang)}
                </label>
                <select
                  value={relationRole}
                  onChange={(e) => setRelationRole(e.target.value)}
                  className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-cream-50 text-slate-900 font-medium"
                >
                  {RELATION_OPTIONS.map((role) => (
                    <option key={role} value={role}>
                      {t(`relations.${role}`)}
                    </option>
                  ))}
                </select>
              </div>

              {needsViaParentHint && (
                <div>
                  <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                    {t('person.viaParent')}
                  </label>
                  <select
                    value={viaPersonId}
                    onChange={(e) => setViaPersonId(e.target.value)}
                    className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                  >
                    <option value="">-- Direct link --</option>
                    {anchorParents.map((p) => (
                      <option key={p.id} value={p.id}>
                        {getDisplayPersonName(p, lang)}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              {availableExisting.length > 0 && (
                <div className="flex gap-2 p-1 rounded-2xl bg-cream-100 border border-cream-200">
                  <button
                    type="button"
                    onClick={() => setLinkMode('new')}
                    className={`flex-1 min-h-[44px] rounded-xl text-sm font-semibold transition-colors ${
                      linkMode === 'new' ? 'bg-white text-sage-700 shadow-sm' : 'text-slate-600'
                    }`}
                  >
                    {t('person.newPersonMode')}
                  </button>
                  <button
                    type="button"
                    onClick={() => setLinkMode('existing')}
                    className={`flex-1 min-h-[44px] rounded-xl text-sm font-semibold transition-colors ${
                      linkMode === 'existing' ? 'bg-white text-sage-700 shadow-sm' : 'text-slate-600'
                    }`}
                  >
                    {t('person.existingPersonMode')}
                  </button>
                </div>
              )}
            </>
          )}

          {mode === 'add-relative' && linkMode === 'existing' ? (
            <div>
              <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                {t('person.connectExisting')}
              </label>
              <select
                required
                value={existingRelativeId}
                onChange={(e) => setExistingRelativeId(e.target.value)}
                className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
              >
                <option value="">-- Select person --</option>
                {availableExisting.map((p) => (
                  <option key={p.id} value={p.id}>
                    {getDisplayPersonName(p, lang)}
                  </option>
                ))}
              </select>
            </div>
          ) : (
            <>
              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                  {t('person.originalName')} *
                </label>
                <input
                  type="text"
                  required
                  maxLength={120}
                  value={originalName}
                  onChange={(e) => setOriginalName(e.target.value)}
                  placeholder="e.g., Lakshmi Devi"
                  className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                    {t('person.gender')} *
                  </label>
                  <select
                    value={gender}
                    onChange={(e) => setGender(e.target.value)}
                    className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                  >
                    <option value="MALE">{t('person.genders.MALE')}</option>
                    <option value="FEMALE">{t('person.genders.FEMALE')}</option>
                    <option value="OTHER">{t('person.genders.OTHER')}</option>
                    <option value="PREFER_NOT_TO_SAY">{t('person.genders.PREFER_NOT_TO_SAY')}</option>
                  </select>
                </div>

                <div>
                  <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                    {t('person.dateOfBirth')}
                  </label>
                  <input
                    type="date"
                    max={new Date().toISOString().split('T')[0]}
                    value={dateOfBirth}
                    onChange={(e) => setDateOfBirth(e.target.value)}
                    className="w-full min-h-[48px] px-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                  />
                </div>
              </div>

              <div>
                <label className="block text-sm font-semibold text-slate-800 mb-1.5">
                  {t('person.notes')}
                </label>
                <textarea
                  rows={3}
                  maxLength={2000}
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  className="w-full p-3.5 rounded-xl border border-cream-300 bg-white text-slate-900"
                />
              </div>

              <div className="border border-cream-200 rounded-2xl bg-cream-50 overflow-hidden">
                <button
                  type="button"
                  onClick={() => setShowTranslations((s) => !s)}
                  className="w-full min-h-[48px] px-4 py-2.5 flex items-center justify-between text-sm font-semibold text-sage-700 hover:bg-cream-100"
                >
                  <span>{t('person.localizedNames')}</span>
                  {showTranslations ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                </button>
                {showTranslations && (
                  <div className="p-4 pt-2 space-y-3 border-t border-cream-200 bg-white">
                    <p className="text-xs text-slate-600">{t('person.localizedHelp')}</p>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      {SUPPORTED_LANGUAGES.map((item) => (
                        <div key={item.code}>
                          <label className="block text-xs font-semibold text-slate-700 mb-1">
                            {item.nativeLabel} ({item.label})
                          </label>
                          <input
                            type="text"
                            dir={item.dir}
                            maxLength={120}
                            value={localizedNames[item.code] || ''}
                            onChange={(e) =>
                              setLocalizedNames((prev) => ({ ...prev, [item.code]: e.target.value }))
                            }
                            placeholder={originalName || item.nativeLabel}
                            className="w-full min-h-[42px] px-3 rounded-xl border border-cream-300 text-sm"
                          />
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </>
          )}

          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-2.5 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[48px] px-5 rounded-xl border border-cream-300 bg-white hover:bg-cream-100 text-slate-800 font-semibold"
            >
              {t('person.cancel')}
            </button>
            <button
              type="submit"
              disabled={saving}
              className="min-h-[48px] px-6 rounded-xl bg-sage-600 hover:bg-sage-700 disabled:opacity-60 text-white font-semibold shadow-sm"
            >
              {saving ? '...' : t('person.save')}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
