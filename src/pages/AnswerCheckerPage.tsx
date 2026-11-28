import React, { useEffect, useState } from 'react';
import { doc, serverTimestamp, setDoc } from 'firebase/firestore';
import { FileCheck2, FileUp, Loader2, Trash2 } from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { apiFetch, db, handleFirestoreError, OperationType } from '../lib/firebase';
import { RubricCriterion } from '../types/examready';
import { Card, PrimaryButton, SecondaryButton, StatusNotice } from '../components/UI';

interface EvaluationResponse {
  extractedHandwriting: string;
  estimatedMarks: number;
  rubricSourceLabel: string;
  rubricBreakdown: RubricCriterion[];
  correctPoints: string[];
  missedPoints: string[];
  incorrectPoints: string[];
  examinerExpectations: string;
  improvementTips: string[];
  modelAnswer: string;
}

export function AnswerCheckerPage() {
  const { user, profile, subjects, topics, answerEvaluations, applyLearningSignal, isOnline } = useExamReady();

  const [subjectName, setSubjectName] = useState(subjects[0]?.name || 'Physics');
  const [chapterName, setChapterName] = useState('Current Electricity');
  const [questionText, setQuestionText] = useState("Explain Kirchhoff's rules with equations and conservation principles.");
  const [totalMarks, setTotalMarks] = useState(5);
  const [images, setImages] = useState<{ base64: string; mimeType: string; name: string }[]>([]);
  const [handwrittenText, setHandwrittenText] = useState('');
  const [ocrReady, setOcrReady] = useState(false);

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [result, setResult] = useState<EvaluationResponse | null>(null);

  useEffect(() => {
    if (subjects.length > 0 && !subjects.some((s) => s.name === subjectName)) {
      setSubjectName(subjects[0].name);
    }
  }, [subjects]);

  const subjectTopics = topics.filter((t) => t.subjectName === subjectName);

  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []).slice(0, 4);
    if (files.length === 0) return;
    setErrorMsg('');

    const loaded: { base64: string; mimeType: string; name: string }[] = [];
    for (const file of files) {
      if (file.size > 6 * 1024 * 1024) {
        setErrorMsg(`${file.name} exceeds 6 MB limit.`);
        return;
      }
      const dataUrl = await new Promise<string>((resolve) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result || ''));
        reader.readAsDataURL(file);
      });
      loaded.push({ base64: dataUrl, mimeType: file.type || 'image/jpeg', name: file.name });
    }
    setImages(loaded);

    setLoading(true);
    try {
      const ocr = await apiFetch<{
        isReadable: boolean;
        extractedHandwriting: string;
        clarityNote: string;
      }>('/api/ai/evaluate-answer', {
        images: loaded,
        subjectName,
        questionText,
        totalMarks,
        mode: 'ocr-only',
      });
      setHandwrittenText(ocr.extractedHandwriting || '');
      setOcrReady(true);
      if (!ocr.isReadable) {
        setErrorMsg(ocr.clarityNote || 'Some handwriting was hard to read. Review and edit the transcription below before grading.');
      }
    } catch (err: any) {
      setErrorMsg(err?.message || 'Could not extract handwriting.');
    } finally {
      setLoading(false);
    }
  };

  const handleEvaluate = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    if (!questionText.trim()) return setErrorMsg('Please enter the exam question.');
    if (images.length === 0 && !handwrittenText.trim()) {
      return setErrorMsg('Upload handwritten answer image(s) or enter your written answer.');
    }

    setLoading(true);
    setResult(null);
    try {
      const data = await apiFetch<EvaluationResponse>('/api/ai/evaluate-answer', {
        images,
        handwrittenTextOverride: handwrittenText,
        examType: profile?.examCategory || 'Board Exam',
        board: profile?.board || 'Punjab (BISE Lahore)',
        subjectName,
        chapterName,
        questionText,
        totalMarks,
      });
      setResult(data);

      if (user) {
        const id = `eval_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
        try {
          await setDoc(doc(db, `users/${user.uid}/answerEvaluations`, id), {
            id,
            ownerId: user.uid,
            examType: profile?.examCategory || 'Board Exam',
            board: profile?.board || 'Punjab (BISE Lahore)',
            subjectName,
            chapterName,
            questionText,
            extractedHandwriting: data.extractedHandwriting || handwrittenText,
            totalMarks,
            estimatedMarks: data.estimatedMarks,
            rubricBreakdown: data.rubricBreakdown,
            correctPoints: data.correctPoints,
            missedPoints: data.missedPoints,
            incorrectPoints: data.incorrectPoints,
            examinerExpectations: data.examinerExpectations,
            improvementTips: data.improvementTips,
            modelAnswer: data.modelAnswer,
            createdAt: serverTimestamp(),
          });

          const matchingTopic = topics.find(
            (t) => t.name.toLowerCase() === chapterName.toLowerCase() && t.subjectName === subjectName
          );
          if (matchingTopic) {
            const pct = Math.round((data.estimatedMarks / Math.max(totalMarks, 1)) * 100);
            await applyLearningSignal(matchingTopic.id, { writtenScorePct: pct });
          }
        } catch (err) {
          handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/answerEvaluations/${id}`);
        }
      }
    } catch (err: any) {
      setErrorMsg(err?.message || 'Evaluation failed.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="font-display text-2xl font-bold text-[#202938]">AI Handwritten Answer Checker</h2>
        <p className="text-sm text-[#687386] mt-0.5">
          Upload photos of your handwritten board-exam answer, verify the extracted handwriting, and receive a rubric-based marks breakdown.
        </p>
      </div>

      <div className="grid lg:grid-cols-12 gap-6">
        <Card className="lg:col-span-5">
          <form onSubmit={handleEvaluate} className="space-y-4">
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#202938] mb-1">Subject</label>
                <select
                  value={subjectName}
                  onChange={(e) => setSubjectName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  {(subjects.length ? subjects.map((s) => s.name) : ['Physics', 'Chemistry', 'Mathematics']).map((n) => (
                    <option key={n} value={n}>{n}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#202938] mb-1">Chapter</label>
                <select
                  value={chapterName}
                  onChange={(e) => setChapterName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  {subjectTopics.map((t) => (
                    <option key={t.id} value={t.name}>{t.name}</option>
                  ))}
                  <option value="General">General</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div className="col-span-2">
                <label className="block text-xs font-semibold text-[#202938] mb-1">Question</label>
                <input
                  type="text"
                  value={questionText}
                  onChange={(e) => setQuestionText(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#202938] mb-1">Total marks</label>
                <input
                  type="number"
                  min={1}
                  max={50}
                  value={totalMarks}
                  onChange={(e) => setTotalMarks(Number(e.target.value) || 5)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
                />
              </div>
            </div>

            <div>
              <label className="flex items-center justify-center gap-2 px-4 py-3.5 rounded-xl border border-dashed border-slate-300 text-sm font-medium text-[#475569] hover:border-[#2055A5] cursor-pointer">
                <FileUp className="w-4 h-4 text-[#2055A5]" />
                <span>Upload handwritten answer page(s) (max 4 images)</span>
                <input type="file" accept="image/*" multiple onChange={handleImageUpload} className="hidden" />
              </label>
              {images.length > 0 && (
                <div className="mt-2 flex flex-wrap gap-2">
                  {images.map((im, i) => (
                    <span key={i} className="inline-flex items-center gap-1.5 text-xs bg-[#EAF1FF] text-[#2055A5] px-2.5 py-1 rounded-lg">
                      {im.name}
                      <button
                        type="button"
                        onClick={() => setImages((prev) => prev.filter((_, idx) => idx !== i))}
                        className="cursor-pointer"
                      >
                        <Trash2 className="w-3 h-3" />
                      </button>
                    </span>
                  ))}
                </div>
              )}
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#202938] mb-1">
                {ocrReady ? 'Recognised handwriting (correct any OCR mistakes before evaluating)' : 'Written answer text (or upload image above)'}
              </label>
              <textarea
                rows={5}
                value={handwrittenText}
                onChange={(e) => setHandwrittenText(e.target.value)}
                placeholder="Write or paste your answer here, or upload photos of your handwritten notebook..."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
              />
            </div>

            {errorMsg && <StatusNotice tone="error">{errorMsg}</StatusNotice>}

            <PrimaryButton type="submit" disabled={loading || !isOnline} className="w-full">
              {loading ? (
                <>
                  <Loader2 className="w-4 h-4 animate-spin" /> Evaluating answer...
                </>
              ) : (
                <>
                  <FileCheck2 className="w-4 h-4" /> Evaluate my answer
                </>
              )}
            </PrimaryButton>
          </form>
        </Card>

        {/* Evaluation Results */}
        <div className="lg:col-span-7 space-y-4">
          {result ? (
            <Card className="space-y-5">
              <div className="flex flex-wrap items-center justify-between gap-4 pb-4 border-b border-slate-200">
                <div>
                  <p className="text-xs font-semibold text-[#687386]">{result.rubricSourceLabel}</p>
                  <h3 className="font-display text-lg font-bold text-[#202938] mt-0.5">Your Answer Evaluation</h3>
                </div>
                <div className="text-right">
                  <p className="font-mono text-3xl font-bold text-[#2055A5] tabular-nums">
                    {result.estimatedMarks} / {totalMarks}
                  </p>
                  <p className="text-xs text-[#687386]">Estimated marks</p>
                </div>
              </div>

              <StatusNotice tone="warning">
                These are estimated practice marks, not official examination results.
              </StatusNotice>

              {/* Rubric Table */}
              <div>
                <h4 className="font-display text-sm font-bold text-[#202938] mb-2">Marks Breakdown</h4>
                <div className="border border-slate-200 rounded-xl overflow-hidden">
                  <table className="w-full text-sm">
                    <thead className="bg-[#F5F7FB] text-xs text-[#687386]">
                      <tr>
                        <th className="text-left px-3 py-2 font-semibold">Criterion</th>
                        <th className="text-right px-3 py-2 font-semibold">Marks</th>
                      </tr>
                    </thead>
                    <tbody>
                      {result.rubricBreakdown.map((row, idx) => (
                        <tr key={idx} className="border-t border-slate-100">
                          <td className="px-3 py-2.5">
                            <p className="font-medium text-[#202938]">{row.criterion}</p>
                            <p className="text-xs text-[#687386]">{row.comment}</p>
                          </td>
                          <td className="px-3 py-2.5 text-right font-mono font-semibold tabular-nums whitespace-nowrap">
                            {row.awardedMarks} / {row.maxMarks}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>

              <div className="grid sm:grid-cols-2 gap-4">
                <StatusNotice tone="success" title="What you did correctly">
                  <ul className="list-disc pl-4 space-y-1 text-xs">
                    {result.correctPoints.map((p, i) => <li key={i}>{p}</li>)}
                  </ul>
                </StatusNotice>
                <StatusNotice tone="error" title="What you missed">
                  <ul className="list-disc pl-4 space-y-1 text-xs">
                    {result.missedPoints.length ? result.missedPoints.map((p, i) => <li key={i}>{p}</li>) : <li>Nothing critical missed.</li>}
                  </ul>
                </StatusNotice>
              </div>

              {result.incorrectPoints?.length > 0 && (
                <StatusNotice tone="warning" title="Corrections needed">
                  <ul className="list-disc pl-4 space-y-1 text-xs">
                    {result.incorrectPoints.map((p, i) => <li key={i}>{p}</li>)}
                  </ul>
                </StatusNotice>
              )}

              <div>
                <h4 className="font-display text-sm font-bold text-[#202938] mb-1">What the examiner expects</h4>
                <p className="text-sm text-[#475569]">{result.examinerExpectations}</p>
              </div>

              <div>
                <h4 className="font-display text-sm font-bold text-[#202938] mb-1">How to improve presentation &amp; score</h4>
                <ul className="list-disc pl-5 space-y-1 text-sm text-[#475569]">
                  {result.improvementTips.map((t, i) => <li key={i}>{t}</li>)}
                </ul>
              </div>

              <StatusNotice tone="info" title="Suggested Model Answer">
                <p className="whitespace-pre-line">{result.modelAnswer}</p>
              </StatusNotice>
            </Card>
          ) : (
            <Card>
              <h3 className="font-display text-base font-bold text-[#202938] mb-3">Previous Evaluations</h3>
              {answerEvaluations.length === 0 ? (
                <p className="text-sm text-[#687386]">
                  No written evaluations yet. Submit a handwritten or typed answer to track how your presentation and marks improve over time.
                </p>
              ) : (
                <div className="space-y-3">
                  {answerEvaluations.slice(0, 6).map((ev) => (
                    <div key={ev.id} className="p-3.5 rounded-xl border border-slate-200 flex items-center justify-between gap-4">
                      <div>
                        <p className="text-xs font-semibold text-[#2055A5]">{ev.subjectName} · {ev.chapterName}</p>
                        <p className="text-sm font-semibold text-[#202938] mt-0.5 line-clamp-1">{ev.questionText}</p>
                      </div>
                      <span className="font-mono text-sm font-bold text-[#2055A5] tabular-nums shrink-0">
                        {ev.estimatedMarks}/{ev.totalMarks}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          )}
        </div>
      </div>
    </div>
  );
}
