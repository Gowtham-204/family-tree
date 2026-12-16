import React from 'react';
import { Link } from 'react-router-dom';
import { AlertTriangle, FileQuestion, ShieldAlert } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

function ErrorLayout({ code, title, description, Icon, accentClass }) {
  const { t } = useLanguage();
  return (
    <main className="max-w-lg mx-auto px-4 py-14">
      <div className="bg-white rounded-3xl border border-cream-200 shadow-sm p-8 text-center space-y-5">
        <div className={`w-16 h-16 mx-auto rounded-2xl flex items-center justify-center ${accentClass}`}>
          <Icon className="w-8 h-8" aria-hidden="true" />
        </div>
        <span className="inline-block px-3 py-1 rounded-full bg-cream-100 text-xs font-bold text-slate-700">
          HTTP {code}
        </span>
        <h1 className="text-2xl font-bold text-slate-900">{title}</h1>
        <p className="text-sm sm:text-base text-slate-600">{description}</p>
        <Link
          to="/"
          className="inline-flex items-center justify-center min-h-[48px] px-6 rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold"
        >
          {t('errors.goHome')}
        </Link>
      </div>
    </main>
  );
}

export function NotFoundPage() {
  const { t } = useLanguage();
  return (
    <ErrorLayout
      code="404"
      title={t('errors.notFoundTitle')}
      description={t('errors.notFoundDesc')}
      Icon={FileQuestion}
      accentClass="bg-skysoft-50 text-skysoft-600"
    />
  );
}

export function ForbiddenPage() {
  const { t } = useLanguage();
  return (
    <ErrorLayout
      code="403"
      title={t('errors.forbiddenTitle')}
      description={t('errors.forbiddenDesc')}
      Icon={ShieldAlert}
      accentClass="bg-peach-50 text-peach-700"
    />
  );
}

export function ServerErrorPage() {
  const { t } = useLanguage();
  return (
    <ErrorLayout
      code="500"
      title={t('errors.serverTitle')}
      description={t('errors.serverDesc')}
      Icon={AlertTriangle}
      accentClass="bg-amber-50 text-amber-700"
    />
  );
}
