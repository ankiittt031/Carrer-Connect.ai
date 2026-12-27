import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Briefcase } from 'lucide-react';
import { Button } from '../components/ui/Button';
import { StatusBadge } from '../components/ui/Primitives';
import { EmptyState, Pagination, StatCard } from '../components/ui/Feedback';

describe('UI primitives', () => {
  it('renders Button and handles clicks', async () => {
    const onClick = vi.fn();
    render(<Button onClick={onClick}>Apply Now</Button>);
    await userEvent.click(screen.getByRole('button', { name: 'Apply Now' }));
    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it('disables Button while loading', () => {
    render(<Button loading>Saving</Button>);
    expect(screen.getByRole('button', { name: /Saving/i })).toBeDisabled();
  });

  it('renders formatted StatusBadge', () => {
    render(<StatusBadge status="INTERVIEW_SCHEDULED" />);
    expect(screen.getByText('Interview Scheduled')).toBeInTheDocument();
  });

  it('renders StatCard with metric and sublabel', () => {
    render(<StatCard label="Active Jobs" value={14} sublabel="Live drives" icon={Briefcase} />);
    expect(screen.getByText('Active Jobs')).toBeInTheDocument();
    expect(screen.getByText('14')).toBeInTheDocument();
    expect(screen.getByText('Live drives')).toBeInTheDocument();
  });

  it('renders EmptyState and triggers Pagination callbacks', async () => {
    const onPageChange = vi.fn();
    render(
      <>
        <EmptyState icon={Briefcase} title="No jobs" description="Check back later" />
        <Pagination page={1} totalPages={3} onPageChange={onPageChange} />
      </>
    );
    expect(screen.getByText('No jobs')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /Next/i }));
    expect(onPageChange).toHaveBeenCalledWith(2);
  });
});
