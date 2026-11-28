import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, Clock, Sparkles, Zap } from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { Card, EmptyState, PrimaryButton, PriorityBadge, SecondaryButton } from '../components/UI';

type FilterCat = 'all' | 'lesson' | 'test' | 'recall';

export function NotificationsPage() {
  const {
    profile,
    notifications,
    markNotificationRead,
    markAllNotificationsRead,
    updateProfileFields,
    triggerQuickRecall,
    topics,
  } = useExamReady();
  const navigate = useNavigate();

  const [filter, setFilter] = useState<FilterCat>('all');
  const [savingPrefs, setSavingPrefs] = useState(false);

  const filtered = notifications.filter((n) => {
    if (filter === 'all') return true;
    if (filter === 'lesson') return n.category === 'lesson' || n.category === 'revision' || n.category === 'progress';
    if (filter === 'test') return n.category === 'test' || n.category === 'challenge';
    if (filter === 'recall') return n.category === 'recall';
    return true;
  });

  const unreadCount = notifications.filter((n) => !n.read).length;

  const togglePref = async (key: 'surpriseEnabled' | 'quietHoursEnabled', value: boolean) => {
    setSavingPrefs(true);
    try {
      await updateProfileFields({ [key]: value });
    } finally {
      setSavingPrefs(false);
    }
  };

  const updateDailyMax = async (val: number) => {
    setSavingPrefs(true);
    try {
      await updateProfileFields({ surpriseDailyMax: val });
    } finally {
      setSavingPrefs(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-bold text-[#202938]">Notifications &amp; Reminders</h2>
          <p className="text-sm text-[#687386] mt-0.5">
            {unreadCount} unread alert{unreadCount === 1 ? '' : 's'} across study plans, spaced repetition, and challenges.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <SecondaryButton
            onClick={() => triggerQuickRecall()}
            disabled={topics.length === 0}
          >
            <Zap className="w-4 h-4 text-[#2055A5]" />
            Run Quick Recall Now
          </SecondaryButton>
          {unreadCount > 0 && (
            <PrimaryButton onClick={() => markAllNotificationsRead()}>
              <CheckCheck className="w-4 h-4" />
              Mark All Read
            </PrimaryButton>
          )}
        </div>
      </div>

      {/* Category Filter */}
      <div className="flex flex-wrap items-center gap-2">
        {(
          [
            { id: 'all', label: 'All' },
            { id: 'lesson', label: 'Lessons & Revisions' },
            { id: 'test', label: 'Tests & Challenges' },
            { id: 'recall', label: 'Quick Recall' },
          ] as { id: FilterCat; label: string }[]
        ).map((tab) => (
          <button
            key={tab.id}
            onClick={() => setFilter(tab.id)}
            className={`px-3.5 py-2 rounded-xl text-xs font-semibold transition-colors cursor-pointer ${
              filter === tab.id
                ? 'bg-[#2055A5] text-white'
                : 'bg-white border border-slate-200 text-[#475569] hover:bg-slate-50'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <div className="grid lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8 space-y-3">
          {filtered.length === 0 ? (
            <EmptyState
              title="No notifications in this filter"
              description="Updates from missed sessions, spaced repetition due dates, and quiz insights appear here."
            />
          ) : (
            filtered.map((n) => (
              <Card key={n.id} highlight={!n.read} className="p-4">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-start gap-3">
                    <div className="w-9 h-9 rounded-xl bg-[#EAF1FF] text-[#2055A5] flex items-center justify-center shrink-0 mt-0.5">
                      <Bell className="w-4 h-4" />
                    </div>
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="text-sm font-semibold text-[#202938]">{n.title}</h3>
                        {!n.read && <PriorityBadge tier="High" label="New" />}
                      </div>
                      <p className="text-sm text-[#475569] mt-1">{n.body}</p>
                      <div className="flex flex-wrap items-center gap-3 mt-2.5">
                        {n.actionRoute && (
                          <button
                            onClick={async () => {
                              if (!n.read) await markNotificationRead(n.id);
                              navigate(n.actionRoute!);
                            }}
                            className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
                          >
                            Open →
                          </button>
                        )}
                        {!n.read && (
                          <button
                            onClick={() => markNotificationRead(n.id)}
                            className="text-xs font-medium text-[#687386] hover:text-[#202938] cursor-pointer"
                          >
                            Mark as read
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                </div>
              </Card>
            ))
          )}
        </div>

        {/* Quick Recall & Quiet Hours Preferences */}
        <Card className="lg:col-span-4 h-fit space-y-4">
          <div className="flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-[#2055A5]" />
            <h3 className="font-display text-base font-bold text-[#202938]">Quick Recall Preferences</h3>
          </div>
          <p className="text-xs text-[#687386]">
            Surprise recall checks never interrupt an active timed test or mock exam.
          </p>

          <label className="flex items-center justify-between gap-3 py-2 border-b border-slate-100 cursor-pointer">
            <div>
              <p className="text-sm font-medium text-[#202938]">Enable Quick Recall</p>
              <p className="text-xs text-[#687386]">One-question retention check on studied chapters</p>
            </div>
            <input
              type="checkbox"
              checked={profile?.surpriseEnabled ?? true}
              disabled={savingPrefs}
              onChange={(e) => togglePref('surpriseEnabled', e.target.checked)}
              className="w-4 h-4 accent-[#2055A5]"
            />
          </label>

          <label className="flex items-center justify-between gap-3 py-2 border-b border-slate-100 cursor-pointer">
            <div>
              <p className="text-sm font-medium text-[#202938]">Respect Quiet Hours</p>
              <p className="text-xs text-[#687386]">Pause reminders late at night (10 PM – 7 AM)</p>
            </div>
            <input
              type="checkbox"
              checked={profile?.quietHoursEnabled ?? true}
              disabled={savingPrefs}
              onChange={(e) => togglePref('quietHoursEnabled', e.target.checked)}
              className="w-4 h-4 accent-[#2055A5]"
            />
          </label>

          <div>
            <label className="block text-xs font-semibold text-[#475569] mb-1.5">
              Max surprise checks per day
            </label>
            <select
              value={profile?.surpriseDailyMax ?? 2}
              disabled={savingPrefs}
              onChange={(e) => updateDailyMax(Number(e.target.value))}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
            >
              <option value={1}>1 per day (Light)</option>
              <option value={2}>2 per day (Balanced)</option>
              <option value={3}>3 per day (Intensive)</option>
              <option value={5}>5 per day (Exam Sprint)</option>
            </select>
          </div>

          <div className="pt-2 border-t border-slate-100 flex items-center gap-2 text-xs text-[#687386]">
            <Clock className="w-4 h-4 shrink-0" />
            <span>Preferred study reminder: {profile?.reminderTime || '6:00 PM'}</span>
          </div>
        </Card>
      </div>
    </div>
  );
}
