import React, { useState } from 'react';
import { ArrowLeft, CheckSquare, Square, Loader2 } from 'lucide-react';
import { EXAM_CATEGORIES, GROUP_SUBJECTS } from '../data/examTemplates';
import { PreparationLevel } from '../types/examready';
import { useExamReady } from '../context/ExamReadyContext';
import { Card, PrimaryButton, ProgressBar, SecondaryButton } from '../components/UI';

const PREP_LEVELS: PreparationLevel[] = ['Just starting', 'Some done', 'Mostly done', 'Revising'];

export function OnboardingPage() {
  const { completeOnboarding, profile } = useExamReady();
  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [categoryIdx, setCategoryIdx] = useState(0);
  const [board, setBoard] = useState(EXAM_CATEGORIES[0].boards[0]);
  const [classLevel, setClassLevel] = useState('Part 2 (Class 12)');
  const [group, setGroup] = useState('Pre-Engineering');
  const [selectedSubjectNames, setSelectedSubjectNames] = useState<string[]>(['Physics', 'Chemistry', 'Mathematics']);
  const [prepLevels, setPrepLevels] = useState<Record<string, PreparationLevel>>({
    Physics: 'Some done',
    Chemistry: 'Just starting',
    Mathematics: 'Some done',
  });
  const [examDate, setExamDate] = useState('2027-01-15');
  const [dailyHours, setDailyHours] = useState(3);
  const [targetMarks, setTargetMarks] = useState(460);
  const [reminderTime, setReminderTime] = useState('6:00 PM');
  const [dailyReminder, setDailyReminder] = useState(true);
  const [testReminder, setTestReminder] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const activeCategory = EXAM_CATEGORIES[categoryIdx];
  const availableSubjects = GROUP_SUBJECTS[group] || GROUP_SUBJECTS['Pre-Engineering'];

  const handleGroupChange = (newGroup: string) => {
    setGroup(newGroup);
    const defaults = (GROUP_SUBJECTS[newGroup] || []).map((s) => s.name);
    setSelectedSubjectNames(defaults);
  };

  const toggleSubject = (name: string) => {
    setSelectedSubjectNames((prev) =>
      prev.includes(name) ? (prev.length > 1 ? prev.filter((s) => s !== name) : prev) : [...prev, name]
    );
  };

  const handleFinish = async () => {
    setSubmitting(true);
    try {
      const subjectsPayload = availableSubjects
        .filter((s) => selectedSubjectNames.includes(s.name))
        .map((s) => ({
          name: s.name,
          color: s.color,
          targetMarks: s.targetMarks,
          preparationLevel: prepLevels[s.name] || 'Some done',
        }));

      await completeOnboarding({
        examCategory: activeCategory.category,
        board,
        classLevel,
        group,
        examDate,
        examYear: new Date(examDate).getFullYear() || 2027,
        dailyHours,
        targetMarks,
        reminderTime: dailyReminder ? reminderTime : 'Off',
        subjects: subjectsPayload,
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F7FB] py-8 px-4">
      <div className="max-w-2xl mx-auto">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            {step > 1 && (
              <button
                onClick={() => setStep((s) => (s === 3 ? 2 : 1))}
                className="p-2 rounded-xl bg-white border border-slate-200 hover:bg-slate-50 cursor-pointer"
              >
                <ArrowLeft className="w-4 h-4" />
              </button>
            )}
            <div>
              <h1 className="font-display text-xl font-bold text-[#202938]">
                {step === 1 ? 'Your exam' : step === 2 ? 'Your preparation' : 'Goals and reminders'}
              </h1>
              <p className="text-xs text-[#687386]">
                Welcome {profile?.displayName || 'Student'} · Step {step} of 3
              </p>
            </div>
          </div>
          <span className="text-xs font-medium text-[#687386]">
            {step === 1 ? 'About 2 minutes' : step === 2 ? 'An honest guess is fine' : 'Last step'}
          </span>
        </div>

        <ProgressBar value={step === 1 ? 33 : step === 2 ? 66 : 100} className="mb-6" />

        {step === 1 && (
          <Card className="space-y-5">
            <div>
              <h2 className="font-display text-lg font-bold text-[#202938]">Which exam are you preparing for?</h2>
              <p className="text-xs text-[#687386] mt-0.5">This decides your syllabus, marks, and paper layout.</p>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-2">Examination category</label>
              <div className="grid sm:grid-cols-3 gap-2">
                {EXAM_CATEGORIES.map((cat, idx) => (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() => {
                      setCategoryIdx(idx);
                      setBoard(cat.boards[0]);
                      setClassLevel(cat.classes[cat.classes.length - 1]);
                      handleGroupChange(cat.groups[0]);
                    }}
                    className={`p-3 rounded-xl border text-left text-xs font-semibold transition-colors cursor-pointer ${
                      categoryIdx === idx
                        ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]'
                        : 'border-slate-200 bg-white text-[#475569] hover:bg-slate-50'
                    }`}
                  >
                    {cat.category}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-1.5">Board or university</label>
              <select
                value={board}
                onChange={(e) => setBoard(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 bg-white text-sm focus:outline-none focus:border-[#2055A5]"
              >
                {activeCategory.boards.map((b) => (
                  <option key={b} value={b}>{b}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-2">Class or level</label>
              <div className="grid sm:grid-cols-2 gap-2">
                {activeCategory.classes.map((cls) => (
                  <button
                    key={cls}
                    type="button"
                    onClick={() => setClassLevel(cls)}
                    className={`px-4 py-3 rounded-xl border text-left text-sm font-medium cursor-pointer ${
                      classLevel === cls
                        ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5] font-semibold'
                        : 'border-slate-200 bg-white text-[#202938]'
                    }`}
                  >
                    {cls}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-2">Group</label>
              <div className="grid sm:grid-cols-2 gap-2">
                {activeCategory.groups.map((grp) => (
                  <button
                    key={grp}
                    type="button"
                    onClick={() => handleGroupChange(grp)}
                    className={`px-4 py-3 rounded-xl border text-left text-sm font-medium cursor-pointer ${
                      group === grp
                        ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5] font-semibold'
                        : 'border-slate-200 bg-white text-[#202938]'
                    }`}
                  >
                    {grp}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-2">Subjects</label>
              <div className="space-y-2">
                {availableSubjects.map((sub) => {
                  const checked = selectedSubjectNames.includes(sub.name);
                  return (
                    <button
                      key={sub.name}
                      type="button"
                      onClick={() => toggleSubject(sub.name)}
                      className={`w-full px-4 py-3 rounded-xl border flex items-center gap-3 text-sm font-medium cursor-pointer ${
                        checked
                          ? 'border-[#2055A5] bg-[#EAF1FF] text-[#202938]'
                          : 'border-slate-200 bg-white text-[#687386]'
                      }`}
                    >
                      {checked ? (
                        <CheckSquare className="w-4 h-4 text-[#2055A5]" />
                      ) : (
                        <Square className="w-4 h-4 text-slate-400" />
                      )}
                      <span>{sub.name}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="pt-2 flex justify-end">
              <PrimaryButton onClick={() => setStep(2)}>Continue</PrimaryButton>
            </div>
          </Card>
        )}

        {step === 2 && (
          <Card className="space-y-5">
            <div>
              <h2 className="font-display text-lg font-bold text-[#202938]">How ready are you in each subject?</h2>
              <p className="text-xs text-[#687386] mt-0.5">We use this to calibrate your initial priority plan.</p>
            </div>

            <div className="space-y-4">
              {selectedSubjectNames.map((name) => (
                <div key={name} className="border border-slate-200 rounded-xl p-4">
                  <p className="font-semibold text-sm text-[#202938] mb-2.5">{name}</p>
                  <div className="grid grid-cols-2 gap-2">
                    {PREP_LEVELS.map((lvl) => (
                      <button
                        key={lvl}
                        type="button"
                        onClick={() => setPrepLevels((prev) => ({ ...prev, [name]: lvl }))}
                        className={`px-3 py-2 rounded-lg border text-xs font-medium cursor-pointer text-left ${
                          (prepLevels[name] || 'Some done') === lvl
                            ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5] font-semibold'
                            : 'border-slate-200 bg-white text-[#475569]'
                        }`}
                      >
                        {lvl}
                      </button>
                    ))}
                  </div>
                </div>
              ))}
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-1.5">First exam date</label>
              <input
                type="date"
                value={examDate}
                onChange={(e) => setExamDate(e.target.value)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
              />
            </div>

            <div className="flex items-center justify-between pt-2">
              <SecondaryButton onClick={() => setStep(1)}>Back</SecondaryButton>
              <PrimaryButton onClick={() => setStep(3)}>Continue</PrimaryButton>
            </div>
          </Card>
        )}

        {step === 3 && (
          <Card className="space-y-5">
            <div>
              <h2 className="font-display text-lg font-bold text-[#202938]">
                When is your exam and how much can you study?
              </h2>
              <p className="text-xs text-[#687386] mt-0.5">You can rebuild or adjust this anytime.</p>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-2">Study hours on a normal day</label>
              <div className="grid grid-cols-5 gap-2">
                {[1, 2, 3, 4, 5].map((h) => (
                  <button
                    key={h}
                    type="button"
                    onClick={() => setDailyHours(h)}
                    className={`py-2.5 rounded-xl border text-sm font-semibold cursor-pointer tabular-nums ${
                      dailyHours === h
                        ? 'border-[#2055A5] bg-[#EAF1FF] text-[#2055A5]'
                        : 'border-slate-200 bg-white text-[#475569]'
                    }`}
                  >
                    {h === 5 ? '5+' : h}
                  </button>
                ))}
              </div>
              <p className="text-xs text-[#687386] mt-1.5">
                Goal: {dailyHours} hours a day in 45-minute focused sessions (with 20% revision buffer).
              </p>
            </div>

            <div>
              <label className="block text-sm font-semibold text-[#202938] mb-1.5">Target total marks</label>
              <input
                type="number"
                value={targetMarks}
                onChange={(e) => setTargetMarks(Number(e.target.value) || 400)}
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm tabular-nums"
              />
            </div>

            <div className="border border-slate-200 rounded-xl p-4 space-y-3">
              <p className="font-semibold text-sm text-[#202938]">Reminders</p>
              <label className="flex items-center justify-between text-sm cursor-pointer">
                <span>Daily study reminder at {reminderTime}</span>
                <input
                  type="checkbox"
                  checked={dailyReminder}
                  onChange={(e) => setDailyReminder(e.target.checked)}
                  className="w-4 h-4 accent-[#2055A5]"
                />
              </label>
              <label className="flex items-center justify-between text-sm cursor-pointer">
                <span>Upcoming test reminders (1 day before)</span>
                <input
                  type="checkbox"
                  checked={testReminder}
                  onChange={(e) => setTestReminder(e.target.checked)}
                  className="w-4 h-4 accent-[#2055A5]"
                />
              </label>
              <p className="text-xs text-[#687386]">Quiet hours respected between 10 PM and 7 AM.</p>
            </div>

            <div className="flex items-center justify-between pt-2">
              <SecondaryButton onClick={() => setStep(2)}>Back</SecondaryButton>
              <PrimaryButton onClick={handleFinish} disabled={submitting}>
                {submitting ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" /> Building plan...
                  </>
                ) : (
                  'Finish and see my plan'
                )}
              </PrimaryButton>
            </div>
          </Card>
        )}
      </div>
    </div>
  );
}
