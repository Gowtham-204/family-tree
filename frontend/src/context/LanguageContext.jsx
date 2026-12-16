import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { apiRequest } from '../api/client';
import { useAuth } from './AuthContext';
import { SUPPORTED_LANGUAGES } from '../i18n/languages';
import en from '../i18n/locales/en.json';
import hi from '../i18n/locales/hi.json';
import te from '../i18n/locales/te.json';
import ta from '../i18n/locales/ta.json';
import kn from '../i18n/locales/kn.json';
import ml from '../i18n/locales/ml.json';
import mr from '../i18n/locales/mr.json';
import bn from '../i18n/locales/bn.json';
import gu from '../i18n/locales/gu.json';
import pa from '../i18n/locales/pa.json';
import orLocale from '../i18n/locales/or.json';
import ur from '../i18n/locales/ur.json';

const LOCALES = { en, hi, te, ta, kn, ml, mr, bn, gu, pa, or: orLocale, ur };
const LanguageContext = createContext(null);

function resolveNested(obj, path) {
  return path.split('.').reduce((acc, part) => (acc && acc[part] !== undefined ? acc[part] : undefined), obj);
}

export function LanguageProvider({ children }) {
  const { user, updateUserState } = useAuth();
  const [lang, setLangState] = useState('en');

  useEffect(() => {
    if (user && user.preferredLanguage && LOCALES[user.preferredLanguage]) {
      setLangState(user.preferredLanguage);
    }
  }, [user]);

  useEffect(() => {
    document.documentElement.lang = lang;
  }, [lang]);

  const setLanguage = useCallback(async (newCode) => {
    const valid = SUPPORTED_LANGUAGES.some((l) => l.code === newCode) ? newCode : 'en';
    setLangState(valid);
    if (user) {
      try {
        const updated = await apiRequest('/api/auth/preferences', {
          method: 'PATCH',
          body: { preferredLanguage: valid }
        });
        updateUserState(updated);
      } catch {
        // Keep selected view language in UI even if preference sync fails transiently
      }
    }
  }, [user, updateUserState]);

  const t = useCallback((key) => {
    const current = LOCALES[lang] || en;
    const val = resolveNested(current, key);
    if (val !== undefined) return val;
    const fallback = resolveNested(en, key);
    return fallback !== undefined ? fallback : key;
  }, [lang]);

  return (
    <LanguageContext.Provider value={{ lang, setLanguage, t, languages: SUPPORTED_LANGUAGES }}>
      {children}
    </LanguageContext.Provider>
  );
}

export function useLanguage() {
  const ctx = useContext(LanguageContext);
  if (!ctx) throw new Error('useLanguage must be used inside LanguageProvider');
  return ctx;
}
