import { PriorityResult, StudyPlanItem, TopicRecord } from '../types/examready';

export interface PriorityWeights {
  historical: number;
  weakness: number;
  urgency: number;
  revision: number;
  efficiency: number;
}

export const DEFAULT_PRIORITY_WEIGHTS: PriorityWeights = {
  historical: 0.35,
  weakness: 0.30,
  urgency: 0.15,
  revision: 0.15,
  efficiency: 0.05,
};

export function daysUntil(dateStr?: string): number {
  if (!dateStr) return 60;
  const target = new Date(dateStr).getTime();
  if (Number.isNaN(target)) return 60;
  const diff = Math.ceil((target - Date.now()) / (1000 * 60 * 60 * 24));
  return Math.max(diff, 1);
}

/**
 * Intelligent Priority Engine
 * Combines historical marks & paper frequency, student mastery weakness,
 * exam countdown urgency, spaced-repetition revision status, and effort ROI.
 */
export function computeTopicPriority(
  topic: TopicRecord,
  examDate?: string,
  weights: PriorityWeights = DEFAULT_PRIORITY_WEIGHTS
): PriorityResult {
  const days = daysUntil(examDate);
  const maxMarks = 15;
  const marksNorm = Math.min(topic.historicalMarks / maxMarks, 1);
  const freqNorm = topic.totalPapersAnalyzed > 0
    ? Math.min(topic.frequencyCount / topic.totalPapersAnalyzed, 1)
    : 0.5;
  const historicalScore = marksNorm * 0.6 + freqNorm * 0.4;

  const weaknessScore = Math.max(0, Math.min(1, (100 - (topic.masteryScore ?? 0)) / 100));
  const urgencyScore = Math.max(0.15, Math.min(1, 1 - days / 120));

  const nowIso = new Date().toISOString();
  const isOverdueRevision = topic.nextRevisionAt ? topic.nextRevisionAt <= nowIso : false;
  let revisionScore = 0.2;
  if (topic.status === 'Needs Revision' || isOverdueRevision) revisionScore = 1.0;
  else if (topic.status === 'In Progress') revisionScore = 0.65;
  else if (topic.status === 'Not Started') revisionScore = 0.5;
  else if (topic.status === 'Mastered') revisionScore = 0.05;

  const efficiencyScore = Math.min(1, (topic.historicalMarks / Math.max(topic.estimatedMinutes, 15)) * 3.5);

  const rawScore =
    historicalScore * weights.historical +
    weaknessScore * weights.weakness +
    urgencyScore * weights.urgency +
    revisionScore * weights.revision +
    efficiencyScore * weights.efficiency;

  // Move completed/mastered topics to the bottom cleanly unless overdue for revision
  const finalScore =
    topic.status === 'Mastered' || (topic.status === 'Studied' && !isOverdueRevision && topic.masteryScore >= 75)
      ? Math.round(rawScore * 35)
      : Math.round(rawScore * 100);

  const tier: 'High' | 'Medium' | 'Lower' =
    finalScore >= 62 ? 'High' : finalScore >= 42 ? 'Medium' : 'Lower';

  // Build explicit human-readable reason
  const reasons: string[] = [];
  if (topic.totalPapersAnalyzed > 0) {
    reasons.push(`appeared in ${topic.frequencyCount} of ${topic.totalPapersAnalyzed} analysed papers (${topic.historicalMarks} marks)`);
  } else {
    reasons.push(`carries ${topic.historicalMarks} expected marks`);
  }
  if (topic.status === 'Needs Revision' || isOverdueRevision) {
    reasons.push(`revision is due (current mastery ${Math.round(topic.masteryScore)}%)`);
  } else if (typeof topic.lastQuizScore === 'number' && topic.lastQuizScore < 75) {
    reasons.push(`your last quiz score was ${topic.lastQuizScore}%`);
  } else if (topic.status === 'Not Started') {
    reasons.push('you have not started it yet');
  } else {
    reasons.push(`current mastery is ${Math.round(topic.masteryScore)}%`);
  }
  if (days <= 45) {
    reasons.push(`exam is ${days} days away`);
  }

  const reason = `Recommended because it ${reasons.join(', ')}.`;

  return {
    topic,
    score: finalScore,
    tier,
    reason,
    breakdown: {
      historicalWeight: Math.round(historicalScore * weights.historical * 100),
      weaknessWeight: Math.round(weaknessScore * weights.weakness * 100),
      urgencyWeight: Math.round(urgencyScore * weights.urgency * 100),
      revisionWeight: Math.round(revisionScore * weights.revision * 100),
      efficiencyWeight: Math.round(efficiencyScore * weights.efficiency * 100),
    },
  };
}

export function rankTopicsByPriority(topics: TopicRecord[], examDate?: string): PriorityResult[] {
  return topics
    .map((t) => computeTopicPriority(t, examDate))
    .sort((a, b) => {
      const aDone = a.topic.status === 'Mastered' || a.topic.status === 'Studied';
      const bDone = b.topic.status === 'Mastered' || b.topic.status === 'Studied';
      if (aDone !== bDone) return aDone ? 1 : -1;
      return b.score - a.score;
    });
}

export interface SchedulePlanSummary {
  items: Omit<StudyPlanItem, 'createdAt' | 'updatedAt'>[];
  feasible: boolean;
  requiredHours: number;
  availableHours: number;
  strategyComparison: {
    equalDistributionNote: string;
    weightedPriorityNote: string;
    constraintBasedNote: string;
  };
  suggestions: string[];
}

/**
 * Constraint-Based Study Scheduler
 * Respects daily study capacity, exam horizon, topic effort, and a 20% revision buffer.
 */
export function generateStudySchedule(
  ownerId: string,
  topics: TopicRecord[],
  dailyHours: number,
  examDate?: string,
  startDate = new Date()
): SchedulePlanSummary {
  const daysRemaining = Math.min(daysUntil(examDate), 90);
  const effectiveDailyMinutes = Math.max(dailyHours, 0.5) * 60;
  // Reserve 20% capacity for spaced repetition & past-paper practice
  const studyCapacityPerDay = Math.round(effectiveDailyMinutes * 0.8);
  const availableHours = Number(((daysRemaining * effectiveDailyMinutes) / 60).toFixed(1));

  const ranked = rankTopicsByPriority(topics, examDate).filter(
    (r) => r.topic.status !== 'Mastered'
  );

  const requiredMinutes = ranked.reduce((acc, r) => acc + r.topic.estimatedMinutes, 0) * 1.2;
  const requiredHours = Number((requiredMinutes / 60).toFixed(1));
  const feasible = requiredHours <= availableHours;

  const items: Omit<StudyPlanItem, 'createdAt' | 'updatedAt'>[] = [];
  let dayOffset = 0;
  let dayUsedMinutes = 0;

  const runSuffix = `${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`;

  for (let idx = 0; idx < Math.min(ranked.length, 21); idx++) {
    const item = ranked[idx];
    const duration = Math.min(Math.max(Math.round(item.topic.estimatedMinutes), 30), 90);
    if (dayUsedMinutes + duration > studyCapacityPerDay && dayUsedMinutes > 0) {
      dayOffset += 1;
      dayUsedMinutes = 0;
    }
    const d = new Date(startDate);
    d.setDate(d.getDate() + dayOffset);
    const isoDate = d.toISOString().slice(0, 10);

    items.push({
      id: `plan_${runSuffix}_${idx}`.replace(/[^a-zA-Z0-9_-]/g, ''),
      ownerId,
      subjectId: item.topic.subjectId.slice(0, 128),
      subjectName: item.topic.subjectName.slice(0, 100),
      topicId: item.topic.id.slice(0, 128),
      topicName: item.topic.name.slice(0, 160),
      scheduledDate: isoDate,
      scheduledTime: '6:00 PM',
      durationMinutes: duration,
      type: item.topic.status === 'Needs Revision' ? 'revision' : 'study',
      status: dayOffset === 0 ? 'in_progress' : 'planned',
      priorityScore: Math.min(1000, Math.max(0, Math.round(item.score))),
      reason: item.reason.slice(0, 480),
    });

    dayUsedMinutes += duration;
  }

  const suggestions: string[] = [];
  if (!feasible) {
    suggestions.push(`Increase daily study time from ${dailyHours}h to ${Math.ceil(requiredHours / Math.max(daysRemaining, 1) * 2) / 2}h/day.`);
    suggestions.push('Prioritise High-priority chapters first (representing ~70% of historical marks).');
    suggestions.push('Trim lower-frequency chapters into rapid MCQ revision blocks.');
  }

  return {
    items,
    feasible,
    requiredHours,
    availableHours,
    strategyComparison: {
      equalDistributionNote: `Equal distribution would assign ~${Math.round(effectiveDailyMinutes / Math.max(ranked.length, 1))}m/topic regardless of marks.`,
      weightedPriorityNote: 'Weighted-priority orders topics by marks & weakness without capping daily cognitive load.',
      constraintBasedNote: `Constraint-based scheduling (active) caps daily blocks at ${studyCapacityPerDay}m and keeps a 20% revision buffer.`,
    },
    suggestions,
  };
}

/**
 * SM-2 Spaced Repetition + Multi-Signal Mastery Update
 * Integrates quiz scores, written answer marks, Quick Recall checks, and confidence.
 */
export function updateTopicMasteryAndSM2(
  topic: TopicRecord,
  signal: {
    quizScorePct?: number;
    writtenScorePct?: number;
    recallCorrect?: boolean;
    confidenceRating?: number;
  }
): Partial<TopicRecord> {
  const quiz = signal.quizScorePct ?? topic.lastQuizScore ?? topic.masteryScore ?? 50;
  const written = signal.writtenScorePct ?? topic.lastWrittenScore ?? quiz;
  const recall = signal.recallCorrect === undefined ? quiz : signal.recallCorrect ? 95 : 25;
  const conf = ((signal.confidenceRating ?? topic.confidenceRating ?? 3) / 5) * 100;

  let newMastery = Math.round(quiz * 0.40 + written * 0.25 + recall * 0.20 + conf * 0.15);
  if (signal.recallCorrect === false) {
    newMastery = Math.min(newMastery, 58);
  }
  if (signal.writtenScorePct !== undefined && signal.writtenScorePct < 50) {
    newMastery = Math.min(newMastery, 60);
  }

  // SM-2 quality grade (0-5)
  const effectiveScore = signal.recallCorrect === false ? 25 : signal.writtenScorePct ?? signal.quizScorePct ?? newMastery;
  const quality = effectiveScore >= 90 ? 5 : effectiveScore >= 75 ? 4 : effectiveScore >= 60 ? 3 : effectiveScore >= 40 ? 2 : 1;

  let repetitions = topic.sm2Repetitions ?? 0;
  let easeFactor = topic.sm2EaseFactor ?? 2.5;
  let interval = topic.sm2Interval ?? 1;

  if (quality < 3) {
    repetitions = 0;
    interval = 1;
  } else {
    if (repetitions === 0) interval = 1;
    else if (repetitions === 1) interval = 6;
    else interval = Math.round(interval * easeFactor);
    repetitions += 1;
  }

  easeFactor = Math.max(1.3, Number((easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))).toFixed(2)));
  const nextDate = new Date();
  nextDate.setDate(nextDate.getDate() + interval);

  let nextStatus = topic.status;
  if (quality < 3 || newMastery < 60) {
    nextStatus = 'Needs Revision';
  } else if (newMastery >= 85 && repetitions >= 2) {
    nextStatus = 'Mastered';
  } else if (topic.status === 'Not Started') {
    nextStatus = 'Studied';
  }

  const updates: Partial<TopicRecord> = {
    masteryScore: Math.max(0, Math.min(100, newMastery)),
    sm2Interval: interval,
    sm2EaseFactor: easeFactor,
    sm2Repetitions: repetitions,
    lastRevisedAt: new Date().toISOString(),
    nextRevisionAt: nextDate.toISOString(),
    status: nextStatus,
  };

  const nextQuizScore = signal.quizScorePct ?? topic.lastQuizScore;
  if (nextQuizScore !== undefined) {
    updates.lastQuizScore = nextQuizScore;
  }
  const nextWrittenScore = signal.writtenScorePct ?? topic.lastWrittenScore;
  if (nextWrittenScore !== undefined) {
    updates.lastWrittenScore = nextWrittenScore;
  }
  const nextConfidence = signal.confidenceRating ?? topic.confidenceRating;
  if (nextConfidence !== undefined) {
    updates.confidenceRating = nextConfidence;
  }

  return updates;
}

export function computeReadinessScore(
  topics: TopicRecord[],
  quizAttemptsCount: number,
  avgQuizPct: number,
  avgWrittenPct: number
) {
  if (topics.length === 0) {
    return { total: 0, coverage: 0, retention: 0, quiz: 0, written: 0, consistency: 0 };
  }
  const studiedCount = topics.filter((t) => t.status === 'Studied' || t.status === 'Mastered').length;
  const coverage = Math.round((studiedCount / topics.length) * 100);
  const avgMastery = Math.round(topics.reduce((a, t) => a + (t.masteryScore || 0), 0) / topics.length);
  const consistency = Math.min(100, quizAttemptsCount * 15);
  const written = avgWrittenPct || Math.round(avgMastery * 0.9);
  const quiz = avgQuizPct || avgMastery;

  const total = Math.round(
    coverage * 0.25 + avgMastery * 0.25 + quiz * 0.25 + written * 0.15 + consistency * 0.10
  );

  return { total, coverage, retention: avgMastery, quiz, written, consistency };
}
