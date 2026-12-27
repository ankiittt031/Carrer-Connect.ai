import React from 'react';
import { cn, formatEnumLabel } from '../../lib/utils';

export function Card({ className, children, ...props }: React.HTMLAttributes<HTMLDivElement>) {
  return (
    <div
      className={cn(
        'rounded-xl border border-line bg-surface shadow-subtle',
        className
      )}
      {...props}
    >
      {children}
    </div>
  );
}

type BadgeTone = 'neutral' | 'accent' | 'success' | 'warning' | 'danger' | 'info';

const toneClasses: Record<BadgeTone, string> = {
  neutral: 'bg-surface-hover text-ink-secondary border-line',
  accent: 'bg-accent-soft text-accent-ink border-accent/20',
  success: 'bg-emerald-500/10 text-emerald-700 dark:text-emerald-400 border-emerald-500/20',
  warning: 'bg-amber-500/10 text-amber-700 dark:text-amber-400 border-amber-500/20',
  danger: 'bg-rose-500/10 text-rose-700 dark:text-rose-400 border-rose-500/20',
  info: 'bg-sky-500/10 text-sky-700 dark:text-sky-400 border-sky-500/20',
};

export function Badge({
  tone = 'neutral',
  className,
  children,
}: {
  tone?: BadgeTone;
  className?: string;
  children: React.ReactNode;
}) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-md border px-2 py-0.5 text-[11px] font-medium whitespace-nowrap',
        toneClasses[tone],
        className
      )}
    >
      {children}
    </span>
  );
}

const statusToneMap: Record<string, BadgeTone> = {
  APPLIED: 'info',
  UNDER_REVIEW: 'warning',
  SHORTLISTED: 'accent',
  INTERVIEW_SCHEDULED: 'accent',
  SELECTED: 'success',
  REJECTED: 'danger',
  WITHDRAWN: 'neutral',
  ACTIVE: 'success',
  DRAFT: 'neutral',
  PAUSED: 'warning',
  CLOSED: 'neutral',
  EXPIRED: 'danger',
  VERIFIED: 'success',
  PENDING: 'warning',
  SCHEDULED: 'info',
  COMPLETED: 'success',
  CANCELLED: 'danger',
  RESCHEDULED: 'warning',
  NO_SHOW: 'danger',
  PLACED: 'success',
  INTERVIEWING: 'accent',
  SEEKING: 'info',
  NOT_SEEKING: 'neutral',
  OPEN: 'warning',
  REVIEWING: 'info',
  RESOLVED: 'success',
  DISMISSED: 'neutral',
};

export function StatusBadge({ status, className }: { status?: string; className?: string }) {
  if (!status) return null;
  const tone = statusToneMap[status] || 'neutral';
  return (
    <Badge tone={tone} className={className}>
      <span className="h-1.5 w-1.5 rounded-full bg-current opacity-80" />
      {formatEnumLabel(status)}
    </Badge>
  );
}
