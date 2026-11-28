import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  LineChart,
  Line,
  CartesianGrid,
} from 'recharts';
import { Award, BookOpen, Clock, FileCheck2, TrendingDown } from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { computeReadinessScore, rankTopicsByPriority } from '../lib/engines';
import { Card, EmptyState, PrimaryButton, PriorityBadge, ProgressBar, StatusNotice } from '../components/UI';

export function ProgressPage() {
  const {
    profile,
    subjects,
    topics,
    studySessions,
    quizAttempts,
    answerEvaluations,
  } = useExamReady();
  const navigate = useNavigate();
  const [historyTab, setHistoryTab] = useState<'quizzes' | 'written'>('quizzes');

  const studiedCount = topics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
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
  const totalStudyMinutes = studySessions.reduce((a, s) => a + s.durationMinutes, 0);
  const totalHours = (totalStudyMinutes / 60).toFixed(1);

  const subjectStats = useMemo(() => {
    return subjects.map((sub) => {
      const subTopics = topics.filter((t) => t.subjectName === sub.name);
      const subDone = subTopics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
      const avgMastery = subTopics.length
        ? Math.round(subTopics.reduce((a, t) => a + (t.masteryScore || 0), 0) / subTopics.length)
        : 0;
      const coverage = subTopics.length ? Math.round((subDone / subTopics.length) * 100) : 0;
      const subMinutes = studySessions
        .filter((s) => s.subjectName === sub.name)
        .reduce((a, s) => a + s.durationMinutes, 0);
      return {
        name: sub.name,
        mastery: avgMastery,
        coverage,
        hours: Number((subMinutes / 60).toFixed(1)),
        topicCount: subTopics.length,
      };
    });
  }, [subjects, topics, studySessions]);

  const quizTrendData = useMemo(() => {
    return [...quizAttempts]
      .reverse()
      .slice(-10)
      .map((q, idx) => ({
        label: `#${idx + 1}`,
        title: q.title,
        score: q.percentage,
      }));
  }, [quizAttempts]);

  const weakTopics = useMemo(() => {
    return rankTopicsByPriority(topics, profile?.examDate)
      .filter((r) => r.topic.masteryScore < 70 || r.topic.status === 'Needs Revision')
      .slice(0, 6);
  }, [topics, profile?.examDate]);

  return (
    <div className="space-y-6">
      {/* Top Readiness & Summary */}
      <div className="grid sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <Card highlight>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[#2055A5]">Readiness Estimate</span>
            <Award className="w-4 h-4 text-[#2055A5]" />
          </div>
          <p className="font-mono text-3xl font-bold text-[#202938] mt-1 tabular-nums">{readiness.total}%</p>
          <p className="text-xs text-[#687386] mt-1">
            Weighted across syllabus, mastery, quizzes, written answers &amp; consistency
          </p>
        </Card>

        <Card>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[#687386]">Syllabus Covered</span>
            <BookOpen className="w-4 h-4 text-[#0F766E]" />
          </div>
          <p className="font-mono text-3xl font-bold text-[#202938] mt-1 tabular-nums">{readiness.coverage}%</p>
          <p className="text-xs text-[#687386] mt-1 tabular-nums">
            {studiedCount} of {topics.length} chapters studied or mastered
          </p>
        </Card>

        <Card>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[#687386]">Logged Study Time</span>
            <Clock className="w-4 h-4 text-[#2055A5]" />
          </div>
          <p className="font-mono text-3xl font-bold text-[#202938] mt-1 tabular-nums">{totalHours}h</p>
          <p className="text-xs text-[#687386] mt-1 tabular-nums">
            {studySessions.length} completed focus sessions
          </p>
        </Card>

        <Card>
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-[#687386]">Quiz &amp; Written Avg</span>
            <FileCheck2 className="w-4 h-4 text-[#15803D]" />
          </div>
          <p className="font-mono text-3xl font-bold text-[#202938] mt-1 tabular-nums">
            {quizAttempts.length > 0 ? `${avgQuizPct}%` : '—'}
          </p>
          <p className="text-xs text-[#687386] mt-1 tabular-nums">
            {quizAttempts.length} quizzes · {answerEvaluations.length} written checks
          </p>
        </Card>
      </div>

      {/* Readiness Breakdown */}
      <Card>
        <h3 className="font-display text-base font-bold text-[#202938] mb-4">
          How your readiness estimate is calculated
        </h3>
        <div className="grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
          {[
            { label: 'Coverage (25%)', value: readiness.coverage, color: 'bg-[#2055A5]' },
            { label: 'Mastery (25%)', value: readiness.retention, color: 'bg-[#0F766E]' },
            { label: 'Quizzes (25%)', value: readiness.quiz, color: 'bg-[#15803D]' },
            { label: 'Written (15%)', value: readiness.written, color: 'bg-[#D97706]' },
            { label: 'Consistency (10%)', value: readiness.consistency, color: 'bg-[#6366F1]' },
          ].map((item) => (
            <div key={item.label} className="space-y-1.5">
              <div className="flex justify-between text-xs font-medium">
                <span className="text-[#475569]">{item.label}</span>
                <span className="font-mono font-bold text-[#202938] tabular-nums">{item.value}%</span>
              </div>
              <ProgressBar value={item.value} colorClass={item.color} />
            </div>
          ))}
        </div>
        <StatusNotice tone="info" className="mt-4">
          Readiness is a personal preparation indicator based on your recorded practice—not a guarantee of official exam marks.
        </StatusNotice>
      </Card>

      {/* Charts */}
      <div className="grid lg:grid-cols-2 gap-6">
        <Card>
          <h3 className="font-display text-base font-bold text-[#202938] mb-1">Subject Performance</h3>
          <p className="text-xs text-[#687386] mb-4">True topic mastery vs syllabus coverage by subject (%)</p>
          {subjectStats.length === 0 ? (
            <EmptyState
              title="No subjects yet"
              description="Add subjects in Study to track mastery and coverage."
            />
          ) : (
            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={subjectStats} margin={{ top: 10, right: 12, left: -16, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#475569' }} />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 12, fill: '#475569' }} />
                  <Tooltip />
                  <Bar dataKey="mastery" name="Mastery %" fill="#2055A5" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="coverage" name="Covered %" fill="#93C5FD" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>

        <Card>
          <h3 className="font-display text-base font-bold text-[#202938] mb-1">Quiz Score Trend</h3>
          <p className="text-xs text-[#687386] mb-4">Recent timed quizzes, past papers, and recall checks</p>
          {quizTrendData.length === 0 ? (
            <EmptyState
              title="No quiz attempts recorded"
              description="Complete a chapter quiz or timed past paper to see your score progression."
              action={<PrimaryButton onClick={() => navigate('/practice')}>Start Practice</PrimaryButton>}
            />
          ) : (
            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={quizTrendData} margin={{ top: 10, right: 12, left: -16, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#475569' }} />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 12, fill: '#475569' }} />
                  <Tooltip />
                  <Line
                    type="monotone"
                    dataKey="score"
                    name="Score %"
                    stroke="#2055A5"
                    strokeWidth={2.5}
                    dot={{ r: 4, fill: '#2055A5' }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
      </div>

      {/* Weakness Analysis */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
          <div className="flex items-center gap-2">
            <TrendingDown className="w-5 h-5 text-[#DC2626]" />
            <h3 className="font-display text-base font-bold text-[#202938]">Weakness Analysis</h3>
          </div>
          <span className="text-xs text-[#687386]">Topics with mastery below 70% or due for revision</span>
        </div>

        {weakTopics.length === 0 ? (
          <StatusNotice tone="success">
            Strong standing—no chapters are currently flagged below 70% mastery. Keep running Quick Recall checks to maintain retention.
          </StatusNotice>
        ) : (
          <div className="grid md:grid-cols-2 gap-3">
            {weakTopics.map(({ topic, tier, reason }) => (
              <div
                key={topic.id}
                className="border border-slate-200 rounded-xl p-4 flex flex-col justify-between gap-3"
              >
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-semibold text-[#2055A5]">{topic.subjectName}</span>
                    <PriorityBadge tier={tier} label={`${topic.masteryScore}% mastery`} />
                  </div>
                  <h4 className="font-semibold text-sm text-[#202938] mt-1">{topic.name}</h4>
                  <p className="text-xs text-[#687386] mt-1">{reason}</p>
                  {topic.weakConcepts && topic.weakConcepts.length > 0 && (
                    <p className="text-xs text-[#991B1B] mt-1.5">
                      Focus concepts: {topic.weakConcepts.join(', ')}
                    </p>
                  )}
                </div>
                <div className="flex items-center gap-2">
                  <PrimaryButton
                    onClick={() => navigate(`/study/topic/${topic.id}`)}
                    className="py-1.5 px-3 text-xs"
                  >
                    Revise Topic
                  </PrimaryButton>
                  <button
                    onClick={() => navigate(`/practice/quiz?subject=${encodeURIComponent(topic.subjectName)}&topicId=${topic.id}`)}
                    className="px-3 py-1.5 rounded-xl border border-slate-300 text-xs font-semibold text-[#202938] hover:bg-slate-50 cursor-pointer"
                  >
                    Quiz Now
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      {/* Attempt & Evaluation History */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <h3 className="font-display text-base font-bold text-[#202938]">Assessment History</h3>
          <div className="inline-flex bg-slate-100 rounded-xl p-1">
            <button
              onClick={() => setHistoryTab('quizzes')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer ${
                historyTab === 'quizzes' ? 'bg-white text-[#2055A5]' : 'text-[#687386]'
              }`}
            >
              Quizzes ({quizAttempts.length})
            </button>
            <button
              onClick={() => setHistoryTab('written')}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer ${
                historyTab === 'written' ? 'bg-white text-[#2055A5]' : 'text-[#687386]'
              }`}
            >
              Written Checks ({answerEvaluations.length})
            </button>
          </div>
        </div>

        {historyTab === 'quizzes' ? (
          quizAttempts.length === 0 ? (
            <p className="text-sm text-[#687386]">No quizzes taken yet.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-sm text-left">
                <thead>
                  <tr className="border-b border-slate-200 text-xs text-[#687386]">
                    <th className="py-2 pr-4">Test</th>
                    <th className="py-2 pr-4">Subject</th>
                    <th className="py-2 pr-4">Mode</th>
                    <th className="py-2 pr-4 text-right">Score</th>
                  </tr>
                </thead>
                <tbody>
                  {quizAttempts.slice(0, 15).map((q) => (
                    <tr key={q.id} className="border-b border-slate-100 last:border-b-0">
                      <td className="py-2.5 pr-4 font-medium text-[#202938]">{q.title}</td>
                      <td className="py-2.5 pr-4 text-[#687386]">{q.subjectName}</td>
                      <td className="py-2.5 pr-4 text-xs text-[#687386]">{q.mode.replace('_', ' ')}</td>
                      <td className="py-2.5 text-right font-mono font-semibold tabular-nums">
                        {q.score}/{q.totalMarks} ({q.percentage}%)
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : answerEvaluations.length === 0 ? (
          <p className="text-sm text-[#687386]">No handwritten answers evaluated yet.</p>
        ) : (
          <div className="space-y-3">
            {answerEvaluations.slice(0, 10).map((ev) => (
              <div key={ev.id} className="border border-slate-200 rounded-xl p-3.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-[#2055A5]">
                    {ev.subjectName} {ev.chapterName ? `· ${ev.chapterName}` : ''}
                  </span>
                  <PriorityBadge
                    tier={ev.estimatedMarks / ev.totalMarks >= 0.7 ? 'Success' : 'Medium'}
                    label={`Estimated ${ev.estimatedMarks}/${ev.totalMarks}`}
                  />
                </div>
                <p className="text-sm font-medium text-[#202938] mt-1">{ev.questionText}</p>
                {ev.improvementTips && ev.improvementTips.length > 0 && (
                  <p className="text-xs text-[#687386] mt-1">Next tip: {ev.improvementTips[0]}</p>
                )}
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
