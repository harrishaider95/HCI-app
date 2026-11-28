import React, { useEffect, useState } from 'react';
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  updateDoc,
  where,
} from 'firebase/firestore';
import { Eye, Lock, ShieldAlert, ShieldCheck, UserCheck } from 'lucide-react';
import { db, handleFirestoreError, OperationType } from '../lib/firebase';
import { useExamReady } from '../context/ExamReadyContext';
import {
  CommunityAnswerRecord,
  CommunityQuestionRecord,
  ModerationReportRecord,
  SharedAccessRecord,
} from '../types/examready';
import {
  Card,
  EmptyState,
  PriorityBadge,
  ProgressBar,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

type PortalTab = 'teacher' | 'parent' | 'admin';

export function PortalsPage() {
  const { user, isAdmin, sharedAccessList, communityQuestions } = useExamReady();
  const [tab, setTab] = useState<PortalTab>('teacher');
  const [incomingShares, setIncomingShares] = useState<SharedAccessRecord[]>([]);
  const [reports, setReports] = useState<ModerationReportRecord[]>([]);
  const [selectedQAnswers, setSelectedQAnswers] = useState<Record<string, CommunityAnswerRecord[]>>({});
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (!user?.email) return;
    const q = query(
      collection(db, 'sharedAccess'),
      where('viewerEmail', '==', user.email.toLowerCase()),
      where('active', '==', true)
    );
    const unsub = onSnapshot(
      q,
      (snap) => {
        setIncomingShares(snap.docs.map((d) => d.data() as SharedAccessRecord));
      },
      (err) => handleFirestoreError(err, OperationType.LIST, 'sharedAccess_viewer')
    );
    return () => unsub();
  }, [user?.email]);

  useEffect(() => {
    if (!isAdmin) return;
    const unsub = onSnapshot(
      collection(db, 'reports'),
      (snap) => {
        setReports(snap.docs.map((d) => d.data() as ModerationReportRecord));
      },
      (err) => handleFirestoreError(err, OperationType.LIST, 'reports')
    );
    return () => unsub();
  }, [isAdmin]);

  const loadAnswersForQuestion = async (qId: string) => {
    try {
      const snap = await getDocs(
        query(collection(db, `communityQuestions/${qId}/answers`), orderBy('createdAt', 'asc'))
      );
      setSelectedQAnswers((prev) => ({
        ...prev,
        [qId]: snap.docs.map((d) => d.data() as CommunityAnswerRecord),
      }));
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not load answers.');
    }
  };

  const handleReportStatus = async (repId: string, status: 'reviewed' | 'dismissed') => {
    try {
      await updateDoc(doc(db, 'reports', repId), { status });
      setStatusMsg(`Report marked as ${status}.`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not update report.');
    }
  };

  const handleVerifyAnswer = async (
    qId: string,
    ansId: string,
    label: 'Checked by Teacher' | 'Checked by Moderator'
  ) => {
    try {
      await updateDoc(doc(db, `communityQuestions/${qId}/answers`, ansId), {
        verificationLabel: label,
        updatedAt: serverTimestamp(),
      });
      await loadAnswersForQuestion(qId);
      setStatusMsg(`Answer updated to "${label}".`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not update answer verification label.');
    }
  };

  const handleFlagOrDeleteQuestion = async (q: CommunityQuestionRecord, action: 'flagged' | 'delete') => {
    try {
      if (action === 'delete') {
        await deleteDoc(doc(db, 'communityQuestions', q.id));
        setStatusMsg('Question removed by moderator.');
      } else {
        await updateDoc(doc(db, 'communityQuestions', q.id), {
          status: 'flagged',
          updatedAt: serverTimestamp(),
        });
        setStatusMsg('Question flagged.');
      }
    } catch (err: any) {
      setErrorMsg(err.message || 'Moderation action failed.');
    }
  };

  const renderReadOnlyCard = (sa: SharedAccessRecord, isPreview = false) => {
    const snap = sa.snapshot || {};
    return (
      <Card key={sa.id} className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <div className="flex items-center gap-2">
              <h3 className="font-display text-lg font-bold text-[#202938]">{sa.studentName}</h3>
              <PriorityBadge tier="Lower" label={isPreview ? 'Your Share Preview' : 'Read-only'} />
            </div>
            <p className="text-xs text-[#687386] mt-0.5">
              {snap.board || 'Board Exam'} · {snap.classLevel || 'Class'} · Exam {snap.examDate || 'TBD'} · Shared with {sa.viewerEmail}
            </p>
          </div>
          {snap.updatedLabel && (
            <span className="text-xs text-[#687386]">Synced {snap.updatedLabel}</span>
          )}
        </div>

        {/* Always-permitted overview summary */}
        <div className="grid sm:grid-cols-3 gap-3">
          <div className="bg-[#F5F7FB] rounded-xl p-3">
            <p className="text-xs text-[#687386]">Syllabus Covered</p>
            <p className="font-mono text-xl font-bold text-[#2055A5] mt-0.5 tabular-nums">
              {snap.syllabusCoveredPct ?? 0}%
            </p>
            <ProgressBar value={snap.syllabusCoveredPct ?? 0} className="mt-1.5" />
          </div>
          <div className="bg-[#F5F7FB] rounded-xl p-3">
            <p className="text-xs text-[#687386]">Study Streak</p>
            <p className="font-mono text-xl font-bold text-[#202938] mt-0.5 tabular-nums">
              {snap.studyStreak ?? 1} days
            </p>
          </div>
          <div className="bg-[#F5F7FB] rounded-xl p-3">
            <p className="text-xs text-[#687386]">Study Hours</p>
            <p className="font-mono text-xl font-bold text-[#202938] mt-0.5 tabular-nums">
              {sa.shareStudyHours ? `${snap.totalHoursThisWeek ?? 0}h` : 'Hidden by student'}
            </p>
          </div>
        </div>

        {/* Optional Scores */}
        {sa.shareScores ? (
          <div className="grid sm:grid-cols-2 gap-3">
            <div className="border border-slate-200 rounded-xl p-3">
              <p className="text-xs text-[#687386]">Average Quiz Score</p>
              <p className="font-mono text-lg font-bold text-[#202938] tabular-nums">
                {snap.averageQuizScore ?? 0}%
              </p>
            </div>
            <div className="border border-slate-200 rounded-xl p-3">
              <p className="text-xs text-[#687386]">Average Written Evaluation</p>
              <p className="font-mono text-lg font-bold text-[#202938] tabular-nums">
                {snap.averageWrittenScore ?? 0}%
              </p>
            </div>
          </div>
        ) : (
          <div className="flex items-center gap-2 text-xs text-[#687386] bg-slate-50 rounded-xl px-3 py-2">
            <Lock className="w-3.5 h-3.5" />
            <span>Quiz and written scores are private (not shared by the student).</span>
          </div>
        )}

        {/* Optional Weak Topics */}
        {sa.shareWeakTopics && snap.weakTopics && snap.weakTopics.length > 0 && (
          <div>
            <p className="text-xs font-semibold text-[#475569] mb-2">Topics Needing Attention</p>
            <div className="grid sm:grid-cols-2 gap-2">
              {snap.weakTopics.map((wt, i) => (
                <div key={i} className="border border-slate-200 rounded-xl px-3 py-2 flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold text-[#202938]">{wt.name}</p>
                    <p className="text-[11px] text-[#687386]">{wt.subject}</p>
                  </div>
                  <span className="font-mono text-xs font-semibold text-[#991B1B] tabular-nums">
                    {wt.mastery}%
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Optional Schedule */}
        {sa.shareSchedule && snap.upcomingSessions && snap.upcomingSessions.length > 0 && (
          <div>
            <p className="text-xs font-semibold text-[#475569] mb-2">Upcoming Study Schedule</p>
            <div className="space-y-1.5">
              {snap.upcomingSessions.map((us, i) => (
                <div key={i} className="text-xs text-[#475569] flex justify-between py-1 border-b border-slate-100 last:border-b-0">
                  <span>{us.topicName} ({us.type})</span>
                  <span className="font-mono tabular-nums">{us.scheduledDate}</span>
                </div>
              ))}
            </div>
          </div>
        )}
      </Card>
    );
  };

  const teacherShares = incomingShares.filter((s) => s.viewerRole === 'teacher');
  const parentShares = incomingShares.filter((s) => s.viewerRole === 'parent');
  const myTeacherPreviews = sharedAccessList.filter((s) => s.viewerRole === 'teacher' && s.active);
  const myParentPreviews = sharedAccessList.filter((s) => s.viewerRole === 'parent' && s.active);

  return (
    <div className="space-y-6">
      <div>
        <h2 className="font-display text-2xl font-bold text-[#202938]">Teacher, Parent &amp; Moderation Portals</h2>
        <p className="text-sm text-[#687386] mt-0.5">
          Read-only progress views controlled strictly by student sharing permissions in Profile settings.
        </p>
      </div>

      {statusMsg && <StatusNotice tone="success">{statusMsg}</StatusNotice>}
      {errorMsg && <StatusNotice tone="error">{errorMsg}</StatusNotice>}

      <div className="flex flex-wrap gap-2">
        <button
          onClick={() => setTab('teacher')}
          className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold cursor-pointer ${
            tab === 'teacher' ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
          }`}
        >
          <UserCheck className="w-4 h-4" /> Teacher View
        </button>
        <button
          onClick={() => setTab('parent')}
          className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold cursor-pointer ${
            tab === 'parent' ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
          }`}
        >
          <Eye className="w-4 h-4" /> Parent View
        </button>
        {isAdmin && (
          <button
            onClick={() => setTab('admin')}
            className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-semibold cursor-pointer ${
              tab === 'admin' ? 'bg-[#2055A5] text-white' : 'bg-white border border-slate-200 text-[#475569]'
            }`}
          >
            <ShieldCheck className="w-4 h-4" /> Admin &amp; Moderation
          </button>
        )}
      </div>

      {tab === 'teacher' && (
        <div className="space-y-4">
          <StatusNotice tone="info">
            Teachers can only view read-only snapshots for students who explicitly added their email address in Profile → Teacher &amp; Parent Sharing.
          </StatusNotice>
          {teacherShares.length > 0 ? (
            teacherShares.map((s) => renderReadOnlyCard(s, false))
          ) : myTeacherPreviews.length > 0 ? (
            <div className="space-y-3">
              <p className="text-xs font-semibold text-[#2055A5]">Preview of your active Teacher share link(s)</p>
              {myTeacherPreviews.map((s) => renderReadOnlyCard(s, true))}
            </div>
          ) : (
            <EmptyState
              title="No teacher-shared student records"
              description="When a student shares read-only access with your email as a teacher, their progress summary appears here."
            />
          )}
        </div>
      )}

      {tab === 'parent' && (
        <div className="space-y-4">
          <StatusNotice tone="info">
            Parents see study streak, syllabus coverage, and only the optional fields (scores, hours, schedule) that the student chose to share.
          </StatusNotice>
          {parentShares.length > 0 ? (
            parentShares.map((s) => renderReadOnlyCard(s, false))
          ) : myParentPreviews.length > 0 ? (
            <div className="space-y-3">
              <p className="text-xs font-semibold text-[#2055A5]">Preview of your active Parent share link(s)</p>
              {myParentPreviews.map((s) => renderReadOnlyCard(s, true))}
            </div>
          ) : (
            <EmptyState
              title="No parent-shared student records"
              description="Ask the student to add your email in Profile → Teacher & Parent Sharing to view read-only progress."
            />
          )}
        </div>
      )}

      {tab === 'admin' && isAdmin && (
        <div className="space-y-6">
          <Card className="space-y-4">
            <div className="flex items-center gap-2">
              <ShieldAlert className="w-5 h-5 text-[#2055A5]" />
              <h3 className="font-display text-base font-bold text-[#202938]">
                Moderation Reports ({reports.length})
              </h3>
            </div>
            {reports.length === 0 ? (
              <p className="text-sm text-[#687386]">No reports filed.</p>
            ) : (
              <div className="space-y-3">
                {reports.map((r) => (
                  <div key={r.id} className="border border-slate-200 rounded-xl p-3.5 flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-semibold text-[#2055A5] uppercase">{r.targetType}</span>
                        <PriorityBadge
                          tier={r.status === 'open' ? 'High' : r.status === 'reviewed' ? 'Success' : 'Lower'}
                          label={r.status}
                        />
                      </div>
                      <p className="text-sm font-medium text-[#202938] mt-1">{r.reason}</p>
                      <p className="text-xs text-[#687386] font-mono">Target ID: {r.targetId}</p>
                    </div>
                    {r.status === 'open' && (
                      <div className="flex gap-2">
                        <button
                          onClick={() => handleReportStatus(r.id, 'reviewed')}
                          className="px-3 py-1.5 rounded-lg bg-[#DCFCE7] text-[#166534] text-xs font-semibold cursor-pointer"
                        >
                          Mark Reviewed
                        </button>
                        <button
                          onClick={() => handleReportStatus(r.id, 'dismissed')}
                          className="px-3 py-1.5 rounded-lg bg-slate-100 text-[#475569] text-xs font-semibold cursor-pointer"
                        >
                          Dismiss
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </Card>

          <Card className="space-y-4">
            <h3 className="font-display text-base font-bold text-[#202938]">
              Community Q&amp;A Verification Queue
            </h3>
            <p className="text-xs text-[#687386]">
              Inspect student or AI-suggested answers and mark verified explanations as &quot;Checked by Teacher&quot; or &quot;Checked by Moderator&quot;.
            </p>
            {communityQuestions.length === 0 ? (
              <p className="text-sm text-[#687386]">No community questions posted yet.</p>
            ) : (
              <div className="space-y-3">
                {communityQuestions.map((q) => (
                  <div key={q.id} className="border border-slate-200 rounded-xl p-4 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <span className="text-xs font-semibold text-[#2055A5]">{q.subjectName}</span>
                        <h4 className="font-semibold text-sm text-[#202938]">{q.title}</h4>
                      </div>
                      <div className="flex items-center gap-2">
                        <SecondaryButton
                          onClick={() => loadAnswersForQuestion(q.id)}
                          className="py-1 px-2.5 text-xs"
                        >
                          Load Answers ({q.answerCount})
                        </SecondaryButton>
                        <button
                          onClick={() => handleFlagOrDeleteQuestion(q, 'flagged')}
                          className="px-2.5 py-1 rounded-lg bg-amber-100 text-amber-800 text-xs font-semibold cursor-pointer"
                        >
                          Flag
                        </button>
                        <button
                          onClick={() => handleFlagOrDeleteQuestion(q, 'delete')}
                          className="px-2.5 py-1 rounded-lg bg-red-100 text-red-700 text-xs font-semibold cursor-pointer"
                        >
                          Delete
                        </button>
                      </div>
                    </div>
                    {selectedQAnswers[q.id] && (
                      <div className="space-y-2 pl-3 border-l-2 border-slate-200">
                        {selectedQAnswers[q.id].length === 0 ? (
                          <p className="text-xs text-[#687386]">No answers yet.</p>
                        ) : (
                          selectedQAnswers[q.id].map((ans) => (
                            <div key={ans.id} className="bg-[#F5F7FB] rounded-xl p-3 space-y-2">
                              <div className="flex flex-wrap items-center justify-between gap-2">
                                <span className="text-xs font-semibold text-[#202938]">
                                  {ans.authorName} · {ans.verificationLabel}
                                </span>
                                <div className="flex gap-2">
                                  <button
                                    onClick={() => handleVerifyAnswer(q.id, ans.id, 'Checked by Teacher')}
                                    className="px-2 py-1 rounded bg-[#DCFCE7] text-[#166534] text-[11px] font-semibold cursor-pointer"
                                  >
                                    Checked by Teacher
                                  </button>
                                  <button
                                    onClick={() => handleVerifyAnswer(q.id, ans.id, 'Checked by Moderator')}
                                    className="px-2 py-1 rounded bg-[#EAF1FF] text-[#2055A5] text-[11px] font-semibold cursor-pointer"
                                  >
                                    Checked by Moderator
                                  </button>
                                </div>
                              </div>
                              <p className="text-xs text-[#475569]">{ans.body}</p>
                            </div>
                          ))
                        )}
                      </div>
                    )}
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
