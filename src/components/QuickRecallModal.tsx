import React, { useEffect, useState } from 'react';
import { X, Zap, CheckCircle2, XCircle, Loader2, ArrowRight } from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { apiFetch } from '../lib/firebase';
import { SAMPLE_QUESTION_BANK } from '../data/examTemplates';
import { PrimaryButton, SecondaryButton, StatusNotice } from './UI';
import { useNavigate } from 'react-router-dom';

interface RecallQuestion {
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
  subtopic?: string;
}

export function QuickRecallModal() {
  const {
    activeRecallTopic,
    dismissQuickRecall,
    applyLearningSignal,
    recordQuizAttempt,
    isOnline,
  } = useExamReady();
  const navigate = useNavigate();

  const [loading, setLoading] = useState(false);
  const [question, setQuestion] = useState<RecallQuestion | null>(null);
  const [selectedIdx, setSelectedIdx] = useState<number | null>(null);
  const [submitted, setSubmitted] = useState(false);

  useEffect(() => {
    if (!activeRecallTopic) return;
    setSelectedIdx(null);
    setSubmitted(false);
    setQuestion(null);

    const loadQuestion = async () => {
      const localMatches = SAMPLE_QUESTION_BANK.filter(
        (q) =>
          q.type === 'MCQ' &&
          q.options &&
          q.chapterName.toLowerCase() === activeRecallTopic.name.toLowerCase()
      );
      const localMatch =
        localMatches.length > 0
          ? localMatches[Math.floor(Math.random() * localMatches.length)]
          : undefined;

      if (localMatch && localMatch.options) {
        setQuestion({
          question: localMatch.questionText,
          options: localMatch.options,
          correctIndex: localMatch.correctIndex ?? 0,
          explanation: localMatch.explanation || localMatch.modelAnswer,
          subtopic: localMatch.subtopic,
        });
        return;
      }

      if (!isOnline) {
        setQuestion({
          question: `Why is ${activeRecallTopic.name} considered high-yield for your upcoming ${activeRecallTopic.subjectName} exam?`,
          options: [
            `It appeared in ${activeRecallTopic.frequencyCount} of ${activeRecallTopic.totalPapersAnalyzed} papers (${activeRecallTopic.historicalMarks} marks)`,
            'It is excluded from board papers',
            'It has zero numerical questions',
            'It never repeats in annual exams',
          ],
          correctIndex: 0,
          explanation: `${activeRecallTopic.name} carries ${activeRecallTopic.historicalMarks} historical marks and key principles: ${activeRecallTopic.keyPoints?.[0] || 'review your chapter notes.'}`,
        });
        return;
      }

      setLoading(true);
      try {
        const res = await apiFetch<{ questions: RecallQuestion[] }>('/api/ai/generate-quiz', {
          subjectName: activeRecallTopic.subjectName,
          topicName: activeRecallTopic.name,
          examProfile: 'Pakistani FSc / Entry Test',
          count: 1,
          difficulty: activeRecallTopic.difficulty,
        });
        if (res.questions?.[0]) {
          setQuestion(res.questions[0]);
        } else if (localMatch && localMatch.options) {
          setQuestion({
            question: localMatch.questionText,
            options: localMatch.options,
            correctIndex: localMatch.correctIndex ?? 0,
            explanation: localMatch.explanation || localMatch.modelAnswer,
          });
        }
      } catch {
        if (localMatch && localMatch.options) {
          setQuestion({
            question: localMatch.questionText,
            options: localMatch.options,
            correctIndex: localMatch.correctIndex ?? 0,
            explanation: localMatch.explanation || localMatch.modelAnswer,
          });
        } else {
          setQuestion({
            question: `Why is ${activeRecallTopic.name} considered high-yield for your upcoming ${activeRecallTopic.subjectName} exam?`,
            options: [
              `It appeared in ${activeRecallTopic.frequencyCount} of ${activeRecallTopic.totalPapersAnalyzed} papers (${activeRecallTopic.historicalMarks} marks)`,
              'It is excluded from board papers',
              'It has zero numerical questions',
              'It never repeats in annual exams',
            ],
            correctIndex: 0,
            explanation: `${activeRecallTopic.name} carries ${activeRecallTopic.historicalMarks} historical marks and key principles: ${activeRecallTopic.keyPoints?.[0] || 'review your chapter notes.'}`,
          });
        }
      } finally {
        setLoading(false);
      }
    };

    loadQuestion();
  }, [activeRecallTopic, isOnline]);

  if (!activeRecallTopic) return null;

  const isCorrect = submitted && question && selectedIdx === question.correctIndex;

  const handleCheck = async () => {
    if (selectedIdx === null || !question) return;
    setSubmitted(true);
    const correct = selectedIdx === question.correctIndex;
    await applyLearningSignal(activeRecallTopic.id, { recallCorrect: correct });
    await recordQuizAttempt({
      title: `Quick Recall: ${activeRecallTopic.name}`,
      mode: 'surprise_recall',
      subjectName: activeRecallTopic.subjectName,
      topicId: activeRecallTopic.id,
      score: correct ? 1 : 0,
      totalMarks: 1,
      percentage: correct ? 100 : 0,
      correctCount: correct ? 1 : 0,
      incorrectCount: correct ? 0 : 1,
      unattemptedCount: 0,
      timeTakenSeconds: 20,
      weakTopics: correct ? [] : [activeRecallTopic.name],
    });
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white border border-slate-200 rounded-2xl max-w-lg w-full p-6 shadow-xl">
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-[#EAF1FF] text-[#2055A5] flex items-center justify-center">
              <Zap className="w-4 h-4" />
            </div>
            <div>
              <h2 className="font-display text-base font-bold text-[#202938]">
                Quick Recall — Test What You Remember
              </h2>
              <p className="text-xs text-[#687386]">
                {activeRecallTopic.subjectName} · {activeRecallTopic.name}
              </p>
            </div>
          </div>
          <button
            onClick={dismissQuickRecall}
            className="p-1.5 rounded-lg text-[#687386] hover:bg-slate-100 cursor-pointer"
            aria-label="Close Quick Recall"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="mt-5">
          {loading ? (
            <div className="py-10 flex flex-col items-center justify-center gap-2 text-sm text-[#687386]">
              <Loader2 className="w-6 h-6 animate-spin text-[#2055A5]" />
              <span>Preparing a recall question from {activeRecallTopic.name}...</span>
            </div>
          ) : question ? (
            <>
              <p className="text-sm sm:text-base font-semibold text-[#202938] leading-snug">
                {question.question}
              </p>

              <div className="mt-4 space-y-2.5">
                {question.options.map((opt, idx) => {
                  const letter = String.fromCharCode(65 + idx);
                  const isPicked = selectedIdx === idx;
                  const isAnswer = idx === question.correctIndex;
                  let style = 'border-slate-200 bg-white hover:bg-slate-50';
                  if (submitted) {
                    if (isAnswer) style = 'border-[#22C55E] bg-[#ECFDF5] text-[#14532D]';
                    else if (isPicked) style = 'border-[#EF4444] bg-[#FEF2F2] text-[#7F1D1D]';
                  } else if (isPicked) {
                    style = 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]';
                  }

                  return (
                    <button
                      key={idx}
                      disabled={submitted}
                      onClick={() => setSelectedIdx(idx)}
                      className={`w-full text-left px-4 py-3 rounded-xl border text-sm font-medium flex items-center justify-between gap-3 transition-colors cursor-pointer ${style}`}
                    >
                      <span>
                        <strong className="mr-2">{letter}.</strong>
                        {opt}
                      </span>
                      {submitted && isAnswer && <CheckCircle2 className="w-4 h-4 text-[#16A34A] shrink-0" />}
                      {submitted && isPicked && !isAnswer && <XCircle className="w-4 h-4 text-[#DC2626] shrink-0" />}
                    </button>
                  );
                })}
              </div>

              {submitted && (
                <StatusNotice
                  tone={isCorrect ? 'success' : 'warning'}
                  title={isCorrect ? 'Remembered accurately — mastery reinforced' : 'Knowledge gap detected — revision scheduled'}
                  className="mt-4"
                >
                  <p>{question.explanation}</p>
                  {!isCorrect && (
                    <p className="mt-1.5 text-xs font-medium">
                      Your SM-2 spaced repetition interval was reset to 1 day and {activeRecallTopic.name} was prioritized in your study order.
                    </p>
                  )}
                </StatusNotice>
              )}

              <div className="mt-5 flex items-center justify-between gap-3">
                {!submitted ? (
                  <>
                    <SecondaryButton onClick={dismissQuickRecall}>Skip for now</SecondaryButton>
                    <PrimaryButton onClick={handleCheck} disabled={selectedIdx === null}>
                      Check answer
                    </PrimaryButton>
                  </>
                ) : (
                  <>
                    <SecondaryButton
                      onClick={() => {
                        dismissQuickRecall();
                        navigate(`/study/topic/${activeRecallTopic.id}`);
                      }}
                    >
                      Revise topic <ArrowRight className="w-4 h-4" />
                    </SecondaryButton>
                    <PrimaryButton onClick={dismissQuickRecall}>Done</PrimaryButton>
                  </>
                )}
              </div>
            </>
          ) : null}
        </div>
      </div>
    </div>
  );
}
