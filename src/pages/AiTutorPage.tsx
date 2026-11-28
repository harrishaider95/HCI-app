import React, { useEffect, useState } from 'react';
import { doc, serverTimestamp, setDoc } from 'firebase/firestore';
import {
  AlertCircle,
  Camera,
  CheckCircle2,
  FileUp,
  History,
  Loader2,
  Sparkles,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { apiFetch, db, handleFirestoreError, OperationType } from '../lib/firebase';
import {
  Card,
  PrimaryButton,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

interface SolvedResponse {
  isReadable: boolean;
  clarityNote?: string;
  extractedQuestion: string;
  detectedTopic?: string;
  conceptRequired: string;
  steps: string[];
  finalAnswer: string;
  commonMistakes: string[];
  similarQuestion?: {
    question: string;
    options: string[];
    correctIndex: number;
    explanation: string;
  };
}

export function AiTutorPage() {
  const { user, subjects, topics, aiTutorSessions, isOnline } = useExamReady();

  const [subjectName, setSubjectName] = useState(subjects[0]?.name || 'Physics');
  const [chapterName, setChapterName] = useState('');
  const [questionType, setQuestionType] = useState('Numerical');
  const [questionText, setQuestionText] = useState('');
  const [uploadedFile, setUploadedFile] = useState<{ base64: string; mimeType: string; name: string } | null>(null);
  const [ocrStepDone, setOcrStepDone] = useState(false);
  const [clarityWarning, setClarityWarning] = useState('');

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [solution, setSolution] = useState<SolvedResponse | null>(null);
  const [testChoice, setTestChoice] = useState<number | null>(null);
  const [testChecked, setTestChecked] = useState(false);

  useEffect(() => {
    if (subjects.length > 0 && !subjects.some((s) => s.name === subjectName)) {
      setSubjectName(subjects[0].name);
    }
  }, [subjects]);

  const subjectTopics = topics.filter((t) => t.subjectName === subjectName);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 9 * 1024 * 1024) {
      setErrorMsg('File exceeds 9 MB limit.');
      return;
    }
    setErrorMsg('');
    setClarityWarning('');
    setSolution(null);

    const reader = new FileReader();
    reader.onload = async () => {
      const base64 = String(reader.result || '');
      const mimeType = file.type || 'image/png';
      setUploadedFile({ base64, mimeType, name: file.name });

      // Step 1: OCR extraction so student can confirm before solving
      setLoading(true);
      try {
        const ocr = await apiFetch<{
          isReadable: boolean;
          extractedQuestion: string;
          clarityNote: string;
          detectedChapter?: string;
        }>('/api/ai/solve-question', {
          imageBase64: base64,
          mimeType,
          subjectName,
          chapterName,
          questionType,
          mode: 'ocr-only',
        });
        setOcrStepDone(true);
        setQuestionText(ocr.extractedQuestion || '');
        if (ocr.detectedChapter && !chapterName) setChapterName(ocr.detectedChapter);
        if (!ocr.isReadable) {
          setClarityWarning(ocr.clarityNote || 'Image was partially unclear. Please confirm or edit the extracted question text below.');
        }
      } catch (err: any) {
        setErrorMsg(err?.message || 'Could not read the uploaded image.');
      } finally {
        setLoading(false);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSolve = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    if (!questionText.trim() && !uploadedFile) {
      setErrorMsg('Please upload a question image/PDF or type your question.');
      return;
    }
    setLoading(true);
    setSolution(null);
    setTestChoice(null);
    setTestChecked(false);

    try {
      const res = await apiFetch<SolvedResponse>('/api/ai/solve-question', {
        imageBase64: uploadedFile?.base64,
        mimeType: uploadedFile?.mimeType,
        questionText,
        subjectName,
        chapterName,
        questionType,
      });

      if (!res.isReadable) {
        setClarityWarning(res.clarityNote || 'Question text was unclear. Please edit it above and try again.');
        return;
      }

      setSolution(res);
      if (user) {
        const id = `tutor_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
        try {
          await setDoc(doc(db, `users/${user.uid}/aiTutorSessions`, id), {
            id,
            ownerId: user.uid,
            subjectName,
            chapterName: chapterName || res.detectedTopic || 'General',
            questionType,
            extractedQuestion: res.extractedQuestion,
            conceptRequired: res.conceptRequired,
            steps: res.steps,
            finalAnswer: res.finalAnswer,
            commonMistakes: res.commonMistakes,
            similarQuestion: res.similarQuestion?.question || '',
            createdAt: serverTimestamp(),
          });
        } catch (err) {
          handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/aiTutorSessions/${id}`);
        }
      }
    } catch (err: any) {
      setErrorMsg(err?.message || 'Failed to solve question.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h2 className="font-display text-2xl font-bold text-[#202938]">AI Tutor — Upload or Ask a Question</h2>
        <p className="text-sm text-[#687386] mt-0.5">
          Upload a photo of a Physics numerical, Chemistry equation, or Math problem to get OCR confirmation and a step-by-step solution.
        </p>
      </div>

      <div className="grid lg:grid-cols-12 gap-6">
        <Card className="lg:col-span-6">
          <form onSubmit={handleSolve} className="space-y-4">
            <div className="grid sm:grid-cols-3 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#202938] mb-1">Subject</label>
                <select
                  value={subjectName}
                  onChange={(e) => setSubjectName(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  {(subjects.length ? subjects.map((s) => s.name) : ['Physics', 'Chemistry', 'Mathematics', 'Biology']).map((name) => (
                    <option key={name} value={name}>{name}</option>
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
                  <option value="">Auto-detect</option>
                  {subjectTopics.map((t) => (
                    <option key={t.id} value={t.name}>{t.name}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#202938] mb-1">Type</label>
                <select
                  value={questionType}
                  onChange={(e) => setQuestionType(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  <option value="Numerical">Numerical</option>
                  <option value="Conceptual">Conceptual / Short</option>
                  <option value="Derivation">Long / Derivation</option>
                  <option value="MCQ">MCQ</option>
                </select>
              </div>
            </div>

            <div className="grid sm:grid-cols-2 gap-3">
              <label className="flex items-center justify-center gap-2 px-3 py-3 rounded-xl border border-dashed border-slate-300 text-xs sm:text-sm font-medium text-[#475569] hover:border-[#2055A5] cursor-pointer">
                <Camera className="w-4 h-4 text-[#2055A5]" />
                <span>Take photo (Camera)</span>
                <input type="file" accept="image/*" capture="environment" onChange={handleFileChange} className="hidden" />
              </label>
              <label className="flex items-center justify-center gap-2 px-3 py-3 rounded-xl border border-dashed border-slate-300 text-xs sm:text-sm font-medium text-[#475569] hover:border-[#2055A5] cursor-pointer">
                <FileUp className="w-4 h-4 text-[#2055A5]" />
                <span>{uploadedFile ? uploadedFile.name : 'Upload image or PDF'}</span>
                <input type="file" accept="image/*,.pdf" onChange={handleFileChange} className="hidden" />
              </label>
            </div>

            {clarityWarning && (
              <StatusNotice tone="warning" title="Please confirm extracted question">
                {clarityWarning}
              </StatusNotice>
            )}

            <div>
              <label className="block text-xs font-semibold text-[#202938] mb-1">
                {ocrStepDone ? 'Extracted question (confirm or fix OCR text)' : 'Question text'}
              </label>
              <textarea
                rows={4}
                value={questionText}
                onChange={(e) => setQuestionText(e.target.value)}
                placeholder="Example: A 6 Ω, 3 Ω and 2 Ω resistor are connected in parallel across a 12 V battery. Find the total resistance and current."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
              />
            </div>

            {errorMsg && <StatusNotice tone="error">{errorMsg}</StatusNotice>}

            <div className="flex flex-wrap gap-2">
              <PrimaryButton type="submit" disabled={loading || !isOnline}>
                {loading ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" /> Solving...
                  </>
                ) : (
                  <>
                    <Sparkles className="w-4 h-4" /> Solve step by step
                  </>
                )}
              </PrimaryButton>
              {uploadedFile && (
                <SecondaryButton
                  onClick={() => {
                    setUploadedFile(null);
                    setOcrStepDone(false);
                    setClarityWarning('');
                  }}
                >
                  Clear file
                </SecondaryButton>
              )}
            </div>
          </form>
        </Card>

        {/* Solution Display */}
        <div className="lg:col-span-6 space-y-4">
          {solution ? (
            <Card className="space-y-4">
              <div>
                <p className="text-xs font-semibold text-[#2055A5]">Question Identified</p>
                <p className="text-sm font-semibold text-[#202938] mt-1">{solution.extractedQuestion}</p>
              </div>

              <StatusNotice tone="info" title="Concept Required">
                {solution.conceptRequired}
              </StatusNotice>

              <div>
                <p className="text-sm font-bold text-[#202938] mb-2">Step-by-Step Solution</p>
                <ol className="space-y-2 text-sm text-[#202938]">
                  {solution.steps.map((st, idx) => (
                    <li key={idx} className="p-3 rounded-xl bg-[#F5F7FB] border border-slate-200">
                      <span className="font-semibold text-[#2055A5] mr-1.5">Step {idx + 1}:</span>
                      {st}
                    </li>
                  ))}
                </ol>
              </div>

              <StatusNotice tone="success" title="Final Answer">
                <p className="font-mono font-bold text-base">{solution.finalAnswer}</p>
              </StatusNotice>

              {solution.commonMistakes?.length > 0 && (
                <div>
                  <p className="text-sm font-bold text-[#202938] mb-1.5">Common Mistakes</p>
                  <ul className="list-disc pl-5 space-y-1 text-xs text-[#475569]">
                    {solution.commonMistakes.map((m, i) => (
                      <li key={i}>{m}</li>
                    ))}
                  </ul>
                </div>
              )}

              {solution.similarQuestion && (
                <div className="pt-3 border-t border-slate-200 space-y-2.5">
                  <p className="text-sm font-bold text-[#202938]">Test Yourself (Similar Question)</p>
                  <p className="text-sm text-[#202938]">{solution.similarQuestion.question}</p>
                  <div className="space-y-1.5">
                    {solution.similarQuestion.options.map((opt, idx) => (
                      <button
                        key={idx}
                        disabled={testChecked}
                        onClick={() => setTestChoice(idx)}
                        className={`w-full text-left px-3 py-2 rounded-xl border text-xs font-medium cursor-pointer ${
                          testChecked
                            ? idx === solution.similarQuestion?.correctIndex
                              ? 'border-[#22C55E] bg-[#ECFDF5]'
                              : testChoice === idx
                              ? 'border-[#EF4444] bg-[#FEF2F2]'
                              : 'border-slate-200'
                            : testChoice === idx
                            ? 'border-[#2055A5] bg-[#EAF1FF]'
                            : 'border-slate-200'
                        }`}
                      >
                        {String.fromCharCode(65 + idx)}. {opt}
                      </button>
                    ))}
                  </div>
                  {!testChecked ? (
                    <SecondaryButton onClick={() => setTestChecked(true)} disabled={testChoice === null}>
                      Check understanding
                    </SecondaryButton>
                  ) : (
                    <p className="text-xs text-[#475569]">{solution.similarQuestion.explanation}</p>
                  )}
                </div>
              )}
            </Card>
          ) : (
            <Card>
              <div className="flex items-center gap-2 mb-3">
                <History className="w-4 h-4 text-[#2055A5]" />
                <h3 className="font-display text-base font-bold text-[#202938]">Recent AI Tutor solutions</h3>
              </div>
              {aiTutorSessions.length === 0 ? (
                <p className="text-sm text-[#687386]">
                  Upload or type a question on the left to see its step-by-step solution here.
                </p>
              ) : (
                <div className="space-y-3">
                  {aiTutorSessions.slice(0, 5).map((item) => (
                    <div key={item.id} className="p-3 rounded-xl border border-slate-200 bg-[#F5F7FB]">
                      <p className="text-xs font-semibold text-[#2055A5]">
                        {item.subjectName} · {item.chapterName}
                      </p>
                      <p className="text-sm font-medium text-[#202938] mt-1 line-clamp-2">{item.extractedQuestion}</p>
                      <p className="text-xs text-[#15803D] font-mono mt-1">Answer: {item.finalAnswer}</p>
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
