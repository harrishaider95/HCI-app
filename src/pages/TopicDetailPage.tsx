import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  BookOpen,
  CheckCircle2,
  ExternalLink,
  Loader2,
  Play,
  Sparkles,
  Video,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { SAMPLE_QUESTION_BANK } from '../data/examTemplates';
import { apiFetch } from '../lib/firebase';
import {
  Card,
  EmptyState,
  PrimaryButton,
  PriorityBadge,
  ProgressBar,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

type TopicTab = 'key_points' | 'questions' | 'written' | 'resources';

export function TopicDetailPage() {
  const { topicId } = useParams();
  const navigate = useNavigate();
  const {
    topics,
    profile,
    updateTopic,
    applyLearningSignal,
    isOnline,
  } = useExamReady();

  const topic = topics.find((t) => t.id === topicId);
  const [subTab, setSubTab] = useState<TopicTab>('key_points');
  const [qFilter, setQFilter] = useState<'All' | 'Short' | 'Long' | 'MCQ'>('All');
  const [showDoneModal, setShowDoneModal] = useState(false);

  // Written Self-Marking Practice (PDF Screens 17-18)
  const [activeWrittenIdx, setActiveWrittenIdx] = useState(0);
  const [writtenDraft, setWrittenDraft] = useState('');
  const [showModel, setShowModel] = useState(false);
  const [checkedRubric, setCheckedRubric] = useState<Record<number, boolean>>({});
  const [writtenSaved, setWrittenSaved] = useState(false);

  // Grounded Learning Resources (Part 12)
  const [resLoading, setResLoading] = useState(false);
  const [resError, setResError] = useState('');
  const [resSummary, setResSummary] = useState('');
  const [resources, setResources] = useState<{ title: string; url: string; source: string; type: string }[]>([]);

  const topicQuestions = useMemo(() => {
    if (!topic) return [];
    const matching = SAMPLE_QUESTION_BANK.filter(
      (q) => q.chapterName.toLowerCase() === topic.name.toLowerCase() || q.subjectName === topic.subjectName
    );
    if (qFilter === 'All') return matching;
    return matching.filter((q) => q.type === qFilter);
  }, [topic, qFilter]);

  const writtenQuestions = useMemo(
    () => topicQuestions.filter((q) => q.type === 'Short' || q.type === 'Long'),
    [topicQuestions]
  );

  if (!topic) {
    return (
      <EmptyState
        title="Topic not found"
        description="This chapter may have been removed or is still loading."
        action={<PrimaryButton onClick={() => navigate('/study')}>Back to study order</PrimaryButton>}
      />
    );
  }

  const currentWritten = writtenQuestions[activeWrittenIdx] || writtenQuestions[0];
  const earnedMarks = currentWritten?.markingScheme
    ? currentWritten.markingScheme.reduce((sum, item, idx) => (checkedRubric[idx] ? sum + item.marks : sum), 0)
    : 0;

  const handleSaveWrittenSelfMark = async () => {
    if (!currentWritten) return;
    const pct = Math.round((earnedMarks / Math.max(currentWritten.marks, 1)) * 100);
    await applyLearningSignal(topic.id, { writtenScorePct: pct });
    setWrittenSaved(true);
  };

  const handleLoadResources = async () => {
    setResError('');
    setResLoading(true);
    try {
      const data = await apiFetch<{ summary: string; resources: typeof resources }>('/api/ai/learning-resources', {
        subjectName: topic.subjectName,
        topicName: topic.name,
        classLevel: profile?.classLevel || 'FSc Part 2',
        language: profile?.language || 'en',
      });
      setResSummary(data.summary);
      setResources(data.resources || []);
    } catch (err: any) {
      setResError(err?.message || 'Could not load verified learning resources.');
    } finally {
      setResLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-3">
        <button
          onClick={() => navigate('/study')}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#475569] hover:text-[#202938] cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" /> Study order
        </button>
        <span className="text-xs font-semibold text-[#687386]">
          {topic.subjectName} · {topic.status}
        </span>
      </div>

      {/* Header Card */}
      <Card>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 className="font-display text-2xl font-bold text-[#202938]">{topic.name}</h2>
            <p className="text-sm text-[#687386] mt-1 tabular-nums">
              {topic.historicalMarks} marks · in {topic.frequencyCount} of {topic.totalPapersAnalyzed} papers · Est. {topic.estimatedMinutes} min
            </p>
          </div>
          <PriorityBadge
            tier={topic.historicalMarks >= 10 ? 'High' : topic.historicalMarks >= 7 ? 'Medium' : 'Lower'}
            label={`${topic.historicalMarks >= 10 ? 'High' : topic.historicalMarks >= 7 ? 'Medium' : 'Lower'} priority`}
          />
        </div>
        {topic.description && <p className="text-sm text-[#475569] mt-3">{topic.description}</p>}

        <div className="mt-4">
          <div className="flex justify-between text-xs mb-1">
            <span className="text-[#687386]">Current mastery</span>
            <span className="font-mono font-semibold tabular-nums">{topic.masteryScore}%</span>
          </div>
          <ProgressBar value={topic.masteryScore} />
        </div>

        <div className="mt-4 flex flex-wrap items-center gap-2 text-xs">
          <span className="text-[#687386] mr-1">Confidence:</span>
          {[1, 2, 3, 4, 5].map((c) => (
            <button
              key={c}
              onClick={() => applyLearningSignal(topic.id, { confidenceRating: c })}
              className={`px-2.5 py-1 rounded-lg border font-semibold cursor-pointer tabular-nums ${
                (topic.confidenceRating || 3) === c
                  ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]'
                  : 'border-slate-200 text-[#687386]'
              }`}
            >
              {c}/5
            </button>
          ))}
        </div>
      </Card>

      {/* 4 Sub-tabs */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'key_points', label: '1. Key points' },
          { id: 'questions', label: '2. Past-paper questions' },
          { id: 'written', label: '3. Written self-check' },
          { id: 'resources', label: '4. Understand better' },
        ].map((t) => (
          <button
            key={t.id}
            onClick={() => setSubTab(t.id as TopicTab)}
            className={`px-3.5 py-2 rounded-xl text-xs sm:text-sm font-semibold cursor-pointer ${
              subTab === t.id ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Sub-tab 1: Key points */}
      {subTab === 'key_points' && (
        <div className="space-y-4">
          <Card>
            <h3 className="font-display text-base font-bold text-[#202938] mb-3">Key points &amp; formulas</h3>
            {topic.keyPoints && topic.keyPoints.length > 0 ? (
              <ul className="space-y-2.5 text-sm text-[#202938]">
                {topic.keyPoints.map((kp, idx) => (
                  <li key={idx} className="flex items-start gap-2.5">
                    <CheckCircle2 className="w-4 h-4 text-[#2055A5] mt-0.5 shrink-0" />
                    <span>{kp}</span>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="text-sm text-[#687386]">No key points stored yet. Practise past-paper questions or load learning resources.</p>
            )}
          </Card>

          <div className="flex flex-wrap gap-3">
            <PrimaryButton onClick={() => navigate(`/practice/quiz?subject=${encodeURIComponent(topic.subjectName)}&topicId=${topic.id}`)}>
              <Play className="w-4 h-4" /> Start chapter quiz (10 questions)
            </PrimaryButton>
            <SecondaryButton onClick={() => setShowDoneModal(true)}>
              {topic.status === 'Studied' || topic.status === 'Mastered' ? 'Mark as needs revision' : 'Mark chapter as done'}
            </SecondaryButton>
          </div>
        </div>
      )}

      {/* Sub-tab 2: Topic-wise Questions (PDF Screen 13) */}
      {subTab === 'questions' && (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-2">
            {(['All', 'Short', 'Long', 'MCQ'] as const).map((f) => (
              <button
                key={f}
                onClick={() => setQFilter(f)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer ${
                  qFilter === f ? 'bg-[#EAF1FF] text-[#2055A5]' : 'bg-white border border-slate-200 text-[#475569]'
                }`}
              >
                {f}
              </button>
            ))}
          </div>

          <div className="space-y-3">
            {topicQuestions.map((q) => (
              <Card key={q.id}>
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <p className="text-sm font-semibold text-[#202938]">{q.questionText}</p>
                  <PriorityBadge
                    tier={q.sourceType === 'AI-drafted' ? 'AI' : 'Lower'}
                    label={q.sourceType === 'AI-drafted' ? 'AI-drafted' : q.boardYear || 'Past paper'}
                  />
                </div>
                <p className="text-xs text-[#687386] mt-1">
                  {q.type} · {q.marks} marks · {q.subtopic || topic.name}
                </p>
                <div className="mt-3 bg-[#F5F7FB] rounded-xl p-3 text-xs text-[#202938]">
                  <strong>Model answer:</strong> {q.modelAnswer}
                </div>
              </Card>
            ))}
          </div>
        </div>
      )}

      {/* Sub-tab 3: Written Self-Marking Practice (PDF Screens 17-18) */}
      {subTab === 'written' && (
        <Card className="space-y-4">
          {currentWritten ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-xs font-semibold text-[#2055A5]">
                  {currentWritten.type} · {currentWritten.boardYear || 'Sample'} · {currentWritten.marks} marks
                </p>
                <div className="flex gap-2">
                  {writtenQuestions.map((_, idx) => (
                    <button
                      key={idx}
                      onClick={() => {
                        setActiveWrittenIdx(idx);
                        setShowModel(false);
                        setCheckedRubric({});
                        setWrittenSaved(false);
                        setWrittenDraft('');
                      }}
                      className={`px-2.5 py-1 rounded-lg text-xs font-semibold cursor-pointer ${
                        activeWrittenIdx === idx ? 'bg-[#2055A5] text-white' : 'bg-slate-100 text-[#475569]'
                      }`}
                    >
                      Q{idx + 1}
                    </button>
                  ))}
                </div>
              </div>

              <h3 className="font-display text-base font-bold text-[#202938]">{currentWritten.questionText}</h3>

              <textarea
                rows={4}
                value={writtenDraft}
                onChange={(e) => setWrittenDraft(e.target.value)}
                placeholder="Write your answer here before checking the model answer..."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
              />
              <p className="text-xs text-[#687386] tabular-nums">
                {writtenDraft.trim() ? writtenDraft.trim().split(/\s+/).length : 0} words
              </p>

              <div className="flex flex-wrap gap-3">
                <PrimaryButton onClick={() => setShowModel(true)}>Show model answer</PrimaryButton>
                <SecondaryButton onClick={() => navigate('/answer-checker')}>
                  Upload handwritten photo instead
                </SecondaryButton>
              </div>

              {showModel && (
                <div className="space-y-4 pt-3 border-t border-slate-200">
                  <StatusNotice tone="info" title="Model answer">
                    {currentWritten.modelAnswer}
                  </StatusNotice>

                  {currentWritten.markingScheme && (
                    <div className="border border-slate-200 rounded-xl p-4 space-y-2.5">
                      <p className="text-sm font-bold text-[#202938]">
                        Mark your own answer (tick what you wrote honestly):
                      </p>
                      {currentWritten.markingScheme.map((pt, idx) => (
                        <label key={idx} className="flex items-center gap-2.5 text-sm cursor-pointer">
                          <input
                            type="checkbox"
                            checked={Boolean(checkedRubric[idx])}
                            onChange={(e) =>
                              setCheckedRubric((prev) => ({ ...prev, [idx]: e.target.checked }))
                            }
                            className="w-4 h-4 accent-[#2055A5]"
                          />
                          <span>
                            {pt.point} ({pt.marks})
                          </span>
                        </label>
                      ))}
                      <div className="pt-2 flex flex-wrap items-center justify-between gap-2">
                        <span className="font-mono text-sm font-bold text-[#2055A5] tabular-nums">
                          Score {earnedMarks} of {currentWritten.marks}
                        </span>
                        <PrimaryButton onClick={handleSaveWrittenSelfMark} disabled={writtenSaved}>
                          {writtenSaved ? 'Saved to mastery!' : 'Save self-mark'}
                        </PrimaryButton>
                      </div>
                    </div>
                  )}
                </div>
              )}
            </>
          ) : (
            <p className="text-sm text-[#687386]">No written short/long questions available for this topic yet.</p>
          )}
        </Card>
      )}

      {/* Sub-tab 4: Understand This Topic Better (Part 12) */}
      {subTab === 'resources' && (
        <Card className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h3 className="font-display text-base font-bold text-[#202938]">Understand This Topic Better</h3>
              <p className="text-xs text-[#687386]">
                Verified educational videos and articles retrieved with Google Search grounding.
              </p>
            </div>
            <PrimaryButton onClick={handleLoadResources} disabled={resLoading || !isOnline}>
              {resLoading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" /> Finding resources...
                </>
              ) : (
                <>
                  <Sparkles className="w-4 h-4" /> Find verified resources
                </>
              )}
            </PrimaryButton>
          </div>

          {resError && <StatusNotice tone="error">{resError}</StatusNotice>}

          {resSummary && (
            <StatusNotice tone="info" title="Study guidance">
              <p className="whitespace-pre-line">{resSummary}</p>
            </StatusNotice>
          )}

          {resources.length > 0 && (
            <div className="grid sm:grid-cols-2 gap-3">
              {resources.map((r, idx) => (
                <a
                  key={idx}
                  href={r.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="p-4 rounded-xl border border-slate-200 hover:border-[#2055A5] transition-colors flex items-start justify-between gap-3"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2 text-xs font-semibold text-[#2055A5]">
                      {r.type === 'Video Lecture' ? <Video className="w-3.5 h-3.5" /> : <BookOpen className="w-3.5 h-3.5" />}
                      <span>{r.type}</span>
                      <span>·</span>
                      <span>{r.source}</span>
                    </div>
                    <p className="text-sm font-semibold text-[#202938] mt-1 line-clamp-2">{r.title}</p>
                  </div>
                  <ExternalLink className="w-4 h-4 text-[#687386] shrink-0 mt-1" />
                </a>
              ))}
            </div>
          )}
        </Card>
      )}

      {/* Mark Chapter Done Modal (PDF Screen 19) */}
      {showDoneModal && (
        <div className="fixed inset-0 z-50 bg-slate-900/40 flex items-center justify-center p-4">
          <Card className="max-w-md w-full space-y-4">
            <h3 className="font-display text-lg font-bold text-[#202938]">
              {topic.status === 'Studied' || topic.status === 'Mastered'
                ? 'Move chapter back to revision?'
                : 'Mark this chapter as done?'}
            </h3>
            <p className="text-sm text-[#687386]">
              Completed chapters move to the bottom of your study order. You can undo this anytime.
            </p>
            {(topic.lastQuizScore ?? 0) < 75 && topic.status !== 'Studied' && (
              <StatusNotice tone="warning">
                Tip: your mastery is {topic.masteryScore}%. You can still revise weak concepts from your plan later.
              </StatusNotice>
            )}
            <div className="flex gap-2 justify-end">
              <SecondaryButton onClick={() => setShowDoneModal(false)}>Not yet</SecondaryButton>
              <PrimaryButton
                onClick={async () => {
                  const nextStatus =
                    topic.status === 'Studied' || topic.status === 'Mastered' ? 'Needs Revision' : 'Studied';
                  await updateTopic(topic.id, { status: nextStatus });
                  setShowDoneModal(false);
                }}
              >
                {topic.status === 'Studied' || topic.status === 'Mastered'
                  ? 'Mark needs revision'
                  : 'Yes, mark as done'}
              </PrimaryButton>
            </div>
          </Card>
        </div>
      )}
    </div>
  );
}
