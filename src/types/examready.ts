export type UserRole = 'student' | 'teacher' | 'parent' | 'admin';

export type PreparationLevel = 'Just starting' | 'Some done' | 'Mostly done' | 'Revising';

export type TopicStatus = 'Not Started' | 'In Progress' | 'Studied' | 'Needs Revision' | 'Mastered';

export type DifficultyLevel = 'Easy' | 'Medium' | 'Hard';

export interface UserProfile {
  uid: string;
  displayName: string;
  email: string;
  role: UserRole;
  examCategory?: string;
  board?: string;
  classLevel?: string;
  group?: string;
  examDate?: string;
  examYear?: number;
  dailyHours?: number;
  targetMarks?: number;
  language?: 'en' | 'ur';
  textSize?: 'normal' | 'large';
  onboardingCompleted: boolean;
  socialEnabled: boolean;
  studyStreak?: number;
  reminderTime?: string;
  quietHoursEnabled?: boolean;
  surpriseEnabled?: boolean;
  surpriseDailyMax?: number;
  createdAt?: any;
  updatedAt?: any;
}

export interface SubjectRecord {
  id: string;
  ownerId: string;
  name: string;
  color: string;
  examDate?: string;
  targetMarks?: number;
  preparationLevel: PreparationLevel;
  createdAt?: any;
  updatedAt?: any;
}

export interface TopicRecord {
  id: string;
  ownerId: string;
  subjectId: string;
  subjectName: string;
  chapterNumber?: number;
  name: string;
  description?: string;
  difficulty: DifficultyLevel;
  estimatedMinutes: number;
  actualMinutes?: number;
  historicalMarks: number;
  frequencyCount: number;
  totalPapersAnalyzed: number;
  status: TopicStatus;
  confidenceRating?: number;
  masteryScore: number;
  lastQuizScore?: number;
  lastWrittenScore?: number;
  sm2Interval?: number;
  sm2EaseFactor?: number;
  sm2Repetitions?: number;
  nextRevisionAt?: string;
  lastRevisedAt?: string;
  weakConcepts?: string[];
  keyPoints?: string[];
  createdAt?: any;
  updatedAt?: any;
}

export interface PriorityResult {
  topic: TopicRecord;
  score: number;
  tier: 'High' | 'Medium' | 'Lower';
  reason: string;
  breakdown: {
    historicalWeight: number;
    weaknessWeight: number;
    urgencyWeight: number;
    revisionWeight: number;
    efficiencyWeight: number;
  };
}

export interface StudyPlanItem {
  id: string;
  ownerId: string;
  subjectId?: string;
  subjectName: string;
  topicId?: string;
  topicName: string;
  scheduledDate: string;
  scheduledTime?: string;
  durationMinutes: number;
  type: 'study' | 'revision' | 'quiz' | 'paper';
  status: 'planned' | 'in_progress' | 'done' | 'missed';
  priorityScore?: number;
  reason?: string;
  createdAt?: any;
  updatedAt?: any;
}

export interface StudySessionRecord {
  id: string;
  ownerId: string;
  subjectName: string;
  topicId?: string;
  topicName: string;
  durationMinutes: number;
  mode: 'pomodoro' | 'custom';
  createdAt?: any;
}

export interface QuestionBankItem {
  id: string;
  subjectName: string;
  chapterName: string;
  subtopic?: string;
  type: 'MCQ' | 'Short' | 'Long' | 'Numerical';
  questionText: string;
  options?: string[];
  correctIndex?: number;
  explanation?: string;
  commonMistake?: string;
  modelAnswer: string;
  markingScheme?: { point: string; marks: number }[];
  marks: number;
  sourceType: 'Past paper' | 'AI-drafted';
  boardYear?: string;
  yearsAsked?: number[];
  likelihood?: 'High' | 'Medium' | 'Lower';
}

export interface QuizAttemptRecord {
  id: string;
  ownerId: string;
  title: string;
  mode: 'chapter_quiz' | 'past_paper' | 'mock_test' | 'custom_test' | 'guess_paper' | 'surprise_recall';
  subjectName: string;
  topicId?: string;
  score: number;
  totalMarks: number;
  percentage: number;
  correctCount?: number;
  incorrectCount?: number;
  unattemptedCount?: number;
  timeTakenSeconds?: number;
  weakTopics?: string[];
  createdAt?: any;
}

export interface RubricCriterion {
  criterion: string;
  maxMarks: number;
  awardedMarks: number;
  comment: string;
}

export interface AnswerEvaluationRecord {
  id: string;
  ownerId: string;
  examType?: string;
  board?: string;
  subjectName: string;
  chapterName?: string;
  questionText: string;
  extractedHandwriting?: string;
  totalMarks: number;
  estimatedMarks: number;
  rubricBreakdown?: RubricCriterion[];
  correctPoints?: string[];
  missedPoints?: string[];
  incorrectPoints?: string[];
  examinerExpectations?: string;
  improvementTips?: string[];
  modelAnswer?: string;
  createdAt?: any;
}

export interface AiTutorSessionRecord {
  id: string;
  ownerId: string;
  subjectName: string;
  chapterName?: string;
  questionType?: string;
  extractedQuestion: string;
  conceptRequired?: string;
  steps?: string[];
  finalAnswer: string;
  commonMistakes?: string[];
  similarQuestion?: string;
  createdAt?: any;
}

export interface ExtractedPaperQuestion {
  type: 'MCQ' | 'Short' | 'Long' | 'Numerical';
  questionText: string;
  chapterOrTopic: string;
  marks: number;
  options?: string[];
  modelAnswer: string;
}

export interface PastPaperRecord {
  id: string;
  ownerId: string;
  board: string;
  examType?: string;
  subjectName: string;
  year: number;
  paperType?: 'Annual' | 'Supplementary' | 'Entry Test';
  title: string;
  totalMarks: number;
  questionsCount?: number;
  extractedQuestions?: ExtractedPaperQuestion[];
  topicCounts?: Record<string, number>;
  status?: string;
  createdAt?: any;
}

export interface NotificationRecord {
  id: string;
  ownerId: string;
  category: 'lesson' | 'test' | 'revision' | 'recall' | 'challenge' | 'community' | 'progress';
  title: string;
  body: string;
  actionRoute?: string;
  read: boolean;
  createdAt?: any;
}

export interface FriendRequestRecord {
  id: string;
  fromUid: string;
  fromName: string;
  toUid: string;
  toName: string;
  status: 'pending' | 'accepted' | 'rejected' | 'blocked';
  createdAt?: any;
  updatedAt?: any;
}

export interface ChallengeRecord {
  id: string;
  creatorId: string;
  creatorName: string;
  opponentId: string;
  opponentName: string;
  subjectName: string;
  topicName: string;
  questions?: {
    question: string;
    options: string[];
    correctIndex: number;
    explanation: string;
  }[];
  creatorScore?: number;
  creatorTimeSeconds?: number;
  creatorCompleted: boolean;
  opponentScore?: number;
  opponentTimeSeconds?: number;
  opponentCompleted: boolean;
  status: 'pending' | 'active' | 'completed';
  createdAt?: any;
  updatedAt?: any;
}

export interface CommunityQuestionRecord {
  id: string;
  authorId: string;
  authorName: string;
  subjectName: string;
  chapterName?: string;
  topicName?: string;
  title: string;
  body: string;
  status: 'open' | 'answered' | 'flagged';
  answerCount: number;
  createdAt?: any;
  updatedAt?: any;
}

export interface CommunityAnswerRecord {
  id: string;
  questionId: string;
  authorId: string;
  authorName: string;
  body: string;
  verificationLabel:
    | 'Checked by Teacher'
    | 'Checked by Moderator'
    | 'Student Answer - Not Checked'
    | 'AI Suggested Answer - Not Verified';
  createdAt?: any;
  updatedAt?: any;
}

export interface SharedAccessRecord {
  id: string;
  studentId: string;
  studentName: string;
  viewerEmail: string;
  viewerRole: 'teacher' | 'parent';
  shareScores: boolean;
  shareStudyHours: boolean;
  shareWeakTopics: boolean;
  shareSchedule: boolean;
  active: boolean;
  snapshot?: {
    board?: string;
    classLevel?: string;
    examDate?: string;
    syllabusCoveredPct?: number;
    studyStreak?: number;
    totalHoursThisWeek?: number;
    averageQuizScore?: number;
    averageWrittenScore?: number;
    weakTopics?: { name: string; subject: string; mastery: number }[];
    upcomingSessions?: { topicName: string; scheduledDate: string; type: string }[];
    updatedLabel?: string;
  };
  createdAt?: any;
  updatedAt?: any;
}

export interface ModerationReportRecord {
  id: string;
  reporterId: string;
  targetType: 'question' | 'answer' | 'user' | 'paper';
  targetId: string;
  reason: string;
  status: 'open' | 'reviewed' | 'dismissed';
  createdAt?: any;
}
