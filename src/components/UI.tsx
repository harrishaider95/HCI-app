import React from 'react';

export function Card({
  children,
  className = '',
  highlight = false,
}: {
  children: React.ReactNode;
  className?: string;
  highlight?: boolean;
}) {
  return (
    <div
      className={`bg-white rounded-2xl p-5 transition-colors ${
        highlight
          ? 'border-2 border-[#2055A5]'
          : 'border border-slate-200'
      } ${className}`}
    >
      {children}
    </div>
  );
}

export function StatusNotice({
  tone,
  title,
  children,
  className = '',
}: {
  tone: 'info' | 'success' | 'warning' | 'error';
  title?: string;
  children: React.ReactNode;
  className?: string;
}) {
  const styles = {
    info: 'bg-[#EAF1FF] border-[#C5D9FF] text-[#1E3A6D]',
    success: 'bg-[#ECFDF5] border-[#BBF7D0] text-[#14532D]',
    warning: 'bg-[#FEF3C7] border-[#FDE68A] text-[#78350F]',
    error: 'bg-[#FEF2F2] border-[#FECACA] text-[#7F1D1D]',
  }[tone];

  return (
    <div className={`border rounded-xl px-4 py-3 text-sm ${styles} ${className}`}>
      {title && <p className="font-semibold mb-0.5">{title}</p>}
      <div className="leading-relaxed">{children}</div>
    </div>
  );
}

export function PriorityBadge({
  tier,
  label,
}: {
  tier: 'High' | 'Medium' | 'Lower' | 'Success' | 'AI';
  label?: string;
}) {
  const styles = {
    High: 'bg-[#FEE2E2] text-[#991B1B]',
    Medium: 'bg-[#FEF3C7] text-[#92400E]',
    Lower: 'bg-[#F1F5F9] text-[#475569]',
    Success: 'bg-[#DCFCE7] text-[#166534]',
    AI: 'bg-[#FEF3C7] text-[#92400E] border border-[#F59E0B]/40',
  }[tier];

  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-md text-xs font-semibold whitespace-nowrap shrink-0 ${styles}`}>
      {label ?? tier}
    </span>
  );
}

export function PrimaryButton({
  children,
  onClick,
  type = 'button',
  disabled = false,
  className = '',
}: {
  children: React.ReactNode;
  onClick?: () => void;
  type?: 'button' | 'submit' | 'reset';
  disabled?: boolean;
  className?: string;
}) {
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-[#2055A5] text-white text-sm font-semibold hover:bg-[#19468A] disabled:opacity-50 disabled:cursor-not-allowed transition-colors whitespace-nowrap shrink-0 cursor-pointer ${className}`}
    >
      {children}
    </button>
  );
}

export function SecondaryButton({
  children,
  onClick,
  type = 'button',
  disabled = false,
  className = '',
}: {
  children: React.ReactNode;
  onClick?: () => void;
  type?: 'button' | 'submit' | 'reset';
  disabled?: boolean;
  className?: string;
}) {
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-white border border-slate-300 text-[#202938] text-sm font-semibold hover:bg-slate-50 disabled:opacity-50 disabled:cursor-not-allowed transition-colors whitespace-nowrap shrink-0 cursor-pointer ${className}`}
    >
      {children}
    </button>
  );
}

export function ProgressBar({
  value,
  colorClass = 'bg-[#2055A5]',
  className = '',
}: {
  value: number;
  colorClass?: string;
  className?: string;
}) {
  const clamped = Math.max(0, Math.min(100, value));
  return (
    <div className={`w-full h-2 bg-slate-200 rounded-full overflow-hidden ${className}`}>
      <div
        className={`h-full rounded-full transition-all duration-300 ${colorClass}`}
        style={{ width: `${clamped}%` }}
      />
    </div>
  );
}

export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="bg-white border border-slate-200 rounded-2xl p-8 text-center">
      <h3 className="text-base font-semibold text-[#202938]">{title}</h3>
      <p className="text-sm text-[#687386] mt-1 max-w-md mx-auto">{description}</p>
      {action && <div className="mt-4 flex justify-center">{action}</div>}
    </div>
  );
}
