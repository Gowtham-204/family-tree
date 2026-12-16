import React from 'react';
import { Link } from 'react-router-dom';
import { Globe, Lock, Share2, TreePine } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

export default function LandingPage() {
  const { t } = useLanguage();

  return (
    <main className="max-w-6xl mx-auto px-4 sm:px-6 py-10 sm:py-16 space-y-12">
      <section className="bg-white rounded-3xl border border-cream-200 shadow-sm p-6 sm:p-12 text-center space-y-6">
        <span className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-sage-50 border border-sage-100 text-sage-700 text-sm font-semibold">
          <Lock className="w-4 h-4" aria-hidden="true" />
          <span>{t('landing.badge')}</span>
        </span>

        <h1 className="text-3xl sm:text-5xl font-bold text-slate-900 tracking-tight max-w-3xl mx-auto leading-tight">
          {t('landing.headline')}
        </h1>

        <p className="text-base sm:text-lg text-slate-600 max-w-2xl mx-auto leading-relaxed">
          {t('landing.subheadline')}
        </p>

        <div className="flex flex-col sm:flex-row items-center justify-center gap-3 pt-2">
          <Link
            to="/register"
            className="w-full sm:w-auto min-h-[52px] px-7 py-3 rounded-2xl bg-sage-600 hover:bg-sage-700 text-white font-bold text-base shadow-sm flex items-center justify-center transition-colors"
          >
            {t('landing.ctaRegister')}
          </Link>
          <Link
            to="/login"
            className="w-full sm:w-auto min-h-[52px] px-7 py-3 rounded-2xl border-2 border-cream-300 bg-cream-50 hover:bg-cream-100 text-slate-900 font-bold text-base flex items-center justify-center transition-colors"
          >
            {t('landing.ctaLogin')}
          </Link>
        </div>

        <p className="text-xs sm:text-sm text-slate-500 pt-1">{t('landing.authOnlyNotice')}</p>
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <div className="bg-white rounded-3xl border border-cream-200 p-6 space-y-3 shadow-sm">
          <span className="w-12 h-12 rounded-2xl bg-sage-50 text-sage-600 flex items-center justify-center">
            <TreePine className="w-6 h-6" aria-hidden="true" />
          </span>
          <h2 className="text-lg font-bold text-slate-900">{t('landing.feature1Title')}</h2>
          <p className="text-sm text-slate-600 leading-relaxed">{t('landing.feature1Desc')}</p>
        </div>

        <div className="bg-white rounded-3xl border border-cream-200 p-6 space-y-3 shadow-sm">
          <span className="w-12 h-12 rounded-2xl bg-peach-50 text-peach-700 flex items-center justify-center">
            <Share2 className="w-6 h-6" aria-hidden="true" />
          </span>
          <h2 className="text-lg font-bold text-slate-900">{t('landing.feature2Title')}</h2>
          <p className="text-sm text-slate-600 leading-relaxed">{t('landing.feature2Desc')}</p>
        </div>

        <div className="bg-white rounded-3xl border border-cream-200 p-6 space-y-3 shadow-sm">
          <span className="w-12 h-12 rounded-2xl bg-skysoft-50 text-skysoft-600 flex items-center justify-center">
            <Globe className="w-6 h-6" aria-hidden="true" />
          </span>
          <h2 className="text-lg font-bold text-slate-900">{t('landing.feature3Title')}</h2>
          <p className="text-sm text-slate-600 leading-relaxed">{t('landing.feature3Desc')}</p>
        </div>
      </section>
    </main>
  );
}
