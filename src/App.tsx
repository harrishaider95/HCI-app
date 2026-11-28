/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ErrorBoundary } from './components/ErrorBoundary';
import { ExamReadyProvider, useExamReady } from './context/ExamReadyContext';
import { AppShell } from './components/AppShell';
import { QuickRecallModal } from './components/QuickRecallModal';
import { AuthPage } from './pages/AuthPage';
import { OnboardingPage } from './pages/OnboardingPage';
import { DashboardPage } from './pages/DashboardPage';
import { StudyPage } from './pages/StudyPage';
import { TopicDetailPage } from './pages/TopicDetailPage';
import { PracticePage } from './pages/PracticePage';
import { QuizRunnerPage } from './pages/QuizRunnerPage';
import { AiTutorPage } from './pages/AiTutorPage';
import { AnswerCheckerPage } from './pages/AnswerCheckerPage';
import { ProgressPage } from './pages/ProgressPage';
import { CommunityPage } from './pages/CommunityPage';
import { PortalsPage } from './pages/PortalsPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { ProfilePage } from './pages/ProfilePage';

function AppRoutes() {
  const { authReady, user, profile } = useExamReady();

  if (!authReady) {
    return (
      <div className="min-h-screen bg-[#F5F7FB] flex items-center justify-center">
        <div className="text-center space-y-2">
          <p className="font-display text-xl font-bold text-[#2055A5]">ExamReady</p>
          <p className="text-sm text-[#687386]">Loading your study workspace...</p>
        </div>
      </div>
    );
  }

  if (!user || !user.emailVerified) {
    return <AuthPage />;
  }

  if (!profile) {
    return (
      <div className="min-h-screen bg-[#F5F7FB] flex items-center justify-center">
        <div className="text-center space-y-2">
          <p className="font-display text-xl font-bold text-[#2055A5]">ExamReady</p>
          <p className="text-sm text-[#687386]">Preparing your student profile...</p>
        </div>
      </div>
    );
  }

  if (!profile.onboardingCompleted) {
    return <OnboardingPage />;
  }

  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<Navigate to="/home" replace />} />
        <Route path="/home" element={<DashboardPage />} />
        <Route path="/study" element={<StudyPage />} />
        <Route path="/study/topic/:topicId" element={<TopicDetailPage />} />
        <Route path="/practice" element={<PracticePage key="hub" initialView="hub" />} />
        <Route path="/practice/past-papers" element={<PracticePage key="past_papers" initialView="past_papers" />} />
        <Route path="/practice/predicted" element={<PracticePage key="predicted" initialView="predicted" />} />
        <Route path="/practice/revision" element={<PracticePage key="revision" initialView="revision" />} />
        <Route path="/practice/quiz" element={<QuizRunnerPage />} />
        <Route path="/ai-tutor" element={<AiTutorPage />} />
        <Route path="/answer-checker" element={<AnswerCheckerPage />} />
        <Route path="/progress" element={<ProgressPage />} />
        <Route path="/community" element={<CommunityPage />} />
        <Route path="/portals" element={<PortalsPage />} />
        <Route path="/notifications" element={<NotificationsPage />} />
        <Route path="/profile" element={<ProfilePage />} />
        <Route path="*" element={<Navigate to="/home" replace />} />
      </Routes>
      <QuickRecallModal />
    </AppShell>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <ExamReadyProvider>
        <BrowserRouter>
          <AppRoutes />
        </BrowserRouter>
      </ExamReadyProvider>
    </ErrorBoundary>
  );
}
