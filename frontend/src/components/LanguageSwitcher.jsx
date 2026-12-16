import React from 'react';
import { Globe } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

export default function LanguageSwitcher() {
  const { lang, setLanguage, t, languages } = useLanguage();

  return (
    <div className="flex items-center gap-2">
      <label htmlFor="language-select" className="sr-only">
        {t('languageLabel')}
      </label>
      <div className="relative flex items-center">
        <Globe className="w-4 h-4 text-sage-600 pointer-events-none absolute left-3" aria-hidden="true" />
        <select
          id="language-select"
          aria-label={t('languageLabel')}
          value={lang}
          onChange={(e) => setLanguage(e.target.value)}
          className="min-h-[44px] pl-9 pr-8 py-2 rounded-xl border border-cream-300 bg-cream-50 text-slate-800 text-sm font-medium shadow-sm hover:border-sage-500 focus:border-sage-600 cursor-pointer max-w-[175px] sm:max-w-[220px]"
        >
          {languages.map((item) => (
            <option key={item.code} value={item.code}>
              {item.nativeLabel} ({item.label})
            </option>
          ))}
        </select>
      </div>
    </div>
  );
}
