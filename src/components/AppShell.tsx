import React from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  Home,
  BookOpen,
  ClipboardCheck,
  Sparkles,
  BarChart3,
  Users,
  User as UserIcon,
  Bell,
  FileCheck2,
  ShieldCheck,
  WifiOff,
  Zap,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';

const PRIMARY_NAV = [
  { to: '/home', label: 'Home', urLabel: 'ہوم', icon: Home },
  { to: '/study', label: 'Study', urLabel: 'مطالعہ', icon: BookOpen },
  { to: '/practice', label: 'Practice', urLabel: 'مشق', icon: ClipboardCheck },
  { to: '/ai-tutor', label: 'AI Tutor', urLabel: 'اے آئی ٹیوٹر', icon: Sparkles },
  { to: '/answer-checker', label: 'Answer Checker', urLabel: 'جواب چیکر', icon: FileCheck2 },
  { to: '/progress', label: 'Progress', urLabel: 'کارکردگی', icon: BarChart3 },
  { to: '/community', label: 'Community', urLabel: 'کمیونٹی', icon: Users },
  { to: '/portals', label: 'Portals', urLabel: 'پورٹل', icon: ShieldCheck },
  { to: '/profile', label: 'Profile', urLabel: 'پروفائل', icon: UserIcon },
];

const MOBILE_NAV = [
  { to: '/home', label: 'Home', icon: Home },
  { to: '/study', label: 'Study', icon: BookOpen },
  { to: '/practice', label: 'Practice', icon: ClipboardCheck },
  { to: '/ai-tutor', label: 'AI Tutor', icon: Sparkles },
  { to: '/progress', label: 'Progress', icon: BarChart3 },
];

export function AppShell({ children }: { children: React.ReactNode }) {
  const {
    profile,
    notifications,
    isOnline,
    isExamSessionActive,
    triggerQuickRecall,
    topics,
  } = useExamReady();
  const navigate = useNavigate();
  const location = useLocation();

  const unreadCount = notifications.filter((n) => !n.read).length;
  const isUrdu = profile?.language === 'ur';
  const largeText = profile?.textSize === 'large';

  const initials = (profile?.displayName || 'HR')
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const pageTitle = (() => {
    const p = location.pathname;
    if (p.startsWith('/home')) return 'Home';
    if (p.startsWith('/study')) return 'Study Planner';
    if (p.startsWith('/practice')) return 'Practice & Papers';
    if (p.startsWith('/ai-tutor')) return 'AI Tutor';
    if (p.startsWith('/answer-checker')) return 'AI Answer Checker';
    if (p.startsWith('/progress')) return 'Progress & Analytics';
    if (p.startsWith('/community')) return 'Community & Challenges';
    if (p.startsWith('/portals')) return 'Teacher, Parent & Admin';
    if (p.startsWith('/notifications')) return 'Notifications';
    if (p.startsWith('/profile')) return 'Profile & Settings';
    return 'ExamReady';
  })();

  return (
    <div className={`min-h-screen bg-[#F5F7FB] text-[#202938] flex ${largeText ? 'text-[17px]' : ''}`}>
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:flex-col lg:w-64 lg:fixed lg:inset-y-0 bg-white border-r border-slate-200 z-30">
        <div className="px-6 py-5 border-b border-slate-100">
          <button
            onClick={() => navigate('/home')}
            className="text-left cursor-pointer"
          >
            <span className="font-display text-xl font-bold tracking-tight text-[#2055A5]">
              ExamReady
            </span>
          </button>
          <p className="text-xs text-[#687386] mt-0.5">
            {profile?.board || 'FSc Preparation'}
          </p>
        </div>

        <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto">
          {PRIMARY_NAV.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-medium transition-colors whitespace-nowrap ${
                    isActive
                      ? 'bg-[#EAF1FF] text-[#2055A5] font-semibold'
                      : 'text-[#475569] hover:bg-slate-50 hover:text-[#202938]'
                  }`
                }
              >
                <Icon className="w-4 h-4 shrink-0" />
                <span>{isUrdu ? item.urLabel : item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="p-4 border-t border-slate-100">
          <button
            onClick={() => triggerQuickRecall()}
            disabled={isExamSessionActive || topics.length === 0}
            className="w-full flex items-center justify-center gap-2 px-3.5 py-2.5 rounded-xl bg-[#EAF1FF] text-[#2055A5] text-xs font-semibold hover:bg-[#DCE7FF] disabled:opacity-50 transition-colors cursor-pointer whitespace-nowrap"
          >
            <Zap className="w-4 h-4" />
            Quick Recall Check
          </button>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        {/* Top Bar */}
        <header className="sticky top-0 z-20 bg-white/95 backdrop-blur border-b border-slate-200 px-4 sm:px-6 py-3 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <span className="lg:hidden font-display text-lg font-bold text-[#2055A5] whitespace-nowrap shrink-0">
              ExamReady
            </span>
            <h1 className="hidden lg:block font-display text-lg font-semibold text-[#202938] truncate">
              {pageTitle}
            </h1>
          </div>

          <div className="flex items-center gap-2.5 shrink-0">
            <button
              onClick={() => triggerQuickRecall()}
              disabled={isExamSessionActive || topics.length === 0}
              className="lg:hidden inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-[#EAF1FF] text-[#2055A5] text-xs font-semibold cursor-pointer whitespace-nowrap"
              title="Quick Recall"
            >
              <Zap className="w-3.5 h-3.5" />
              Recall
            </button>

            <button
              onClick={() => navigate('/community')}
              className="lg:hidden p-2 rounded-xl text-[#475569] hover:bg-slate-100 cursor-pointer"
              aria-label="Community"
            >
              <Users className="w-5 h-5" />
            </button>

            <button
              onClick={() => navigate('/notifications')}
              className="relative p-2 rounded-xl text-[#475569] hover:bg-slate-100 transition-colors cursor-pointer"
              aria-label="Notifications"
            >
              <Bell className="w-5 h-5" />
              {unreadCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#DC2626] text-white text-[10px] font-bold flex items-center justify-center tabular-nums">
                  {unreadCount}
                </span>
              )}
            </button>

            <button
              onClick={() => navigate('/profile')}
              className="w-9 h-9 rounded-full bg-[#2055A5] text-white text-xs font-bold flex items-center justify-center hover:bg-[#19468A] transition-colors cursor-pointer shrink-0"
              aria-label="Profile"
            >
              {initials}
            </button>
          </div>
        </header>

        {/* Offline Resilience Banner (PDF Screen 51) */}
        {!isOnline && (
          <div className="bg-[#FEF3C7] border-b border-[#FDE68A] px-4 sm:px-6 py-2.5 text-xs sm:text-sm text-[#78350F] flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <WifiOff className="w-4 h-4 shrink-0" />
              <span>
                <strong>You are offline.</strong> Chapters you opened, saved papers, and your study plan remain available. AI tools and syncing resume when reconnected.
              </span>
            </div>
          </div>
        )}

        {/* Viewport Container */}
        <main className="flex-1 w-full max-w-6xl mx-auto px-4 sm:px-6 py-6 pb-24 lg:pb-10">
          {children}
        </main>
      </div>

      {/* Compact Mobile Bottom Navigation Bar */}
      <nav className="lg:hidden fixed bottom-0 inset-x-0 bg-white border-t border-slate-200 z-30 px-1 py-1.5 flex items-center justify-around">
        {MOBILE_NAV.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex flex-col items-center gap-0.5 px-3 py-1 rounded-xl text-[11px] font-medium transition-colors whitespace-nowrap ${
                  isActive ? 'text-[#2055A5] bg-[#EAF1FF]' : 'text-[#687386]'
                }`
              }
            >
              <Icon className="w-4 h-4" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </div>
  );
}
