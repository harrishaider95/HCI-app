import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  ArrowLeft,
  CheckCircle2,
  Flag,
  Loader2,
  XCircle,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { SAMPLE_QUESTION_BANK } from '../data/examTemplates';
import { apiFetch } from '../lib/firebase';
import {
  Card,
  PrimaryButton,
  PriorityBadge,
  ProgressBar,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

interface QuizQuestionItem {
  id: string;
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
  commonMistake?: string;
  subtopic: string;
  chapterName: string;
  sourceType: 'Past paper' | 'AI-drafted';
}

export function QuizRunnerPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const {
    profile,
    topics,
    recordQuizAttempt,
    addPlanSession,
    setIsExamSessionActive,
    isOnline,
  } = useExamReady();

  const subject = searchParams.get('subject') || 'Physics';
  const topicId = searchParams.get('topicId') || '';
  const mode = (searchParams.get('mode') || 'chapter_quiz') as
    | 'chapter_quiz'
    | 'past_paper'
    | 'mock_test'
    | 'custom_test'
    | 'guess_paper';
  const requestedCount = Math.min(Math.max(Number(searchParams.get('count') || 6), 3), 15);
  const timerMinutes = Number(searchParams.get('minutes') || (mode === 'mock_test' ? 180 : 15));

  const targetTopic = topics.find((t) => t.id === topicId);

  const [stage, setStage] = useState<'ready' | 'active' | 'results' | 'review'>('ready');
  const [loading, setLoading] = useState(false);
  const [questions, setQuestions] = useState<QuizQuestionItem[]>([]);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [answers, setAnswers] = useState<Record<number, number>>({});
  const [flagged, setFlagged] = useState<Record<number, boolean>>({});
  const [secondsLeft, setSecondsLeft] = useState(timerMinutes * 60);
  const [startTimestamp, setStartTimestamp] = useState<number>(Date.now());
  const [reviewFilter, setReviewFilter] = useState<'all' | 'missed' | 'correct'>('all');
  const [revisionAdded, setRevisionAdded] = useState(false);
  const [showSubmitConfirm, setShowSubmitConfirm] = useState(false);

  useEffect(() => {
    setIsExamSessionActive(stage === 'active');
    return () => setIsExamSessionActive(false);
  }, [stage, setIsExamSessionActive]);

  useEffect(() => {
    if (stage !== 'active' || timerMinutes === 0) return;
    const id = setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          clearInterval(id);
          handleSubmitExam();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [stage, timerMinutes, questions.length]);

  const buildAndStart = async () => {
    setLoading(true);
    const localMcqs: QuizQuestionItem[] = SAMPLE_QUESTION_BANK.filter(
      (q) =>
        q.type === 'MCQ' &&
        q.options &&
        (targetTopic
          ? q.chapterName.toLowerCase() === targetTopic.name.toLowerCase() || q.subjectName === subject
          : q.subjectName === subject)
    ).map((q) => ({
      id: q.id,
      question: q.questionText,
      options: q.options!,
      correctIndex: q.correctIndex ?? 0,
      explanation: q.explanation || q.modelAnswer,
      commonMistake: q.commonMistake,
      subtopic: q.subtopic || q.chapterName,
      chapterName: q.chapterName,
      sourceType: q.sourceType,
    }));

    let combined = [...localMcqs];

    if (combined.length < requestedCount && isOnline) {
      try {
        const needed = requestedCount - combined.length;
        const res = await apiFetch<{ questions: any[] }>('/api/ai/generate-quiz', {
          subjectName: subject,
          topicName: targetTopic?.name || `${subject} High-Priority Topics`,
          examProfile: `${profile?.board || 'BISE Lahore'} ${profile?.classLevel || 'Part 2'}`,
          count: needed,
          difficulty: 'Medium',
        });
        const aiItems: QuizQuestionItem[] = (res.questions || []).map((q, i) => ({
          id: `ai_q_${Date.now()}_${i}`,
          question: q.question,
          options: q.options,
          correctIndex: q.correctIndex,
          explanation: q.explanation,
          commonMistake: q.commonMistake,
          subtopic: q.subtopic || targetTopic?.name || subject,
          chapterName: targetTopic?.name || subject,
          sourceType: 'AI-drafted',
        }));
        combined = [...combined, ...aiItems];
      } catch {
        // Use local bank gracefully if API call fails
      }
    }

    if (combined.length === 0) {
      combined = SAMPLE_QUESTION_BANK.filter((q) => q.type === 'MCQ' && q.options).map((q) => ({
        id: q.id,
        question: q.questionText,
        options: q.options!,
        correctIndex: q.correctIndex ?? 0,
        explanation: q.explanation || q.modelAnswer,
        commonMistake: q.commonMistake,
        subtopic: q.subtopic || q.chapterName,
        chapterName: q.chapterName,
        sourceType: q.sourceType,
      }));
    }

    setQuestions(combined.slice(0, requestedCount));
    setCurrentIdx(0);
    setAnswers({});
    setFlagged({});
    setSecondsLeft(timerMinutes * 60);
    setStartTimestamp(Date.now());
    setLoading(false);
    setStage('active');
  };

  const handleSubmitExam = async () => {
    setShowSubmitConfirm(false);
    setStage('results');

    let correct = 0;
    const subtopicStats = new Map<string, { ok: number; total: number }>();

    questions.forEach((q, idx) => {
      const picked = answers[idx];
      const isRight = picked === q.correctIndex;
      if (isRight) correct += 1;
      const key = q.subtopic || q.chapterName;
      const cur = subtopicStats.get(key) || { ok: 0, total: 0 };
      cur.total += 1;
      if (isRight) cur.ok += 1;
      subtopicStats.set(key, cur);
    });

    const total = Math.max(questions.length, 1);
    const pct = Math.round((correct / total) * 100);
    const weakTopics = Array.from(subtopicStats.entries())
      .filter(([, st]) => st.ok / st.total < 0.7)
      .map(([name]) => name);

    const attempted = Object.keys(answers).length;
    await recordQuizAttempt({
      title: targetTopic ? `${targetTopic.name} quiz` : `${subject} ${mode.replace('_', ' ')}`,
      mode,
      subjectName: subject,
      ...(targetTopic ? { topicId: targetTopic.id } : {}),
      score: correct,
      totalMarks: total,
      percentage: pct,
      correctCount: correct,
      incorrectCount: attempted - correct,
      unattemptedCount: total - attempted,
      timeTakenSeconds: Math.round((Date.now() - startTimestamp) / 1000),
      weakTopics,
    });
  };

  const resultsSummary = useMemo(() => {
    let correct = 0;
    const byTopic: Record<string, { ok: number; total: number }> = {};
    questions.forEach((q, idx) => {
      const ok = answers[idx] === q.correctIndex;
      if (ok) correct += 1;
      const key = q.subtopic || q.chapterName;
      if (!byTopic[key]) byTopic[key] = { ok: 0, total: 0 };
      byTopic[key].total += 1;
      if (ok) byTopic[key].ok += 1;
    });
    const total = Math.max(questions.length, 1);
    return {
      correct,
      total,
      pct: Math.round((correct / total) * 100),
      byTopic: Object.entries(byTopic),
    };
  }, [questions, answers]);

  const formatClock = (s: number) => {
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const sec = s % 60;
    return h > 0
      ? `${h}:${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
      : `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`;
  };

  if (stage === 'ready') {
    return (
      <div className="max-w-xl mx-auto space-y-5">
        <button
          onClick={() => navigate('/practice')}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#475569] cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" /> Back to practice
        </button>
        <Card highlight className="space-y-4">
          <h2 className="font-display text-2xl font-bold text-[#202938]">Ready to start?</h2>
          <p className="text-sm text-[#687386]">
            {subject} {targetTopic ? `· ${targetTopic.name}` : ''} · {requestedCount} questions ·{' '}
            {timerMinutes > 0 ? `${timerMinutes} minutes` : 'No timer'}
          </p>
          <StatusNotice tone="info" title="Good to know">
            <ul className="list-disc pl-4 space-y-1 text-xs">
              <li>Quick Recall popups are paused during active tests.</li>
              <li>Flag questions to review before submitting.</li>
              <li>Results automatically update your topic mastery and SM-2 revision plan.</li>
            </ul>
          </StatusNotice>
          <PrimaryButton onClick={buildAndStart} disabled={loading} className="w-full">
            {loading ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" /> Preparing questions...
              </>
            ) : (
              'Start paper'
            )}
          </PrimaryButton>
        </Card>
      </div>
    );
  }

  if (stage === 'active' && questions[currentIdx]) {
    const q = questions[currentIdx];
    const answeredCount = Object.keys(answers).length;

    return (
      <div className="max-w-3xl mx-auto space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-xs font-semibold text-[#687386]">
              Question {currentIdx + 1} of {questions.length}
            </p>
            <h2 className="font-display text-lg font-bold text-[#202938]">
              {targetTopic?.name || subject}
            </h2>
          </div>
          <div className="flex items-center gap-3">
            {timerMinutes > 0 && (
              <span className="font-mono text-sm font-bold text-[#2055A5] bg-[#EAF1FF] px-3 py-1.5 rounded-xl tabular-nums">
                {formatClock(secondsLeft)} left
              </span>
            )}
            <SecondaryButton onClick={() => setShowSubmitConfirm(true)}>Submit</SecondaryButton>
          </div>
        </div>

        <ProgressBar value={((currentIdx + 1) / questions.length) * 100} />

        <Card className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs text-[#687386]">
              {q.chapterName} · {q.subtopic}
            </span>
            <PriorityBadge
              tier={q.sourceType === 'AI-drafted' ? 'AI' : 'Lower'}
              label={q.sourceType}
            />
          </div>

          <p className="text-base sm:text-lg font-semibold text-[#202938] leading-snug">{q.question}</p>

          <div className="space-y-2.5">
            {q.options.map((opt, idx) => {
              const picked = answers[currentIdx] === idx;
              return (
                <button
                  key={idx}
                  onClick={() => setAnswers((prev) => ({ ...prev, [currentIdx]: idx }))}
                  className={`w-full text-left px-4 py-3 rounded-xl border text-sm font-medium transition-colors cursor-pointer ${
                    picked
                      ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5] font-semibold'
                      : 'border-slate-200 bg-white hover:bg-slate-50'
                  }`}
                >
                  <strong className="mr-2">{String.fromCharCode(65 + idx)}.</strong>
                  {opt}
                </button>
              );
            })}
          </div>

          <div className="pt-2 flex flex-wrap items-center justify-between gap-3">
            <div className="flex gap-2">
              <SecondaryButton
                disabled={currentIdx === 0}
                onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
              >
                Previous
              </SecondaryButton>
              <SecondaryButton
                onClick={() => setFlagged((prev) => ({ ...prev, [currentIdx]: !prev[currentIdx] }))}
              >
                <Flag className={`w-3.5 h-3.5 ${flagged[currentIdx] ? 'text-[#D97706] fill-[#D97706]' : ''}`} />
                {flagged[currentIdx] ? 'Flagged' : 'Flag'}
              </SecondaryButton>
            </div>

            {currentIdx < questions.length - 1 ? (
              <PrimaryButton onClick={() => setCurrentIdx((i) => i + 1)}>Next question</PrimaryButton>
            ) : (
              <PrimaryButton onClick={() => setShowSubmitConfirm(true)}>Finish &amp; mark</PrimaryButton>
            )}
          </div>
        </Card>

        {/* Question Navigator Grid */}
        <Card>
          <p className="text-xs font-semibold text-[#687386] mb-2.5">Question navigator</p>
          <div className="flex flex-wrap gap-2">
            {questions.map((_, idx) => {
              const isCur = idx === currentIdx;
              const isAns = answers[idx] !== undefined;
              const isFlg = flagged[idx];
              return (
                <button
                  key={idx}
                  onClick={() => setCurrentIdx(idx)}
                  className={`w-9 h-9 rounded-lg text-xs font-mono font-bold border cursor-pointer tabular-nums ${
                    isCur
                      ? 'border-[#2055A5] bg-[#2055A5] text-white'
                      : isFlg
                      ? 'border-[#F59E0B] bg-[#FEF3C7] text-[#92400E]'
                      : isAns
                      ? 'border-[#2055A5]/40 bg-[#EAF1FF] text-[#2055A5]'
                      : 'border-slate-200 bg-white text-[#475569]'
                  }`}
                >
                  {idx + 1}
                </button>
              );
            })}
          </div>
        </Card>

        {showSubmitConfirm && (
          <div className="fixed inset-0 z-50 bg-slate-900/40 flex items-center justify-center p-4">
            <Card className="max-w-md w-full space-y-4">
              <h3 className="font-display text-lg font-bold text-[#202938]">Submit your paper?</h3>
              <div className="space-y-2 text-sm">
                <div className="flex justify-between p-2.5 rounded-xl bg-[#F5F7FB]">
                  <span>Answered</span>
                  <strong className="font-mono tabular-nums">{answeredCount} of {questions.length}</strong>
                </div>
                <div className="flex justify-between p-2.5 rounded-xl bg-[#FEF3C7]">
                  <span>Not answered</span>
                  <strong className="font-mono tabular-nums">{questions.length - answeredCount}</strong>
                </div>
                <div className="flex justify-between p-2.5 rounded-xl bg-[#F5F7FB]">
                  <span>Flagged</span>
                  <strong className="font-mono tabular-nums">{Object.values(flagged).filter(Boolean).length}</strong>
                </div>
              </div>
              <div className="flex gap-2 justify-end">
                <SecondaryButton onClick={() => setShowSubmitConfirm(false)}>Go back</SecondaryButton>
                <PrimaryButton onClick={handleSubmitExam}>Yes, submit paper</PrimaryButton>
              </div>
            </Card>
          </div>
        )}
      </div>
    );
  }

  if (stage === 'results') {
    const weakList = resultsSummary.byTopic.filter(([, st]) => st.ok / st.total < 0.7).map(([name]) => name);

    return (
      <div className="max-w-2xl mx-auto space-y-5">
        <Card className="text-center py-6">
          <p className="text-xs font-semibold text-[#687386]">{subject} · Results</p>
          <p className="font-mono text-5xl font-bold text-[#2055A5] mt-2 tabular-nums">
            {resultsSummary.correct} / {resultsSummary.total}
          </p>
          <p className="text-sm text-[#475569] mt-1 tabular-nums">{resultsSummary.pct}% accuracy</p>
        </Card>

        <Card>
          <h3 className="font-display text-base font-bold text-[#202938] mb-3">Performance by topic</h3>
          <div className="space-y-2.5">
            {resultsSummary.byTopic.map(([name, st]) => {
              const ok = st.ok === st.total;
              return (
                <div key={name} className="flex items-center justify-between py-1.5 border-b border-slate-100 last:border-b-0">
                  <span className="text-sm text-[#202938]">{name}</span>
                  <PriorityBadge
                    tier={ok ? 'Success' : st.ok === 0 ? 'High' : 'Medium'}
                    label={`${st.ok} of ${st.total}`}
                  />
                </div>
              );
            })}
          </div>
        </Card>

        {weakList.length > 0 && (
          <Card highlight className="space-y-3">
            <h3 className="font-display text-base font-bold text-[#202938]">Revise next</h3>
            <p className="text-sm text-[#475569]">
              Focus on: <strong>{weakList.join(', ')}</strong>. Add a targeted revision block to your study plan.
            </p>
            <PrimaryButton
              disabled={revisionAdded}
              onClick={async () => {
                const tomorrow = new Date();
                tomorrow.setDate(tomorrow.getDate() + 1);
                await addPlanSession({
                  subjectName: subject,
                  topicId: targetTopic?.id || '',
                  topicName: weakList[0] || targetTopic?.name || subject,
                  scheduledDate: tomorrow.toISOString().slice(0, 10),
                  durationMinutes: 45,
                  type: 'revision',
                  status: 'planned',
                  reason: `Added from quiz results (${resultsSummary.pct}% score).`,
                });
                setRevisionAdded(true);
              }}
            >
              {revisionAdded ? 'Added revision to your plan' : 'Add revision to my plan'}
            </PrimaryButton>
          </Card>
        )}

        <div className="flex flex-wrap gap-3">
          <PrimaryButton onClick={() => setStage('review')}>Review answers &amp; explanations</PrimaryButton>
          <SecondaryButton onClick={buildAndStart}>Retake quiz</SecondaryButton>
          <SecondaryButton onClick={() => navigate('/practice')}>Back to Practice</SecondaryButton>
        </div>
      </div>
    );
  }

  // Review screen (PDF Screen 40)
  return (
    <div className="max-w-3xl mx-auto space-y-5">
      <div className="flex items-center justify-between">
        <button
          onClick={() => setStage('results')}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#475569] cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" /> Back to results
        </button>
        <div className="flex gap-2">
          {(['all', 'missed', 'correct'] as const).map((f) => (
            <button
              key={f}
              onClick={() => setReviewFilter(f)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold capitalize cursor-pointer ${
                reviewFilter === f ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
              }`}
            >
              {f}
            </button>
          ))}
        </div>
      </div>

      <div className="space-y-3">
        {questions
          .map((q, idx) => ({ q, idx, picked: answers[idx], isRight: answers[idx] === q.correctIndex }))
          .filter((item) =>
            reviewFilter === 'all' ? true : reviewFilter === 'missed' ? !item.isRight : item.isRight
          )
          .map((item) => (
            <Card key={item.q.id}>
              <div className="flex items-start justify-between gap-2">
                <p className="text-sm font-semibold text-[#202938]">
                  Q{item.idx + 1}. {item.q.question}
                </p>
                {item.isRight ? (
                  <PriorityBadge tier="Success" label="Correct" />
                ) : (
                  <PriorityBadge tier="High" label="Not correct" />
                )}
              </div>
              <p className="text-xs text-[#687386] mt-1.5">
                Your answer: <strong>{item.picked !== undefined ? item.q.options[item.picked] : 'Skipped'}</strong> · Correct:{' '}
                <strong className="text-[#15803D]">{item.q.options[item.q.correctIndex]}</strong>
              </p>
              <StatusNotice tone="info" className="mt-3">
                <strong>Why:</strong> {item.q.explanation}
                {item.q.commonMistake && <p className="mt-1 text-xs">Common mistake: {item.q.commonMistake}</p>}
              </StatusNotice>
            </Card>
          ))}
      </div>
    </div>
  );
}
