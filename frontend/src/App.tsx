import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { Loader2 } from 'lucide-react';
import { queryClient } from './lib/queryClient';
import { ThemeProvider } from './hooks/useTheme';
import { ToastProvider } from './hooks/useToast';
import { AuthProvider, getHomePathForRole, useAuth } from './hooks/useAuth';
import { ErrorBoundary } from './components/ui/ErrorBoundary';
import type { Role } from './types/api';

// Route-level code splitting for faster initial load
const LandingPage = lazy(() => import('./pages/landing/LandingPage').then((m) => ({ default: m.LandingPage })));
const LoginPage = lazy(() => import('./pages/auth/LoginPage').then((m) => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('./pages/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const ForgotPasswordPage = lazy(() => import('./pages/auth/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })));
const ResetPasswordPage = lazy(() => import('./pages/auth/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })));
const VerifyEmailPage = lazy(() => import('./pages/auth/VerifyEmailPage').then((m) => ({ default: m.VerifyEmailPage })));
const JobsPage = lazy(() => import('./pages/jobs/JobsPage').then((m) => ({ default: m.JobsPage })));
const JobDetailPage = lazy(() => import('./pages/jobs/JobDetailPage').then((m) => ({ default: m.JobDetailPage })));
const NotificationsPage = lazy(() => import('./pages/shared/NotificationsPage').then((m) => ({ default: m.NotificationsPage })));
const SettingsPage = lazy(() => import('./pages/shared/SettingsPage').then((m) => ({ default: m.SettingsPage })));
const NotFoundPage = lazy(() => import('./pages/shared/NotFoundPage').then((m) => ({ default: m.NotFoundPage })));

const StudentDashboard = lazy(() => import('./pages/student/StudentDashboard').then((m) => ({ default: m.StudentDashboard })));
const StudentProfilePage = lazy(() => import('./pages/student/StudentProfilePage').then((m) => ({ default: m.StudentProfilePage })));
const StudentApplicationsPage = lazy(() => import('./pages/student/StudentApplicationsPage').then((m) => ({ default: m.StudentApplicationsPage })));
const StudentBookmarksPage = lazy(() => import('./pages/student/StudentBookmarksPage').then((m) => ({ default: m.StudentBookmarksPage })));
const StudentInterviewsPage = lazy(() => import('./pages/student/StudentInterviewsPage').then((m) => ({ default: m.StudentInterviewsPage })));

const RecruiterDashboard = lazy(() => import('./pages/recruiter/RecruiterDashboard').then((m) => ({ default: m.RecruiterDashboard })));
const RecruiterJobsPage = lazy(() => import('./pages/recruiter/RecruiterJobsPage').then((m) => ({ default: m.RecruiterJobsPage })));
const RecruiterJobFormPage = lazy(() => import('./pages/recruiter/RecruiterJobFormPage').then((m) => ({ default: m.RecruiterJobFormPage })));
const RecruiterApplicantsPage = lazy(() => import('./pages/recruiter/RecruiterApplicantsPage').then((m) => ({ default: m.RecruiterApplicantsPage })));
const RecruiterCandidatesPage = lazy(() => import('./pages/recruiter/RecruiterCandidatesPage').then((m) => ({ default: m.RecruiterCandidatesPage })));
const RecruiterInterviewsPage = lazy(() => import('./pages/recruiter/RecruiterInterviewsPage').then((m) => ({ default: m.RecruiterInterviewsPage })));
const RecruiterCompanyPage = lazy(() => import('./pages/recruiter/RecruiterCompanyPage').then((m) => ({ default: m.RecruiterCompanyPage })));

const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard').then((m) => ({ default: m.AdminDashboard })));
const AdminRecruitersPage = lazy(() => import('./pages/admin/AdminRecruitersPage').then((m) => ({ default: m.AdminRecruitersPage })));
const AdminJobsPage = lazy(() => import('./pages/admin/AdminJobsPage').then((m) => ({ default: m.AdminJobsPage })));
const AdminUsersPage = lazy(() => import('./pages/admin/AdminUsersPage').then((m) => ({ default: m.AdminUsersPage })));
const AdminCompaniesPage = lazy(() => import('./pages/admin/AdminCompaniesPage').then((m) => ({ default: m.AdminCompaniesPage })));
const AdminApplicationsPage = lazy(() => import('./pages/admin/AdminApplicationsPage').then((m) => ({ default: m.AdminApplicationsPage })));
const AdminReportsPage = lazy(() => import('./pages/admin/AdminReportsPage').then((m) => ({ default: m.AdminReportsPage })));
const AdminAuditLogsPage = lazy(() => import('./pages/admin/AdminAuditLogsPage').then((m) => ({ default: m.AdminAuditLogsPage })));

function FullPageLoader() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-surface-subtle">
      <Loader2 className="h-6 w-6 animate-spin text-accent" />
    </div>
  );
}

function ProtectedRoute({ roles, children }: { roles?: Role[]; children: React.ReactNode }) {
  const { user, loading, isAuthenticated } = useAuth();

  if (loading) return <FullPageLoader />;
  if (!isAuthenticated || !user) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to={getHomePathForRole(user.role)} replace />;
  return <>{children}</>;
}

export function App() {
  return (
    <ErrorBoundary>
      <QueryClientProvider client={queryClient}>
        <ThemeProvider>
          <ToastProvider>
            <AuthProvider>
              <BrowserRouter>
                <Suspense fallback={<FullPageLoader />}>
                  <Routes>
                    {/* Public */}
                    <Route path="/" element={<LandingPage />} />
                    <Route path="/login" element={<LoginPage />} />
                    <Route path="/register" element={<RegisterPage />} />
                    <Route path="/forgot-password" element={<ForgotPasswordPage />} />
                    <Route path="/reset-password" element={<ResetPasswordPage />} />
                    <Route path="/verify-email" element={<VerifyEmailPage />} />
                    <Route path="/jobs" element={<JobsPage />} />
                    <Route path="/jobs/:id" element={<JobDetailPage />} />

                    {/* Shared Auth */}
                    <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
                    <Route path="/settings" element={<ProtectedRoute><SettingsPage /></ProtectedRoute>} />

                    {/* Student */}
                    <Route path="/student/dashboard" element={<ProtectedRoute roles={['STUDENT']}><StudentDashboard /></ProtectedRoute>} />
                    <Route path="/student/profile" element={<ProtectedRoute roles={['STUDENT']}><StudentProfilePage /></ProtectedRoute>} />
                    <Route path="/student/applications" element={<ProtectedRoute roles={['STUDENT']}><StudentApplicationsPage /></ProtectedRoute>} />
                    <Route path="/student/bookmarks" element={<ProtectedRoute roles={['STUDENT']}><StudentBookmarksPage /></ProtectedRoute>} />
                    <Route path="/student/interviews" element={<ProtectedRoute roles={['STUDENT']}><StudentInterviewsPage /></ProtectedRoute>} />

                    {/* Recruiter */}
                    <Route path="/recruiter/dashboard" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterDashboard /></ProtectedRoute>} />
                    <Route path="/recruiter/jobs" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterJobsPage /></ProtectedRoute>} />
                    <Route path="/recruiter/jobs/new" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterJobFormPage /></ProtectedRoute>} />
                    <Route path="/recruiter/jobs/:id/edit" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterJobFormPage /></ProtectedRoute>} />
                    <Route path="/recruiter/jobs/:jobId/applicants" element={<ProtectedRoute roles={['RECRUITER', 'ADMIN']}><RecruiterApplicantsPage /></ProtectedRoute>} />
                    <Route path="/recruiter/candidates" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterCandidatesPage /></ProtectedRoute>} />
                    <Route path="/recruiter/interviews" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterInterviewsPage /></ProtectedRoute>} />
                    <Route path="/recruiter/company" element={<ProtectedRoute roles={['RECRUITER']}><RecruiterCompanyPage /></ProtectedRoute>} />

                    {/* Admin */}
                    <Route path="/admin/dashboard" element={<ProtectedRoute roles={['ADMIN']}><AdminDashboard /></ProtectedRoute>} />
                    <Route path="/admin/recruiters" element={<ProtectedRoute roles={['ADMIN']}><AdminRecruitersPage /></ProtectedRoute>} />
                    <Route path="/admin/jobs" element={<ProtectedRoute roles={['ADMIN']}><AdminJobsPage /></ProtectedRoute>} />
                    <Route path="/admin/users" element={<ProtectedRoute roles={['ADMIN']}><AdminUsersPage /></ProtectedRoute>} />
                    <Route path="/admin/companies" element={<ProtectedRoute roles={['ADMIN']}><AdminCompaniesPage /></ProtectedRoute>} />
                    <Route path="/admin/applications" element={<ProtectedRoute roles={['ADMIN']}><AdminApplicationsPage /></ProtectedRoute>} />
                    <Route path="/admin/reports" element={<ProtectedRoute roles={['ADMIN']}><AdminReportsPage /></ProtectedRoute>} />
                    <Route path="/admin/audit-logs" element={<ProtectedRoute roles={['ADMIN']}><AdminAuditLogsPage /></ProtectedRoute>} />

                    <Route path="*" element={<NotFoundPage />} />
                  </Routes>
                </Suspense>
              </BrowserRouter>
            </AuthProvider>
          </ToastProvider>
        </ThemeProvider>
      </QueryClientProvider>
    </ErrorBoundary>
  );
}

export default App;
