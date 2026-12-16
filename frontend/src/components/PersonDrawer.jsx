import React, { useRef, useState } from 'react';
import { Calendar, Camera, Edit3, Trash2, UserCheck, UserPlus, X } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { getDisplayPersonName, SUPPORTED_LANGUAGES } from '../i18n/languages';

export default function PersonDrawer({
  person,
  myRole,
  isSelf,
  people,
  relationships,
  relationKey,
  onClose,
  onEdit,
  onAddRelative,
  onUploadPhoto,
  onDeletePerson,
  onDeleteRelationship,
  onSetSelf
}) {
  const { lang, t } = useLanguage();
  const fileRef = useRef(null);
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState('');

  if (!person) return null;

  const canEditAny = myRole === 'OWNER' || myRole === 'EDITOR';
  const displayName = getDisplayPersonName(person, lang);
  const peopleMap = new Map(people.map((p) => [p.id, p]));

  const relatedLinks = relationships
    .filter((r) => r.personAId === person.id || r.personBId === person.id)
    .map((r) => {
      const isA = r.personAId === person.id;
      const otherId = isA ? r.personBId : r.personAId;
      const other = peopleMap.get(otherId);
      if (!other) return null;

      let roleLabelKey = 'RELATIVE';
      if (r.relationType === 'PARENT_CHILD') {
        roleLabelKey = isA
          ? other.gender === 'FEMALE'
            ? 'DAUGHTER'
            : 'SON'
          : other.gender === 'FEMALE'
          ? 'MOTHER'
          : 'FATHER';
      } else if (r.relationType === 'SPOUSE') {
        roleLabelKey = 'SPOUSE';
      } else if (r.relationType === 'SIBLING') {
        roleLabelKey = other.gender === 'FEMALE' ? 'SISTER' : 'BROTHER';
      } else if (r.relationType === 'GRANDPARENT_CHILD') {
        roleLabelKey = isA
          ? other.gender === 'FEMALE'
            ? 'GRANDDAUGHTER'
            : 'GRANDSON'
          : other.gender === 'FEMALE'
          ? 'GRANDMOTHER'
          : 'GRANDFATHER';
      } else if (r.relationType === 'UNCLE_AUNT') {
        roleLabelKey = isA
          ? other.gender === 'FEMALE'
            ? 'NIECE'
            : 'NEPHEW'
          : other.gender === 'FEMALE'
          ? 'AUNT'
          : 'UNCLE';
      } else if (r.relationType === 'COUSIN') {
        roleLabelKey = 'COUSIN';
      }
      return { id: r.id, other, roleLabelKey, createdByUserId: r.createdByUserId };
    })
    .filter(Boolean);

  const handleFileChange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadError('');
    if (file.size > 2 * 1024 * 1024) {
      setUploadError(t('tree.photoHint'));
      return;
    }
    setUploading(true);
    try {
      await onUploadPhoto(person.id, file);
    } catch (err) {
      setUploadError(err.message || 'Could not upload photo.');
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  return (
    <div className="fixed inset-0 z-40 bg-slate-900/30 flex justify-end">
      <div className="w-full max-w-md bg-white h-full overflow-y-auto border-l border-cream-200 shadow-2xl p-5 sm:p-6 space-y-6">
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-3.5 min-w-0">
            {person.hasPhoto && person.photoUrl ? (
              <img
                src={`${person.photoUrl}?v=${encodeURIComponent(person.updatedAt || '')}`}
                alt={displayName}
                className="w-16 h-16 rounded-2xl object-cover border border-cream-200 shrink-0"
              />
            ) : (
              <div className="w-16 h-16 rounded-2xl bg-sage-50 border border-sage-100 flex items-center justify-center text-sage-700 font-bold text-xl shrink-0">
                {displayName.slice(0, 2).toUpperCase()}
              </div>
            )}
            <div className="min-w-0">
              <h2 dir="auto" className="text-xl font-bold text-slate-900 break-words">
                {displayName}
              </h2>
              <p className="text-sm text-slate-600">
                {t(`person.genders.${person.gender}`)}
                {relationKey ? ` · ${t(`relations.${relationKey}`)}` : ''}
              </p>
            </div>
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

        {/* Action buttons */}
        <div className="flex flex-wrap gap-2">
          {canEditAny && (
            <button
              type="button"
              onClick={() => onAddRelative(person)}
              className="flex-1 min-h-[48px] px-4 rounded-xl bg-sage-600 hover:bg-sage-700 text-white font-semibold text-sm flex items-center justify-center gap-2"
            >
              <UserPlus className="w-4 h-4" />
              <span>{t('tree.addRelative')}</span>
            </button>
          )}
          {canEditAny && (
            <button
              type="button"
              onClick={() => onEdit(person)}
              className="min-h-[48px] px-4 rounded-xl border border-cream-300 bg-white hover:bg-cream-100 text-slate-800 font-semibold text-sm flex items-center justify-center gap-2"
            >
              <Edit3 className="w-4 h-4" />
              <span>{t('tree.editPerson')}</span>
            </button>
          )}
          {!isSelf && (
            <button
              type="button"
              onClick={() => onSetSelf(person.id)}
              className="min-h-[48px] px-3.5 rounded-xl border border-sage-200 bg-sage-50 hover:bg-sage-100 text-sage-700 font-semibold text-sm flex items-center justify-center gap-1.5"
            >
              <UserCheck className="w-4 h-4" />
              <span>{t('tree.setAsMe')}</span>
            </button>
          )}
        </div>

        {person.canDirectEdit && (
          <div className="p-3.5 rounded-2xl bg-cream-50 border border-cream-200 space-y-2">
            <input
              ref={fileRef}
              type="file"
              accept="image/jpeg,image/png"
              onChange={handleFileChange}
              className="hidden"
            />
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium text-slate-600">{t('tree.photoHint')}</span>
              <button
                type="button"
                disabled={uploading}
                onClick={() => fileRef.current?.click()}
                className="min-h-[40px] px-3.5 rounded-xl bg-white border border-cream-300 hover:bg-cream-100 text-sm font-semibold text-slate-800 flex items-center gap-1.5"
              >
                <Camera className="w-4 h-4 text-sage-600" />
                <span>{uploading ? '...' : t('tree.uploadPhoto')}</span>
              </button>
            </div>
            {uploadError && <p className="text-xs font-semibold text-peach-700">{uploadError}</p>}
          </div>
        )}

        {/* Details */}
        <div className="space-y-3 rounded-2xl border border-cream-200 p-4 bg-cream-50/50">
          <div>
            <span className="text-xs font-bold uppercase tracking-wide text-slate-500">
              {t('person.originalName')}
            </span>
            <p className="text-base font-semibold text-slate-900">{person.originalName}</p>
          </div>

          {person.dateOfBirth && (
            <div className="flex items-center gap-2 text-sm text-slate-700">
              <Calendar className="w-4 h-4 text-sage-600" />
              <span>
                {t('person.born')}: {person.dateOfBirth}
              </span>
            </div>
          )}

          {person.notes && (
            <div>
              <span className="text-xs font-bold uppercase tracking-wide text-slate-500">
                {t('person.notes')}
              </span>
              <p className="text-sm text-slate-700 whitespace-pre-wrap mt-0.5">{person.notes}</p>
            </div>
          )}

          {person.localizedNames && Object.keys(person.localizedNames).length > 0 && (
            <div>
              <span className="text-xs font-bold uppercase tracking-wide text-slate-500">
                {t('person.localizedNames')}
              </span>
              <div className="mt-1.5 flex flex-wrap gap-1.5">
                {Object.entries(person.localizedNames).map(([code, val]) => {
                  const meta = SUPPORTED_LANGUAGES.find((l) => l.code === code);
                  return (
                    <span
                      key={code}
                      dir="auto"
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-xl bg-white border border-cream-200 text-xs text-slate-800"
                    >
                      <strong className="text-sage-700">{meta ? meta.nativeLabel : code}:</strong> {val}
                    </span>
                  );
                })}
              </div>
            </div>
          )}
        </div>

        {/* Direct relationships */}
        <div className="space-y-2.5">
          <h3 className="text-sm font-bold text-slate-800 uppercase tracking-wide">
            Family Connections ({relatedLinks.length})
          </h3>
          {relatedLinks.length === 0 ? (
            <p className="text-sm text-slate-500">No links yet. Use "Add Relative" above.</p>
          ) : (
            <ul className="space-y-2">
              {relatedLinks.map((link) => (
                <li
                  key={link.id}
                  className="flex items-center justify-between gap-2 p-3 rounded-2xl border border-cream-200 bg-white"
                >
                  <div>
                    <span className="text-xs font-bold text-sage-700 block">
                      {t(`relations.${link.roleLabelKey}`)}
                    </span>
                    <span dir="auto" className="text-sm font-semibold text-slate-900">
                      {getDisplayPersonName(link.other, lang)}
                    </span>
                  </div>
                  {(myRole === 'OWNER' || (myRole === 'EDITOR' && person.canDirectEdit)) && (
                    <button
                      type="button"
                      onClick={() => onDeleteRelationship(link.id)}
                      title="Remove link"
                      className="min-w-[40px] min-h-[40px] rounded-xl hover:bg-peach-50 text-peach-700 flex items-center justify-center"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  )}
                </li>
              ))}
            </ul>
          )}
        </div>

        {person.canDirectEdit && (
          <div className="pt-2 border-t border-cream-200">
            <button
              type="button"
              onClick={() => {
                if (window.confirm(t('tree.deleteConfirm'))) {
                  onDeletePerson(person.id);
                }
              }}
              className="w-full min-h-[48px] px-4 rounded-xl border border-peach-500 text-peach-700 bg-peach-50 hover:bg-peach-100 font-semibold text-sm flex items-center justify-center gap-2"
            >
              <Trash2 className="w-4 h-4" />
              <span>{t('tree.deletePerson')}</span>
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
