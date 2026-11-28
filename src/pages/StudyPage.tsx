import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  AlertTriangle,
  Calendar,
  CheckCircle2,
  Clock,
  FileUp,
  Loader2,
  Pause,
  Play,
  Plus,
  RotateCcw,
  SlidersHorizontal,
  Square,
  Trash2,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { generateStudySchedule, rankTopicsByPriority } from '../lib/engines';
import { apiFetch } from '../lib/firebase';
import { DifficultyLevel } from '../types/examready';
import {
  Card,
  EmptyState,
  PrimaryButton,
  PriorityBadge,
  ProgressBar,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

type StudyTab = 'order' | 'manage' | 'schedule' | 'timer';

export function StudyPage() {
  const {
    user,
    profile,
    subjects,
    topics,
    studyPlan,
    studySessions,
    addSubject,
    deleteSubject,
    addTopic,
    markPlanItemStatus,
    addPlanSession,
    rebuildStudyPlan,
    logStudySession,
  } = useExamReady();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const initialTab = (searchParams.get('tab') as StudyTab) || 'order';
  const [tab, setTab] = useState<StudyTab>(initialTab);

  // Study Order filters (matching PDF Screens 9-10)
  const [selectedSubject, setSelectedSubject] = useState<string>('All');
  const [sortBy, setSortBy] = useState<'priority' | 'marks' | 'chapter'>('priority');
  const [statusFilter, setStatusFilter] = useState<'all' | 'not_started' | 'done'>('all');
  const [showSortModal, setShowSortModal] = useState(false);

  // Manage subjects & topics
  const [newSubName, setNewSubName] = useState('');
  const [newSubColor, setNewSubColor] = useState('#2055A5');
  const [newSubMarks, setNewSubMarks] = useState(85);
  const [newTopSubId, setNewTopSubId] = useState('');
  const [newTopName, setNewTopName] = useState('');
  const [newTopMarks, setNewTopMarks] = useState(8);
  const [newTopMins, setNewTopMins] = useState(45);
  const [newTopDiff, setNewTopDiff] = useState<DifficultyLevel>('Medium');

  // Bulk syllabus import
  const [syllabusSubId, setSyllabusSubId] = useState('');
  const [syllabusText, setSyllabusText] = useState('');
  const [syllabusFile, setSyllabusFile] = useState<{ base64: string; mimeType: string; name: string } | null>(null);
  const [extracting, setExtracting] = useState(false);
  const [extractError, setExtractError] = useState('');
  const [extractedRows, setExtractedRows] = useState<
    { chapterNumber: number; name: string; description: string; difficulty: DifficultyLevel; estimatedMinutes: number; keyPoints: string[] }[]
  >([]);

  // Schedule & Add session
  const [newSessTopicId, setNewSessTopicId] = useState('');
  const [newSessDate, setNewSessDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [newSessDuration, setNewSessDuration] = useState(45);
  const [scheduleNotice, setScheduleNotice] = useState('');

  // Pomodoro Timer
  const [timerMode, setTimerMode] = useState<'pomodoro' | 'break' | 'custom'>('pomodoro');
  const [customMins, setCustomMins] = useState(30);
  const [secondsLeft, setSecondsLeft] = useState(25 * 60);
  const [timerRunning, setTimerRunning] = useState(false);
  const [timerTopicId, setTimerTopicId] = useState('');
  const [timerSavedMsg, setTimerSavedMsg] = useState('');

  useEffect(() => {
    const t = searchParams.get('tab') as StudyTab | null;
    if (t && ['order', 'manage', 'schedule', 'timer'].includes(t)) setTab(t);
  }, [searchParams]);

  useEffect(() => {
    if (subjects.length > 0 && !newTopSubId) setNewTopSubId(subjects[0].id);
    if (subjects.length > 0 && !syllabusSubId) setSyllabusSubId(subjects[0].id);
    if (topics.length > 0 && !timerTopicId) setTimerTopicId(topics[0].id);
    if (topics.length > 0 && !newSessTopicId) setNewSessTopicId(topics[0].id);
  }, [subjects, topics]);

  // Countdown tick
  useEffect(() => {
    if (!timerRunning) return;
    const id = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          setTimerRunning(false);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [timerRunning]);

  const ranked = useMemo(() => rankTopicsByPriority(topics, profile?.examDate), [topics, profile?.examDate]);

  const filteredRanked = useMemo(() => {
    let list = ranked.filter((r) => selectedSubject === 'All' || r.topic.subjectName === selectedSubject);
    if (statusFilter === 'not_started') {
      list = list.filter((r) => r.topic.status === 'Not Started' || r.topic.status === 'In Progress');
    } else if (statusFilter === 'done') {
      list = list.filter((r) => r.topic.status === 'Studied' || r.topic.status === 'Mastered');
    }
    if (sortBy === 'marks') {
      list = [...list].sort((a, b) => b.topic.historicalMarks - a.topic.historicalMarks);
    } else if (sortBy === 'chapter') {
      list = [...list].sort((a, b) => (a.topic.chapterNumber || 0) - (b.topic.chapterNumber || 0));
    }
    return list;
  }, [ranked, selectedSubject, statusFilter, sortBy]);

  const scheduleAnalysis = useMemo(
    () =>
      generateStudySchedule(
        user?.uid || '',
        topics,
        profile?.dailyHours || 3,
        profile?.examDate
      ),
    [user?.uid, topics, profile?.dailyHours, profile?.examDate]
  );

  const handleFilePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 8 * 1024 * 1024) {
      setExtractError('File exceeds 8 MB limit.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      setSyllabusFile({
        base64: String(reader.result || ''),
        mimeType: file.type || 'application/pdf',
        name: file.name,
      });
      setExtractError('');
    };
    reader.readAsDataURL(file);
  };

  const handleExtractSyllabus = async () => {
    setExtractError('');
    setExtracting(true);
    const sub = subjects.find((s) => s.id === syllabusSubId);
    try {
      const res = await apiFetch<{ topics: typeof extractedRows }>('/api/ai/extract-syllabus', {
        text: syllabusText,
        fileBase64: syllabusFile?.base64,
        mimeType: syllabusFile?.mimeType,
        subjectName: sub?.name || 'Physics',
        board: profile?.board,
        classLevel: profile?.classLevel,
      });
      setExtractedRows(
        (res.topics || []).map((t) => ({
          ...t,
          difficulty: (['Easy', 'Medium', 'Hard'].includes(t.difficulty) ? t.difficulty : 'Medium') as DifficultyLevel,
          estimatedMinutes: t.estimatedMinutes || 45,
          keyPoints: t.keyPoints || [],
        }))
      );
    } catch (err: any) {
      setExtractError(err?.message || 'Could not extract syllabus.');
    } finally {
      setExtracting(false);
    }
  };

  const handleConfirmExtracted = async () => {
    const sub = subjects.find((s) => s.id === syllabusSubId);
    if (!sub) return;
    for (const row of extractedRows) {
      await addTopic({
        subjectId: sub.id,
        subjectName: sub.name,
        chapterNumber: row.chapterNumber,
        name: row.name,
        description: row.description,
        difficulty: row.difficulty,
        estimatedMinutes: row.estimatedMinutes,
        actualMinutes: 0,
        historicalMarks: 8,
        frequencyCount: 3,
        totalPapersAnalyzed: 6,
        status: 'Not Started',
        masteryScore: 30,
        keyPoints: row.keyPoints,
      });
    }
    setExtractedRows([]);
    setSyllabusText('');
    setSyllabusFile(null);
    setTab('order');
  };

  const handleSaveTimerSession = async () => {
    const topic = topics.find((t) => t.id === timerTopicId);
    const initialTotal = timerMode === 'pomodoro' ? 25 * 60 : timerMode === 'break' ? 5 * 60 : customMins * 60;
    const elapsedMins = Math.max(1, Math.round((initialTotal - secondsLeft) / 60) || Math.round(initialTotal / 60));
    if (topic) {
      await logStudySession(topic.subjectName, topic.id, topic.name, elapsedMins, timerMode === 'custom' ? 'custom' : 'pomodoro');
      setTimerSavedMsg(`Logged ${elapsedMins} min for ${topic.name}.`);
    }
    setTimerRunning(false);
  };

  const mins = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const secs = String(secondsLeft % 60).padStart(2, '0');

  return (
    <div className="space-y-6">
      {/* Segmented Navigation */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex p-1 bg-white border border-slate-200 rounded-xl overflow-x-auto">
          {[
            { id: 'order', label: 'Study order' },
            { id: 'schedule', label: 'Study plan' },
            { id: 'manage', label: 'Subjects & Import' },
            { id: 'timer', label: 'Study timer' },
          ].map((item) => (
            <button
              key={item.id}
              onClick={() => setTab(item.id as StudyTab)}
              className={`px-3.5 py-2 rounded-lg text-xs sm:text-sm font-semibold transition-colors whitespace-nowrap cursor-pointer ${
                tab === item.id ? 'bg-[#2055A5] text-white' : 'text-[#475569] hover:text-[#202938]'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {/* TAB 1: STUDY ORDER (PDF Screens 9-10) */}
      {tab === 'order' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <button
                onClick={() => setSelectedSubject('All')}
                className={`px-3.5 py-1.5 rounded-full text-xs sm:text-sm font-semibold cursor-pointer ${
                  selectedSubject === 'All' ? 'bg-[#EAF1FF] text-[#2055A5]' : 'bg-white border border-slate-200 text-[#475569]'
                }`}
              >
                All subjects
              </button>
              {subjects.map((sub) => (
                <button
                  key={sub.id}
                  onClick={() => setSelectedSubject(sub.name)}
                  className={`px-3.5 py-1.5 rounded-full text-xs sm:text-sm font-semibold cursor-pointer ${
                    selectedSubject === sub.name ? 'bg-[#EAF1FF] text-[#2055A5]' : 'bg-white border border-slate-200 text-[#475569]'
                  }`}
                >
                  {sub.name}
                </button>
              ))}
            </div>
            <SecondaryButton onClick={() => setShowSortModal(!showSortModal)}>
              <SlidersHorizontal className="w-4 h-4" /> Sort &amp; filter
            </SecondaryButton>
          </div>

          {showSortModal && (
            <Card className="space-y-4">
              <div className="grid sm:grid-cols-2 gap-4">
                <div>
                  <p className="text-xs font-semibold text-[#687386] mb-2">Sort by</p>
                  <div className="space-y-1.5">
                    {[
                      { id: 'priority', label: 'Study order (recommended)' },
                      { id: 'marks', label: 'Historical marks' },
                      { id: 'chapter', label: 'Chapter number' },
                    ].map((opt) => (
                      <button
                        key={opt.id}
                        onClick={() => setSortBy(opt.id as any)}
                        className={`w-full text-left px-3 py-2 rounded-lg border text-xs font-semibold cursor-pointer ${
                          sortBy === opt.id ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]' : 'border-slate-200'
                        }`}
                      >
                        {opt.label}
                      </button>
                    ))}
                  </div>
                </div>
                <div>
                  <p className="text-xs font-semibold text-[#687386] mb-2">Show</p>
                  <div className="grid grid-cols-3 gap-2">
                    {[
                      { id: 'all', label: 'All' },
                      { id: 'not_started', label: 'Not started' },
                      { id: 'done', label: 'Done' },
                    ].map((opt) => (
                      <button
                        key={opt.id}
                        onClick={() => setStatusFilter(opt.id as any)}
                        className={`px-3 py-2 rounded-lg border text-xs font-semibold cursor-pointer ${
                          statusFilter === opt.id ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]' : 'border-slate-200'
                        }`}
                      >
                        {opt.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            </Card>
          )}

          <p className="text-xs text-[#687386]">
            Sorted by priority score (35% historical marks &amp; paper frequency, 30% weakness, 15% urgency, 15% spaced repetition, 5% effort ROI).
          </p>

          {filteredRanked.length === 0 ? (
            <EmptyState
              title="No matching chapters"
              description="Try changing your subject or status filter, or import chapters from your syllabus."
              action={<PrimaryButton onClick={() => setTab('manage')}>Add or import topics</PrimaryButton>}
            />
          ) : (
            <div className="space-y-3">
              {filteredRanked.map((entry, idx) => (
                <button
                  key={entry.topic.id}
                  onClick={() => navigate(`/study/topic/${entry.topic.id}`)}
                  className="w-full text-left bg-white border border-slate-200 rounded-2xl p-4 hover:border-[#2055A5] transition-colors cursor-pointer"
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <p className="font-display text-base font-bold text-[#202938]">
                        {idx + 1}. {entry.topic.name}
                      </p>
                      <p className="text-xs text-[#687386] mt-0.5 tabular-nums">
                        {entry.topic.subjectName} · {entry.topic.historicalMarks} marks · in {entry.topic.frequencyCount} of{' '}
                        {entry.topic.totalPapersAnalyzed} papers · Mastery {entry.topic.masteryScore}% · {entry.topic.status}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs text-[#687386] tabular-nums">Score {entry.score}</span>
                      <PriorityBadge tier={entry.tier} />
                    </div>
                  </div>
                  <p className="text-xs text-[#475569] mt-2">{entry.reason}</p>
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 2: STUDY PLAN & CONSTRAINT SCHEDULER */}
      {tab === 'schedule' && (
        <div className="space-y-5">
          {!scheduleAnalysis.feasible && (
            <StatusNotice tone="warning" title="Schedule capacity warning">
              <p>
                Your remaining syllabus requires <strong className="tabular-nums">{scheduleAnalysis.requiredHours} hours</strong>, but only{' '}
                <strong className="tabular-nums">{scheduleAnalysis.availableHours} study hours</strong> are available before your exam at{' '}
                {profile?.dailyHours || 3}h/day.
              </p>
              <ul className="list-disc pl-5 mt-2 space-y-1 text-xs">
                {scheduleAnalysis.suggestions.map((s) => (
                  <li key={s}>{s}</li>
                ))}
              </ul>
              <div className="mt-3 flex flex-wrap gap-2">
                <PrimaryButton
                  onClick={async () => {
                    const nextHours = Math.min(16, (profile?.dailyHours || 3) + 1);
                    await rebuildStudyPlan(nextHours);
                    setScheduleNotice('Updated daily goal +1h and rebuilt your schedule.');
                  }}
                >
                  Increase daily hours by +1h
                </PrimaryButton>
                <SecondaryButton onClick={() => rebuildStudyPlan()}>
                  Prioritise high-weightage topics
                </SecondaryButton>
              </div>
            </StatusNotice>
          )}

          {scheduleNotice && <StatusNotice tone="success">{scheduleNotice}</StatusNotice>}

          <Card>
            <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
              <div>
                <h3 className="font-display text-base font-bold text-[#202938]">Constraint-Based Study Plan</h3>
                <p className="text-xs text-[#687386] mt-0.5">{scheduleAnalysis.strategyComparison.constraintBasedNote}</p>
              </div>
              <SecondaryButton
                onClick={async () => {
                  await rebuildStudyPlan();
                  setScheduleNotice('Rebuilt study schedule from your latest topic priorities and mastery.');
                }}
              >
                <RotateCcw className="w-4 h-4" /> Rebuild my plan
              </SecondaryButton>
            </div>

            <div className="space-y-2.5">
              {studyPlan.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-3 p-3.5 rounded-xl border border-slate-200"
                >
                  <div className="min-w-0">
                    <p className="text-sm font-semibold text-[#202938]">
                      {item.scheduledDate} · {item.subjectName}: {item.topicName}
                    </p>
                    <p className="text-xs text-[#687386] mt-0.5">
                      {item.durationMinutes} min · {item.type} {item.reason ? `· ${item.reason}` : ''}
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    {item.status === 'done' ? (
                      <PriorityBadge tier="Success" label="Done" />
                    ) : item.status === 'missed' ? (
                      <PriorityBadge tier="High" label="Missed (Shifted)" />
                    ) : (
                      <>
                        <button
                          onClick={() => markPlanItemStatus(item.id, 'done')}
                          className="px-3 py-1.5 rounded-lg bg-[#ECFDF5] text-[#15803D] text-xs font-semibold cursor-pointer"
                        >
                          Done
                        </button>
                        <button
                          onClick={async () => {
                            await markPlanItemStatus(item.id, 'missed');
                            setScheduleNotice(`Missed session for ${item.topicName} automatically rescheduled to tomorrow.`);
                          }}
                          className="px-3 py-1.5 rounded-lg bg-[#FEF3C7] text-[#92400E] text-xs font-semibold cursor-pointer"
                        >
                          Missed (auto-reschedule)
                        </button>
                      </>
                    )}
                  </div>
                </div>
              ))}
            </div>
          </Card>

          <Card>
            <h3 className="font-display text-base font-bold text-[#202938] mb-3">Add a test or study session</h3>
            <div className="grid sm:grid-cols-3 gap-3">
              <select
                value={newSessTopicId}
                onChange={(e) => setNewSessTopicId(e.target.value)}
                className="px-3 py-2.5 rounded-xl border border-slate-300 text-sm bg-white"
              >
                {topics.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.subjectName}: {t.name}
                  </option>
                ))}
              </select>
              <input
                type="date"
                value={newSessDate}
                onChange={(e) => setNewSessDate(e.target.value)}
                className="px-3 py-2.5 rounded-xl border border-slate-300 text-sm"
              />
              <div className="flex gap-2">
                <input
                  type="number"
                  value={newSessDuration}
                  onChange={(e) => setNewSessDuration(Number(e.target.value) || 45)}
                  className="w-24 px-3 py-2.5 rounded-xl border border-slate-300 text-sm tabular-nums"
                />
                <PrimaryButton
                  onClick={async () => {
                    const top = topics.find((t) => t.id === newSessTopicId);
                    if (!top) return;
                    await addPlanSession({
                      subjectId: top.subjectId,
                      subjectName: top.subjectName,
                      topicId: top.id,
                      topicName: top.name,
                      scheduledDate: newSessDate,
                      scheduledTime: '6:00 PM',
                      durationMinutes: newSessDuration,
                      type: 'study',
                      status: 'planned',
                      reason: 'Added manually to your study plan.',
                    });
                    setScheduleNotice(`Added ${top.name} on ${newSessDate}.`);
                  }}
                >
                  <Plus className="w-4 h-4" /> Add
                </PrimaryButton>
              </div>
            </div>
          </Card>
        </div>
      )}

      {/* TAB 3: SUBJECTS, TOPICS & BULK SYLLABUS IMPORT */}
      {tab === 'manage' && (
        <div className="space-y-6">
          <div className="grid lg:grid-cols-2 gap-6">
            <Card className="space-y-4">
              <h3 className="font-display text-base font-bold text-[#202938]">Manage subjects</h3>
              <div className="space-y-2">
                {subjects.map((sub) => (
                  <div key={sub.id} className="flex items-center justify-between px-3.5 py-2.5 rounded-xl border border-slate-200">
                    <div className="flex items-center gap-2.5">
                      <span className="w-3 h-3 rounded-full" style={{ backgroundColor: sub.color }} />
                      <span className="text-sm font-semibold text-[#202938]">{sub.name}</span>
                      <span className="text-xs text-[#687386] tabular-nums">Target {sub.targetMarks || 85}</span>
                    </div>
                    <button
                      onClick={() => deleteSubject(sub.id)}
                      className="p-1.5 text-slate-400 hover:text-red-600 cursor-pointer"
                      aria-label={`Delete ${sub.name}`}
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
              <div className="pt-2 border-t border-slate-100 grid grid-cols-12 gap-2">
                <input
                  type="text"
                  placeholder="Subject name (e.g. English)"
                  value={newSubName}
                  onChange={(e) => setNewSubName(e.target.value)}
                  className="col-span-6 px-3 py-2 rounded-xl border border-slate-300 text-sm"
                />
                <input
                  type="number"
                  value={newSubMarks}
                  onChange={(e) => setNewSubMarks(Number(e.target.value) || 85)}
                  className="col-span-2 px-2 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
                />
                <input
                  type="color"
                  value={newSubColor}
                  onChange={(e) => setNewSubColor(e.target.value)}
                  className="col-span-1 h-9 w-full rounded border border-slate-300 cursor-pointer"
                />
                <PrimaryButton
                  className="col-span-3"
                  onClick={async () => {
                    if (!newSubName.trim()) return;
                    await addSubject(newSubName, newSubColor, newSubMarks);
                    setNewSubName('');
                  }}
                >
                  Add
                </PrimaryButton>
              </div>
            </Card>

            <Card className="space-y-4">
              <h3 className="font-display text-base font-bold text-[#202938]">Add individual chapter or topic</h3>
              <div className="space-y-3">
                <select
                  value={newTopSubId}
                  onChange={(e) => setNewTopSubId(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  {subjects.map((s) => (
                    <option key={s.id} value={s.id}>{s.name}</option>
                  ))}
                </select>
                <input
                  type="text"
                  placeholder="Topic name (e.g. Nuclear Physics)"
                  value={newTopName}
                  onChange={(e) => setNewTopName(e.target.value)}
                  className="w-full px-3 py-2.5 rounded-xl border border-slate-300 text-sm"
                />
                <div className="grid grid-cols-3 gap-2">
                  <div>
                    <label className="block text-xs text-[#687386] mb-1">Marks</label>
                    <input
                      type="number"
                      value={newTopMarks}
                      onChange={(e) => setNewTopMarks(Number(e.target.value) || 5)}
                      className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-[#687386] mb-1">Est. mins</label>
                    <input
                      type="number"
                      value={newTopMins}
                      onChange={(e) => setNewTopMins(Number(e.target.value) || 45)}
                      className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-[#687386] mb-1">Difficulty</label>
                    <select
                      value={newTopDiff}
                      onChange={(e) => setNewTopDiff(e.target.value as DifficultyLevel)}
                      className="w-full px-2 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                    >
                      <option value="Easy">Easy</option>
                      <option value="Medium">Medium</option>
                      <option value="Hard">Hard</option>
                    </select>
                  </div>
                </div>
                <PrimaryButton
                  className="w-full"
                  onClick={async () => {
                    const sub = subjects.find((s) => s.id === newTopSubId);
                    if (!sub || !newTopName.trim()) return;
                    await addTopic({
                      subjectId: sub.id,
                      subjectName: sub.name,
                      name: newTopName.trim(),
                      difficulty: newTopDiff,
                      estimatedMinutes: newTopMins,
                      actualMinutes: 0,
                      historicalMarks: newTopMarks,
                      frequencyCount: 3,
                      totalPapersAnalyzed: 6,
                      status: 'Not Started',
                      masteryScore: 30,
                      keyPoints: [],
                    });
                    setNewTopName('');
                  }}
                >
                  Save topic
                </PrimaryButton>
              </div>
            </Card>
          </div>

          {/* Bulk Syllabus Import with AI Review */}
          <Card className="space-y-4">
            <div>
              <h3 className="font-display text-base font-bold text-[#202938]">Bulk syllabus import (AI-assisted)</h3>
              <p className="text-xs text-[#687386] mt-0.5">
                Paste syllabus text or upload a PDF/image. You review and edit all extracted topics before anything is saved.
              </p>
            </div>
            {extractError && <StatusNotice tone="error">{extractError}</StatusNotice>}

            <div className="grid sm:grid-cols-2 gap-3">
              <select
                value={syllabusSubId}
                onChange={(e) => setSyllabusSubId(e.target.value)}
                className="px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm bg-white"
              >
                {subjects.map((s) => (
                  <option key={s.id} value={s.id}>Target subject: {s.name}</option>
                ))}
              </select>
              <label className="flex items-center justify-center gap-2 px-3.5 py-2.5 rounded-xl border border-dashed border-slate-300 text-sm text-[#475569] hover:border-[#2055A5] cursor-pointer">
                <FileUp className="w-4 h-4 text-[#2055A5]" />
                <span>{syllabusFile ? syllabusFile.name : 'Upload PDF or Image (max 8 MB)'}</span>
                <input type="file" accept=".pdf,image/*" onChange={handleFilePick} className="hidden" />
              </label>
            </div>

            <textarea
              rows={4}
              value={syllabusText}
              onChange={(e) => setSyllabusText(e.target.value)}
              placeholder="Or paste your syllabus chapters here (e.g., Chapter 20: Nuclear Spectra, Chapter 21: Nuclear Physics...)"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
            />

            <PrimaryButton onClick={handleExtractSyllabus} disabled={extracting}>
              {extracting ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" /> Extracting topics...
                </>
              ) : (
                'Extract & preview topics'
              )}
            </PrimaryButton>

            {extractedRows.length > 0 && (
              <div className="pt-4 border-t border-slate-200 space-y-3">
                <p className="text-sm font-semibold text-[#202938]">
                  Review &amp; edit {extractedRows.length} extracted topics before importing:
                </p>
                {extractedRows.map((row, idx) => (
                  <div key={idx} className="grid sm:grid-cols-12 gap-2 p-3 rounded-xl bg-[#F5F7FB] border border-slate-200">
                    <input
                      type="number"
                      value={row.chapterNumber}
                      onChange={(e) =>
                        setExtractedRows((prev) =>
                          prev.map((r, i) => (i === idx ? { ...r, chapterNumber: Number(e.target.value) } : r))
                        )
                      }
                      className="sm:col-span-2 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs tabular-nums"
                    />
                    <input
                      type="text"
                      value={row.name}
                      onChange={(e) =>
                        setExtractedRows((prev) =>
                          prev.map((r, i) => (i === idx ? { ...r, name: e.target.value } : r))
                        )
                      }
                      className="sm:col-span-6 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-semibold"
                    />
                    <input
                      type="number"
                      value={row.estimatedMinutes}
                      onChange={(e) =>
                        setExtractedRows((prev) =>
                          prev.map((r, i) => (i === idx ? { ...r, estimatedMinutes: Number(e.target.value) } : r))
                        )
                      }
                      className="sm:col-span-2 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs tabular-nums"
                    />
                    <button
                      onClick={() => setExtractedRows((prev) => prev.filter((_, i) => i !== idx))}
                      className="sm:col-span-2 text-xs font-semibold text-red-600 hover:underline cursor-pointer"
                    >
                      Remove
                    </button>
                  </div>
                ))}
                <div className="flex justify-end gap-2">
                  <SecondaryButton onClick={() => setExtractedRows([])}>Cancel</SecondaryButton>
                  <PrimaryButton onClick={handleConfirmExtracted}>Confirm &amp; import topics</PrimaryButton>
                </div>
              </div>
            )}
          </Card>
        </div>
      )}

      {/* TAB 4: STUDY TIMER (POMODORO) */}
      {tab === 'timer' && (
        <div className="grid lg:grid-cols-12 gap-6">
          <Card className="lg:col-span-7 space-y-5 text-center">
            <div className="inline-flex p-1 bg-slate-100 rounded-xl">
              {[
                { id: 'pomodoro', label: '25 min Study', secs: 25 * 60 },
                { id: 'break', label: '5 min Break', secs: 5 * 60 },
                { id: 'custom', label: 'Custom', secs: customMins * 60 },
              ].map((m) => (
                <button
                  key={m.id}
                  onClick={() => {
                    setTimerRunning(false);
                    setTimerMode(m.id as any);
                    setSecondsLeft(m.secs);
                    setTimerSavedMsg('');
                  }}
                  className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold cursor-pointer ${
                    timerMode === m.id ? 'bg-white text-[#2055A5] shadow-xs' : 'text-[#687386]'
                  }`}
                >
                  {m.label}
                </button>
              ))}
            </div>

            {timerMode === 'custom' && (
              <div className="flex items-center justify-center gap-2 text-sm">
                <span>Minutes:</span>
                <input
                  type="number"
                  min={5}
                  max={180}
                  value={customMins}
                  onChange={(e) => {
                    const val = Math.max(5, Math.min(180, Number(e.target.value) || 30));
                    setCustomMins(val);
                    if (!timerRunning) setSecondsLeft(val * 60);
                  }}
                  className="w-20 px-2.5 py-1.5 rounded-lg border border-slate-300 text-center tabular-nums"
                />
              </div>
            )}

            <div>
              <label className="block text-xs font-semibold text-[#687386] mb-1.5">Studying topic</label>
              <select
                value={timerTopicId}
                onChange={(e) => setTimerTopicId(e.target.value)}
                className="max-w-sm w-full px-3.5 py-2 rounded-xl border border-slate-300 text-sm bg-white"
              >
                {topics.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.subjectName}: {t.name} (est. {t.estimatedMinutes}m)
                  </option>
                ))}
              </select>
            </div>

            <div className="py-4">
              <p className="font-mono text-6xl font-bold text-[#2055A5] tabular-nums">
                {mins}:{secs}
              </p>
            </div>

            {timerSavedMsg && <StatusNotice tone="success">{timerSavedMsg}</StatusNotice>}

            <div className="flex flex-wrap items-center justify-center gap-3">
              <PrimaryButton onClick={() => setTimerRunning(!timerRunning)}>
                {timerRunning ? (
                  <>
                    <Pause className="w-4 h-4" /> Pause
                  </>
                ) : (
                  <>
                    <Play className="w-4 h-4" /> Start
                  </>
                )}
              </PrimaryButton>
              <SecondaryButton
                onClick={() => {
                  setTimerRunning(false);
                  const base = timerMode === 'pomodoro' ? 25 * 60 : timerMode === 'break' ? 5 * 60 : customMins * 60;
                  setSecondsLeft(base);
                }}
              >
                <RotateCcw className="w-4 h-4" /> Reset
              </SecondaryButton>
              <SecondaryButton onClick={handleSaveTimerSession}>
                <Square className="w-4 h-4" /> Stop &amp; log session
              </SecondaryButton>
            </div>
          </Card>

          <Card className="lg:col-span-5">
            <h3 className="font-display text-base font-bold text-[#202938] mb-3">Recent focus sessions</h3>
            {studySessions.length === 0 ? (
              <p className="text-sm text-[#687386]">
                No timer sessions logged yet. Start a 25-minute Pomodoro session to track time per topic.
              </p>
            ) : (
              <div className="space-y-2.5">
                {studySessions.slice(0, 8).map((s) => (
                  <div key={s.id} className="flex items-center justify-between py-2 border-b border-slate-100 last:border-b-0">
                    <div>
                      <p className="text-sm font-semibold text-[#202938]">{s.topicName}</p>
                      <p className="text-xs text-[#687386]">{s.subjectName} · {s.mode}</p>
                    </div>
                    <span className="font-mono text-sm font-semibold text-[#2055A5] tabular-nums">
                      {s.durationMinutes} min
                    </span>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </div>
      )}
    </div>
  );
}
