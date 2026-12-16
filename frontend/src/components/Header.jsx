import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LogOut, TreePine } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import LanguageSwitcher from './LanguageSwitcher';

export default function Header() {
  const { user, logout } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();

  const handleLogout = async () => {
    await logout();
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-30 bg-white/95 backdrop-blur border-b border-cream-200 shadow-sm">
      <div className="max-w-7xl mx-auto px-3 sm:px-6 py-2.5 flex flex-wrap items-center justify-between gap-2">
        <Link
          to={user ? '/dashboard' : '/'}
          className="flex items-center gap-2.5 min-h-[44px] px-1 rounded-xl hover:bg-sage-50 transition-colors"
        >
          <span className="w-10 h-10 rounded-xl bg-sage-50 border border-sage-100 flex items-center justify-center text-sage-600 shrink-0">
            <TreePine className="w-6 h-6" aria-hidden="true" />
          </span>
          <span className="flex flex-col leading-tight">
            <span className="text-lg font-bold text-slate-900">{t('appName')}</span>
            <span className="text-xs font-medium text-sage-700">{t('appSubtitle')}</span>
          </span>
        </Link>

        <div className="flex flex-wrap items-center gap-2 sm:gap-3">
          <LanguageSwitcher />

          {user ? (
            <>
              <Link
                to="/dashboard"
                className="hidden md:inline-flex items-center min-h-[44px] px-4 py-2 rounded-xl text-sm font-semibold text-sage-700 bg-sage-50 hover:bg-sage-100 transition-colors"
              >
                {t('nav.myTrees')}
              </Link>
              <span className="hidden sm:inline-flex items-center min-h-[44px] px-3 py-1.5 rounded-xl bg-cream-100 border border-cream-200 text-sm font-medium text-slate-700 max-w-[160px] truncate">
                {user.fullName}
              </span>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 min-h-[44px] px-3.5 py-2 rounded-xl border border-cream-300 bg-white hover:bg-peach-50 text-slate-800 text-sm font-semibold transition-colors"
              >
                <LogOut className="w-4 h-4 text-peach-700" aria-hidden="true" />
                <span>{t('nav.signOut')}</span>
              </button>
            </>
          ) : (
            <div className="flex items-center gap-2">
              <Link
                to="/login"
                className="inline-flex items-center min-h-[44px] px-3.5 py-2 rounded-xl border border-cream-300 bg-white hover:bg-cream-100 text-slate-800 text-sm font-semibold transition-colors"
              >
                {t('nav.signIn')}
              </Link>
              <Link
                to="/register"
                className="inline-flex items-center min-h-[44px] px-4 py-2 rounded-xl bg-sage-600 hover:bg-sage-700 text-white text-sm font-semibold shadow-sm transition-colors"
              >
                {t('nav.register')}
              </Link>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
