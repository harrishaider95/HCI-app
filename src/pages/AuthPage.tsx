import React, { useState } from 'react';
import {
  createUserWithEmailAndPassword,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  updateProfile,
} from 'firebase/auth';
import { auth, googleProvider } from '../lib/firebase';
import {
  BookOpen,
  Brain,
  Check,
  Eye,
  EyeOff,
  FileCheck2,
  LineChart,
  ArrowLeft,
  ShieldCheck,
} from 'lucide-react';
import { Card, PrimaryButton, SecondaryButton, StatusNotice } from '../components/UI';

type AuthMode = 'landing' | 'signup' | 'login' | 'reset';

export function AuthPage({
  pendingVerificationEmail,
  onResendVerification,
  onSignOut,
}: {
  pendingVerificationEmail?: string | null;
  onResendVerification?: () => Promise<void>;
  onSignOut?: () => Promise<void>;
}) {
  const [mode, setMode] = useState<AuthMode>('landing');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [agreeTerms, setAgreeTerms] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const hasLength = password.length >= 8;
  const hasNumber = /\d/.test(password);
  const hasUpper = /[A-Z]/.test(password);

  const handleGoogleSignIn = async () => {
    setErrorMsg('');
    setLoading(true);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err: any) {
      setErrorMsg(err?.message || 'Google sign-in failed. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleSignUp = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    if (!fullName.trim()) return setErrorMsg('Please enter your full name.');
    if (!email.includes('@')) return setErrorMsg('Please enter a valid email address.');
    if (!hasLength || !hasNumber || !hasUpper) {
      return setErrorMsg('Password must be 8+ characters with a number and a capital letter.');
    }
    if (password !== confirmPassword) {
      return setErrorMsg('Passwords do not match.');
    }
    if (!agreeTerms) {
      return setErrorMsg('Please agree to the Terms and Privacy Policy.');
    }

    setLoading(true);
    try {
      const cred = await createUserWithEmailAndPassword(auth, email.trim(), password);
      await updateProfile(cred.user, { displayName: fullName.trim() });
      await sendEmailVerification(cred.user);
      setSuccessMsg(`Verification link sent to ${email.trim()}. Please verify your email or use Google Sign-In for instant access.`);
    } catch (err: any) {
      if (err?.code === 'auth/operation-not-allowed') {
        setErrorMsg(
          'Email/Password sign-in is not yet enabled in Firebase Console (Authentication > Sign-in method). You can use "Continue with Google" right now or enable Email/Password in your Firebase Console.'
        );
      } else {
        setErrorMsg(err?.message || 'Could not create account.');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    setLoading(true);
    try {
      await signInWithEmailAndPassword(auth, email.trim(), password);
    } catch (err: any) {
      if (err?.code === 'auth/operation-not-allowed') {
        setErrorMsg(
          'Email/Password sign-in is not enabled in Firebase Console yet. Please use "Continue with Google" below or enable Email/Password in Firebase Console.'
        );
      } else {
        setErrorMsg('That email or password does not match. Check for typing mistakes, or reset your password.');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg('');
    setSuccessMsg('');
    if (!email.includes('@')) return setErrorMsg('Enter your registered email address.');
    setLoading(true);
    try {
      await sendPasswordResetEmail(auth, email.trim());
      setSuccessMsg(`We sent a reset link to ${email.trim()}. It works for 30 minutes.`);
    } catch (err: any) {
      setErrorMsg(err?.message || 'Could not send password reset email.');
    } finally {
      setLoading(false);
    }
  };

  if (pendingVerificationEmail) {
    return (
      <div className="min-h-screen bg-[#F5F7FB] flex items-center justify-center p-6">
        <Card className="max-w-md w-full">
          <h2 className="font-display text-xl font-bold text-[#202938]">Verify your email</h2>
          <p className="text-sm text-[#687386] mt-2 leading-relaxed">
            We sent a verification link to <strong>{pendingVerificationEmail}</strong>. Confirm your email and refresh, or sign in with Google for instant verified access.
          </p>
          <div className="mt-5 space-y-2.5">
            <PrimaryButton onClick={() => window.location.reload()} className="w-full">
              I verified my email — Continue
            </PrimaryButton>
            {onResendVerification && (
              <SecondaryButton onClick={onResendVerification} className="w-full">
                Send verification link again
              </SecondaryButton>
            )}
            {onSignOut && (
              <SecondaryButton onClick={onSignOut} className="w-full">
                Use a different account
              </SecondaryButton>
            )}
          </div>
        </Card>
      </div>
    );
  }

  if (mode === 'landing') {
    return (
      <div className="min-h-screen bg-[#F5F7FB] text-[#202938]">
        {/* Top Bar (3-zone contract) */}
        <header className="bg-white border-b border-slate-200 px-6 py-4">
          <div className="max-w-6xl mx-auto flex items-center justify-between gap-8">
            <span className="font-display text-xl font-bold text-[#2055A5] whitespace-nowrap shrink-0">
              ExamReady
            </span>
            <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-[#475569]">
              <a href="#features" className="hover:text-[#2055A5] whitespace-nowrap shrink-0">Features</a>
              <a href="#how-it-works" className="hover:text-[#2055A5] whitespace-nowrap shrink-0">How it works</a>
              <a href="#exams" className="hover:text-[#2055A5] whitespace-nowrap shrink-0">Supported exams</a>
            </nav>
            <div className="flex items-center gap-3 shrink-0">
              <SecondaryButton onClick={() => setMode('login')}>Log in</SecondaryButton>
              <PrimaryButton onClick={() => setMode('signup')}>Sign up</PrimaryButton>
            </div>
          </div>
        </header>

        {/* Hero */}
        <section className="max-w-6xl mx-auto px-6 py-14 lg:py-20 grid lg:grid-cols-12 gap-10 items-center">
          <div className="lg:col-span-7">
            <p className="text-sm font-semibold text-[#2055A5]">
              ExamReady · Adaptive Preparation Platform
            </p>
            <h1 className="font-display text-4xl lg:text-5xl font-bold text-[#202938] mt-3 leading-tight [text-wrap:balance]">
              Know what to study first. Master what the exam tests.
            </h1>
            <p className="text-base lg:text-lg text-[#687386] mt-4 max-w-2xl leading-relaxed">
              Study chapters ranked by historical marks and your own weak spots, practise real-style papers, get AI evaluation on handwritten answers, and track genuine retention.
            </p>
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <PrimaryButton onClick={handleGoogleSignIn} disabled={loading}>
                Continue with Google
              </PrimaryButton>
              <SecondaryButton onClick={() => setMode('signup')}>
                Create free account
              </SecondaryButton>
            </div>
            <p className="text-xs text-[#687386] mt-4">
              Built for Pakistani Board Exams (BISE / FBISE), MDCAT, ECAT, NUST NET, FAST, LUMS, GIKI, and PIEAS. Predictions are historical estimates, not guarantees.
            </p>
          </div>

          {/* Preview Card matching PDF Screen 8 */}
          <div className="lg:col-span-5">
            <Card highlight className="shadow-sm">
              <p className="text-xs font-semibold text-[#2055A5]">Sample Priority Recommendation</p>
              <h2 className="font-display text-lg font-bold text-[#202938] mt-1">
                Physics Ch 12: Current Electricity
              </h2>
              <p className="text-sm text-[#687386] mt-1 tabular-nums">
                12 marks · in 5 of 6 papers · about 45 min
              </p>
              <div className="mt-4 bg-[#EAF1FF] rounded-xl p-3.5 text-sm text-[#1E3A6D]">
                <strong>Why this one?</strong> Carries the highest historical marks among chapters you have not mastered yet, and your last quiz flagged Kirchhoff&apos;s loop rule.
              </div>
              <div className="mt-4 pt-4 border-t border-slate-100 grid grid-cols-3 gap-3 text-center">
                <div>
                  <p className="font-mono text-lg font-bold text-[#202938] tabular-nums">70</p>
                  <p className="text-xs text-[#687386]">days to exam</p>
                </div>
                <div>
                  <p className="font-mono text-lg font-bold text-[#2055A5] tabular-nums">21%</p>
                  <p className="text-xs text-[#687386]">covered</p>
                </div>
                <div>
                  <p className="font-mono text-lg font-bold text-[#15803D] tabular-nums">72%</p>
                  <p className="text-xs text-[#687386]">avg score</p>
                </div>
              </div>
            </Card>
          </div>
        </section>

        {/* Core Features */}
        <section id="features" className="bg-white border-y border-slate-200 py-14">
          <div className="max-w-6xl mx-auto px-6">
            <h2 className="font-display text-2xl font-bold text-[#202938]">
              Five core problems ExamReady solves
            </h2>
            <div className="mt-8 grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {[
                {
                  icon: BookOpen,
                  title: 'Marks-Weighted Study Order',
                  desc: 'Ranks chapters using historical board marks, appearance frequency, and your mastery gaps.',
                },
                {
                  icon: Brain,
                  title: 'Quick Recall & SM-2 Revision',
                  desc: 'Periodic surprise questions verify what you actually remember and adapt your revision dates.',
                },
                {
                  icon: FileCheck2,
                  title: 'AI Handwritten Answer Checker',
                  desc: 'Upload written answers on paper to get mark-by-mark rubric feedback and missing point alerts.',
                },
                {
                  icon: LineChart,
                  title: 'Past-Paper Pattern Extraction',
                  desc: 'Upload PDFs or images of past papers to extract questions and build traceable topic frequency charts.',
                },
                {
                  icon: ShieldCheck,
                  title: 'Privacy-First Student Safety',
                  desc: 'Social features off by default, invite-only friends, and read-only parent or teacher summaries.',
                },
              ].map((f) => {
                const Icon = f.icon;
                return (
                  <div key={f.title} className="border border-slate-200 rounded-2xl p-5 bg-[#F5F7FB]/50">
                    <div className="w-9 h-9 rounded-xl bg-[#EAF1FF] text-[#2055A5] flex items-center justify-center mb-3">
                      <Icon className="w-4 h-4" />
                    </div>
                    <h3 className="font-display text-base font-semibold text-[#202938]">{f.title}</h3>
                    <p className="text-sm text-[#687386] mt-1.5 leading-relaxed">{f.desc}</p>
                  </div>
                );
              })}
            </div>
          </div>
        </section>

        {/* How it works & Supported Exams */}
        <section id="how-it-works" className="max-w-6xl mx-auto px-6 py-14 grid lg:grid-cols-2 gap-10">
          <div>
            <h2 className="font-display text-2xl font-bold text-[#202938]">How ExamReady works</h2>
            <ol className="mt-6 space-y-4 text-sm text-[#475569]">
              <li><strong className="text-[#202938]">1. Configure your exam:</strong> Choose your board or university entry test, subjects, exam date, and daily study hours.</li>
              <li><strong className="text-[#202938]">2. Follow your priority plan:</strong> Study high-weightage topics first with constraint-based daily timetables that adapt if you miss a day.</li>
              <li><strong className="text-[#202938]">3. Practise & evaluate:</strong> Attempt real-style past papers, get step-by-step AI Tutor help, and check handwritten answers against examiner rubrics.</li>
            </ol>
          </div>
          <div id="exams">
            <h2 className="font-display text-2xl font-bold text-[#202938]">Supported examinations</h2>
            <div className="mt-6 grid grid-cols-2 gap-3 text-sm">
              {[
                'Punjab Board (BISE)',
                'Federal Board (FBISE)',
                'KPK & Sindh Boards',
                'Balochistan Board',
                'MDCAT (Medical)',
                'ECAT & NUST NET',
                'FAST & LUMS Tests',
                'GIKI & PIEAS Tests',
              ].map((ex) => (
                <div key={ex} className="bg-white border border-slate-200 rounded-xl px-4 py-3 font-medium text-[#202938]">
                  {ex}
                </div>
              ))}
            </div>
          </div>
        </section>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#F5F7FB] flex flex-col items-center justify-center p-4 sm:p-6">
      <div className="w-full max-w-md">
        <button
          onClick={() => {
            setMode('landing');
            setErrorMsg('');
            setSuccessMsg('');
          }}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-[#475569] hover:text-[#202938] mb-4 cursor-pointer"
        >
          <ArrowLeft className="w-4 h-4" /> Back to home
        </button>

        <div className="text-center mb-5">
          <h1 className="font-display text-2xl font-bold text-[#2055A5]">ExamReady</h1>
          <p className="text-sm text-[#687386] mt-0.5">FSc &amp; entry test preparation, in the order that matters</p>
        </div>

        <Card>
          {mode !== 'reset' && (
            <div className="grid grid-cols-2 p-1 bg-slate-100 rounded-xl mb-5">
              <button
                onClick={() => {
                  setMode('signup');
                  setErrorMsg('');
                }}
                className={`py-2 rounded-lg text-sm font-semibold transition-colors cursor-pointer ${
                  mode === 'signup' ? 'bg-[#2055A5] text-white' : 'text-[#2055A5]'
                }`}
              >
                Sign up
              </button>
              <button
                onClick={() => {
                  setMode('login');
                  setErrorMsg('');
                }}
                className={`py-2 rounded-lg text-sm font-semibold transition-colors cursor-pointer ${
                  mode === 'login' ? 'bg-[#2055A5] text-white' : 'text-[#2055A5]'
                }`}
              >
                Log in
              </button>
            </div>
          )}

          {errorMsg && <StatusNotice tone="error" className="mb-4">{errorMsg}</StatusNotice>}
          {successMsg && <StatusNotice tone="success" className="mb-4">{successMsg}</StatusNotice>}

          {mode === 'reset' ? (
            <form onSubmit={handleResetPassword} className="space-y-4">
              <h2 className="font-display text-lg font-bold text-[#202938]">Reset password</h2>
              <div>
                <label className="block text-sm font-semibold text-[#202938] mb-1.5">Email</label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="hamza.raza@example.com"
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                />
              </div>
              <PrimaryButton type="submit" disabled={loading} className="w-full">
                {loading ? 'Sending...' : 'Send reset link'}
              </PrimaryButton>
              <SecondaryButton onClick={() => setMode('login')} className="w-full">
                Back to log in
              </SecondaryButton>
            </form>
          ) : (
            <>
              <PrimaryButton onClick={handleGoogleSignIn} disabled={loading} className="w-full mb-4">
                Continue with Google (Instant Verified Access)
              </PrimaryButton>

              <div className="relative my-4 text-center">
                <div className="border-t border-slate-200" />
                <span className="bg-white px-3 text-xs text-[#687386] relative -top-2.5">
                  or with email
                </span>
              </div>

              {mode === 'signup' ? (
                <form onSubmit={handleSignUp} className="space-y-3.5">
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Full name</label>
                    <input
                      type="text"
                      value={fullName}
                      onChange={(e) => setFullName(e.target.value)}
                      placeholder="Hamza Raza"
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Email</label>
                    <input
                      type="email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="hamza.raza@example.com"
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Password</label>
                    <div className="relative">
                      <input
                        type={showPassword ? 'text' : 'password'}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        className="w-full px-3.5 py-2.5 pr-16 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3 top-2.5 text-xs font-semibold text-[#2055A5] cursor-pointer flex items-center gap-1"
                      >
                        {showPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                        {showPassword ? 'Hide' : 'Show'}
                      </button>
                    </div>
                    <div className="mt-1.5 flex flex-wrap gap-3 text-xs">
                      <span className={hasLength ? 'text-[#15803D]' : 'text-[#B45309]'}>
                        <Check className="inline w-3 h-3 mr-0.5" /> 8+ characters
                      </span>
                      <span className={hasNumber ? 'text-[#15803D]' : 'text-[#B45309]'}>
                        <Check className="inline w-3 h-3 mr-0.5" /> a number
                      </span>
                      <span className={hasUpper ? 'text-[#15803D]' : 'text-[#B45309]'}>
                        {hasUpper ? '✓ capital letter' : 'Needed: a capital letter'}
                      </span>
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Confirm password</label>
                    <input
                      type="password"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                    />
                  </div>
                  <label className="flex items-center gap-2 text-xs text-[#475569] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={agreeTerms}
                      onChange={(e) => setAgreeTerms(e.target.checked)}
                      className="rounded border-slate-300"
                    />
                    I agree to the Terms and Privacy Policy
                  </label>
                  <PrimaryButton type="submit" disabled={loading} className="w-full">
                    {loading ? 'Creating account...' : 'Create account'}
                  </PrimaryButton>
                </form>
              ) : (
                <form onSubmit={handleLogin} className="space-y-3.5">
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Email</label>
                    <input
                      type="email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="hamza.raza@example.com"
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-semibold text-[#202938] mb-1">Password</label>
                    <div className="relative">
                      <input
                        type={showPassword ? 'text' : 'password'}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        className="w-full px-3.5 py-2.5 pr-16 rounded-xl border border-slate-300 text-sm focus:outline-none focus:border-[#2055A5]"
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3 top-2.5 text-xs font-semibold text-[#2055A5] cursor-pointer"
                      >
                        {showPassword ? 'Hide' : 'Show'}
                      </button>
                    </div>
                  </div>
                  <label className="flex items-center gap-2 text-xs text-[#475569] cursor-pointer">
                    <input
                      type="checkbox"
                      checked={rememberMe}
                      onChange={(e) => setRememberMe(e.target.checked)}
                    />
                    Keep me logged in on this device
                  </label>
                  <PrimaryButton type="submit" disabled={loading} className="w-full">
                    {loading ? 'Logging in...' : 'Log in'}
                  </PrimaryButton>
                  <div className="text-center">
                    <button
                      type="button"
                      onClick={() => {
                        setMode('reset');
                        setErrorMsg('');
                      }}
                      className="text-xs font-semibold text-[#2055A5] hover:underline cursor-pointer"
                    >
                      Forgot your password?
                    </button>
                  </div>
                </form>
              )}
            </>
          )}
        </Card>
        <p className="text-center text-xs text-[#687386] mt-4">
          Predictions are estimates, not guarantees. Not affiliated with any education board.
        </p>
      </div>
    </div>
  );
}
