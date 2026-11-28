# ExamReady

ExamReady is an adaptive exam preparation platform built for Pakistani Board Examinations (BISE Punjab, FBISE, KPK, Sindh, Balochistan) and entry tests (MDCAT, ECAT, NUST NET, FAST, LUMS, GIKI, PIEAS).

## Key Capabilities
- **Adaptive Study Planner & Priority Engine**: Ranks chapters using historical marks, past-paper frequency, mastery score, exam countdown urgency, and spaced-repetition status, with automatic rescheduling when sessions are missed.
- **SM-2 Spaced Repetition & Quick Recall**: Schedules revisions and runs single-question Quick Recall knowledge checks (pausing automatically during active timed quizzes).
- **Gemini AI Tutor & Handwritten Answer Checker**: Server-side multimodal OCR confirmation, step-by-step solving, rubric-based handwritten grading, syllabus PDF/image extraction, past-paper extraction, and Google Search-grounded learning resources.
- **Practice & Past Papers**: Timed exam simulator, custom paper builder, topic frequency analysis, and pattern-based guess papers.
- **Privacy-First Collaboration**: Social features are disabled by default. Students can opt in to Academic Q&A (with explicit verification badges), private invite-code friend challenges, and read-only Teacher/Parent progress portals.

## Environment Variables
Configure secrets in your deployment environment (see `.env.example`):
- `GEMINI_API_KEY`: Required server-side key for `/api/ai/*` endpoints.
- `APP_URL`: Public URL of the running application.

## Scripts
- `npm run dev`: Starts the Express + Vite full-stack server on port `3000`.
- `npm run build`: Builds the React frontend bundle (`dist/`).
- `npm run start`: Runs the production Express + static asset server on port `3000`.
- `npm run lint`: Validates TypeScript types (`tsc --noEmit`).
