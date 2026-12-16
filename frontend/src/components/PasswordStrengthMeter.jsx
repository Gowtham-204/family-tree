import React from 'react';
import { Check, Circle } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { evaluatePasswordStrength } from '../utils/validation';

export default function PasswordStrengthMeter({ password }) {
  const { t } = useLanguage();
  const { score, checks } = evaluatePasswordStrength(password);

  const label =
    score <= 2 ? t('auth.strengthWeak') : score <= 4 ? t('auth.strengthFair') : t('auth.strengthStrong');
  const barColor =
    score <= 2 ? 'bg-peach-500' : score <= 4 ? 'bg-amber-500' : 'bg-sage-600';

  const items = [
    { key: 'length', ok: checks.length, text: '10+ characters' },
    { key: 'upper', ok: checks.upper, text: 'Uppercase (A-Z)' },
    { key: 'lower', ok: checks.lower, text: 'Lowercase (a-z)' },
    { key: 'digit', ok: checks.digit, text: 'Number (0-9)' },
    { key: 'symbol', ok: checks.symbol, text: 'Symbol (!@#$...)' }
  ];

  return (
    <div className="mt-2 p-3 rounded-xl bg-cream-50 border border-cream-200 space-y-2">
      <div className="flex items-center justify-between text-xs font-semibold text-slate-700">
        <span>{t('auth.passwordPolicy')}</span>
        <span>{label}</span>
      </div>
      <div className="h-2 w-full rounded-full bg-cream-200 overflow-hidden">
        <div
          className={`h-full transition-all duration-200 ${barColor}`}
          style={{ width: `${(score / 5) * 100}%` }}
        />
      </div>
      <ul className="grid grid-cols-2 sm:grid-cols-3 gap-1.5 text-xs">
        {items.map((item) => (
          <li
            key={item.key}
            className={`flex items-center gap-1 ${item.ok ? 'text-sage-700 font-semibold' : 'text-slate-500'}`}
          >
            {item.ok ? <Check className="w-3.5 h-3.5 shrink-0" /> : <Circle className="w-3 h-3 shrink-0" />}
            <span>{item.text}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
