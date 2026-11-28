import React from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Bell,
  BookOpen,
  Calendar,
  CheckCircle2,
  Clock,
  FileCheck2,
  Flame,
  Sparkles,
  Zap,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { computeReadinessScore, daysUntil, rankTopicsByPriority } from '../lib/engines';
import { Card, EmptyState, PrimaryButton, PriorityBadge, ProgressBar, SecondaryButton, StatusNotice } from '../components/UI';

export function DashboardPage() {
  const {
    profile,
    subjects,
    topics,
    studyPlan,
    studySessions,
    quizAttempts,
    answerEvaluations,
    notifications,
    markPlanItemStatus,
    triggerQuickRecall,
  } = useExamReady();
  const navigate = useNavigate();

  const hour = new Date().getHours();
  const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
  const firstName = (profile?.displayName || 'Student').split(' ')[0];

  const ranked = rankTopicsByPriority(topics, profile?.examDate);
  const topRecommendation = ranked[0];
  const daysLeft = daysUntil(profile?.examDate);

  const studiedCount = topics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
  const coveragePct = topics.length ? Math.round((studiedCount / topics.length) * 100) : 0;
  const avgQuizPct = quizAttempts.length
    ? Math.round(quizAttempts.reduce((a, q) => a + q.percentage, 0) / quizAttempts.length)
    : 0;
  const avgWrittenPct = answerEvaluations.length
    ? Math.round(
        answerEvaluations.reduce((a, e) => a + (e.estimatedMarks / e.totalMarks) * 100, 0) /
          answerEvaluations.length
      )
    : 0;
  const readiness = computeReadinessScore(topics, quizAttempts.length, avgQuizPct, avgWrittenPct);

  const todayStr = new Date().toISOString().slice(0, 10);
  const todayItems = studyPlan.filter((p) => p.scheduledDate === todayStr).slice(0, 4);
  const displayPlanItems = todayItems.length > 0 ? todayItems : studyPlan.slice(0, 3);

  const dailyGoalMinutes = (profile?.dailyHours || 3) * 60;
  const completedMinutesToday = studySessions.reduce((a, s) => a + s.durationMinutes, 0);
  const goalPct = Math.min(100, Math.round((completedMinutesToday / dailyGoalMinutes) * 100));

  const unreadAlerts = notifications.filter((n) => !n.read).slice(0, 3);

  return (
    <div className="space-y-6">
      {/* Personal Greeting */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-bold text-[#202938]">
            {greeting}, {firstName}
          </h2>
          <p className="text-sm text-[#687386] mt-0.5">
            {profile?.board || 'Pakistani Board'} · {profile?.classLevel || 'Part 2'} · {profile?.group || 'Pre-Engineering'}
          </p>
        </div>
        <div className="flex items-center gap-2 text-xs text-[#687386] bg-white border border-slate-200 rounded-xl px-3.5 py-2">
          <Flame className="w-4 h-4 text-[#D97706]" />
          <span className="font-semibold text-[#202938] tabular-nums">{profile?.studyStreak || 1}-day</span>
          <span>study streak</span>
        </div>
      </div>

      {/* Main Focal Anchor: Recommended Study Topic */}
      {topRecommendation ? (
        <Card highlight>
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-semibold text-[#2055A5]">Next up for you</span>
            <PriorityBadge tier={topRecommendation.tier} label={`${topRecommendation.tier} priority`} />
          </div>
          <h3 className="font-display text-xl font-bold text-[#202938] mt-1.5">
            {topRecommendation.topic.subjectName}
            {topRecommendation.topic.chapterNumber ? ` Ch ${topRecommendation.topic.chapterNumber}` : ''}:{' '}
            {topRecommendation.topic.name}
          </h3>
          <p className="text-sm text-[#687386] mt-1 tabular-nums">
            {topRecommendation.topic.historicalMarks} marks · in {topRecommendation.topic.frequencyCount} of{' '}
            {topRecommendation.topic.totalPapersAnalyzed} papers · about {topRecommendation.topic.estimatedMinutes} min
          </p>
          <div className="mt-3 bg-[#EAF1FF] rounded-xl px-4 py-3 text-sm text-[#1E3A6D]">
            <strong>Why this one?</strong> {topRecommendation.reason}
          </div>
          <div className="mt-4 flex flex-wrap items-center gap-3">
            <PrimaryButton onClick={() => navigate(`/study/topic/${topRecommendation.topic.id}`)}>
              Continue learning <ArrowRight className="w-4 h-4" />
            </PrimaryButton>
            <SecondaryButton onClick={() => navigate('/study')}>
              View full study order
            </SecondaryButton>
          </div>
        </Card>
      ) : (
        <EmptyState
          title="No chapters added yet"
          description="Add subjects or import your syllabus to unlock priority recommendations."
          action={<PrimaryButton onClick={() => navigate('/study')}>Open Study Planner</PrimaryButton>}
        />
      )}

      {/* Countdown & Primary Shortcuts */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <Card className="p-4 text-center">
          <p className="font-mono text-2xl font-bold text-[#2055A5] tabular-nums">{daysLeft}</p>
          <p className="text-xs text-[#687386] mt-0.5">days to exam</p>
        </Card>
        <Card className="p-4 text-center">
          <p className="font-mono text-2xl font-bold text-[#202938] tabular-nums">{readiness.total}%</p>
          <p className="text-xs text-[#687386] mt-0.5">readiness estimate</p>
        </Card>
        <button
          onClick={() => navigate('/practice/past-papers')}
          className="bg-white border border-slate-200 rounded-2xl p-4 text-left hover:border-[#2055A5] transition-colors cursor-pointer"
        >
          <p className="text-sm font-semibold text-[#202938]">Past papers</p>
          <p className="text-xs text-[#687386] mt-0.5">2019–2024 &amp; AI upload</p>
        </button>
        <button
          onClick={() => navigate('/practice/predicted')}
          className="bg-white border border-slate-200 rounded-2xl p-4 text-left hover:border-[#2055A5] transition-colors cursor-pointer"
        >
          <p className="text-sm font-semibold text-[#202938]">Guess &amp; predicted</p>
          <p className="text-xs text-[#687386] mt-0.5">Pattern-based practice</p>
        </button>
      </div>

      <div className="grid lg:grid-cols-12 gap-6">
        {/* Today's Study Goals */}
        <Card className="lg:col-span-7">
          <div className="flex items-center justify-between gap-4 mb-3">
            <h3 className="font-display text-base font-bold text-[#202938]">Today&apos;s study goal</h3>
            <span className="font-mono text-xs font-semibold text-[#202938] tabular-nums">
              {Math.floor(completedMinutesToday / 60)}h {completedMinutesToday % 60}m of {profile?.dailyHours || 3}h
            </span>
          </div>
          <ProgressBar value={goalPct} className="mb-4" />

          <div className="space-y-2.5">
            {displayPlanItems.length === 0 ? (
              <p className="text-sm text-[#687386]">No scheduled sessions yet. Rebuild your plan in Study.</p>
            ) : (
              displayPlanItems.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-2 py-2.5 border-b border-slate-100 last:border-b-0"
                >
                  <div className="min-w-0">
                    <p className="text-sm font-medium text-[#202938] truncate">
                      {item.subjectName}: {item.topicName}
                    </p>
                    <p className="text-xs text-[#687386] tabular-nums">
                      {item.scheduledDate} · {item.durationMinutes} min · {item.type}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    {item.status === 'done' ? (
                      <PriorityBadge tier="Success" label="Done" />
                    ) : item.status === 'missed' ? (
                      <PriorityBadge tier="High" label="Rescheduled" />
                    ) : (
                      <>
                        <button
                          onClick={() => markPlanItemStatus(item.id, 'done')}
                          className="px-2.5 py-1 rounded-lg bg-[#ECFDF5] text-[#15803D] text-xs font-semibold hover:bg-[#DCFCE7] cursor-pointer"
                        >
                          Mark done
                        </button>
                        <button
                          onClick={() => markPlanItemStatus(item.id, 'missed')}
                          className="px-2.5 py-1 rounded-lg bg-slate-100 text-[#475569] text-xs font-semibold hover:bg-slate-200 cursor-pointer"
                        >
                          Missed
                        </button>
                      </>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>
        </Card>

        {/* Preparation Overview (Coverage vs Mastery) */}
        <Card className="lg:col-span-5 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-display text-base font-bold text-[#202938]">Preparation overview</h3>
            <button
              onClick={() => navigate('/progress')}
              className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
            >
              Details
            </button>
          </div>

          <div>
            <div className="flex justify-between text-sm mb-1">
              <span className="text-[#475569]">Syllabus covered</span>
              <span className="font-mono font-semibold tabular-nums">{coveragePct}%</span>
            </div>
            <ProgressBar value={coveragePct} />
          </div>

          <div>
            <div className="flex justify-between text-sm mb-1">
              <span className="text-[#475569]">True topic mastery</span>
              <span className="font-mono font-semibold tabular-nums">{readiness.retention}%</span>
            </div>
            <ProgressBar value={readiness.retention} colorClass="bg-[#0F766E]" />
          </div>

          <div>
            <div className="flex justify-between text-sm mb-1">
              <span className="text-[#475569]">Average quiz score</span>
              <span className="font-mono font-semibold tabular-nums">{avgQuizPct || '—'}%</span>
            </div>
            <ProgressBar value={avgQuizPct} colorClass="bg-[#15803D]" />
          </div>

          <p className="text-xs text-[#687386]">
            Covered = chapters studied. Mastery = quiz scores, Quick Recall retention, and written evaluation combined.
          </p>
        </Card>
      </div>

      {/* Quick Access Tools */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
        {[
          { label: 'AI Tutor', sub: 'Solve image/text', icon: Sparkles, action: () => navigate('/ai-tutor') },
          { label: 'Answer Checker', sub: 'Grade handwriting', icon: FileCheck2, action: () => navigate('/answer-checker') },
          { label: 'Quick Recall', sub: 'Test retention', icon: Zap, action: () => triggerQuickRecall() },
          { label: 'Study Timer', sub: '25m Pomodoro', icon: Clock, action: () => navigate('/study?tab=timer') },
          { label: 'Study Plan', sub: 'Schedule & tasks', icon: Calendar, action: () => navigate('/study?tab=schedule') },
          { label: 'Chapter Quiz', sub: 'Timed practice', icon: BookOpen, action: () => navigate('/practice') },
        ].map((q) => {
          const Icon = q.icon;
          return (
            <button
              key={q.label}
              onClick={q.action}
              className="bg-white border border-slate-200 rounded-2xl p-4 text-left hover:border-[#2055A5] transition-colors cursor-pointer"
            >
              <div className="w-8 h-8 rounded-lg bg-[#EAF1FF] text-[#2055A5] flex items-center justify-center mb-2.5">
                <Icon className="w-4 h-4" />
              </div>
              <p className="text-sm font-semibold text-[#202938]">{q.label}</p>
              <p className="text-xs text-[#687386]">{q.sub}</p>
            </button>
          );
        })}
      </div>

      {/* Upcoming Exams & Alerts */}
      <div className="grid lg:grid-cols-2 gap-6">
        <Card>
          <h3 className="font-display text-base font-bold text-[#202938] mb-3">Upcoming examinations</h3>
          <div className="space-y-2.5">
            {subjects.map((sub) => (
              <div key={sub.id} className="flex items-center justify-between py-2 border-b border-slate-100 last:border-b-0">
                <div>
                  <p className="text-sm font-semibold text-[#202938]">{sub.name} paper</p>
                  <p className="text-xs text-[#687386] tabular-nums">
                    {sub.examDate || profile?.examDate || '2027-01-15'} · Target {sub.targetMarks || 85} marks
                  </p>
                </div>
                <span className="text-xs font-semibold text-[#2055A5] bg-[#EAF1FF] px-2.5 py-1 rounded-lg">
                  {sub.preparationLevel}
                </span>
              </div>
            ))}
          </div>
        </Card>

        <Card>
          <div className="flex items-center justify-between mb-3">
            <h3 className="font-display text-base font-bold text-[#202938]">Important updates</h3>
            <button
              onClick={() => navigate('/notifications')}
              className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
            >
              See all
            </button>
          </div>
          {unreadAlerts.length === 0 ? (
            <StatusNotice tone="info">
              <div className="flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 shrink-0" />
                <span>You are all caught up. Complete a study block or Quick Recall to log new insights.</span>
              </div>
            </StatusNotice>
          ) : (
            <div className="space-y-2.5">
              {unreadAlerts.map((n) => (
                <button
                  key={n.id}
                  onClick={() => navigate(n.actionRoute || '/notifications')}
                  className="w-full text-left p-3 rounded-xl border border-slate-200 hover:bg-slate-50 transition-colors cursor-pointer flex items-start gap-2.5"
                >
                  <Bell className="w-4 h-4 text-[#2055A5] mt-0.5 shrink-0" />
                  <div>
                    <p className="text-sm font-semibold text-[#202938]">{n.title}</p>
                    <p className="text-xs text-[#687386] mt-0.5">{n.body}</p>
                  </div>
                </button>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
