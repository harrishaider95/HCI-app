import React, { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { doc, serverTimestamp, setDoc } from 'firebase/firestore';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  CheckSquare,
  FileUp,
  Loader2,
  Printer,
  RotateCw,
  Search,
  Sparkles,
  Square,
} from 'lucide-react';
import { useExamReady } from '../context/ExamReadyContext';
import { SAMPLE_QUESTION_BANK } from '../data/examTemplates';
import { apiFetch, db, handleFirestoreError, OperationType } from '../lib/firebase';
import { ExtractedPaperQuestion, PastPaperRecord } from '../types/examready';
import {
  Card,
  EmptyState,
  PrimaryButton,
  PriorityBadge,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

type PracticeView = 'hub' | 'past_papers' | 'paper_detail' | 'predicted' | 'guess_paper' | 'build' | 'revision';

export function PracticePage({ initialView = 'hub' }: { initialView?: PracticeView }) {
  const { user, profile, subjects, topics, pastPapers, quizAttempts, isOnline } = useExamReady();
  const navigate = useNavigate();

  const [view, setView] = useState<PracticeView>(initialView);
  const [selectedSubject, setSelectedSubject] = useState(subjects[0]?.name || 'Physics');
  const [paperSearch, setPaperSearch] = useState('');
  const [activePaper, setActivePaper] = useState<PastPaperRecord | null>(null);
  const [paperSection, setPaperSection] = useState<'MCQ' | 'Short' | 'Long'>('MCQ');
  const [revealedAnswers, setRevealedAnswers] = useState<Record<number, boolean>>({});

  // Past Paper Upload & AI Extraction
  const [showUploadPaper, setShowUploadPaper] = useState(false);
  const [upYear, setUpYear] = useState(2025);
  const [upBoard, setUpBoard] = useState(profile?.board || 'Punjab (BISE Lahore)');
  const [upSubject, setUpSubject] = useState(subjects[0]?.name || 'Physics');
  const [upText, setUpText] = useState('');
  const [upFile, setUpFile] = useState<{ base64: string; mimeType: string; name: string } | null>(null);
  const [analyzing, setAnalyzing] = useState(false);
  const [analyzeErr, setAnalyzeErr] = useState('');
  const [extractedQuestions, setExtractedQuestions] = useState<ExtractedPaperQuestion[]>([]);

  // Build My Own Paper
  const [buildSubject, setBuildSubject] = useState(subjects[0]?.name || 'Physics');
  const [buildCover, setBuildCover] = useState<'whole' | 'chosen' | 'predicted'>('chosen');
  const [buildChosenIds, setBuildChosenIds] = useState<string[]>(() =>
    topics.slice(0, 3).map((t) => t.id)
  );
  const [buildType, setBuildType] = useState<'full' | 'mcq' | 'short' | 'long'>('mcq');
  const [buildMinutes, setBuildMinutes] = useState(60);
  const [buildCount, setBuildCount] = useState(10);

  // Predicted topic detail modal
  const [evidenceTopicName, setEvidenceTopicName] = useState<string | null>(null);

  const subjectList = subjects.length ? subjects.map((s) => s.name) : ['Physics', 'Chemistry', 'Mathematics'];

  // Aggregate real topic frequency from all stored/analysed past papers
  const topicFrequencyData = useMemo(() => {
    const relevantPapers = pastPapers.filter((p) => p.subjectName === selectedSubject);
    const freqMap = new Map<string, { name: string; appearances: number; totalMarks: number; years: number[] }>();

    for (const p of relevantPapers) {
      const counts = p.topicCounts || {};
      for (const [topicName, marks] of Object.entries(counts)) {
        const cur = freqMap.get(topicName) || { name: topicName, appearances: 0, totalMarks: 0, years: [] };
        cur.appearances += 1;
        cur.totalMarks += Number(marks) || 0;
        if (!cur.years.includes(p.year)) cur.years.push(p.year);
        freqMap.set(topicName, cur);
      }
    }

    const totalPapers = Math.max(relevantPapers.length, 1);
    return Array.from(freqMap.values())
      .map((item) => ({
        ...item,
        avgMarks: Math.round(item.totalMarks / Math.max(item.appearances, 1)),
        totalPapers,
        importance:
          item.appearances >= Math.ceil(totalPapers * 0.7)
            ? ('High' as const)
            : item.appearances >= Math.ceil(totalPapers * 0.4)
            ? ('Medium' as const)
            : ('Lower' as const),
      }))
      .sort((a, b) => b.appearances - a.appearances || b.avgMarks - a.avgMarks);
  }, [pastPapers, selectedSubject]);

  const filteredPapers = useMemo(() => {
    return pastPapers
      .filter((p) => p.subjectName === selectedSubject)
      .filter(
        (p) =>
          !paperSearch.trim() ||
          p.title.toLowerCase().includes(paperSearch.toLowerCase()) ||
          String(p.year).includes(paperSearch)
      )
      .sort((a, b) => b.year - a.year);
  }, [pastPapers, selectedSubject, paperSearch]);

  const nowIso = new Date().toISOString();
  const dueRevisionTopics = topics.filter(
    (t) => t.status === 'Needs Revision' || (t.nextRevisionAt && t.nextRevisionAt <= nowIso) || t.masteryScore < 60
  );
  const masteredTopics = topics.filter((t) => t.status === 'Mastered' || t.masteryScore >= 85);

  const handlePaperFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 9 * 1024 * 1024) {
      setAnalyzeErr('File exceeds 9 MB limit.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      setUpFile({ base64: String(reader.result || ''), mimeType: file.type || 'application/pdf', name: file.name });
      setAnalyzeErr('');
    };
    reader.readAsDataURL(file);
  };

  const handleAnalyzePaper = async () => {
    setAnalyzeErr('');
    setAnalyzing(true);
    try {
      const res = await apiFetch<{ questions: ExtractedPaperQuestion[] }>('/api/ai/analyze-paper', {
        text: upText,
        fileBase64: upFile?.base64,
        mimeType: upFile?.mimeType,
        board: upBoard,
        examType: profile?.classLevel || 'Part 2',
        subjectName: upSubject,
        year: upYear,
        paperType: 'Annual',
      });
      setExtractedQuestions(res.questions || []);
    } catch (err: any) {
      setAnalyzeErr(err?.message || 'Failed to extract past paper.');
    } finally {
      setAnalyzing(false);
    }
  };

  const handleSaveExtractedPaper = async () => {
    if (!user || extractedQuestions.length === 0) return;
    const id = `paper_${upYear}_${Date.now()}`;
    const topicCounts: Record<string, number> = {};
    let totalMarks = 0;
    for (const q of extractedQuestions) {
      const ch = q.chapterOrTopic || 'General';
      topicCounts[ch] = (topicCounts[ch] || 0) + (q.marks || 1);
      totalMarks += q.marks || 1;
    }
    try {
      await setDoc(doc(db, `users/${user.uid}/pastPapers`, id), {
        id,
        ownerId: user.uid,
        board: upBoard,
        examType: profile?.classLevel || 'Part 2',
        subjectName: upSubject,
        year: upYear,
        paperType: 'Annual',
        title: `${upSubject} ${upYear} (Uploaded)`,
        totalMarks: totalMarks || 50,
        questionsCount: extractedQuestions.length,
        extractedQuestions,
        topicCounts,
        status: 'Analysed',
        createdAt: serverTimestamp(),
      });
      setExtractedQuestions([]);
      setShowUploadPaper(false);
      setUpText('');
      setUpFile(null);
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/pastPapers/${id}`);
    }
  };

  const startCustomPaper = () => {
    const params = new URLSearchParams({
      subject: buildSubject,
      mode: buildType === 'full' ? 'mock_test' : 'custom_test',
      count: String(buildCount),
      minutes: String(buildMinutes),
    });
    if (buildCover === 'chosen' && buildChosenIds.length > 0) {
      params.set('topicIds', buildChosenIds.join(','));
    }
    navigate(`/practice/quiz?${params.toString()}`);
  };

  return (
    <div className="space-y-6">
      {/* Sub-navigation when inside Practice */}
      {view !== 'hub' && (
        <button
          onClick={() => setView('hub')}
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#475569] hover:text-[#202938] cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" /> Practice hub
        </button>
      )}

      {/* VIEW: PRACTICE HUB (PDF Screen 20) */}
      {view === 'hub' && (
        <div className="space-y-5">
          <div>
            <h2 className="font-display text-2xl font-bold text-[#202938]">Practice &amp; Past Papers</h2>
            <p className="text-sm text-[#687386] mt-0.5">Choose how you want to practise today.</p>
          </div>

          <Card highlight>
            <span className="text-xs font-semibold text-[#2055A5]">Recommended</span>
            <h3 className="font-display text-xl font-bold text-[#202938] mt-1">Past papers &amp; AI extractor</h3>
            <p className="text-sm text-[#687386] mt-1">
              Board papers (2019–2024 sample dataset) with answers, marking schemes, or upload your own paper PDF/image for AI topic extraction.
            </p>
            <div className="mt-4">
              <PrimaryButton onClick={() => setView('past_papers')}>Open past papers</PrimaryButton>
            </div>
          </Card>

          <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {[
              {
                title: 'Guess paper 2027',
                desc: 'Built from historical topic frequencies with clear Past-paper vs AI-drafted labels.',
                action: () => setView('guess_paper'),
              },
              {
                title: 'Predicted topics & evidence',
                desc: 'Historical topic frequency charts and year-by-year evidence.',
                action: () => setView('predicted'),
              },
              {
                title: 'Build my own paper',
                desc: 'Choose subject, chapters, question type, and exam timer.',
                action: () => setView('build'),
              },
              {
                title: 'Chapter quizzes (AI + Bank)',
                desc: '10-question targeted quizzes with explanations and common mistakes.',
                action: () => navigate(`/practice/quiz?subject=${encodeURIComponent(selectedSubject)}&mode=chapter_quiz`),
              },
              {
                title: 'Full-length mock exam',
                desc: 'Timed exam simulation with question grid, flags, and auto-submit.',
                action: () => navigate(`/practice/quiz?subject=${encodeURIComponent(selectedSubject)}&mode=mock_test&minutes=180`),
              },
              {
                title: `Spaced-repetition revision (${dueRevisionTopics.length} due)`,
                desc: 'SM-2 queue of overdue or weak chapters needing active recall.',
                action: () => setView('revision'),
              },
            ].map((item) => (
              <button
                key={item.title}
                onClick={item.action}
                className="bg-white border border-slate-200 rounded-2xl p-5 text-left hover:border-[#2055A5] transition-colors cursor-pointer flex flex-col justify-between gap-3"
              >
                <div>
                  <h4 className="font-display text-base font-bold text-[#202938]">{item.title}</h4>
                  <p className="text-xs text-[#687386] mt-1 leading-relaxed">{item.desc}</p>
                </div>
                <span className="text-xs font-semibold text-[#2055A5] inline-flex items-center gap-1">
                  Open <ArrowRight className="w-3.5 h-3.5" />
                </span>
              </button>
            ))}
          </div>
        </div>
      )}

      {/* VIEW: PAST PAPERS LIBRARY & AI UPLOAD */}
      {view === 'past_papers' && (
        <div className="space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="font-display text-2xl font-bold text-[#202938]">Past papers</h2>
              <p className="text-xs text-[#687386] mt-0.5">
                {profile?.board || 'Punjab (BISE Lahore)'} · {profile?.classLevel || 'Part 2'} · Sample dataset + your uploads
              </p>
            </div>
            <PrimaryButton onClick={() => setShowUploadPaper(!showUploadPaper)}>
              <FileUp className="w-4 h-4" /> Upload &amp; analyse paper
            </PrimaryButton>
          </div>

          {showUploadPaper && (
            <Card className="space-y-4">
              <h3 className="font-display text-base font-bold text-[#202938]">Upload past paper for AI question extraction</h3>
              {analyzeErr && <StatusNotice tone="error">{analyzeErr}</StatusNotice>}
              <div className="grid sm:grid-cols-3 gap-3">
                <input
                  type="text"
                  value={upBoard}
                  onChange={(e) => setUpBoard(e.target.value)}
                  placeholder="Board / University"
                  className="px-3 py-2 rounded-xl border border-slate-300 text-sm"
                />
                <select
                  value={upSubject}
                  onChange={(e) => setUpSubject(e.target.value)}
                  className="px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
                >
                  {subjectList.map((s) => <option key={s} value={s}>{s}</option>)}
                </select>
                <input
                  type="number"
                  value={upYear}
                  onChange={(e) => setUpYear(Number(e.target.value) || 2025)}
                  className="px-3 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
                />
              </div>
              <label className="flex items-center justify-center gap-2 px-4 py-3 rounded-xl border border-dashed border-slate-300 text-sm text-[#475569] cursor-pointer">
                <FileUp className="w-4 h-4 text-[#2055A5]" />
                <span>{upFile ? upFile.name : 'Upload past paper PDF or image'}</span>
                <input type="file" accept=".pdf,image/*" onChange={handlePaperFile} className="hidden" />
              </label>
              <textarea
                rows={4}
                value={upText}
                onChange={(e) => setUpText(e.target.value)}
                placeholder="Or paste past paper questions here..."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm"
              />
              <PrimaryButton onClick={handleAnalyzePaper} disabled={analyzing || !isOnline}>
                {analyzing ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" /> Analysing paper...
                  </>
                ) : (
                  <>
                    <Sparkles className="w-4 h-4" /> Extract questions &amp; topic marks
                  </>
                )}
              </PrimaryButton>

              {extractedQuestions.length > 0 && (
                <div className="pt-4 border-t border-slate-200 space-y-3">
                  <p className="text-sm font-semibold text-[#202938]">
                    Review {extractedQuestions.length} extracted questions (edit topic/marks if needed):
                  </p>
                  {extractedQuestions.map((eq, idx) => (
                    <div key={idx} className="p-3 rounded-xl bg-[#F5F7FB] border border-slate-200 grid sm:grid-cols-12 gap-2 items-center">
                      <span className="sm:col-span-2 text-xs font-semibold text-[#2055A5]">{eq.type}</span>
                      <input
                        type="text"
                        value={eq.questionText}
                        onChange={(e) =>
                          setExtractedQuestions((prev) =>
                            prev.map((q, i) => (i === idx ? { ...q, questionText: e.target.value } : q))
                          )
                        }
                        className="sm:col-span-5 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs"
                      />
                      <input
                        type="text"
                        value={eq.chapterOrTopic}
                        onChange={(e) =>
                          setExtractedQuestions((prev) =>
                            prev.map((q, i) => (i === idx ? { ...q, chapterOrTopic: e.target.value } : q))
                          )
                        }
                        className="sm:col-span-3 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs"
                      />
                      <input
                        type="number"
                        value={eq.marks}
                        onChange={(e) =>
                          setExtractedQuestions((prev) =>
                            prev.map((q, i) => (i === idx ? { ...q, marks: Number(e.target.value) || 1 } : q))
                          )
                        }
                        className="sm:col-span-2 px-2 py-1.5 rounded-lg border border-slate-300 bg-white text-xs tabular-nums"
                      />
                    </div>
                  ))}
                  <div className="flex justify-end gap-2">
                    <SecondaryButton onClick={() => setExtractedQuestions([])}>Discard</SecondaryButton>
                    <PrimaryButton onClick={handleSaveExtractedPaper}>Save &amp; update topic frequencies</PrimaryButton>
                  </div>
                </div>
              )}
            </Card>
          )}

          <div className="flex flex-wrap items-center gap-3">
            <div className="relative flex-1 min-w-[220px]">
              <Search className="w-4 h-4 text-[#687386] absolute left-3.5 top-3" />
              <input
                type="text"
                value={paperSearch}
                onChange={(e) => setPaperSearch(e.target.value)}
                placeholder="Search year or title..."
                className="w-full pl-9 pr-3.5 py-2.5 rounded-xl border border-slate-300 bg-white text-sm"
              />
            </div>
            <div className="flex gap-2">
              {subjectList.map((s) => (
                <button
                  key={s}
                  onClick={() => setSelectedSubject(s)}
                  className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
                    selectedSubject === s ? 'bg-[#EAF1FF] text-[#2055A5]' : 'bg-white border border-slate-200 text-[#475569]'
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>
          </div>

          {filteredPapers.length === 0 ? (
            <EmptyState
              title={`No ${selectedSubject} past papers stored yet`}
              description="Upload a past paper PDF or image above to extract questions and build topic frequency statistics."
            />
          ) : (
            <div className="space-y-3">
              {filteredPapers.map((p) => (
                <button
                  key={p.id}
                  onClick={() => {
                    setActivePaper(p);
                    setRevealedAnswers({});
                    setView('paper_detail');
                  }}
                  className="w-full text-left bg-white border border-slate-200 rounded-2xl p-4 hover:border-[#2055A5] transition-colors flex flex-wrap items-center justify-between gap-3 cursor-pointer"
                >
                  <div>
                    <p className="font-display text-base font-bold text-[#202938]">
                      {p.title} · {p.paperType || 'Annual'}
                    </p>
                    <p className="text-xs text-[#687386] mt-0.5 tabular-nums">
                      {p.questionsCount || p.extractedQuestions?.length || 0} questions · {p.totalMarks} marks · {p.board}
                    </p>
                  </div>
                  <PriorityBadge
                    tier={p.status?.includes('Attempted') ? 'Success' : p.status === 'In progress' ? 'Medium' : 'Lower'}
                    label={p.status || 'Analysed'}
                  />
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {/* VIEW: PAST PAPER DETAIL (PDF Screens 22-23) */}
      {view === 'paper_detail' && activePaper && (
        <div className="space-y-5">
          <Card highlight>
            <p className="text-xs font-semibold text-[#2055A5]">
              {activePaper.board} · {activePaper.paperType || 'Annual'} {activePaper.year}
            </p>
            <h2 className="font-display text-2xl font-bold text-[#202938] mt-1">{activePaper.title}</h2>
            <p className="text-sm text-[#687386] mt-1 tabular-nums">
              {activePaper.totalMarks} marks · {activePaper.extractedQuestions?.length || 0} extracted questions
            </p>
            <div className="mt-4 flex flex-wrap gap-3">
              <PrimaryButton
                onClick={() =>
                  navigate(`/practice/quiz?subject=${encodeURIComponent(activePaper.subjectName)}&mode=past_paper&minutes=180`)
                }
              >
                Attempt as timed paper
              </PrimaryButton>
              <SecondaryButton onClick={() => window.print()}>
                <Printer className="w-4 h-4" /> Print / Save PDF
              </SecondaryButton>
            </div>
          </Card>

          <div className="flex gap-2">
            {(['MCQ', 'Short', 'Long'] as const).map((sec) => (
              <button
                key={sec}
                onClick={() => setPaperSection(sec)}
                className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
                  paperSection === sec ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
                }`}
              >
                {sec} questions
              </button>
            ))}
          </div>

          <div className="space-y-3">
            {(activePaper.extractedQuestions || [])
              .filter((q) => q.type === paperSection || (paperSection === 'Long' && q.type === 'Numerical'))
              .map((q, idx) => (
                <Card key={idx}>
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-sm font-semibold text-[#202938]">
                      {idx + 1}. {q.questionText}
                    </p>
                    <span className="font-mono text-xs text-[#687386] tabular-nums shrink-0">{q.marks}m</span>
                  </div>
                  <p className="text-xs text-[#687386] mt-1">{q.chapterOrTopic}</p>
                  <button
                    onClick={() => setRevealedAnswers((prev) => ({ ...prev, [idx]: !prev[idx] }))}
                    className="mt-2 text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
                  >
                    {revealedAnswers[idx] ? 'Hide answer' : 'Show answer'}
                  </button>
                  {revealedAnswers[idx] && (
                    <div className="mt-2 bg-[#EAF1FF] rounded-xl p-3 text-xs text-[#1E3A6D]">
                      {q.modelAnswer}
                    </div>
                  )}
                </Card>
              ))}
          </div>
        </div>
      )}

      {/* VIEW: PREDICTED TOPICS & FREQUENCY CHARTS (PDF Screens 25-26, 31) */}
      {view === 'predicted' && (
        <div className="space-y-5">
          <StatusNotice tone="warning" title="Read this first">
            These rankings are historical estimates derived from your {pastPapers.filter((p) => p.subjectName === selectedSubject).length} analysed{' '}
            {selectedSubject} papers. They are not guarantees and not leaked questions. Always cover the full syllabus.
          </StatusNotice>

          <div className="flex gap-2">
            {subjectList.map((s) => (
              <button
                key={s}
                onClick={() => setSelectedSubject(s)}
                className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
                  selectedSubject === s ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
                }`}
              >
                {s}
              </button>
            ))}
          </div>

          {topicFrequencyData.length > 0 ? (
            <>
              <Card>
                <h3 className="font-display text-base font-bold text-[#202938] mb-3">
                  Topic Appearance Frequency ({selectedSubject})
                </h3>
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={topicFrequencyData} margin={{ top: 10, right: 16, left: -16, bottom: 10 }}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="name" tick={{ fontSize: 11 }} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Bar dataKey="appearances" name="Papers appeared" fill="#2055A5" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </Card>

              <div className="space-y-3">
                {topicFrequencyData.map((row) => (
                  <Card key={row.name}>
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <h4 className="font-display text-base font-bold text-[#202938]">{row.name}</h4>
                        <p className="text-xs text-[#687386] mt-0.5 tabular-nums">
                          Appeared in {row.appearances} of {row.totalPapers} analysed papers · ~{row.avgMarks} avg marks · Years: {row.years.sort().join(', ')}
                        </p>
                      </div>
                      <PriorityBadge
                        tier={row.importance}
                        label={`${row.importance} historical importance`}
                      />
                    </div>
                    <div className="mt-3 flex gap-3">
                      <button
                        onClick={() => setEvidenceTopicName(evidenceTopicName === row.name ? null : row.name)}
                        className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
                      >
                        {evidenceTopicName === row.name ? 'Hide year-by-year evidence' : 'How we calculate & evidence by year'}
                      </button>
                    </div>
                    {evidenceTopicName === row.name && (
                      <div className="mt-3 pt-3 border-t border-slate-100 text-xs text-[#475569] space-y-1.5">
                        {pastPapers
                          .filter((p) => p.subjectName === selectedSubject)
                          .sort((a, b) => b.year - a.year)
                          .map((p) => {
                            const m = p.topicCounts?.[row.name];
                            return (
                              <div key={p.id} className="flex justify-between">
                                <span className="font-mono">{p.year} ({p.board})</span>
                                <span className={m ? 'text-[#15803D] font-semibold' : 'text-[#687386]'}>
                                  {m ? `Asked: ${m} marks` : 'Not found in paper'}
                                </span>
                              </div>
                            );
                          })}
                      </div>
                    )}
                  </Card>
                ))}
              </div>
            </>
          ) : (
            <EmptyState
              title={`Insufficient historical papers for ${selectedSubject}`}
              description="Upload past papers in the Past Papers tab so ExamReady can compute verifiable topic frequencies."
              action={<PrimaryButton onClick={() => setView('past_papers')}>Upload past paper</PrimaryButton>}
            />
          )}
        </div>
      )}

      {/* VIEW: GUESS PAPER 2027 (PDF Screens 27-30) */}
      {view === 'guess_paper' && (
        <div className="space-y-5">
          <StatusNotice tone="warning" title="What this is">
            A practice paper assembled from the highest-frequency topics in your analysed papers. Questions are explicitly labelled as <strong>Past paper</strong> or <strong>AI-drafted</strong>. It is extra practice, not the real paper.
          </StatusNotice>

          <Card highlight>
            <p className="text-xs font-semibold text-[#2055A5]">Sample Practice Layout</p>
            <h3 className="font-display text-xl font-bold text-[#202938] mt-1">
              {selectedSubject} Guess Paper 2027 · {profile?.board || 'BISE Lahore'}
            </h3>
            <p className="text-sm text-[#687386] mt-1">50 marks · 3 hours · Built from 2019–2024 pattern</p>
            <div className="mt-4 flex flex-wrap gap-3">
              <PrimaryButton
                onClick={() =>
                  navigate(`/practice/quiz?subject=${encodeURIComponent(selectedSubject)}&mode=guess_paper&minutes=180`)
                }
              >
                Practise as timed paper
              </PrimaryButton>
            </div>
          </Card>

          <div className="space-y-3">
            {SAMPLE_QUESTION_BANK.filter((q) => q.subjectName === selectedSubject).map((q, idx) => (
              <Card key={q.id}>
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <p className="text-sm font-semibold text-[#202938]">
                    {idx + 1}. {q.questionText}
                  </p>
                  <div className="flex items-center gap-2">
                    <PriorityBadge
                      tier={q.sourceType === 'AI-drafted' ? 'AI' : 'Lower'}
                      label={q.sourceType}
                    />
                    {q.likelihood && <PriorityBadge tier={q.likelihood} label={`${q.likelihood} likelihood`} />}
                  </div>
                </div>
                <p className="text-xs text-[#687386] mt-1">
                  {q.chapterName} · {q.type} · {q.marks} marks
                  {q.yearsAsked ? ` · Pattern years: ${q.yearsAsked.join(', ')}` : ''}
                </p>
              </Card>
            ))}
          </div>
        </div>
      )}

      {/* VIEW: BUILD MY OWN PAPER (PDF Screens 33-34) */}
      {view === 'build' && (
        <Card className="max-w-2xl space-y-5">
          <h2 className="font-display text-xl font-bold text-[#202938]">Build a custom paper</h2>

          <div>
            <label className="block text-sm font-semibold text-[#202938] mb-1.5">1. Subject</label>
            <select
              value={buildSubject}
              onChange={(e) => setBuildSubject(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 bg-white text-sm"
            >
              {subjectList.map((s) => <option key={s} value={s}>{s}</option>)}
            </select>
          </div>

          <div>
            <label className="block text-sm font-semibold text-[#202938] mb-2">2. Coverage</label>
            <div className="grid sm:grid-cols-3 gap-2">
              {[
                { id: 'whole', label: 'Whole syllabus' },
                { id: 'chosen', label: `Chapters I choose (${buildChosenIds.length})` },
                { id: 'predicted', label: 'High-priority topics' },
              ].map((opt) => (
                <button
                  key={opt.id}
                  onClick={() => setBuildCover(opt.id as any)}
                  className={`px-3 py-2.5 rounded-xl border text-xs font-semibold cursor-pointer ${
                    buildCover === opt.id ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]' : 'border-slate-200'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>

            {buildCover === 'chosen' && (
              <div className="mt-3 space-y-1.5 max-h-48 overflow-y-auto border border-slate-200 rounded-xl p-3">
                {topics
                  .filter((t) => t.subjectName === buildSubject)
                  .map((t) => {
                    const picked = buildChosenIds.includes(t.id);
                    return (
                      <button
                        key={t.id}
                        type="button"
                        onClick={() =>
                          setBuildChosenIds((prev) =>
                            prev.includes(t.id) ? prev.filter((id) => id !== t.id) : [...prev, t.id]
                          )
                        }
                        className="w-full flex items-center justify-between text-left px-2.5 py-1.5 rounded-lg hover:bg-slate-50 text-xs cursor-pointer"
                      >
                        <span className="flex items-center gap-2 font-medium text-[#202938]">
                          {picked ? <CheckSquare className="w-4 h-4 text-[#2055A5]" /> : <Square className="w-4 h-4 text-slate-400" />}
                          {t.name}
                        </span>
                        <span className="text-[#687386] tabular-nums">{t.historicalMarks} marks</span>
                      </button>
                    );
                  })}
              </div>
            )}
          </div>

          <div className="grid sm:grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-semibold text-[#202938] mb-1">3. Type</label>
              <select
                value={buildType}
                onChange={(e) => setBuildType(e.target.value as any)}
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
              >
                <option value="mcq">MCQs only</option>
                <option value="full">Full paper (Mock)</option>
                <option value="short">Short + MCQs</option>
                <option value="long">Long + MCQs</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#202938] mb-1">4. Questions</label>
              <input
                type="number"
                min={3}
                max={20}
                value={buildCount}
                onChange={(e) => setBuildCount(Number(e.target.value) || 10)}
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm tabular-nums"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#202938] mb-1">5. Timer (mins)</label>
              <select
                value={buildMinutes}
                onChange={(e) => setBuildMinutes(Number(e.target.value))}
                className="w-full px-3 py-2 rounded-xl border border-slate-300 text-sm bg-white"
              >
                <option value={15}>15 min</option>
                <option value={60}>1 hour</option>
                <option value={180}>3 hours (real)</option>
                <option value={0}>No timer</option>
              </select>
            </div>
          </div>

          <PrimaryButton onClick={startCustomPaper} className="w-full">
            Start paper
          </PrimaryButton>
        </Card>
      )}

      {/* VIEW: ADAPTIVE REVISION QUEUE (Part 15) */}
      {view === 'revision' && (
        <div className="space-y-5">
          <div>
            <h2 className="font-display text-2xl font-bold text-[#202938]">Adaptive Revision System (SM-2)</h2>
            <p className="text-sm text-[#687386] mt-0.5">
              Topics are scheduled using quiz scores, written answer marks, Quick Recall checks, and SM-2 spaced repetition intervals.
            </p>
          </div>

          <div className="grid lg:grid-cols-2 gap-6">
            <Card>
              <h3 className="font-display text-base font-bold text-[#202938] mb-3">
                Revision due / weak topics ({dueRevisionTopics.length})
              </h3>
              {dueRevisionTopics.length === 0 ? (
                <p className="text-sm text-[#687386]">No overdue revisions right now.</p>
              ) : (
                <div className="space-y-2.5">
                  {dueRevisionTopics.map((t) => (
                    <div key={t.id} className="p-3 rounded-xl border border-slate-200 flex items-center justify-between gap-3">
                      <div>
                        <p className="text-sm font-semibold text-[#202938]">{t.subjectName}: {t.name}</p>
                        <p className="text-xs text-[#687386] tabular-nums">
                          Mastery {t.masteryScore}% · Interval {t.sm2Interval || 1}d · {t.status}
                        </p>
                      </div>
                      <SecondaryButton onClick={() => navigate(`/study/topic/${t.id}`)}>
                        <RotateCw className="w-3.5 h-3.5" /> Revise
                      </SecondaryButton>
                    </div>
                  ))}
                </div>
              )}
            </Card>

            <Card>
              <h3 className="font-display text-base font-bold text-[#202938] mb-3">
                Mastered topics ({masteredTopics.length})
              </h3>
              {masteredTopics.length === 0 ? (
                <p className="text-sm text-[#687386]">
                  Topics reach Mastered status after consistent high scores across quizzes, Quick Recall, and written answers.
                </p>
              ) : (
                <div className="space-y-2.5">
                  {masteredTopics.map((t) => (
                    <div key={t.id} className="p-3 rounded-xl border border-slate-200 flex items-center justify-between gap-3">
                      <div>
                        <p className="text-sm font-semibold text-[#202938]">{t.subjectName}: {t.name}</p>
                        <p className="text-xs text-[#687386] tabular-nums">Mastery {t.masteryScore}% · Next review in {t.sm2Interval || 6}d</p>
                      </div>
                      <PriorityBadge tier="Success" label="Mastered" />
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </div>
        </div>
      )}
    </div>
  );
}
