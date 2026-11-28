import React, { useEffect, useMemo, useState } from 'react';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
} from 'firebase/firestore';
import {
  CheckCircle2,
  Copy,
  Flag,
  Lock,
  MessageSquare,
  Send,
  Sparkles,
  Swords,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { db, apiFetch, handleFirestoreError, OperationType } from '../lib/firebase';
import { useExamReady } from '../context/ExamReadyContext';
import {
  ChallengeRecord,
  CommunityAnswerRecord,
  CommunityQuestionRecord,
} from '../types/examready';
import { SAMPLE_QUESTION_BANK } from '../data/examTemplates';
import {
  Card,
  EmptyState,
  PrimaryButton,
  PriorityBadge,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

type CommunityTab = 'qa' | 'friends' | 'challenges';

export function CommunityPage() {
  const {
    user,
    profile,
    subjects,
    topics,
    friendRequests,
    challenges,
    communityQuestions,
    updateProfileFields,
  } = useExamReady();

  const [tab, setTab] = useState<CommunityTab>('qa');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);

  // Q&A states
  const [showAskForm, setShowAskForm] = useState(false);
  const [qSubject, setQSubject] = useState(subjects[0]?.name || 'Physics');
  const [qTitle, setQTitle] = useState('');
  const [qBody, setQBody] = useState('');
  const [postingQ, setPostingQ] = useState(false);
  const [selectedQuestion, setSelectedQuestion] = useState<CommunityQuestionRecord | null>(null);
  const [answers, setAnswers] = useState<CommunityAnswerRecord[]>([]);
  const [answerText, setAnswerText] = useState('');
  const [submittingAns, setSubmittingAns] = useState(false);
  const [aiDrafting, setAiDrafting] = useState(false);
  const [reportReason, setReportReason] = useState('');
  const [reportingTarget, setReportingTarget] = useState<{ type: 'question' | 'answer'; id: string } | null>(null);

  // Friends states
  const [myInviteCode, setMyInviteCode] = useState<string>('');
  const [codeInput, setCodeInput] = useState('');
  const [friendBusy, setFriendBusy] = useState(false);

  // Challenge states
  const [challengeOpponentUid, setChallengeOpponentUid] = useState('');
  const [challengeSubject, setChallengeSubject] = useState(subjects[0]?.name || 'Physics');
  const [challengeTopic, setChallengeTopic] = useState('');
  const [creatingChallenge, setCreatingChallenge] = useState(false);
  const [activeChallenge, setActiveChallenge] = useState<ChallengeRecord | null>(null);
  const [challengeAnswers, setChallengeAnswers] = useState<Record<number, number>>({});
  const [challengeStartMs, setChallengeStartMs] = useState<number>(0);

  useEffect(() => {
    if (!selectedQuestion) {
      setAnswers([]);
      return;
    }
    const q = query(
      collection(db, `communityQuestions/${selectedQuestion.id}/answers`),
      orderBy('createdAt', 'asc')
    );
    const unsub = onSnapshot(
      q,
      (snap) => {
        setAnswers(snap.docs.map((d) => d.data() as CommunityAnswerRecord));
      },
      (err) => handleFirestoreError(err, OperationType.LIST, `communityQuestions/${selectedQuestion.id}/answers`)
    );
    return () => unsub();
  }, [selectedQuestion]);

  const acceptedFriends = useMemo(() => {
    if (!user) return [];
    return friendRequests
      .filter((r) => r.status === 'accepted')
      .map((r) => {
        const isSender = r.fromUid === user.uid;
        return {
          reqId: r.id,
          uid: isSender ? r.toUid : r.fromUid,
          name: isSender ? r.toName : r.fromName,
        };
      });
  }, [friendRequests, user]);

  const pendingIncoming = useMemo(() => {
    if (!user) return [];
    return friendRequests.filter((r) => r.status === 'pending' && r.toUid === user.uid);
  }, [friendRequests, user]);

  const pendingOutgoing = useMemo(() => {
    if (!user) return [];
    return friendRequests.filter((r) => r.status === 'pending' && r.fromUid === user.uid);
  }, [friendRequests, user]);

  const makeId = (prefix: string) =>
    `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`.replace(/[^a-zA-Z0-9_-]/g, '');

  // Privacy Opt-In Gate (Social off by default)
  if (!profile?.socialEnabled) {
    return (
      <div className="max-w-2xl mx-auto space-y-5">
        <Card className="p-6 space-y-4">
          <div className="w-11 h-11 rounded-2xl bg-[#EAF1FF] text-[#2055A5] flex items-center justify-center">
            <Lock className="w-5 h-5" />
          </div>
          <h2 className="font-display text-xl font-bold text-[#202938]">
            Community &amp; Friend Challenges are off by default
          </h2>
          <p className="text-sm text-[#475569] leading-relaxed">
            ExamReady protects student privacy by keeping your study plan, quiz scores, and profile completely private. No public student directory or global leaderboard exists.
          </p>
          <ul className="text-sm text-[#475569] space-y-1.5 list-disc pl-5">
            <li>Ask &amp; answer academic questions with clear verification labels</li>
            <li>Connect only with friends who share a private invite code</li>
            <li>Challenge friends on a topic—scores are revealed only after both finish</li>
          </ul>
          <div className="pt-2 flex flex-wrap gap-3">
            <PrimaryButton onClick={() => updateProfileFields({ socialEnabled: true })}>
              Enable Community &amp; Challenges
            </PrimaryButton>
          </div>
        </Card>
      </div>
    );
  }

  const handlePostQuestion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || qTitle.trim().length < 3 || qBody.trim().length < 5) {
      setErrorMsg('Please enter a clear title (at least 3 characters) and question details.');
      return;
    }
    setErrorMsg(null);
    setPostingQ(true);
    const id = makeId('cq');
    try {
      const docData = {
        id,
        authorId: user.uid,
        authorName: profile?.displayName || 'Student',
        subjectName: qSubject || 'Physics',
        title: qTitle.trim(),
        body: qBody.trim(),
        status: 'open',
        answerCount: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      await setDoc(doc(db, 'communityQuestions', id), docData);
      setQTitle('');
      setQBody('');
      setShowAskForm(false);
      setInfoMsg('Question posted to the Academic Q&A board.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not post question.');
    } finally {
      setPostingQ(false);
    }
  };

  const handleDeleteQuestion = async (qId: string) => {
    try {
      await deleteDoc(doc(db, 'communityQuestions', qId));
      if (selectedQuestion?.id === qId) setSelectedQuestion(null);
      setInfoMsg('Question deleted.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not delete question.');
    }
  };

  const submitAnswer = async (
    bodyText: string,
    label: 'Student Answer - Not Checked' | 'AI Suggested Answer - Not Verified'
  ) => {
    if (!user || !selectedQuestion || bodyText.trim().length < 2) return;
    setSubmittingAns(true);
    setErrorMsg(null);
    const ansId = makeId('cqa');
    try {
      await setDoc(doc(db, `communityQuestions/${selectedQuestion.id}/answers`, ansId), {
        id: ansId,
        questionId: selectedQuestion.id,
        authorId: user.uid,
        authorName: label === 'AI Suggested Answer - Not Verified' ? 'ExamReady AI Draft' : (profile?.displayName || 'Student'),
        body: bodyText.trim(),
        verificationLabel: label,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      await updateDoc(doc(db, 'communityQuestions', selectedQuestion.id), {
        answerCount: (selectedQuestion.answerCount || 0) + 1,
        status: 'answered',
        updatedAt: serverTimestamp(),
      });
      setSelectedQuestion((prev) =>
        prev ? { ...prev, answerCount: prev.answerCount + 1, status: 'answered' } : prev
      );
      if (label === 'Student Answer - Not Checked') setAnswerText('');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not post answer.');
    } finally {
      setSubmittingAns(false);
    }
  };

  const handleGenerateAiDraft = async () => {
    if (!selectedQuestion) return;
    setAiDrafting(true);
    setErrorMsg(null);
    try {
      const res = await apiFetch<{ draftAnswer: string; verificationNote: string }>(
        '/api/ai/community-draft',
        {
          subjectName: selectedQuestion.subjectName,
          title: selectedQuestion.title,
          body: selectedQuestion.body,
        }
      );
      await submitAnswer(res.draftAnswer, 'AI Suggested Answer - Not Verified');
      setInfoMsg('AI suggested answer added with an explicit unverified label.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not generate AI draft.');
    } finally {
      setAiDrafting(false);
    }
  };

  const handleSubmitReport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user || !reportingTarget || reportReason.trim().length < 3) return;
    const repId = makeId('rep');
    try {
      await setDoc(doc(db, 'reports', repId), {
        id: repId,
        reporterId: user.uid,
        targetType: reportingTarget.type,
        targetId: reportingTarget.id,
        reason: reportReason.trim(),
        status: 'open',
        createdAt: serverTimestamp(),
      });
      setReportingTarget(null);
      setReportReason('');
      setInfoMsg('Report submitted for moderator review.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not submit report.');
    }
  };

  const handleGenerateInviteCode = async () => {
    if (!user) return;
    setFriendBusy(true);
    setErrorMsg(null);
    const code = `ER-${Math.random().toString(36).substring(2, 8).toUpperCase()}`;
    try {
      await setDoc(doc(db, 'inviteCodes', code), {
        id: code,
        ownerId: user.uid,
        ownerName: profile?.displayName || 'Student',
        active: true,
        createdAt: serverTimestamp(),
      });
      setMyInviteCode(code);
      setInfoMsg('Private invite code generated. Share it only with classmates you know.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not generate invite code.');
    } finally {
      setFriendBusy(false);
    }
  };

  const handleRedeemInviteCode = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    const clean = codeInput.trim().toUpperCase();
    if (!clean) return;
    setFriendBusy(true);
    setErrorMsg(null);
    try {
      const snap = await getDoc(doc(db, 'inviteCodes', clean));
      if (!snap.exists()) {
        setErrorMsg('Invite code not found. Double-check the code with your friend.');
        return;
      }
      const data = snap.data() as { ownerId: string; ownerName: string; active: boolean };
      if (!data.active) {
        setErrorMsg('This invite code is no longer active.');
        return;
      }
      if (data.ownerId === user.uid) {
        setErrorMsg('You cannot send a friend request to yourself.');
        return;
      }
      const reqId = makeId('fr');
      await setDoc(doc(db, 'friendRequests', reqId), {
        id: reqId,
        fromUid: user.uid,
        fromName: profile?.displayName || 'Student',
        toUid: data.ownerId,
        toName: data.ownerName,
        status: 'pending',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      setCodeInput('');
      setInfoMsg(`Friend request sent to ${data.ownerName}.`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not redeem invite code.');
    } finally {
      setFriendBusy(false);
    }
  };

  const handleFriendStatus = async (reqId: string, status: 'accepted' | 'rejected' | 'blocked') => {
    try {
      await updateDoc(doc(db, 'friendRequests', reqId), {
        status,
        updatedAt: serverTimestamp(),
      });
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not update friend request.');
    }
  };

  const handleCreateChallenge = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    const friend = acceptedFriends.find((f) => f.uid === challengeOpponentUid);
    if (!friend) {
      setErrorMsg('Select an accepted friend first.');
      return;
    }
    const topicName =
      challengeTopic.trim() ||
      topics.find((t) => t.subjectName === challengeSubject)?.name ||
      `${challengeSubject} Practice`;

    setCreatingChallenge(true);
    setErrorMsg(null);
    try {
      let mcqs: { question: string; options: string[]; correctIndex: number; explanation: string }[] = [];
      try {
        const res = await apiFetch<{ questions: typeof mcqs }>('/api/ai/generate-quiz', {
          subjectName: challengeSubject,
          topicName,
          count: 5,
          board: profile?.board || 'Pakistani Board',
        });
        mcqs = res.questions || [];
      } catch {
        // Fallback to local bank MCQs for that subject if available
        mcqs = SAMPLE_QUESTION_BANK.filter(
          (q) => q.type === 'MCQ' && q.subjectName === challengeSubject && q.options
        )
          .slice(0, 5)
          .map((q) => ({
            question: q.questionText,
            options: q.options!,
            correctIndex: q.correctIndex ?? 0,
            explanation: q.explanation || q.modelAnswer,
          }));
      }

      if (mcqs.length === 0) {
        throw new Error('Could not prepare questions for this topic. Please try again.');
      }

      const chId = makeId('ch');
      await setDoc(doc(db, 'challenges', chId), {
        id: chId,
        creatorId: user.uid,
        creatorName: profile?.displayName || 'Student',
        opponentId: friend.uid,
        opponentName: friend.name,
        subjectName: challengeSubject,
        topicName,
        questions: mcqs.slice(0, 5),
        creatorCompleted: false,
        opponentCompleted: false,
        status: 'pending',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      setInfoMsg(`Challenge sent to ${friend.name}! Take your turn whenever you are ready.`);
      setChallengeTopic('');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not create challenge.');
    } finally {
      setCreatingChallenge(false);
    }
  };

  const handleSubmitChallengeTurn = async () => {
    if (!user || !activeChallenge || !activeChallenge.questions) return;
    const total = activeChallenge.questions.length;
    let correct = 0;
    activeChallenge.questions.forEach((q, idx) => {
      if (challengeAnswers[idx] === q.correctIndex) correct += 1;
    });
    const scorePct = Math.round((correct / total) * 100);
    const timeSec = Math.max(5, Math.round((Date.now() - challengeStartMs) / 1000));
    const isCreator = activeChallenge.creatorId === user.uid;
    const bothDone = isCreator ? activeChallenge.opponentCompleted : activeChallenge.creatorCompleted;

    try {
      await updateDoc(
        doc(db, 'challenges', activeChallenge.id),
        isCreator
          ? {
              creatorScore: scorePct,
              creatorTimeSeconds: timeSec,
              creatorCompleted: true,
              status: bothDone ? 'completed' : 'active',
              updatedAt: serverTimestamp(),
            }
          : {
              opponentScore: scorePct,
              opponentTimeSeconds: timeSec,
              opponentCompleted: true,
              status: bothDone ? 'completed' : 'active',
              updatedAt: serverTimestamp(),
            }
      );
      setActiveChallenge(null);
      setChallengeAnswers({});
      setInfoMsg(
        bothDone
          ? `Challenge completed! Both scores are now visible (${scorePct}%).`
          : `You scored ${scorePct}%. Waiting for your friend to finish before comparing results.`
      );
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not save challenge score.');
    }
  };

  const labelBadge = (lbl: CommunityAnswerRecord['verificationLabel']) => {
    if (lbl === 'Checked by Teacher') return <PriorityBadge tier="Success" label={lbl} />;
    if (lbl === 'Checked by Moderator') return <PriorityBadge tier="Success" label={lbl} />;
    if (lbl === 'AI Suggested Answer - Not Verified') return <PriorityBadge tier="AI" label={lbl} />;
    return <PriorityBadge tier="Lower" label={lbl} />;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-bold text-[#202938]">Community &amp; Challenges</h2>
          <p className="text-sm text-[#687386] mt-0.5">
            Academic Q&amp;A with explicit verification labels, private invite-only friends, and 1-on-1 quiz challenges.
          </p>
        </div>
        <button
          onClick={() => updateProfileFields({ socialEnabled: false })}
          className="text-xs font-semibold text-[#687386] hover:text-[#202938] underline cursor-pointer"
        >
          Pause social features
        </button>
      </div>

      {errorMsg && <StatusNotice tone="error">{errorMsg}</StatusNotice>}
      {infoMsg && <StatusNotice tone="success">{infoMsg}</StatusNotice>}

      {/* Tab Switcher */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'qa' as CommunityTab, label: 'Academic Q&A', icon: MessageSquare },
          { id: 'friends' as CommunityTab, label: `Friends (${acceptedFriends.length})`, icon: Users },
          { id: 'challenges' as CommunityTab, label: `Quiz Challenges (${challenges.length})`, icon: Swords },
        ].map((t) => {
          const Icon = t.icon;
          return (
            <button
              key={t.id}
              onClick={() => setTab(t.id)}
              className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold transition-colors cursor-pointer ${
                tab === t.id
                  ? 'bg-[#2055A5] text-white'
                  : 'bg-white border border-slate-200 text-[#475569] hover:bg-slate-50'
              }`}
            >
              <Icon className="w-4 h-4" />
              {t.label}
            </button>
          );
        })}
      </div>

      {/* ACADEMIC Q&A */}
      {tab === 'qa' && (
        <div className="grid lg:grid-cols-12 gap-6">
          <div className="lg:col-span-5 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-bold text-[#202938]">Questions</h3>
              <PrimaryButton onClick={() => setShowAskForm((s) => !s)} className="py-2 px-3 text-xs">
                {showAskForm ? 'Close' : 'Ask Question'}
              </PrimaryButton>
            </div>

            {showAskForm && (
              <Card>
                <form onSubmit={handlePostQuestion} className="space-y-3">
                  <div>
                    <label className="block text-xs font-semibold text-[#475569] mb-1">Subject</label>
                    <select
                      value={qSubject}
                      onChange={(e) => setQSubject(e.target.value)}
                      className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                    >
                      {(subjects.length > 0 ? subjects.map((s) => s.name) : ['Physics', 'Chemistry', 'Mathematics', 'Biology']).map((name) => (
                        <option key={name} value={name}>{name}</option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-[#475569] mb-1">Question Title</label>
                    <input
                      value={qTitle}
                      onChange={(e) => setQTitle(e.target.value)}
                      placeholder="e.g., Why does induced EMF oppose the change in flux?"
                      className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                      required
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-[#475569] mb-1">Details</label>
                    <textarea
                      value={qBody}
                      onChange={(e) => setQBody(e.target.value)}
                      rows={3}
                      placeholder="Share what you tried so classmates or teachers can help clearly."
                      className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                      required
                    />
                  </div>
                  <PrimaryButton type="submit" disabled={postingQ} className="w-full">
                    {postingQ ? 'Posting...' : 'Post Question'}
                  </PrimaryButton>
                </form>
              </Card>
            )}

            {communityQuestions.length === 0 ? (
              <EmptyState
                title="No academic questions yet"
                description="Ask your first concept or past-paper question to get peer and AI-drafted explanations."
              />
            ) : (
              <div className="space-y-2.5">
                {communityQuestions.map((q) => (
                  <button
                    key={q.id}
                    onClick={() => setSelectedQuestion(q)}
                    className={`w-full text-left p-4 rounded-2xl border transition-colors cursor-pointer ${
                      selectedQuestion?.id === q.id
                        ? 'bg-[#EAF1FF]/50 border-[#2055A5]'
                        : 'bg-white border-slate-200 hover:border-slate-300'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-[#2055A5]">{q.subjectName}</span>
                      <PriorityBadge
                        tier={q.status === 'answered' ? 'Success' : q.status === 'flagged' ? 'High' : 'Lower'}
                        label={`${q.answerCount} answer${q.answerCount === 1 ? '' : 's'}`}
                      />
                    </div>
                    <p className="font-semibold text-sm text-[#202938] mt-1">{q.title}</p>
                    <p className="text-xs text-[#687386] mt-1">by {q.authorName}</p>
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="lg:col-span-7">
            {!selectedQuestion ? (
              <EmptyState
                title="Select a question"
                description="Choose a question on the left to read answers, generate an AI-drafted hint, or write your own explanation."
              />
            ) : (
              <Card className="space-y-5">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <span className="text-xs font-semibold text-[#2055A5]">{selectedQuestion.subjectName}</span>
                    <h3 className="font-display text-lg font-bold text-[#202938] mt-0.5">
                      {selectedQuestion.title}
                    </h3>
                    <p className="text-xs text-[#687386] mt-0.5">Asked by {selectedQuestion.authorName}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => setReportingTarget({ type: 'question', id: selectedQuestion.id })}
                      className="p-2 rounded-lg text-[#687386] hover:bg-slate-100 cursor-pointer"
                      title="Report question"
                    >
                      <Flag className="w-4 h-4" />
                    </button>
                    {selectedQuestion.authorId === user?.uid && (
                      <button
                        onClick={() => handleDeleteQuestion(selectedQuestion.id)}
                        className="p-2 rounded-lg text-[#DC2626] hover:bg-red-50 cursor-pointer"
                        title="Delete your question"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                </div>

                <p className="text-sm text-[#202938] whitespace-pre-wrap leading-relaxed bg-[#F5F7FB] rounded-xl p-4">
                  {selectedQuestion.body}
                </p>

                {reportingTarget && (
                  <form onSubmit={handleSubmitReport} className="border border-amber-200 bg-amber-50 rounded-xl p-3 space-y-2">
                    <p className="text-xs font-semibold text-[#78350F]">Report content for moderation</p>
                    <input
                      value={reportReason}
                      onChange={(e) => setReportReason(e.target.value)}
                      placeholder="Describe the issue (e.g., incorrect answer, spam)"
                      className="w-full rounded-lg border border-amber-300 bg-white px-3 py-1.5 text-xs"
                      required
                    />
                    <div className="flex gap-2">
                      <PrimaryButton type="submit" className="py-1.5 px-3 text-xs">Submit Report</PrimaryButton>
                      <SecondaryButton onClick={() => setReportingTarget(null)} className="py-1.5 px-3 text-xs">Cancel</SecondaryButton>
                    </div>
                  </form>
                )}

                <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-100">
                  <h4 className="text-sm font-bold text-[#202938]">Answers ({answers.length})</h4>
                  <SecondaryButton
                    onClick={handleGenerateAiDraft}
                    disabled={aiDrafting}
                    className="py-1.5 px-3 text-xs"
                  >
                    <Sparkles className="w-3.5 h-3.5 text-[#D97706]" />
                    {aiDrafting ? 'Drafting...' : 'Get AI Suggested Answer'}
                  </SecondaryButton>
                </div>

                <div className="space-y-3">
                  {answers.map((ans) => (
                    <div key={ans.id} className="border border-slate-200 rounded-xl p-4 space-y-2">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <span className="text-xs font-semibold text-[#202938]">{ans.authorName}</span>
                        <div className="flex items-center gap-2">
                          {labelBadge(ans.verificationLabel)}
                          <button
                            onClick={() => setReportingTarget({ type: 'answer', id: ans.id })}
                            className="text-xs text-[#687386] hover:text-[#DC2626] cursor-pointer"
                            title="Report answer"
                          >
                            <Flag className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>
                      <p className="text-sm text-[#475569] whitespace-pre-wrap leading-relaxed">{ans.body}</p>
                    </div>
                  ))}
                </div>

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    submitAnswer(answerText, 'Student Answer - Not Checked');
                  }}
                  className="space-y-2 pt-2 border-t border-slate-100"
                >
                  <textarea
                    value={answerText}
                    onChange={(e) => setAnswerText(e.target.value)}
                    rows={3}
                    placeholder="Write a helpful explanation (tagged as Student Answer - Not Checked until reviewed by a teacher/moderator)..."
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                  <PrimaryButton type="submit" disabled={submittingAns || answerText.trim().length < 2}>
                    <Send className="w-4 h-4" />
                    Post Student Answer
                  </PrimaryButton>
                </form>
              </Card>
            )}
          </div>
        </div>
      )}

      {/* PRIVATE INVITE-ONLY FRIENDS */}
      {tab === 'friends' && (
        <div className="grid lg:grid-cols-2 gap-6">
          <Card className="space-y-4">
            <h3 className="font-display text-base font-bold text-[#202938]">Your Private Invite Code</h3>
            <p className="text-xs text-[#687386]">
              No public search exists. Share a generated code directly with a classmate so they can send a friend request.
            </p>
            {myInviteCode ? (
              <div className="flex items-center justify-between bg-[#EAF1FF] rounded-xl px-4 py-3">
                <span className="font-mono text-lg font-bold text-[#2055A5] tracking-wider">{myInviteCode}</span>
                <button
                  onClick={() => {
                    navigator.clipboard?.writeText(myInviteCode);
                    setInfoMsg('Invite code copied to clipboard.');
                  }}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[#2055A5] cursor-pointer"
                >
                  <Copy className="w-4 h-4" /> Copy
                </button>
              </div>
            ) : null}
            <PrimaryButton onClick={handleGenerateInviteCode} disabled={friendBusy}>
              <UserPlus className="w-4 h-4" />
              Generate New Invite Code
            </PrimaryButton>

            <form onSubmit={handleRedeemInviteCode} className="pt-4 border-t border-slate-100 space-y-2">
              <label className="block text-xs font-semibold text-[#475569]">Enter a friend&apos;s invite code</label>
              <div className="flex gap-2">
                <input
                  value={codeInput}
                  onChange={(e) => setCodeInput(e.target.value)}
                  placeholder="e.g., ER-8K3P2A"
                  className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm font-mono uppercase"
                />
                <SecondaryButton type="submit" disabled={friendBusy}>Send Request</SecondaryButton>
              </div>
            </form>
          </Card>

          <Card className="space-y-4">
            <h3 className="font-display text-base font-bold text-[#202938]">Requests &amp; Friends</h3>

            {pendingIncoming.length > 0 && (
              <div className="space-y-2">
                <p className="text-xs font-semibold text-[#2055A5]">Incoming requests</p>
                {pendingIncoming.map((r) => (
                  <div key={r.id} className="flex items-center justify-between border border-slate-200 rounded-xl p-3">
                    <span className="text-sm font-medium text-[#202938]">{r.fromName}</span>
                    <div className="flex gap-2">
                      <button
                        onClick={() => handleFriendStatus(r.id, 'accepted')}
                        className="px-2.5 py-1 rounded-lg bg-[#DCFCE7] text-[#166534] text-xs font-semibold cursor-pointer"
                      >
                        Accept
                      </button>
                      <button
                        onClick={() => handleFriendStatus(r.id, 'rejected')}
                        className="px-2.5 py-1 rounded-lg bg-slate-100 text-[#475569] text-xs font-semibold cursor-pointer"
                      >
                        Decline
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {pendingOutgoing.length > 0 && (
              <div className="space-y-1.5">
                <p className="text-xs font-semibold text-[#687386]">Sent requests</p>
                {pendingOutgoing.map((r) => (
                  <div key={r.id} className="flex items-center justify-between text-xs text-[#687386] py-1">
                    <span>{r.toName}</span>
                    <span>Pending</span>
                  </div>
                ))}
              </div>
            )}

            <div className="space-y-2 pt-2 border-t border-slate-100">
              <p className="text-xs font-semibold text-[#475569]">Connected friends ({acceptedFriends.length})</p>
              {acceptedFriends.length === 0 ? (
                <p className="text-sm text-[#687386]">No friends connected yet.</p>
              ) : (
                acceptedFriends.map((f) => (
                  <div key={f.reqId} className="flex items-center justify-between border border-slate-200 rounded-xl p-3">
                    <span className="text-sm font-semibold text-[#202938]">{f.name}</span>
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => {
                          setChallengeOpponentUid(f.uid);
                          setTab('challenges');
                        }}
                        className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
                      >
                        Challenge
                      </button>
                      <button
                        onClick={() => handleFriendStatus(f.reqId, 'blocked')}
                        className="text-xs text-[#687386] hover:text-[#DC2626] cursor-pointer"
                      >
                        Block
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </Card>
        </div>
      )}

      {/* 1-ON-1 TOPIC CHALLENGES */}
      {tab === 'challenges' && (
        <div className="space-y-6">
          {activeChallenge && activeChallenge.questions ? (
            <Card highlight className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <span className="text-xs font-semibold text-[#2055A5]">Active Challenge</span>
                  <h3 className="font-display text-lg font-bold text-[#202938]">
                    {activeChallenge.subjectName}: {activeChallenge.topicName}
                  </h3>
                </div>
                <SecondaryButton onClick={() => setActiveChallenge(null)}>Exit</SecondaryButton>
              </div>
              <div className="space-y-4">
                {activeChallenge.questions.map((q, idx) => (
                  <div key={idx} className="border border-slate-200 rounded-xl p-4 space-y-2">
                    <p className="text-sm font-semibold text-[#202938]">
                      {idx + 1}. {q.question}
                    </p>
                    <div className="grid sm:grid-cols-2 gap-2">
                      {q.options.map((opt, oIdx) => (
                        <button
                          key={oIdx}
                          onClick={() => setChallengeAnswers((prev) => ({ ...prev, [idx]: oIdx }))}
                          className={`text-left px-3 py-2 rounded-xl border text-xs font-medium cursor-pointer ${
                            challengeAnswers[idx] === oIdx
                              ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]'
                              : 'border-slate-200 hover:bg-slate-50'
                          }`}
                        >
                          {opt}
                        </button>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
              <PrimaryButton onClick={handleSubmitChallengeTurn}>
                <CheckCircle2 className="w-4 h-4" />
                Submit Challenge Answers
              </PrimaryButton>
            </Card>
          ) : (
            <div className="grid lg:grid-cols-12 gap-6">
              <Card className="lg:col-span-5 h-fit space-y-4">
                <h3 className="font-display text-base font-bold text-[#202938]">Challenge a Friend</h3>
                <p className="text-xs text-[#687386]">
                  Both students take the same 5-question topic quiz independently. Neither score is revealed until both finish.
                </p>
                {acceptedFriends.length === 0 ? (
                  <StatusNotice tone="info">
                    Connect with at least one friend via invite code first to start a challenge.
                  </StatusNotice>
                ) : (
                  <form onSubmit={handleCreateChallenge} className="space-y-3">
                    <div>
                      <label className="block text-xs font-semibold text-[#475569] mb-1">Friend</label>
                      <select
                        value={challengeOpponentUid}
                        onChange={(e) => setChallengeOpponentUid(e.target.value)}
                        className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                        required
                      >
                        <option value="">Select friend...</option>
                        {acceptedFriends.map((f) => (
                          <option key={f.uid} value={f.uid}>{f.name}</option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-[#475569] mb-1">Subject</label>
                      <select
                        value={challengeSubject}
                        onChange={(e) => setChallengeSubject(e.target.value)}
                        className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                      >
                        {(subjects.length > 0 ? subjects.map((s) => s.name) : ['Physics', 'Chemistry', 'Mathematics']).map((name) => (
                          <option key={name} value={name}>{name}</option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-[#475569] mb-1">Chapter / Topic</label>
                      <input
                        value={challengeTopic}
                        onChange={(e) => setChallengeTopic(e.target.value)}
                        placeholder="e.g., Current Electricity"
                        className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                      />
                    </div>
                    <PrimaryButton type="submit" disabled={creatingChallenge} className="w-full">
                      {creatingChallenge ? 'Preparing Questions...' : 'Create 5-Question Challenge'}
                    </PrimaryButton>
                  </form>
                )}
              </Card>

              <div className="lg:col-span-7 space-y-3">
                {challenges.length === 0 ? (
                  <EmptyState
                    title="No challenges yet"
                    description="Send a topic challenge to a connected friend to test each other fairly."
                  />
                ) : (
                  challenges.map((c) => {
                    const isCreator = c.creatorId === user?.uid;
                    const myDone = isCreator ? c.creatorCompleted : c.opponentCompleted;
                    const bothDone = c.creatorCompleted && c.opponentCompleted;
                    const opponentLabel = isCreator ? c.opponentName : c.creatorName;
                    return (
                      <Card key={c.id} className="p-4">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div>
                            <span className="text-xs font-semibold text-[#2055A5]">{c.subjectName}</span>
                            <h4 className="font-semibold text-sm text-[#202938]">
                              {c.topicName} · vs {opponentLabel}
                            </h4>
                          </div>
                          <PriorityBadge
                            tier={bothDone ? 'Success' : myDone ? 'Medium' : 'High'}
                            label={bothDone ? 'Completed' : myDone ? 'Waiting on friend' : 'Your turn'}
                          />
                        </div>

                        {bothDone ? (
                          <div className="mt-3 grid grid-cols-2 gap-3 bg-[#F5F7FB] rounded-xl p-3 text-sm">
                            <div>
                              <p className="text-xs text-[#687386]">{c.creatorName}</p>
                              <p className="font-mono font-bold text-[#202938] tabular-nums">
                                {c.creatorScore}% ({c.creatorTimeSeconds}s)
                              </p>
                            </div>
                            <div>
                              <p className="text-xs text-[#687386]">{c.opponentName}</p>
                              <p className="font-mono font-bold text-[#202938] tabular-nums">
                                {c.opponentScore}% ({c.opponentTimeSeconds}s)
                              </p>
                            </div>
                          </div>
                        ) : !myDone ? (
                          <div className="mt-3">
                            <PrimaryButton
                              onClick={() => {
                                setActiveChallenge(c);
                                setChallengeAnswers({});
                                setChallengeStartMs(Date.now());
                              }}
                              className="py-1.5 px-3 text-xs"
                            >
                              Take Challenge Quiz
                            </PrimaryButton>
                          </div>
                        ) : (
                          <p className="text-xs text-[#687386] mt-2">
                            Your score is recorded ({isCreator ? c.creatorScore : c.opponentScore}%). Side-by-side results unlock once {opponentLabel} finishes.
                          </p>
                        )}
                      </Card>
                    );
                  })
                )}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
