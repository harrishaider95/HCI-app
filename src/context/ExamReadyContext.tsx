import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { User, onAuthStateChanged } from 'firebase/auth';
import {
  collection,
  doc,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  deleteDoc,
} from 'firebase/firestore';
import { auth, db, handleFirestoreError, OperationType, testConnection } from '../lib/firebase';
import {
  AiTutorSessionRecord,
  AnswerEvaluationRecord,
  ChallengeRecord,
  CommunityQuestionRecord,
  FriendRequestRecord,
  NotificationRecord,
  PastPaperRecord,
  QuizAttemptRecord,
  SharedAccessRecord,
  StudyPlanItem,
  StudySessionRecord,
  SubjectRecord,
  TopicRecord,
  UserProfile,
  PreparationLevel,
} from '../types/examready';
import {
  GROUP_SUBJECTS,
  SAMPLE_PAST_PAPERS_SEED,
  SAMPLE_TOPICS_BY_SUBJECT,
} from '../data/examTemplates';
import {
  generateStudySchedule,
  rankTopicsByPriority,
  updateTopicMasteryAndSM2,
} from '../lib/engines';

interface OnboardingInput {
  examCategory: string;
  board: string;
  classLevel: string;
  group: string;
  examDate: string;
  examYear: number;
  dailyHours: number;
  targetMarks: number;
  reminderTime: string;
  subjects: { name: string; color: string; targetMarks: number; preparationLevel: PreparationLevel }[];
}

interface ExamReadyContextValue {
  user: User | null;
  authReady: boolean;
  isOnline: boolean;
  isAdmin: boolean;
  profile: UserProfile | null;
  subjects: SubjectRecord[];
  topics: TopicRecord[];
  studyPlan: StudyPlanItem[];
  studySessions: StudySessionRecord[];
  quizAttempts: QuizAttemptRecord[];
  answerEvaluations: AnswerEvaluationRecord[];
  aiTutorSessions: AiTutorSessionRecord[];
  pastPapers: PastPaperRecord[];
  notifications: NotificationRecord[];
  friendRequests: FriendRequestRecord[];
  challenges: ChallengeRecord[];
  communityQuestions: CommunityQuestionRecord[];
  sharedAccessList: SharedAccessRecord[];
  activeRecallTopic: TopicRecord | null;
  isExamSessionActive: boolean;
  setIsExamSessionActive: (v: boolean) => void;
  triggerQuickRecall: (topic?: TopicRecord) => void;
  dismissQuickRecall: () => void;
  completeOnboarding: (input: OnboardingInput) => Promise<void>;
  updateProfileFields: (fields: Partial<UserProfile>) => Promise<void>;
  addSubject: (name: string, color: string, targetMarks: number, examDate?: string) => Promise<string>;
  deleteSubject: (subjectId: string) => Promise<void>;
  addTopic: (topic: Omit<TopicRecord, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<string>;
  updateTopic: (topicId: string, fields: Partial<TopicRecord>) => Promise<void>;
  deleteTopic: (topicId: string) => Promise<void>;
  applyLearningSignal: (
    topicId: string,
    signal: { quizScorePct?: number; writtenScorePct?: number; recallCorrect?: boolean; confidenceRating?: number }
  ) => Promise<void>;
  markPlanItemStatus: (itemId: string, status: StudyPlanItem['status']) => Promise<void>;
  addPlanSession: (item: Omit<StudyPlanItem, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => Promise<void>;
  rebuildStudyPlan: (overrideDailyHours?: number) => Promise<void>;
  logStudySession: (subjectName: string, topicId: string | undefined, topicName: string, durationMinutes: number, mode: 'pomodoro' | 'custom') => Promise<void>;
  recordQuizAttempt: (attempt: Omit<QuizAttemptRecord, 'id' | 'ownerId' | 'createdAt'>) => Promise<void>;
  createNotification: (notif: Omit<NotificationRecord, 'id' | 'ownerId' | 'createdAt'>) => Promise<void>;
  markNotificationRead: (notifId: string) => Promise<void>;
  markAllNotificationsRead: () => Promise<void>;
  syncSharedSnapshots: () => Promise<void>;
}

const ExamReadyContext = createContext<ExamReadyContextValue | null>(null);

export function useExamReady() {
  const ctx = useContext(ExamReadyContext);
  if (!ctx) throw new Error('useExamReady must be used inside ExamReadyProvider');
  return ctx;
}

export function ExamReadyProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [isOnline, setIsOnline] = useState(() => (typeof navigator !== 'undefined' ? navigator.onLine : true));
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [subjects, setSubjects] = useState<SubjectRecord[]>([]);
  const [topics, setTopics] = useState<TopicRecord[]>([]);
  const [studyPlan, setStudyPlan] = useState<StudyPlanItem[]>([]);
  const [studySessions, setStudySessions] = useState<StudySessionRecord[]>([]);
  const [quizAttempts, setQuizAttempts] = useState<QuizAttemptRecord[]>([]);
  const [answerEvaluations, setAnswerEvaluations] = useState<AnswerEvaluationRecord[]>([]);
  const [aiTutorSessions, setAiTutorSessions] = useState<AiTutorSessionRecord[]>([]);
  const [pastPapers, setPastPapers] = useState<PastPaperRecord[]>([]);
  const [notifications, setNotifications] = useState<NotificationRecord[]>([]);
  const [friendRequests, setFriendRequests] = useState<FriendRequestRecord[]>([]);
  const [challenges, setChallenges] = useState<ChallengeRecord[]>([]);
  const [communityQuestions, setCommunityQuestions] = useState<CommunityQuestionRecord[]>([]);
  const [sharedAccessList, setSharedAccessList] = useState<SharedAccessRecord[]>([]);
  const [activeRecallTopic, setActiveRecallTopic] = useState<TopicRecord | null>(null);
  const [isExamSessionActive, setIsExamSessionActive] = useState(false);

  useEffect(() => {
    testConnection();
    const onOnline = () => setIsOnline(true);
    const onOffline = () => setIsOnline(false);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    const unsub = onAuthStateChanged(auth, (u) => {
      setUser(u);
      setAuthReady(true);
    });
    return () => {
      unsub();
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  useEffect(() => {
    if (!authReady || !user || !user.emailVerified) {
      setProfile(null);
      setSubjects([]);
      setTopics([]);
      setStudyPlan([]);
      setStudySessions([]);
      setQuizAttempts([]);
      setAnswerEvaluations([]);
      setAiTutorSessions([]);
      setPastPapers([]);
      setNotifications([]);
      setFriendRequests([]);
      setChallenges([]);
      setCommunityQuestions([]);
      setSharedAccessList([]);
      return;
    }

    const uid = user.uid;
    const unsubs: (() => void)[] = [];

    // Ensure user profile doc exists on verified login
    const userRef = doc(db, 'users', uid);
    unsubs.push(
      onSnapshot(
        userRef,
        async (snap) => {
          if (!snap.exists()) {
            try {
              await setDoc(userRef, {
                uid,
                displayName: user.displayName || user.email?.split('@')[0] || 'Student',
                email: user.email || '',
                role: 'student',
                onboardingCompleted: false,
                socialEnabled: false,
                language: 'en',
                textSize: 'normal',
                dailyHours: 3,
                targetMarks: 450,
                studyStreak: 1,
                reminderTime: '6:00 PM',
                quietHoursEnabled: true,
                surpriseEnabled: true,
                surpriseDailyMax: 2,
                createdAt: serverTimestamp(),
                updatedAt: serverTimestamp(),
              });
            } catch (err) {
              handleFirestoreError(err, OperationType.CREATE, `users/${uid}`);
            }
          } else {
            setProfile(snap.data() as UserProfile);
          }
        },
        (err) => handleFirestoreError(err, OperationType.GET, `users/${uid}`)
      )
    );

    const subListener = <T,>(
      pathStr: string,
      setter: React.Dispatch<React.SetStateAction<T[]>>,
      orderField?: string
    ) => {
      const colRef = collection(db, `users/${uid}/${pathStr}`);
      const q = orderField ? query(colRef, orderBy(orderField, 'desc')) : colRef;
      unsubs.push(
        onSnapshot(
          q,
          (snap) => {
            setter(snap.docs.map((d) => ({ id: d.id, ...(d.data() as any) })));
          },
          (err) => handleFirestoreError(err, OperationType.LIST, `users/${uid}/${pathStr}`)
        )
      );
    };

    subListener<SubjectRecord>('subjects', setSubjects);
    subListener<TopicRecord>('topics', setTopics);
    subListener<StudyPlanItem>('studyPlan', setStudyPlan);
    subListener<StudySessionRecord>('studySessions', setStudySessions, 'createdAt');
    subListener<QuizAttemptRecord>('quizAttempts', setQuizAttempts, 'createdAt');
    subListener<AnswerEvaluationRecord>('answerEvaluations', setAnswerEvaluations, 'createdAt');
    subListener<AiTutorSessionRecord>('aiTutorSessions', setAiTutorSessions, 'createdAt');
    subListener<PastPaperRecord>('pastPapers', setPastPapers, 'year');
    subListener<NotificationRecord>('notifications', setNotifications, 'createdAt');

    unsubs.push(
      onSnapshot(
        query(collection(db, 'sharedAccess'), where('studentId', '==', uid)),
        (snap) => setSharedAccessList(snap.docs.map((d) => d.data() as SharedAccessRecord)),
        (err) => handleFirestoreError(err, OperationType.LIST, 'sharedAccess')
      )
    );

    unsubs.push(
      onSnapshot(
        query(collection(db, 'friendRequests'), where('fromUid', '==', uid)),
        (snap) => {
          const outgoing = snap.docs.map((d) => d.data() as FriendRequestRecord);
          setFriendRequests((prev) => {
            const incoming = prev.filter((r) => r.toUid === uid);
            return [...outgoing, ...incoming];
          });
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'friendRequests')
      )
    );

    unsubs.push(
      onSnapshot(
        query(collection(db, 'friendRequests'), where('toUid', '==', uid)),
        (snap) => {
          const incoming = snap.docs.map((d) => d.data() as FriendRequestRecord);
          setFriendRequests((prev) => {
            const outgoing = prev.filter((r) => r.fromUid === uid);
            return [...outgoing, ...incoming];
          });
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'friendRequests')
      )
    );

    unsubs.push(
      onSnapshot(
        query(collection(db, 'challenges'), where('creatorId', '==', uid)),
        (snap) => {
          const created = snap.docs.map((d) => d.data() as ChallengeRecord);
          setChallenges((prev) => {
            const received = prev.filter((c) => c.opponentId === uid && c.creatorId !== uid);
            return [...created, ...received];
          });
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'challenges')
      )
    );

    unsubs.push(
      onSnapshot(
        query(collection(db, 'challenges'), where('opponentId', '==', uid)),
        (snap) => {
          const received = snap.docs.map((d) => d.data() as ChallengeRecord);
          setChallenges((prev) => {
            const created = prev.filter((c) => c.creatorId === uid);
            return [...created, ...received];
          });
        },
        (err) => handleFirestoreError(err, OperationType.LIST, 'challenges')
      )
    );

    unsubs.push(
      onSnapshot(
        query(collection(db, 'communityQuestions'), where('status', 'in', ['open', 'answered', 'flagged'])),
        (snap) => setCommunityQuestions(snap.docs.map((d) => d.data() as CommunityQuestionRecord)),
        (err) => handleFirestoreError(err, OperationType.LIST, 'communityQuestions')
      )
    );

    return () => unsubs.forEach((fn) => fn());
  }, [authReady, user]);

  const isAdmin = useMemo(() => {
    return Boolean(user?.emailVerified && (user.email === 'harrishaider95@gmail.com' || profile?.role === 'admin'));
  }, [user, profile]);

  const makeId = (prefix: string) =>
    `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`.replace(/[^a-zA-Z0-9_-]/g, '');

  const stripUndefined = <T extends Record<string, any>>(obj: T): Partial<T> => {
    const clean: Record<string, any> = {};
    for (const [key, val] of Object.entries(obj)) {
      if (val !== undefined) {
        clean[key] = val;
      }
    }
    return clean as Partial<T>;
  };

  const updateProfileFields = async (fields: Partial<UserProfile>) => {
    if (!user) return;
    const ref = doc(db, 'users', user.uid);
    try {
      await updateDoc(ref, { ...stripUndefined(fields), updatedAt: serverTimestamp() });
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, `users/${user.uid}`);
    }
  };

  const completeOnboarding = async (input: OnboardingInput) => {
    if (!user) return;
    const uid = user.uid;
    try {
      const batch = writeBatch(db);
      const userRef = doc(db, 'users', uid);
      batch.update(userRef, {
        examCategory: input.examCategory,
        board: input.board,
        classLevel: input.classLevel,
        group: input.group,
        examDate: input.examDate,
        examYear: input.examYear,
        dailyHours: input.dailyHours,
        targetMarks: input.targetMarks,
        reminderTime: input.reminderTime,
        onboardingCompleted: true,
        updatedAt: serverTimestamp(),
      });

      const createdTopics: TopicRecord[] = [];
      const fallbackSubjects =
        input.subjects.length > 0
          ? input.subjects
          : (GROUP_SUBJECTS[input.group] || GROUP_SUBJECTS['Pre-Engineering']).map((s) => ({
              ...s,
              preparationLevel: 'Some done' as PreparationLevel,
            }));

      for (const sub of fallbackSubjects) {
        const subId = makeId(`sub_${sub.name.toLowerCase().replace(/[^a-z0-9]/g, '')}`);
        const subRef = doc(db, `users/${uid}/subjects`, subId);
        batch.set(subRef, {
          id: subId,
          ownerId: uid,
          name: sub.name,
          color: sub.color,
          examDate: input.examDate,
          targetMarks: sub.targetMarks,
          preparationLevel: sub.preparationLevel,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });

        const templates = SAMPLE_TOPICS_BY_SUBJECT[sub.name] || [
          {
            subjectName: sub.name,
            chapterNumber: 1,
            name: `${sub.name} Core Concepts`,
            description: `Foundational topics for ${sub.name}.`,
            difficulty: 'Medium' as const,
            estimatedMinutes: 45,
            historicalMarks: 10,
            frequencyCount: 5,
            totalPapersAnalyzed: 6,
            keyPoints: ['Core definitions and formulas', 'Past-paper numerical problems'],
          },
        ];

        for (const tpl of templates) {
          const topId = makeId(`top_${sub.name.slice(0, 3).toLowerCase()}_ch${tpl.chapterNumber}`);
          const topRef = doc(db, `users/${uid}/topics`, topId);
          const mastery =
            tpl.defaultMastery ??
            (sub.preparationLevel === 'Revising'
              ? 78
              : sub.preparationLevel === 'Mostly done'
              ? 68
              : sub.preparationLevel === 'Some done'
              ? 52
              : 32);

          const topicDoc: TopicRecord = {
            id: topId,
            ownerId: uid,
            subjectId: subId,
            subjectName: sub.name,
            chapterNumber: tpl.chapterNumber,
            name: tpl.name,
            description: tpl.description,
            difficulty: tpl.difficulty,
            estimatedMinutes: tpl.estimatedMinutes,
            actualMinutes: tpl.defaultStatus === 'Studied' ? tpl.estimatedMinutes : 0,
            historicalMarks: tpl.historicalMarks,
            frequencyCount: tpl.frequencyCount,
            totalPapersAnalyzed: tpl.totalPapersAnalyzed,
            status: tpl.defaultStatus ?? 'Not Started',
            confidenceRating: 3,
            masteryScore: mastery,
            ...(tpl.defaultQuizScore !== undefined ? { lastQuizScore: tpl.defaultQuizScore } : {}),
            ...(tpl.weakConcepts ? { weakConcepts: tpl.weakConcepts } : {}),
            keyPoints: tpl.keyPoints,
            sm2Interval: 1,
            sm2EaseFactor: 2.5,
            sm2Repetitions: tpl.defaultStatus === 'Studied' ? 1 : 0,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          };
          createdTopics.push(topicDoc);
          batch.set(topRef, topicDoc);
        }
      }

      // Seed past papers sample dataset
      for (const pp of SAMPLE_PAST_PAPERS_SEED) {
        const ppRef = doc(db, `users/${uid}/pastPapers`, pp.id);
        batch.set(ppRef, {
          ...pp,
          ownerId: uid,
          createdAt: serverTimestamp(),
        });
      }

      // Seed initial constraint-based study plan
      const planSummary = generateStudySchedule(uid, createdTopics, input.dailyHours, input.examDate);
      for (const pItem of planSummary.items.slice(0, 12)) {
        const planRef = doc(db, `users/${uid}/studyPlan`, pItem.id);
        batch.set(planRef, {
          ...pItem,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }

      // Seed welcome notification
      const notifId = makeId('notif_welcome');
      batch.set(doc(db, `users/${uid}/notifications`, notifId), {
        id: notifId,
        ownerId: uid,
        category: 'lesson',
        title: 'Your personalised study plan is ready',
        body: `Built from ${input.board}, ${input.group}, and ${input.dailyHours}h daily capacity. Sample demonstration topics and 2019–2024 past papers are loaded.`,
        actionRoute: '/study',
        read: false,
        createdAt: serverTimestamp(),
      });

      await batch.commit();
    } catch (err) {
      handleFirestoreError(err, OperationType.WRITE, `users/${uid}/onboarding`);
    }
  };

  const addSubject = async (name: string, color: string, targetMarks: number, examDate?: string) => {
    if (!user) throw new Error('Not signed in');
    const id = makeId('sub');
    try {
      await setDoc(doc(db, `users/${user.uid}/subjects`, id), {
        id,
        ownerId: user.uid,
        name: name.trim(),
        color,
        examDate: examDate || profile?.examDate || '2027-01-15',
        targetMarks,
        preparationLevel: 'Just starting',
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      return id;
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/subjects/${id}`);
    }
  };

  const deleteSubject = async (subjectId: string) => {
    if (!user) return;
    try {
      await deleteDoc(doc(db, `users/${user.uid}/subjects`, subjectId));
    } catch (err) {
      handleFirestoreError(err, OperationType.DELETE, `users/${user.uid}/subjects/${subjectId}`);
    }
  };

  const addTopic = async (topic: Omit<TopicRecord, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => {
    if (!user) throw new Error('Not signed in');
    const id = makeId('top');
    try {
      await setDoc(doc(db, `users/${user.uid}/topics`, id), {
        ...stripUndefined(topic),
        id,
        ownerId: user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      return id;
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/topics/${id}`);
    }
  };

  const updateTopic = async (topicId: string, fields: Partial<TopicRecord>) => {
    if (!user) return;
    try {
      await updateDoc(doc(db, `users/${user.uid}/topics`, topicId), {
        ...stripUndefined(fields),
        updatedAt: serverTimestamp(),
      });
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, `users/${user.uid}/topics/${topicId}`);
    }
  };

  const deleteTopic = async (topicId: string) => {
    if (!user) return;
    try {
      await deleteDoc(doc(db, `users/${user.uid}/topics`, topicId));
    } catch (err) {
      handleFirestoreError(err, OperationType.DELETE, `users/${user.uid}/topics/${topicId}`);
    }
  };

  const applyLearningSignal = async (
    topicId: string,
    signal: { quizScorePct?: number; writtenScorePct?: number; recallCorrect?: boolean; confidenceRating?: number }
  ) => {
    if (!user) return;
    const topic = topics.find((t) => t.id === topicId);
    if (!topic) return;
    const updates = updateTopicMasteryAndSM2(topic, signal);
    await updateTopic(topicId, updates);

    if (signal.recallCorrect === false || (signal.writtenScorePct !== undefined && signal.writtenScorePct < 55)) {
      await createNotification({
        category: 'revision',
        title: `Revision recommended: ${topic.name}`,
        body: `Based on your recent performance, mastery was adjusted to ${updates.masteryScore}%. ${topic.name} has been moved up in your study plan.`,
        actionRoute: `/study/topic/${topic.id}`,
        read: false,
      });
    }
  };

  const markPlanItemStatus = async (itemId: string, status: StudyPlanItem['status']) => {
    if (!user) return;
    try {
      await updateDoc(doc(db, `users/${user.uid}/studyPlan`, itemId), {
        status,
        updatedAt: serverTimestamp(),
      });
      if (status === 'missed') {
        const missedItem = studyPlan.find((p) => p.id === itemId);
        // Adaptive rescheduling: schedule a recovery session tomorrow
        if (missedItem) {
          const tomorrow = new Date();
          tomorrow.setDate(tomorrow.getDate() + 1);
          const nextDate = tomorrow.toISOString().slice(0, 10);
          const recoveryId = makeId('plan_rec');
          await setDoc(doc(db, `users/${user.uid}/studyPlan`, recoveryId), {
            id: recoveryId,
            ownerId: user.uid,
            subjectId: missedItem.subjectId || '',
            subjectName: missedItem.subjectName,
            topicId: missedItem.topicId || '',
            topicName: missedItem.topicName,
            scheduledDate: nextDate,
            scheduledTime: '6:00 PM',
            durationMinutes: missedItem.durationMinutes,
            type: missedItem.type,
            status: 'planned',
            priorityScore: (missedItem.priorityScore || 60) + 8,
            reason: `Rescheduled automatically after a missed session on ${missedItem.scheduledDate}.`,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
          await createNotification({
            category: 'lesson',
            title: `Plan adjusted for ${missedItem.topicName}`,
            body: `Missed session moved to ${nextDate} with boosted priority so nothing is lost.`,
            actionRoute: '/study',
            read: false,
          });
        }
      }
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, `users/${user.uid}/studyPlan/${itemId}`);
    }
  };

  const addPlanSession = async (item: Omit<StudyPlanItem, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>) => {
    if (!user) return;
    const id = makeId('plan');
    try {
      await setDoc(doc(db, `users/${user.uid}/studyPlan`, id), {
        ...stripUndefined(item),
        id,
        ownerId: user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/studyPlan/${id}`);
    }
  };

  const rebuildStudyPlan = async (overrideDailyHours?: number) => {
    if (!user) return;
    const uid = user.uid;
    const rawHours = overrideDailyHours ?? profile?.dailyHours ?? 3;
    const hours = Math.min(16, Math.max(0.5, rawHours));
    const summary = generateStudySchedule(uid, topics, hours, profile?.examDate);
    try {
      const batch = writeBatch(db);
      for (const existing of studyPlan) {
        if (existing.status === 'planned' || existing.status === 'in_progress') {
          batch.delete(doc(db, `users/${uid}/studyPlan`, existing.id));
        }
      }
      for (const item of summary.items.slice(0, 14)) {
        batch.set(doc(db, `users/${uid}/studyPlan`, item.id), {
          ...stripUndefined(item),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      }
      if (overrideDailyHours !== undefined) {
        batch.update(doc(db, 'users', uid), { dailyHours: hours, updatedAt: serverTimestamp() });
      }
      await batch.commit();
    } catch (err) {
      handleFirestoreError(err, OperationType.WRITE, `users/${uid}/studyPlan`);
    }
  };

  const logStudySession = async (
    subjectName: string,
    topicId: string | undefined,
    topicName: string,
    durationMinutes: number,
    mode: 'pomodoro' | 'custom'
  ) => {
    if (!user) return;
    const id = makeId('sess');
    try {
      await setDoc(doc(db, `users/${user.uid}/studySessions`, id), {
        id,
        ownerId: user.uid,
        subjectName,
        ...(topicId ? { topicId } : {}),
        topicName,
        durationMinutes,
        mode,
        createdAt: serverTimestamp(),
      });
      if (topicId) {
        const topic = topics.find((t) => t.id === topicId);
        if (topic) {
          await updateTopic(topicId, {
            actualMinutes: (topic.actualMinutes || 0) + durationMinutes,
            status: topic.status === 'Not Started' ? 'In Progress' : topic.status,
          });
        }
      }
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/studySessions/${id}`);
    }
  };

  const recordQuizAttempt = async (attempt: Omit<QuizAttemptRecord, 'id' | 'ownerId' | 'createdAt'>) => {
    if (!user) return;
    const id = makeId('quiz');
    try {
      await setDoc(doc(db, `users/${user.uid}/quizAttempts`, id), {
        ...stripUndefined(attempt),
        id,
        ownerId: user.uid,
        createdAt: serverTimestamp(),
      });
      if (attempt.topicId) {
        await applyLearningSignal(attempt.topicId, { quizScorePct: attempt.percentage });
      }
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/quizAttempts/${id}`);
    }
  };

  const createNotification = async (notif: Omit<NotificationRecord, 'id' | 'ownerId' | 'createdAt'>) => {
    if (!user) return;
    const id = makeId('notif');
    try {
      await setDoc(doc(db, `users/${user.uid}/notifications`, id), {
        ...stripUndefined(notif),
        id,
        ownerId: user.uid,
        createdAt: serverTimestamp(),
      });
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, `users/${user.uid}/notifications/${id}`);
    }
  };

  const markNotificationRead = async (notifId: string) => {
    if (!user) return;
    try {
      await updateDoc(doc(db, `users/${user.uid}/notifications`, notifId), { read: true });
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, `users/${user.uid}/notifications/${notifId}`);
    }
  };

  const markAllNotificationsRead = async () => {
    if (!user) return;
    try {
      const batch = writeBatch(db);
      for (const n of notifications) {
        if (!n.read) {
          batch.update(doc(db, `users/${user.uid}/notifications`, n.id), { read: true });
        }
      }
      await batch.commit();
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, `users/${user.uid}/notifications`);
    }
  };

  const syncSharedSnapshots = async () => {
    if (!user || sharedAccessList.length === 0) return;
    const studiedCount = topics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
    const syllabusCoveredPct = topics.length ? Math.round((studiedCount / topics.length) * 100) : 0;
    const totalHoursThisWeek = Number(
      (studySessions.reduce((a, s) => a + s.durationMinutes, 0) / 60).toFixed(1)
    );
    const avgQuizScore = quizAttempts.length
      ? Math.round(quizAttempts.reduce((a, q) => a + q.percentage, 0) / quizAttempts.length)
      : 0;
    const avgWrittenScore = answerEvaluations.length
      ? Math.round(
          answerEvaluations.reduce((a, e) => a + (e.estimatedMarks / e.totalMarks) * 100, 0) /
            answerEvaluations.length
        )
      : 0;
    const weakTopics = rankTopicsByPriority(topics, profile?.examDate)
      .filter((r) => r.topic.masteryScore < 65)
      .slice(0, 5)
      .map((r) => ({ name: r.topic.name, subject: r.topic.subjectName, mastery: r.topic.masteryScore }));

    try {
      const batch = writeBatch(db);
      for (const sa of sharedAccessList) {
        const snapshot: SharedAccessRecord['snapshot'] = {
          board: profile?.board || '',
          classLevel: profile?.classLevel || '',
          examDate: profile?.examDate || '',
          syllabusCoveredPct,
          studyStreak: profile?.studyStreak || 1,
          updatedLabel: new Date().toLocaleDateString(),
        };
        if (sa.shareStudyHours) snapshot.totalHoursThisWeek = totalHoursThisWeek;
        if (sa.shareScores) {
          snapshot.averageQuizScore = avgQuizScore;
          snapshot.averageWrittenScore = avgWrittenScore;
        }
        if (sa.shareWeakTopics) snapshot.weakTopics = weakTopics;
        if (sa.shareSchedule) {
          snapshot.upcomingSessions = studyPlan
            .filter((p) => p.status !== 'done')
            .slice(0, 5)
            .map((p) => ({ topicName: p.topicName, scheduledDate: p.scheduledDate, type: p.type }));
        }
        batch.update(doc(db, 'sharedAccess', sa.id), {
          snapshot,
          updatedAt: serverTimestamp(),
        });
      }
      await batch.commit();
    } catch (err) {
      handleFirestoreError(err, OperationType.UPDATE, 'sharedAccess');
    }
  };

  const triggerQuickRecall = (topic?: TopicRecord) => {
    if (isExamSessionActive) return;
    if (topic) {
      setActiveRecallTopic(topic);
      return;
    }
    const candidates = topics.filter((t) => t.status === 'Studied' || t.status === 'In Progress' || t.status === 'Needs Revision');
    const pool = candidates.length > 0 ? candidates : topics;
    if (pool.length > 0) {
      const chosen = pool[Math.floor(Math.random() * pool.length)];
      setActiveRecallTopic(chosen);
    }
  };

  const dismissQuickRecall = () => setActiveRecallTopic(null);

  return (
    <ExamReadyContext.Provider
      value={{
        user,
        authReady,
        isOnline,
        isAdmin,
        profile,
        subjects,
        topics,
        studyPlan,
        studySessions,
        quizAttempts,
        answerEvaluations,
        aiTutorSessions,
        pastPapers,
        notifications,
        friendRequests,
        challenges,
        communityQuestions,
        sharedAccessList,
        activeRecallTopic,
        isExamSessionActive,
        setIsExamSessionActive,
        triggerQuickRecall,
        dismissQuickRecall,
        completeOnboarding,
        updateProfileFields,
        addSubject,
        deleteSubject,
        addTopic,
        updateTopic,
        deleteTopic,
        applyLearningSignal,
        markPlanItemStatus,
        addPlanSession,
        rebuildStudyPlan,
        logStudySession,
        recordQuizAttempt,
        createNotification,
        markNotificationRead,
        markAllNotificationsRead,
        syncSharedSnapshots,
      }}
    >
      {children}
    </ExamReadyContext.Provider>
  );
}
