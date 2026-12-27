import React, { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Bell,
  Bookmark,
  Briefcase,
  Building2,
  Calendar,
  FileText,
  Flag,
  LayoutDashboard,
  LogOut,
  Menu,
  Search,
  ShieldCheck,
  UserCheck,
  UserCircle,
  Users,
  X,
  ClipboardList,
  Activity,
  Settings,
} from 'lucide-react';
import { BrandMark } from './BrandMark';
import { ThemeToggle } from './ThemeToggle';
import { useAuth } from '../../hooks/useAuth';
import { api } from '../../lib/api';
import { cn, getInitials } from '../../lib/utils';
import type { ApiResponse, Role } from '../../types/api';

interface NavItem {
  label: string;
  to: string;
  icon: React.ComponentType<{ className?: string }>;
}

const navByRole: Record<Role, NavItem[]> = {
  STUDENT: [
    { label: 'Overview', to: '/student/dashboard', icon: LayoutDashboard },
    { label: 'Discover Jobs', to: '/jobs', icon: Search },
    { label: 'Applications', to: '/student/applications', icon: FileText },
    { label: 'Interviews', to: '/student/interviews', icon: Calendar },
    { label: 'Saved Jobs', to: '/student/bookmarks', icon: Bookmark },
    { label: 'My Profile', to: '/student/profile', icon: UserCircle },
    { label: 'Notifications', to: '/notifications', icon: Bell },
    { label: 'Settings', to: '/settings', icon: Settings },
  ],
  RECRUITER: [
    { label: 'Overview', to: '/recruiter/dashboard', icon: LayoutDashboard },
    { label: 'Job Postings', to: '/recruiter/jobs', icon: Briefcase },
    { label: 'Candidates', to: '/recruiter/candidates', icon: Users },
    { label: 'Interviews', to: '/recruiter/interviews', icon: Calendar },
    { label: 'Company Profile', to: '/recruiter/company', icon: Building2 },
    { label: 'Notifications', to: '/notifications', icon: Bell },
    { label: 'Settings', to: '/settings', icon: Settings },
  ],
  ADMIN: [
    { label: 'Analytics', to: '/admin/dashboard', icon: LayoutDashboard },
    { label: 'Recruiters', to: '/admin/recruiters', icon: UserCheck },
    { label: 'Jobs Moderation', to: '/admin/jobs', icon: Briefcase },
    { label: 'Users', to: '/admin/users', icon: Users },
    { label: 'Companies', to: '/admin/companies', icon: Building2 },
    { label: 'Applications', to: '/admin/applications', icon: ClipboardList },
    { label: 'Reports', to: '/admin/reports', icon: Flag },
    { label: 'Audit Logs', to: '/admin/audit-logs', icon: Activity },
    { label: 'Notifications', to: '/notifications', icon: Bell },
    { label: 'Settings', to: '/settings', icon: Settings },
  ],
};

export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const { data: unreadCount = 0 } = useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<{ count: number }>>('/notifications/unread-count');
      return res.data.data.count;
    },
    refetchInterval: 30_000,
    enabled: !!user,
  });

  if (!user) return null;

  const items = navByRole[user.role];

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const sidebarContent = (
    <div className="flex h-full flex-col">
      <div className="flex h-16 items-center justify-between border-b border-line px-5">
        <Link to="/" onClick={() => setSidebarOpen(false)}>
          <BrandMark />
        </Link>
        <button
          className="rounded-lg p-1 text-ink-muted hover:bg-surface-hover lg:hidden"
          onClick={() => setSidebarOpen(false)}
          aria-label="Close sidebar"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <div className="flex-1 overflow-y-auto px-3 py-4">
        <p className="mb-2 px-2.5 text-[11px] font-medium uppercase tracking-wider text-ink-muted">
          {user.role === 'ADMIN' ? 'Placement Cell' : user.role === 'RECRUITER' ? 'Recruiting' : 'Student Portal'}
        </p>
        <nav className="space-y-0.5">
          {items.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  cn(
                    'flex items-center justify-between rounded-lg px-2.5 py-2 text-sm font-medium transition-colors',
                    isActive
                      ? 'bg-accent-soft text-accent-ink'
                      : 'text-ink-secondary hover:bg-surface-hover hover:text-ink'
                  )
                }
              >
                <span className="flex items-center gap-2.5">
                  <Icon className="h-4 w-4 shrink-0" />
                  {item.label}
                </span>
                {item.to === '/notifications' && unreadCount > 0 && (
                  <span className="rounded-full bg-accent px-1.5 py-0.5 text-[10px] font-semibold text-white tabular-nums">
                    {unreadCount > 99 ? '99+' : unreadCount}
                  </span>
                )}
              </NavLink>
            );
          })}
        </nav>
      </div>

      <div className="border-t border-line p-3">
        {user.role === 'RECRUITER' && user.recruiterVerificationStatus === 'PENDING' && (
          <div className="mb-3 rounded-lg border border-amber-500/30 bg-amber-500/10 p-2.5 text-xs text-amber-700 dark:text-amber-400">
            <div className="flex items-center gap-1.5 font-medium">
              <ShieldCheck className="h-3.5 w-3.5" />
              Pending Verification
            </div>
            <p className="mt-0.5 opacity-90">Awaiting placement cell approval to publish jobs.</p>
          </div>
        )}
        <div className="flex items-center gap-2.5 rounded-lg p-2">
          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-accent-soft text-xs font-semibold text-accent-ink">
            {getInitials(user.fullName)}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-medium text-ink">{user.fullName}</p>
            <p className="truncate text-xs text-ink-muted">{user.email}</p>
          </div>
          <button
            onClick={handleLogout}
            className="rounded-lg p-1.5 text-ink-muted transition hover:bg-surface-hover hover:text-rose-500"
            title="Sign out"
            aria-label="Sign out"
          >
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-surface-subtle">
      {/* Desktop Sidebar */}
      <aside className="hidden w-64 shrink-0 border-r border-line bg-surface lg:fixed lg:inset-y-0 lg:flex lg:flex-col">
        {sidebarContent}
      </aside>

      {/* Mobile Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div className="fixed inset-0 bg-black/40" onClick={() => setSidebarOpen(false)} />
          <aside className="fixed inset-y-0 left-0 w-64 border-r border-line bg-surface shadow-popover">
            {sidebarContent}
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex flex-1 flex-col lg:pl-64 min-w-0">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-line bg-surface/85 px-4 backdrop-blur-md sm:px-6">
          <div className="flex items-center gap-3">
            <button
              className="rounded-lg p-1.5 text-ink-secondary hover:bg-surface-hover lg:hidden"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open sidebar"
            >
              <Menu className="h-5 w-5" />
            </button>
            <Link
              to="/jobs"
              className="hidden items-center gap-2 rounded-lg border border-line bg-surface-subtle px-3 py-1.5 text-xs text-ink-muted transition hover:border-line-strong hover:text-ink sm:flex"
            >
              <Search className="h-3.5 w-3.5" />
              Browse active openings...
            </Link>
          </div>

          <div className="flex items-center gap-1.5">
            <ThemeToggle />
            <Link
              to="/notifications"
              className="relative flex h-9 w-9 items-center justify-center rounded-lg text-ink-secondary transition hover:bg-surface-hover hover:text-ink"
              aria-label="Notifications"
            >
              <Bell className="h-4 w-4" />
              {unreadCount > 0 && (
                <span className="absolute right-1.5 top-1.5 h-2 w-2 rounded-full bg-accent ring-2 ring-surface" />
              )}
            </Link>
          </div>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 p-4 sm:p-6 lg:p-8">
          {!user.emailVerified && (
            <div className="mb-5 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-500/30 bg-amber-500/10 px-4 py-2.5 text-xs text-amber-700 dark:text-amber-400">
              <span>Your email address is not yet verified. Verify it to secure your account and receive alerts.</span>
              <Link to="/settings" className="font-semibold underline underline-offset-2 hover:opacity-80">
                Verify in Settings →
              </Link>
            </div>
          )}
          {children}
        </main>
      </div>
    </div>
  );
}
