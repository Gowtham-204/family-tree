import React from 'react';
import { Calendar, User } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { getDisplayPersonName } from '../i18n/languages';
import { CARD_HEIGHT, CARD_WIDTH } from '../utils/treeLayout';

export default function PersonCard({
  person,
  x,
  y,
  isSelected,
  isHighlighted,
  isSelf,
  relationKey,
  onSelect
}) {
  const { lang, t } = useLanguage();
  const displayName = getDisplayPersonName(person, lang);

  const genderStyles =
    person.gender === 'MALE'
      ? 'bg-skysoft-50 border-skysoft-100 ring-skysoft-600'
      : person.gender === 'FEMALE'
      ? 'bg-peach-50 border-peach-100 ring-peach-500'
      : 'bg-sage-50 border-sage-100 ring-sage-600';

  const avatarStyles =
    person.gender === 'MALE'
      ? 'bg-skysoft-100 text-skysoft-600'
      : person.gender === 'FEMALE'
      ? 'bg-peach-100 text-peach-700'
      : 'bg-sage-100 text-sage-700';

  const initials = displayName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((s) => s[0])
    .join('')
    .toUpperCase();

  const birthYear = person.dateOfBirth ? String(person.dateOfBirth).slice(0, 4) : null;
  const isUrdu = lang === 'ur';

  return (
    <button
      type="button"
      onClick={(e) => {
        e.stopPropagation();
        onSelect(person);
      }}
      style={{
        width: `${CARD_WIDTH}px`,
        height: `${CARD_HEIGHT}px`,
        transform: `translate(${x}px, ${y}px)`
      }}
      className={`absolute top-0 left-0 text-left rounded-2xl border-2 p-3 shadow-sm transition-shadow cursor-pointer flex items-center gap-3 select-none bg-white hover:shadow-md ${
        isSelected
          ? 'border-sage-600 ring-4 ring-sage-100 shadow-md'
          : isHighlighted
          ? 'border-amber-500 ring-4 ring-amber-100'
          : `${genderStyles.split(' ')[1]} hover:border-sage-500`
      }`}
    >
      {person.hasPhoto && person.photoUrl ? (
        <img
          src={person.photoUrl}
          alt={displayName}
          className="w-14 h-14 rounded-2xl object-cover border border-cream-200 shrink-0 bg-cream-100"
        />
      ) : (
        <div
          className={`w-14 h-14 rounded-2xl flex items-center justify-center font-bold text-lg shrink-0 ${avatarStyles}`}
          aria-hidden="true"
        >
          {initials || <User className="w-6 h-6" />}
        </div>
      )}

      <div className="min-w-0 flex-1 flex flex-col justify-center gap-1">
        <div className="flex items-center gap-1.5 flex-wrap">
          {relationKey && (
            <span className="inline-block px-2 py-0.5 rounded-full text-[11px] font-bold bg-sage-50 text-sage-700 border border-sage-100 truncate max-w-full">
              {t(`relations.${relationKey}`)}
            </span>
          )}
          {isSelf && !relationKey && (
            <span className="inline-block px-2 py-0.5 rounded-full text-[11px] font-bold bg-peach-100 text-peach-700">
              {t('tree.youBadge')}
            </span>
          )}
        </div>

        <div
          dir="auto"
          className={`font-bold text-slate-900 text-sm leading-snug line-clamp-2 ${isUrdu ? 'urdu-script' : ''}`}
        >
          {displayName}
        </div>

        {birthYear && (
          <div className="flex items-center gap-1 text-xs text-slate-600">
            <Calendar className="w-3.5 h-3.5 shrink-0" aria-hidden="true" />
            <span>{birthYear}</span>
          </div>
        )}
      </div>
    </button>
  );
}
