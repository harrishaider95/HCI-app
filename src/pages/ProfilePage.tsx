import React, { useState } from 'react';
import { deleteUser, signOut } from 'firebase/auth';
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from 'firebase/firestore';
import {
  Download,
  Info,
  Lock,
  LogOut,
  RefreshCw,
  Share2,
  Shield,
  Trash2,
  UserCheck,
} from 'lucide-react';
import { auth, db } from '../lib/firebase';
import { useExamReady } from '../context/ExamReadyContext';
import { EXAM_CATEGORIES, GROUP_SUBJECTS } from '../data/examTemplates';
import {
  Card,
  PrimaryButton,
  PriorityBadge,
  SecondaryButton,
  StatusNotice,
} from '../components/UI';

export function ProfilePage() {
  const {
    user,
    profile,
    subjects,
    topics,
    studyPlan,
    studySessions,
    quizAttempts,
    answerEvaluations,
    sharedAccessList,
    updateProfileFields,
    syncSharedSnapshots,
  } = useExamReady();

  const [displayName, setDisplayName] = useState(profile?.displayName || '');
  const [board, setBoard] = useState(profile?.board || 'Punjab (BISE Lahore)');
  const [classLevel, setClassLevel] = useState(profile?.classLevel || 'Part 2 (Class 12)');
  const [group, setGroup] = useState(profile?.group || 'Pre-Engineering');
  const [examDate, setExamDate] = useState(profile?.examDate || '2027-01-15');
  const [dailyHours, setDailyHours] = useState(profile?.dailyHours || 3);
  const [targetMarks, setTargetMarks] = useState(profile?.targetMarks || 450);

  // Sharing form
  const [viewerEmail, setViewerEmail] = useState('');
  const [viewerRole, setViewerRole] = useState<'teacher' | 'parent'>('parent');
  const [shareScores, setShareScores] = useState(false);
  const [shareStudyHours, setShareStudyHours] = useState(true);
  const [shareWeakTopics, setShareWeakTopics] = useState(true);
  const [shareSchedule, setShareSchedule] = useState(false);

  // Modals & messages
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [deleteConfirmEmail, setDeleteConfirmEmail] = useState('');

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setErrorMsg(null);
    try {
      await updateProfileFields({
        displayName: displayName.trim() || profile?.displayName || 'Student',
        board,
        classLevel,
        group,
        examDate,
        dailyHours: Number(dailyHours),
        targetMarks: Number(targetMarks),
      });
      setStatusMsg('Profile and exam details updated.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not save profile.');
    } finally {
      setSaving(false);
    }
  };

  const handleCreateShare = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user) return;
    const cleanEmail = viewerEmail.trim().toLowerCase();
    if (!cleanEmail.includes('@')) {
      setErrorMsg('Enter a valid email address for your teacher or parent.');
      return;
    }
    setSaving(true);
    setErrorMsg(null);
    const id = `sa_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
    try {
      const studiedCount = topics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
      const syllabusCoveredPct = topics.length ? Math.round((studiedCount / topics.length) * 100) : 0;
      const totalHoursThisWeek = Number((studySessions.reduce((a, s) => a + s.durationMinutes, 0) / 60).toFixed(1));
      const avgQuizScore = quizAttempts.length
        ? Math.round(quizAttempts.reduce((a, q) => a + q.percentage, 0) / quizAttempts.length)
        : 0;

      const snapshot: Record<string, any> = {
        board: profile?.board || '',
        classLevel: profile?.classLevel || '',
        examDate: profile?.examDate || '',
        syllabusCoveredPct,
        studyStreak: profile?.studyStreak || 1,
        updatedLabel: new Date().toLocaleDateString(),
      };
      if (shareStudyHours) snapshot.totalHoursThisWeek = totalHoursThisWeek;
      if (shareScores) snapshot.averageQuizScore = avgQuizScore;
      if (shareWeakTopics) {
        snapshot.weakTopics = topics
          .filter((t) => t.masteryScore < 65)
          .slice(0, 4)
          .map((t) => ({ name: t.name, subject: t.subjectName, mastery: t.masteryScore }));
      }
      if (shareSchedule) {
        snapshot.upcomingSessions = studyPlan
          .filter((p) => p.status !== 'done')
          .slice(0, 4)
          .map((p) => ({ topicName: p.topicName, scheduledDate: p.scheduledDate, type: p.type }));
      }

      await setDoc(doc(db, 'sharedAccess', id), {
        id,
        studentId: user.uid,
        studentName: profile?.displayName || 'Student',
        viewerEmail: cleanEmail,
        viewerRole,
        shareScores,
        shareStudyHours,
        shareWeakTopics,
        shareSchedule,
        active: true,
        snapshot,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      setViewerEmail('');
      setStatusMsg(`Read-only ${viewerRole} access granted to ${cleanEmail}.`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not create shared access.');
    } finally {
      setSaving(false);
    }
  };

  const toggleShareActive = async (id: string, active: boolean) => {
    try {
      await updateDoc(doc(db, 'sharedAccess', id), { active, updatedAt: serverTimestamp() });
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not update share status.');
    }
  };

  const revokeShare = async (id: string) => {
    try {
      await deleteDoc(doc(db, 'sharedAccess', id));
      setStatusMsg('Shared access revoked.');
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not revoke shared access.');
    }
  };

  const handleDownloadJson = () => {
    const payload = {
      exportedAt: new Date().toISOString(),
      profile,
      subjects,
      topics,
      studyPlan,
      studySessions,
      quizAttempts,
      answerEvaluations,
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `examready-progress-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const clearUserSubcollections = async (uid: string) => {
    const subcollections = [
      'subjects',
      'topics',
      'studyPlan',
      'studySessions',
      'quizAttempts',
      'answerEvaluations',
      'aiTutorSessions',
      'pastPapers',
      'notifications',
    ];
    for (const sub of subcollections) {
      const snap = await getDocs(collection(db, `users/${uid}/${sub}`));
      if (!snap.empty) {
        const batch = writeBatch(db);
        snap.docs.forEach((d) => batch.delete(d.ref));
        await batch.commit();
      }
    }
  };

  const handleResetProgress = async () => {
    if (!user) return;
    setSaving(true);
    setErrorMsg(null);
    try {
      await clearUserSubcollections(user.uid);
      await updateProfileFields({ onboardingCompleted: false, studyStreak: 1 });
      setShowResetConfirm(false);
    } catch (err: any) {
      setErrorMsg(err.message || 'Could not reset progress.');
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteAccount = async () => {
    if (!user || deleteConfirmEmail.trim().toLowerCase() !== (user.email || '').toLowerCase()) {
      setErrorMsg('Please type your exact account email to confirm deletion.');
      return;
    }
    setSaving(true);
    setErrorMsg(null);
    try {
      await clearUserSubcollections(user.uid);
      await deleteDoc(doc(db, 'users', user.uid));
      await deleteUser(user);
    } catch (err: any) {
      setErrorMsg(
        err?.code === 'auth/requires-recent-login'
          ? 'For your security, please log out and log back in before deleting your account.'
          : err.message || 'Could not delete account.'
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="font-display text-2xl font-bold text-[#202938]">Profile, Privacy &amp; Settings</h2>
          <p className="text-sm text-[#687386] mt-0.5">
            {profile?.email} · Role: <span className="capitalize font-medium">{profile?.role || 'student'}</span>
          </p>
        </div>
        <SecondaryButton onClick={() => signOut(auth)}>
          <LogOut className="w-4 h-4" /> Log Out
        </SecondaryButton>
      </div>

      {statusMsg && <StatusNotice tone="success">{statusMsg}</StatusNotice>}
      {errorMsg && <StatusNotice tone="error">{errorMsg}</StatusNotice>}

      <div className="grid lg:grid-cols-12 gap-6">
        {/* Profile & Exam Details */}
        <Card className="lg:col-span-6">
          <h3 className="font-display text-base font-bold text-[#202938] mb-4">Student &amp; Exam Profile</h3>
          <form onSubmit={handleSaveProfile} className="space-y-3.5">
            <div>
              <label className="block text-xs font-semibold text-[#475569] mb-1">Full Name</label>
              <input
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                required
              />
            </div>

            <div className="grid sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Board / Exam</label>
                <select
                  value={board}
                  onChange={(e) => setBoard(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                >
                  {Array.from(new Set(EXAM_CATEGORIES.flatMap((c) => c.boards))).map((b) => (
                    <option key={b} value={b}>{b}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Class / Level</label>
                <input
                  value={classLevel}
                  onChange={(e) => setClassLevel(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div className="grid sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Study Group</label>
                <select
                  value={group}
                  onChange={(e) => setGroup(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                >
                  {Object.keys(GROUP_SUBJECTS).map((g) => (
                    <option key={g} value={g}>{g}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Target Exam Date</label>
                <input
                  type="date"
                  value={examDate}
                  onChange={(e) => setExamDate(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <div className="grid sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Daily Study Hours</label>
                <input
                  type="number"
                  min={0.5}
                  max={16}
                  step={0.5}
                  value={dailyHours}
                  onChange={(e) => setDailyHours(Number(e.target.value))}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Target Marks</label>
                <input
                  type="number"
                  min={50}
                  max={2000}
                  value={targetMarks}
                  onChange={(e) => setTargetMarks(Number(e.target.value))}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <PrimaryButton type="submit" disabled={saving}>
              Save Profile Changes
            </PrimaryButton>
          </form>
        </Card>

        {/* Language, Accessibility & Privacy Controls */}
        <div className="lg:col-span-6 space-y-6">
          <Card className="space-y-4">
            <h3 className="font-display text-base font-bold text-[#202938]">Language &amp; Reading Comfort</h3>
            <div className="grid sm:grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Navigation Language</label>
                <select
                  value={profile?.language || 'en'}
                  onChange={(e) => updateProfileFields({ language: e.target.value as 'en' | 'ur' })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                >
                  <option value="en">English</option>
                  <option value="ur">اردو (Urdu Labels)</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-semibold text-[#475569] mb-1">Text Size</label>
                <select
                  value={profile?.textSize || 'normal'}
                  onChange={(e) => updateProfileFields({ textSize: e.target.value as 'normal' | 'large' })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                >
                  <option value="normal">Normal (Default)</option>
                  <option value="large">Large (Easy Reading)</option>
                </select>
              </div>
            </div>
          </Card>

          <Card className="space-y-4">
            <div className="flex items-center gap-2">
              <Shield className="w-5 h-5 text-[#2055A5]" />
              <h3 className="font-display text-base font-bold text-[#202938]">Privacy Dashboard</h3>
            </div>
            <label className="flex items-center justify-between gap-3 py-2 border-b border-slate-100 cursor-pointer">
              <div>
                <p className="text-sm font-medium text-[#202938]">Community &amp; Friend Challenges</p>
                <p className="text-xs text-[#687386]">Off by default. Requires explicit opt-in.</p>
              </div>
              <input
                type="checkbox"
                checked={profile?.socialEnabled ?? false}
                onChange={(e) => updateProfileFields({ socialEnabled: e.target.checked })}
                className="w-4 h-4 accent-[#2055A5]"
              />
            </label>
            <div className="text-xs text-[#475569] space-y-1.5">
              <p className="flex items-center gap-2"><Lock className="w-3.5 h-3.5 text-[#15803D]" /> Study sessions, AI Tutor chats &amp; handwritten scans are private to your account.</p>
              <p className="flex items-center gap-2"><Lock className="w-3.5 h-3.5 text-[#15803D]" /> No public directory or global leaderboard exists.</p>
              <p className="flex items-center gap-2"><UserCheck className="w-3.5 h-3.5 text-[#2055A5]" /> Shared Teacher/Parent portals: {sharedAccessList.filter((s) => s.active).length} active.</p>
            </div>
          </Card>
        </div>
      </div>

      {/* Teacher & Parent Read-Only Sharing Manager */}
      <Card className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Share2 className="w-5 h-5 text-[#2055A5]" />
            <h3 className="font-display text-base font-bold text-[#202938]">Teacher &amp; Parent Read-Only Sharing</h3>
          </div>
          {sharedAccessList.length > 0 && (
            <SecondaryButton onClick={() => syncSharedSnapshots()} className="py-1.5 px-3 text-xs">
              <RefreshCw className="w-3.5 h-3.5" /> Sync Latest Snapshot
            </SecondaryButton>
          )}
        </div>

        <form onSubmit={handleCreateShare} className="grid md:grid-cols-12 gap-3 items-end bg-[#F5F7FB] rounded-xl p-4">
          <div className="md:col-span-4">
            <label className="block text-xs font-semibold text-[#475569] mb-1">Teacher or Parent Email</label>
            <input
              type="email"
              value={viewerEmail}
              onChange={(e) => setViewerEmail(e.target.value)}
              placeholder="parent@example.com"
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
              required
            />
          </div>
          <div className="md:col-span-2">
            <label className="block text-xs font-semibold text-[#475569] mb-1">Role</label>
            <select
              value={viewerRole}
              onChange={(e) => setViewerRole(e.target.value as 'teacher' | 'parent')}
              className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="parent">Parent</option>
              <option value="teacher">Teacher</option>
            </select>
          </div>
          <div className="md:col-span-4 flex flex-wrap gap-3 text-xs text-[#202938] pb-2">
            <label className="inline-flex items-center gap-1.5 cursor-pointer">
              <input type="checkbox" checked={shareScores} onChange={(e) => setShareScores(e.target.checked)} className="accent-[#2055A5]" /> Scores
            </label>
            <label className="inline-flex items-center gap-1.5 cursor-pointer">
              <input type="checkbox" checked={shareStudyHours} onChange={(e) => setShareStudyHours(e.target.checked)} className="accent-[#2055A5]" /> Hours
            </label>
            <label className="inline-flex items-center gap-1.5 cursor-pointer">
              <input type="checkbox" checked={shareWeakTopics} onChange={(e) => setShareWeakTopics(e.target.checked)} className="accent-[#2055A5]" /> Weak Topics
            </label>
            <label className="inline-flex items-center gap-1.5 cursor-pointer">
              <input type="checkbox" checked={shareSchedule} onChange={(e) => setShareSchedule(e.target.checked)} className="accent-[#2055A5]" /> Schedule
            </label>
          </div>
          <div className="md:col-span-2">
            <PrimaryButton type="submit" disabled={saving} className="w-full">Grant Access</PrimaryButton>
          </div>
        </form>

        {sharedAccessList.length > 0 && (
          <div className="space-y-2">
            {sharedAccessList.map((sa) => (
              <div key={sa.id} className="flex flex-wrap items-center justify-between gap-2 border border-slate-200 rounded-xl p-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-semibold text-[#202938]">{sa.viewerEmail}</span>
                    <PriorityBadge tier={sa.active ? 'Success' : 'Lower'} label={`${sa.viewerRole} · ${sa.active ? 'Active' : 'Paused'}`} />
                  </div>
                  <p className="text-xs text-[#687386] mt-0.5">
                    Sharing: {[
                      sa.shareScores && 'Scores',
                      sa.shareStudyHours && 'Hours',
                      sa.shareWeakTopics && 'Weak topics',
                      sa.shareSchedule && 'Schedule',
                    ].filter(Boolean).join(', ') || 'Summary only'}
                  </p>
                </div>
                <div className="flex items-center gap-2">
                  <SecondaryButton onClick={() => toggleShareActive(sa.id, !sa.active)} className="py-1 px-3 text-xs">
                    {sa.active ? 'Pause' : 'Resume'}
                  </SecondaryButton>
                  <button
                    onClick={() => revokeShare(sa.id)}
                    className="px-3 py-1 rounded-lg bg-red-50 text-[#DC2626] text-xs font-semibold hover:bg-red-100 cursor-pointer"
                  >
                    Revoke
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      {/* Data Export, Reset & Account Deletion */}
      <div className="grid lg:grid-cols-2 gap-6">
        <Card className="space-y-4">
          <h3 className="font-display text-base font-bold text-[#202938]">Your Data &amp; Account Controls</h3>
          <div className="flex flex-wrap gap-3">
            <SecondaryButton onClick={handleDownloadJson}>
              <Download className="w-4 h-4" /> Download Progress JSON
            </SecondaryButton>
            <SecondaryButton onClick={() => setShowResetConfirm(true)}>
              Reset Study Progress
            </SecondaryButton>
            <button
              onClick={() => setShowDeleteConfirm(true)}
              className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-red-50 border border-red-200 text-[#DC2626] text-sm font-semibold hover:bg-red-100 cursor-pointer"
            >
              <Trash2 className="w-4 h-4" /> Delete Account
            </button>
          </div>

          {showResetConfirm && (
            <div className="border border-amber-200 bg-amber-50 rounded-xl p-4 space-y-3">
              <p className="text-sm font-semibold text-[#78350F]">
                Reset all subjects, topics, study plan, and quiz history?
              </p>
              <p className="text-xs text-[#78350F]">
                You will return to the onboarding wizard to choose a fresh exam setup. This cannot be undone.
              </p>
              <div className="flex gap-2">
                <PrimaryButton onClick={handleResetProgress} disabled={saving}>Confirm Reset</PrimaryButton>
                <SecondaryButton onClick={() => setShowResetConfirm(false)}>Cancel</SecondaryButton>
              </div>
            </div>
          )}

          {showDeleteConfirm && (
            <div className="border border-red-200 bg-red-50 rounded-xl p-4 space-y-3">
              <p className="text-sm font-semibold text-[#7F1D1D]">
                Permanently delete your ExamReady account
              </p>
              <p className="text-xs text-[#7F1D1D]">
                Type <strong>{user?.email}</strong> below to confirm deleting all saved progress and your login account.
              </p>
              <input
                value={deleteConfirmEmail}
                onChange={(e) => setDeleteConfirmEmail(e.target.value)}
                placeholder={user?.email || 'Enter your email'}
                className="w-full rounded-xl border border-red-300 bg-white px-3 py-2 text-sm"
              />
              <div className="flex gap-2">
                <button
                  onClick={handleDeleteAccount}
                  disabled={saving}
                  className="px-4 py-2 rounded-xl bg-[#DC2626] text-white text-sm font-semibold hover:bg-red-700 cursor-pointer"
                >
                  Permanently Delete Account
                </button>
                <SecondaryButton onClick={() => setShowDeleteConfirm(false)}>Cancel</SecondaryButton>
              </div>
            </div>
          )}
        </Card>

        <Card className="space-y-3">
          <div className="flex items-center gap-2">
            <Info className="w-5 h-5 text-[#2055A5]" />
            <h3 className="font-display text-base font-bold text-[#202938]">About ExamReady</h3>
          </div>
          <p className="text-sm text-[#475569] leading-relaxed">
            ExamReady is built for Pakistani Board (BISE Punjab, FBISE, KPK, Sindh, Balochistan) and entry-test (MDCAT, ECAT, NUST NET) students. It combines past-paper marks analysis, constraint-based scheduling, SM-2 spaced repetition, Quick Recall, and Gemini AI study assistance.
          </p>
          <p className="text-xs text-[#687386]">
            Important: Predicted papers and AI answer evaluations are learning aids—not official board predictions or official examiner marks.
          </p>
        </Card>
      </div>
    </div>
  );
}
