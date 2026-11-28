# ExamReady — Native Android Implementation Plan (Kotlin & Jetpack Compose)

ExamReady will be rebuilt as a genuine, installable native Android application in Kotlin and Jetpack Compose (Material 3) using MVVM, Navigation Compose, Coroutines/StateFlow, Firebase Auth, Cloud Firestore, Room offline persistence, and our existing Node.js/Express Gemini AI backend. Every one of the 51 designed mobile screens and all extended adaptive learning, AI tutoring, handwritten answer checking, privacy-safe social, and read-only portal workflows are preserved in full without web wrappers or feature omissions.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> **Environment & Toolchain Gate**: The current cloud container has Node.js/npm installed for the web reference app and Express server, but does **not** have a JDK, Android SDK, `gradle`, or `adb` installed. We can author the complete native Android Gradle/Kotlin/Compose project cleanly here, while final APK compilation, emulator testing, and signed release builds must run in Android Studio or a local/CI environment with the Android SDK.

- **Android Project Placement**: Co-locate the native Android Gradle workspace alongside the existing Express AI backend so the server continues serving secure Gemini endpoints without duplicating logic. *(Recommended)*
- **Android Firebase Provisioning**: Firebase Authentication and Cloud Firestore are already provisioned for this project. When moving from planning to Android implementation, register the Android app target (application ID such as `com.examready.app`, debug/release SHA-1 and SHA-256 fingerprints) so the native Android Firebase configuration matches the existing Firestore database and security rules.
- **AI Backend Hosting**: Keep and reuse the existing Express AI proxy (deployed over HTTPS, or accessed via `http://10.0.2.2:3000` on Android Emulator during development) authenticated via Firebase ID tokens (`Authorization: Bearer <token>`), ensuring `GEMINI_API_KEY` never ships inside the Android APK.

---

## 1. Overview & Core Concept

- **What It Does**: ExamReady turns unstructured syllabi, past papers, and student self-assessments into a prioritized, constraint-aware exam preparation system for Pakistani Board (SSC/HSSC, e.g., BISE Lahore) and competitive entry-test students (MDCAT, ECAT, NUST NET, FAST, LUMS, GIKI, PIEAS).
- **Target Audience & Personas**:
  - **Primary**: High school and university entry-test students preparing on Android devices under intermittent connectivity, including English and Urdu (`اردو`) interface preference and Large Text accessibility.
  - **Secondary (Read-Only Portals)**: Teachers/tutors and parents viewing only the progress slices explicitly shared by the student, plus moderators/admins reviewing flagged academic Q&A items.
- **Key Value & Five Core Problems Solved**:
  1. **What to study first**: Deterministic priority scoring ranks chapters by weightage, past-paper frequency, mastery gap, and exam proximity.
  2. **Realistic planning**: Constraint-based daily scheduling checks feasibility against available hours and auto-reschedules missed sessions without losing progress.
  3. **Targeted past-paper & guess-paper practice**: Year-by-year evidence tracking, custom paper building, timed mock exams with persistent resume state, and section-by-section review.
  4. **Multimodal AI assistance with verification safeguards**: Camera/gallery/PDF OCR confirmation before AI solving, handwritten answer rubric grading, and Google Search-grounded topic explainers.
  5. **Retention & safety**: SM-2 spaced repetition, Quick Recall checks outside active timed exams, and under-18 privacy defaults across Q&A and 1-on-1 challenges.

---

## 2. User Experience, Visual Design & Complete 51+ Screen Inventory

### Visual Identity & Material 3 Theme Tokens

- **Aesthetic Direction**: Calm, high-trust academic utility — crisp off-white canvas (`#F5F7FB`), pure white cards (`#FFFFFF`) with subtle `1dp` hairline borders (`#DDE3EE`), royal academic blue action accents (`#2055A5`) paired with soft blue selection/highlight containers (`#EAF1FF`), and restrained semantic status surfaces (green for mastery/correct, amber for caution/medium priority/disclaimers, red for gaps/errors/destructive warnings).
- **Material 3 Color Mapping**:
  - `primary`: `#2055A5` (`onPrimary`: `#FFFFFF`)
  - `primaryContainer`: `#EAF1FF` (`onPrimaryContainer`: `#163D7A`)
  - `background`: `#F5F7FB` / `surface`: `#FFFFFF` / `surfaceVariant`: `#EEF2F8`
  - `onSurface`: `#202938` / `onSurfaceVariant`: `#687386` / `outlineVariant`: `#DDE3EE`
  - Semantic Containers: Success (`#E9F7EF` / `#1D6F42`), Warning (`#FFF4E5` / `#9A5B00`), Error (`#FDECEC` / `#B42318`).
- **Typography & Accessibility**: Clean sans-serif Material 3 type scale (`headlineMedium` for greeting & scores, `titleMedium` for section headers and chapter cards, `bodyMedium` for questions & key points, `labelMedium` for metadata tags) with an in-app **Text Size (`Normal` / `Large text`)** scaler and **Language (`English` / `اردو`)** toggle including RTL layout direction awareness.
- **Navigation Posture**: Persistent 5-tab Material 3 `NavigationBar` (`Home`, `Study`, `Practice`, `Progress`, `Profile`) on root destinations; full-screen distraction-free surfaces (no bottom bar) for Auth/Onboarding, Timed Mock Exams, Chapter Quizzes, AI Camera/OCR tools, and Review flows.

---

### Complete 51-Screen Native Android Inventory (Screens 1–51)

Every screen from the 51-screen mobile design reference maps 1:1 to a dedicated Jetpack Compose destination, ViewModel state, and reusable UI kit:

#### A. Authentication & Onboarding (Screens 1–6)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **1** | Sign Up / Landing | `SignUpScreen` | Brand header ("ExamReady · Know what to study first"), Sign up / Log in segmented switch, Full name, Email, Password with live strength checklist, Terms consent checkbox, Create account CTA, disclaimer footer |
| **2** | Log In | `LoginScreen` | Back button, "Welcome back", inline error alert banner, Email validation state, Password with Show/Hide toggle, "Keep me logged in" checkbox, Log in CTA, Forgot password & Create account links |
| **3** | Reset Password | `ResetPasswordScreen` | Green confirmation banner showing target email and 30-min expiry note, 3 numbered troubleshooting steps, "Send the link again" action, "Use a different email" back-navigation |
| **4** | Onboarding Step 1/3 — Your Exam | `OnboardingExamStep` | Step progress (`1 of 3`), Board dropdown (`Punjab (BISE Lahore)`, etc.), Class radio cards (`Part 1` / `Part 2`), Group radio cards (`Pre-Engineering` / `Pre-Medical` / `ICS` + Entry Tests), Subject multi-select checkboxes, Back/Continue |
| **5** | Onboarding Step 2/3 — Preparation | `OnboardingPrepStep` | Step progress (`2 of 3`), Per-subject readiness selectors (`Just starting` / `Some done` / `Mostly done` / `Revising`), First exam date picker + live countdown, Daily study hours selector (`1`, `2`, `3`, `4+`), Daily 6:00 PM reminder switch |
| **6** | Onboarding Step 3/3 — Goals & Reminders | `OnboardingGoalsStep` | Step progress (`3 of 3`), First exam date confirmation, Study hours (`1`–`5+`) with 45-min session breakdown hint, Reminders card (Daily study, Upcoming test, Weekly summary email, quiet hours `10 PM–7 AM`), "Finish and see my plan" CTA |

#### B. Home Dashboard (Screens 7–8)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **7** | Home — Empty / First Launch | `HomeScreen` (First-Launch State) | "Welcome, Hamza", green "Your plan is ready" banner, highlighted "Start here" card (Physics Ch 12: Current Electricity), "Your progress" zero-state card, "Reminders" setup card, "Quick tour" card, 5-tab Bottom Bar |
| **8** | Home — Active State | `HomeScreen` (Active State) | Time-aware greeting + notification bell with unread badge (`3`), highlighted "Next up for you" card (`Why this one?` explainer + `Continue learning`), `70 days to exam` + `Past papers` & `Guess paper` quick actions, `Today's goal` progress bar (`1 h 15 of 3 h`) with `Done`/`In progress` task rows, `Syllabus covered` vs `Average score` split cards, Upcoming `Physics paper` card + `Reminder on` |

#### C. Study Order, Chapter Detail, Quizzes & Self-Marking (Screens 9–19)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **9** | Study Order | `StudyOrderScreen` | Subject filter chips (`Physics`, `Chemistry`, `Maths`), Sort/Filter icon trigger, ranked chapter cards showing priority rank, marks weightage, past-paper frequency (`5 of 6 papers`), `High`/`Medium`/`Lower` tags, bottom completion counter |
| **10** | Study Order — Sort & Filter Sheet | `StudyFilterModalSheet` | `ModalBottomSheet`: Sort options (`Study order`, `Marks`, `Chapter number`), Filter options (`All`, `Not started`, `Done`), `Apply` CTA updating `StudyOrderViewModel` |
| **11** | Topic-Wise Questions | `TopicQuestionsScreen` | Chapter dropdown selector, summary row (`13 questions across 6 years` · `Newest first`), filter chips (`All`, `MCQ`, `Short`, `Long`), question cards with type/marks/year tags, "Practise all 13 as a set" CTA |
| **12** | Chapter Detail — 1. Key Points | `ChapterDetailScreen` (Tab 1) | Chapter header with `High priority`, `12 marks`, `5 of 6 papers` tags; 4-step segmented tabs (`1 Key points`, `2 Questions`, `3 Quiz`, `4 Done`); structured Key Points card; "From past papers" preview cards with `AI-drafted` tag; "Start chapter quiz (10 questions)" & "Mark chapter as done" CTAs |
| **13** | Chapter Detail — 2. Questions | `ChapterDetailScreen` (Tab 2) | Completed step indicator (`1 Done`), active `2 Questions` tab, `All`/`Short`/`Long`/`MCQ` filter chips, question cards with board/year (`Lahore 2019–2023`) or `AI-drafted` attribution and tap-to-practise prompt |
| **14** | Chapter Quiz — Feedback State | `ChapterQuizScreen` (Feedback) | Top header (`Question 4 of 10`, `Save and exit`), progress bar, MCQ tags, green highlighted correct option + red highlighted wrong user selection, "Why 1 Ω" + "Common mistake" rationale card, "2 correct so far · Progress saved" bar, "Next question" CTA |
| **15** | Chapter Quiz — Question State | `ChapterQuizScreen` (Question) | `Question 5 of 10`, `AI-drafted` provenance badge, A–D radio option cards, collapsible "Need a hint? Show hint" card, secondary `Skip` + primary `Check answer` buttons |
| **16** | Chapter Quiz Results | `ChapterQuizResultsScreen` | Hero score (`7 / 10`, `70% · your best so far`), "By topic" green/amber/red fractional pills, highlighted "Revise next" recommendation card, "Review my 3 wrong answers", "Retake quiz", "Mark chapter as done" |
| **17** | Long Question Self-Marking | `SelfMarkLongScreen` | `Long question 1 of 3`, metadata tags (`Long`, `Lahore 2023`, `5 marks`, `8 min`), answer text area with live `Draft saved · 58 words` indicator, collapsible Model Answer card, interactive "Mark your own answer" rubric checklist calculating amber/green score (`Score 2 of 5 · added to revision list`) |
| **18** | Short Question Self-Marking | `SelfMarkShortScreen` | `Short question 2 of 4`, concise answer box, "Show model answer" toggle, Model Answer card, "Mark yourself (2 marks)" step checkboxes + green summary (`Score 2 of 2`), "Next question" CTA |
| **19** | Chapter Completion Sheet | `ChapterCompleteModalSheet` | `ModalBottomSheet`: "Mark this chapter as done?", contextual amber tip warning if quiz score < 75%, "Yes, mark as done" primary button & "Not yet" secondary button |

#### D. Practice Hub, Past Papers, Predictions, Guess Papers, Custom Builder & Mock Exams (Screens 20–40)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **20** | Practice Hub | `PracticeHubScreen` | Highlighted "Past papers" card (`Open past papers`), clean action list (`Guess paper 2027`, `Predicted topics`, `Build my own paper`, `Chapter quizzes`, `Short and long questions`), sticky "Continue · Physics 2020 paper · Resume" card |
| **21** | Past Papers Library | `PastPapersLibraryScreen` | Search input, Subject chips, paper count (`6 papers`), year-grouped cards (`2019–2024`) with status badges (`Attempted 62%`, `In progress`, `Not attempted`), footer link to `Topic-wise questions` |
| **22** | Past Paper Detail | `PastPaperDetailScreen` | Header (`BISE Lahore · Annual 2023 · Physics, Part 2`), composition summary (`50 marks · 3 hours · 17 MCQs, 12 short (9), 5 long (3)`), 4 action rows (`Read the paper`, `Attempt as a timed paper`, `View answers and marking scheme`, `Download PDF`), "Chapters in this paper" chips, official disclaimer |
| **23** | Past Paper Reader | `PastPaperReaderScreen` | Section filter chips (`A: MCQs`, `B: Short`, `C: Long`), numbered exam questions with chapter tag (`Ch 12`) and expandable `Show answer` drawer, `Previous` / `Next page` controls |
| **24** | Past Paper Question & Scheme | `PastPaperQuestionDetailScreen` | Question prompt (`Q: Kirchhoff's rules`), tags (`Long`, `Lahore 2023`, `5 marks`, `Ch 12`), Model Answer card, Marking Scheme breakdown table summing to total marks, "Also asked" years row, `Practise this question` & `Study chapter 12` CTAs |
| **25** | Predicted Paper / Topics | `PredictedTopicsScreen` | Amber "Read this first" probability disclaimer, Subject chips, ranked topic prediction cards with likelihood tags, "How we calculate" summary card, `Build paper from prediction` & `Open guess paper 2027` CTAs |
| **26** | Prediction Evidence & Method | `PredictionMethodScreen` | "How we calculate" title, amber estimate disclaimer, year-by-year "Evidence by year" matrix (`2019–2024`), numbered 4-step methodology box, source attribution line, "Study this chapter" CTA |
| **27** | Guess Paper Overview | `GuessPaperOverviewScreen` | "What this is" disclaimer card, `Guess paper 2027` hero card with structure & generation date, Subject chips, "How it is made" 4-step explanation, `Open guess paper` & `Practise it as a timed paper` CTAs |
| **28** | Guess Paper — Section A | `GuessPaperSectionScreen` (Sec A) | Section switcher (`A`, `B`, `C`), MCQ cards explicitly marked `Past paper` or `AI-drafted similar` with likelihood badges and brief rationale lines |
| **29** | Guess Paper — Section B | `GuessPaperSectionScreen` (Sec B) | Section header ("Attempt 9 of 12 · 2 marks each"), short-question cards with likelihood tags, year history, and tap-to-inspect evidence |
| **30** | Guess Paper — Section C | `GuessPaperSectionScreen` (Sec C) | Section header ("Attempt 3 of 5 · 5 marks each"), long-question cards with marks breakdown and `Practise Section C` CTA |
| **31** | Question Evidence Detail | `QuestionEvidenceScreen` | "Why this question?", full question card, "Evidence by year" (`2019–2024` alternating/frequency pills), "Pattern" explanation card, `Model answer` & `Study chapter` buttons |
| **32** | Use Guess Paper Actions | `GuessPaperActionsScreen` | "Physics Guess Paper 2027", 4 action rows (`Practise as a timed paper`, `Practise by section`, `Download as PDF to print`, `Study the topics first`), amber disclaimer, switch ("New paper when more past papers are added") |
| **33** | Build a Paper | `BuildPaperScreen` | Quick templates (`Use a past paper` / `Use guess paper`), numbered config steps: `1. Subject`, `2. Covers` (`Whole syllabus` / `Chapters I choose (3)` / `Predicted topics`), `3. Type` (`Full paper` / `MCQs` / `Short` / `Long`), `4. Time` (`1h` / `3h (real)` / `No timer`), live summary card, `Start paper` CTA |
| **34** | Choose Chapters Picker | `ChooseChaptersScreen` | Sub-header (`Physics, Part 2 · 3 selected`), quick toggles (`Select all` / `High priority only`), checkbox list of chapters with marks weightage, bottom bar (`Cancel` / `Use these 3 chapters`) |
| **35** | Ready to Start Mock Exam | `MockExamBriefingScreen` | Paper title (`Physics full paper`), "What to expect" section & timing table, "Good to know" exam rules, amber quiet-environment tip, `Back` & `Start paper` buttons |
| **36** | Mock Exam Section A + Submit | `MockExamScreen` (Sec A + Sheet) | Live countdown timer (`2:14:36 left`), green `Saved` indicator, MCQ radio options A–D, horizontal question palette strip (`1..11` showing answered/flagged/current states), and `ModalBottomSheet` "Submit your paper?" summarizing Answered (`14 of 29`), Not answered (`15`), Flagged (`2`), Time left, with `Yes, submit paper` & `Go back` |
| **37** | Mock Exam Section C Long | `MockExamScreen` (Sec C) | `Section C · Q2 of 5`, `Question list` drawer trigger, countdown timer, `Saved 5 s ago` Room auto-save status, `Long` / `5 marks` chips, multi-line answer editor with live word count, rule reminder ("Choose 3 of 5 long questions"), `Previous` / `Flag` / `Next` controls |
| **38** | Paused Paper / Resume | `PracticeResumeScreen` | Highlighted "Paused paper · Continue where you stopped?" card with `Resume paper` & `Start over`, "Your recent papers" list, quick links (`Build a new paper`, `Predicted paper`) |
| **39** | Exam Results | `ExamResultsScreen` | Score headline (`31 / 50`, `62% · last paper 54%, up 8`), "By section" breakdown, "Score by chapter" horizontal color-coded progress bars, highlighted "Weak chapters" card with `Add 3-day revision to my plan` CTA, `Review missed` & `Guess paper` buttons |
| **40** | Review Answers | `ReviewAnswersScreen` | Filter pills (`All 29`, `Missed 17`, `Correct 12`), question-by-question review cards with `Not correct` / `Correct` / `2 of 5` badges, `Why:` explanation callout, expandable `Show model answer` |

#### E. Progress & Study Plan (Screens 41–43)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **41** | Progress & Plan — Overview | `ProgressPlanScreen` (Overview) | Top segmented toggle (`Progress` / `Plan`), metric pair (`21% syllabus covered` / `72% average score`), "By subject" mastery bars, "This week" daily status strip + "Missed a day? Tap it to move it" reschedule prompt, "Do this next" action card |
| **42** | Study Plan | `ProgressPlanScreen` (Plan) | `This week` / `Month` view toggle, header (`70 days to exam · 3 hours a day`), chronological session cards with `Done` / `Today` / `Planned` badges, tap-to-move-day rescheduler, `Add a test or session` & `Rebuild my plan` CTAs |
| **43** | Progress by Chapter | `ProgressPlanScreen` (Chapters) | Sub-tabs (`Overview` / `Chapters` / `Papers`), chapter rows showing `Done` / `In progress` / `Not started` + best quiz percentage, "Practice papers" summary block, undo toast hint on status toggles |

#### F. Notifications, Profile, Settings, Safety & Offline Resilience (Screens 44–51)

| # | Reference Screen | Native Compose Destination | Key UI Elements & Interactive State |
|---|---|---|---|
| **44** | Notifications | `NotificationsScreen` | Header + `Mark all read`, filter chips (`All 7`, `Lessons`, `Tests`), `TODAY` / `EARLIER` grouped cards, Lesson alert with inline `Start now` / `Snooze 1 h` / `Dismiss` actions, Test & Progress alerts, quiet hours footer |
| **45** | Reminders Settings | `RemindersSettingsScreen` | Lesson daily reminder switches, Test reminder switches (`1 day before`, `1 hour before`), Weekly progress email switch, Quiet hours (`10 PM–7 AM`), Android notification permission banner ("Alerts are off. Allow alerts"), `Save reminders` CTA |
| **46** | Profile & Settings Hub | `ProfileHubScreen` | Initials avatar (`HR`), Hamza Raza header, "Your exam" summary card + `Change exam details`, quick reminder switches, Language (`English · اردو`), Text size (`Normal`), utility rows (`Download progress`, `Reset progress`, `Log out`, `Delete account`) |
| **47** | Profile Overview | `ProfileOverviewScreen` | Avatar (`HR`), 3-stat card grid (`6 of 29 chapters`, `14 quizzes`, `9 days best streak`), Weak chapters summary card, `Edit profile` & `Settings` navigation buttons |
| **48** | Account Settings | `AccountSettingsScreen` | Editable Full name & Email fields, Password last-changed indicator + `Change password`, Language (`English` / `اردو`) & Text size (`Normal` / `Large text`) radio grids, data/account links (`Download`, `Reset`, `Delete`), `Save changes` CTA |
| **49** | Delete Account Confirmation | `DeleteAccountScreen` | Red "This cannot be undone" warning card, `Download my progress` export action, Email confirmation text field, explicit checkbox ("I understand my data will be deleted"), destructive red `Delete my account` & safe `Keep my account` buttons |
| **50** | About ExamReady | `AboutScreen` | Four transparent disclosure cards (`AI-drafted questions`, `Predictions`, `Not affiliated`, `Your data`), action links (`Terms of use`, `Privacy policy`, `Report a problem`) |
| **51** | Offline & Error Resilience | `OfflineErrorStateOverlay` | Amber "You are offline" banner + "What still works" vs "Needs internet" comparison cards + `Try again`; and reusable red "We could not load this page" error fallback card with `Try again` & `Go to Home` |

---

### Extended Ecosystem Screens & Capabilities (Beyond the Core 51)

All extended capabilities implemented in the specification and existing backend will be seamlessly integrated into the same Material 3 design system and navigation graph:

| Capability Group | Native Compose Screens & Sheets | Key Functional Scope |
|---|---|---|
| **Multimodal AI Tutor** | `AiTutorScreen`, `OcrConfirmDialog`, `AiHistorySheet` | Camera/Gallery/PDF capture via Android `ActivityResultContracts` + FileProvider, **mandatory OCR extraction confirmation/edit step before solving**, step-by-step worked solution, common pitfalls, inline "Test Yourself" MCQ, and persistent Firestore/Room tutor history |
| **Handwritten Answer Checker** | `AnswerCheckerScreen`, `RubricResultView` | Multi-page handwritten answer photo upload, **mandatory OCR text confirmation/edit**, rubric marks breakdown, specific improvement feedback, model answer comparison, and clear "Estimated Practice Score" badge |
| **Grounded Learning Resources** | `LearningResourcesSheet` / Tab | On-demand "Understand This Topic Better" querying the Express backend (`googleSearch` grounding) to render verified article/video/reference links with domain badges |
| **Pomodoro Timer & Bulk Import** | `StudyTimerSheet`, `BulkSyllabusImportSheet`, `SubjectTopicCrudSheet` | Configurable 25/5 Pomodoro & stopwatch timer logging actual vs estimated minutes; paste/PDF/photo syllabus extraction with editable chapter preview before saving; full Subject & Topic CRUD |
| **Quick Recall & SM-2** | `QuickRecallDialog`, `RetentionAnalyticsCard` | Unobtrusive surprise MCQ checks scheduled within user caps & quiet hours (strictly suppressed during active `MockExamScreen`), driving SM-2 intervals (`easeFactor`, `intervalDays`, `nextReviewAt`) |
| **Privacy-First Social** | `CommunityQaScreen`, `FriendsInviteScreen`, `QuizChallengeScreen` | Disabled by default (`socialOptIn` gate); Q&A threads displaying explicit verification chips (`Checked by Teacher`, `Checked by Moderator`, `Student Answer - Not Checked`, `AI Suggested Answer - Not Verified`); private invite-code friend linking; 1-on-1 timed challenges hiding opponent scores until both finish; report & block actions |
| **Read-Only Portals & Moderation** | `TeacherPortalScreen`, `ParentPortalScreen`, `AdminModerationScreen` | Token/permission-gated read-only views showing strictly what the student opted to share (`shareProgress`, `shareScores`, `shareWeakAreas`, `sharePlan`), plus role-gated content verification & report resolution |

---

## 3. Key Product Decisions & Trade-Offs

### Decision 1: Hybrid Backend Architecture (Reuse Express AI Proxy + Native Firebase SDKs)
- **Chosen Approach**: Retain and reuse the existing Node.js + Express backend exclusively for the 7 Gemini AI endpoints (`/api/ai/solve-question`, `/api/ai/evaluate-answer`, `/api/ai/extract-syllabus`, `/api/ai/analyze-paper`, `/api/ai/generate-quiz`, `/api/ai/community-draft`, `/api/ai/learning-resources`), while migrating authentication, user data persistence, and real-time sync directly to the native Android Firebase Auth, Cloud Firestore, and Firebase Storage SDKs.
- **Why**:
  - Keeps `GEMINI_API_KEY` completely off the Android APK and preserves server-side Firebase ID-token verification (`verifyIdToken`), per-user rate limiting (40 req/15 min), file validation, strict JSON schemas, and automatic `gemini-4-hydrogen` -> `gemini-3.1-flash-lite` quota fallback.
  - Native Firebase Android SDKs give us first-class Google/Email auth, live listeners, and security-rules enforcement (`firestore.rules`) without rewriting CRUD boilerplate in Express.
- **Alternatives Considered**: Calling Gemini directly from the Android client (rejected: exposes API keys or weakens rate limiting/fallback control) or rewriting the 7 Gemini routes in Kotlin/Ktor (rejected: unnecessary duplication of tested Express AI logic).

### Decision 2: Offline-First Persistence with Room + Firestore Sync
- **Chosen Approach**: Maintain **Room** as the local structured cache and source of immediate UI responsiveness for opened chapters, key points, past-paper bundles, active mock-exam answer drafts (every keystroke / selection auto-saved locally with `"Saved 5 s ago"` timestamps), and notification preferences, synchronized with **Cloud Firestore** when connected, alongside Jetpack **DataStore** for lightweight UI preferences (language `EN`/`UR`, text size, quiet hours, active timer state).
- **Why**: Directly powers Screen 38 (Paused Paper Resume), Screen 37 (`Saved 5 s ago`), and Screen 51 (Offline Resilience showing exactly what still works offline vs what needs internet).
- **Alternatives Considered**: Relying solely on Firestore's implicit disk cache (rejected: lacks fine-grained SQL querying for offline topic-question filtering, draft mock exam recovery, and deterministic SM-2 scheduling queues).

### Decision 3: Deterministic Adaptive Engines Ported to Pure Kotlin Domain Layer
- **Chosen Approach**: Port the adaptive calculation engines (`PriorityEngine`, `ConstraintScheduler`, `Sm2RetentionEngine`, and `ReadinessCalculator`) directly into pure, unit-testable Kotlin domain classes without external dependencies.
- **Why**: Ensures identical mathematical behavior to the reference application (priority weights, feasibility checks when daily hours are tight, automatic missed-session rescheduling, and readiness scoring) while running instantaneously offline on-device.

### Decision 4: Native Android Media, Notifications & PDF Export
- **Chosen Approach**: Use `ActivityResultContracts` + CameraX/FileProvider for question/handwriting capture, `WorkManager` + Android Notification Channels (`NotificationManagerCompat` respecting quiet hours `10 PM–7 AM` and daily caps) for study/exam/Quick Recall reminders, and Android `PdfDocument` / `PrintManager` for downloadable past papers, guess papers, and progress exports (Screens 22, 32, 46, 49).
- **Why**: Delivers genuine native Android ergonomics, reliable background scheduling across reboots, and zero WebView dependencies.

---

## 4. Technical Architecture & Data Strategy

### System Architecture Diagram

```
┌────────────────────────────────────────────────────────────────────────────┐
│                   PRESENTATION LAYER (Jetpack Compose + M3)                │
│  ┌──────────────────────┐  ┌─────────────────────┐  ┌───────────────────┐  │
│  │  51 Core Screens +   │  │  Reusable M3 UI Kit │  │  Navigation       │  │
│  │  Extended AI/Portal  │◄─┤  Cards, Chips,      │◄─┤  Compose Graph    │  │
│  │  Screens             │  │  Sheets, Charts     │  │  (5-Tab + Flows)  │  │
│  └──────────┬───────────┘  └─────────────────────┘  └───────────────────┘  │
└─────────────┼──────────────────────────────────────────────────────────────┘
              │ Observes StateFlow<UiState> / Emits User Intents
              ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                    VIEWMODEL & DOMAIN LAYER (Kotlin Coroutines)            │
│  ┌──────────────────────┐  ┌─────────────────────────────────────────────┐ │
│  │  Feature ViewModels  │  │  Pure Kotlin Adaptive Engines               │ │
│  │  (Auth, Home, Study, │◄─┤  • PriorityEngine     • ConstraintScheduler │ │
│  │   Practice, Exam,    │  │  • Sm2RetentionEngine • ReadinessCalculator │ │
│  │   AI, Social, Profile│  └─────────────────────────────────────────────┘ │
│  └──────────┬───────────┘                                                  │
└─────────────┼──────────────────────────────────────────────────────────────┘
              │ Suspends / Collects Flows
              ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                          REPOSITORY & SYNC LAYER                           │
│  ┌────────────────────┐  ┌──────────────────────┐  ┌────────────────────┐  │
│  │  Study & Exam      │  │  AI Tutor & Checker  │  │  Social, Portals   │  │
│  │  Repository        │  │  Repository          │  │  & Auth Repository │  │
│  └────┬──────────┬────┘  └──────────┬───────────┘  └─────────┬──────────┘  │
└───────┼──────────┼──────────────────┼────────────────────────┼─────────────┘
        │          │                  │                        │
        ▼          ▼                  ▼                        ▼
┌──────────────┐ ┌──────────────┐ ┌──────────────────────┐ ┌──────────────┐
│ Room DB +    │ │ Firebase SDK │ │ Retrofit + OkHttp    │ │ WorkManager  │
│ DataStore    │ │ Auth, Storage│ │ Express AI Backend   │ │ & Android    │
│ (Offline     │ │ & Cloud      │ │ (/api/ai/* + Bearer  │ │ Notification │
│  Drafts/Cache│ │ Firestore    │ │  Firebase ID Token)  │ │ Channels     │
└──────────────┘ └──────────────┘ └──────────────────────┘ └──────────────┘
```

### Navigation Architecture (Navigation Compose)

- **Top-Level Graph Split**:
  1. `auth_graph`: `SignUp` (Screen 1) ↔ `LogIn` (Screen 2) → `ResetPassword` (Screen 3) → `OnboardingGraph` (Screens 4 → 5 → 6).
  2. `main_tabs_graph` (Bottom `NavigationBar` visible): `Home` (Screens 7–8), `Study` (Screens 9–13, 19), `Practice` (Screens 20–21, 38), `Progress` (Screens 41–43), `Profile` (Screens 46–48).
  3. `focused_flows_graph` (Full-screen, bottom bar hidden):
     - Study Assessments: `ChapterQuiz` (14–16), `SelfMarkLong` (17), `SelfMarkShort` (18), `TopicQuestions` (11).
     - Papers & Predictions: `PastPaperDetail` (22), `PastPaperReader` (23), `PastPaperQuestionDetail` (24), `PredictedTopics` (25), `PredictionMethod` (26), `GuessPaperOverview` (27), `GuessPaperSections` (28–30), `QuestionEvidence` (31), `GuessPaperActions` (32).
     - Mock Exam Flow: `BuildPaper` (33) → `ChooseChapters` (34) → `MockExamBriefing` (35) → `MockExamRunner` (36–37) → `ExamResults` (39) → `ReviewAnswers` (40).
     - AI & Extended Flows: `AiTutor`, `AnswerChecker`, `LearningResources`, `CommunityQa`, `FriendsInvite`, `QuizChallenge`, `TeacherPortal`, `ParentPortal`, `AdminModeration`.
     - Utility & Safety: `Notifications` (44), `RemindersSettings` (45), `DeleteAccount` (49), `About` (50), plus global `OfflineErrorBanner` / fallback (51).

### Reusable Compose Component Kit

- **Shells & Chrome**: `ExamReadyTopBar` (back nav, title, optional unread bell badge), `ExamReadyBottomBar` (5 tabs matching exact icons/labels), `StepProgressHeader` (`1 of 3` / `Question 4 of 10` + `Save and exit`).
- **Cards & Data Visualizations**: `PriorityHighlightCard` (blue-tinted border + `Why this one?` expandable sheet), `ChapterRankCard`, `PastPaperCard`, `StatMetricTile`, `SubjectMasteryBar`, `YearEvidenceStrip` (`2019–2024` compact matrix).
- **Tags & Provenance Badges**: `PriorityBadge` (`High`/`Medium`/`Lower`), `ProvenanceBadge` (`Past paper`, `AI-drafted`, `Checked by Teacher`, `Student Answer - Not Checked`), `ExamTimerPill` (live countdown + `Saved` pulse).
- **Assessment & Input Controls**: `McqOptionCard` (unselected / selected / correct-green / wrong-red), `QuestionPaletteStrip` (numbered horizontal grid with answered/flagged states), `SelfMarkRubricChecklist`, `OcrConfirmationCard` (editable extracted text gate before AI submission).
- **Overlays & Resilience**: `ExamReadyBottomSheet` (sort/filter, chapter completion warning, submit confirmation), `DisclaimerBanner` (amber info/warning), `OfflineStatusBanner` + `PageLoadErrorCard` (Screen 51).

### Data Model, Room & Firestore Sync Strategy

- **Firestore Collections (Preserving Existing Schema & Security Rules)**:
  - User-scoped subcollections: `profile`, `subjects`, `topics`, `studyPlan`, `pastPaperAttempts`, `quizAttempts`, `tutorSessions`, `answerEvaluations`, `notifications`, `recallEvents`, `sharedAccess`.
  - Shared / social collections: `communityQuestions`, `friendRequests`, `challenges`, `reports`, `moderationLogs`.
- **Room Local Tables**:
  - `TopicEntity` (caches priority, SM-2 fields `easeFactor`, `intervalDays`, `nextReviewAt`, mastery status, and key points for offline reading).
  - `StudySessionEntity` (cached daily schedule & timer duration deltas synced to Firestore).
  - `ExamDraftEntity` (local-first persistence for in-progress Mock Exams & Long/Short self-marking answers, ensuring zero data loss if offline or backgrounded).
  - `PaperBundleEntity` & `PendingSyncOpEntity` (offline-cached past papers/quizzes + FIFO sync queue replayed when `ConnectivityManager` restores internet).

### Staged Migration & Verification Roadmap

1. **Stage 1 — Foundation, Design System & Auth/Onboarding (Screens 1–8)**: Set up the Android Gradle project, Material 3 theme tokens, Room + DataStore, Firebase Auth/Firestore integration, `SignUp`/`LogIn`/`ResetPassword`, 3-step `Onboarding`, and `Home` (empty & active states) with Hamza Raza seed support.
2. **Stage 2 — Adaptive Study Engine & Progress/Planning (Screens 9–13, 19, 41–43 + Timer/CRUD/Bulk Import)**: Port `PriorityEngine`, `ConstraintScheduler`, and `Sm2RetentionEngine` to Kotlin; build `StudyOrder`, filter sheet, `ChapterDetail`, completion warning sheet, `ProgressPlan` (`Overview`/`Chapters`/`Plan` with tap-to-move-day rescheduler), Pomodoro timer, and bulk syllabus import.
3. **Stage 3 — Practice Hub, Past Papers, Predictions, Guess Papers & Mock Exam Engine (Screens 14–18, 20–40)**: Implement `PracticeHub`, `PastPapersLibrary`, reader & marking schemes, `PredictedTopics` + evidence methodology, `GuessPaper` sections & actions, `BuildPaper` + `ChooseChapters`, timed `MockExamRunner` with Room auto-save & resume, `ExamResults`, `ReviewAnswers`, and `SelfMarkLong`/`SelfMarkShort` + `ChapterQuiz`.
4. **Stage 4 — Express AI Proxy Integration, Notifications & Quick Recall (Screens 44–45 + Extended AI)**: Wire Retrofit + OkHttp with Firebase ID tokens to `/server.ts`; build `AiTutor` and `AnswerChecker` with camera/PDF capture + mandatory OCR confirmation; wire `LearningResources` grounding, `WorkManager` notifications with quiet hours, and `QuickRecallDialog`.
5. **Stage 5 — Privacy-First Social, Portals, Profile & Offline/PDF Polish (Screens 46–51 + Extended Portals)**: Implement `ProfileHub`, `ProfileOverview`, `AccountSettings` (`EN`/`اردو` + Large Text), `DeleteAccount` with data export, `About`, `OfflineErrorStateOverlay`, PDF export, and privacy-gated `CommunityQa`, `FriendsInvite`, `QuizChallenge`, `TeacherPortal`, `ParentPortal`, and `AdminModeration`.
