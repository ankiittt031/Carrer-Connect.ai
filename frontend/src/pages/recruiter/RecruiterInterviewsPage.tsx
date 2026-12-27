import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Calendar, Clock, ExternalLink } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select, Textarea } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { EmptyState, ErrorState, Modal, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { formatDateTime, formatEnumLabel } from '../../lib/utils';
import type { ApiResponse, Interview, InterviewStatus } from '../../types/api';

export function RecruiterInterviewsPage() {
  const qc = useQueryClient();
  const toast = useToast();
  const [editing, setEditing] = useState<Interview | null>(null);
  const [status, setStatus] = useState<InterviewStatus>('COMPLETED');
  const [feedback, setFeedback] = useState('');
  const [rating, setRating] = useState('4');

  const { data: interviews = [], isLoading, isError, refetch } = useQuery({
    queryKey: ['interviews', 'me'],
    queryFn: async () => (await api.get<ApiResponse<Interview[]>>('/interviews/me')).data.data,
  });

  const update = useMutation({
    mutationFn: async () =>
      api.put(`/interviews/${editing!.id}`, {
        status,
        feedback: feedback || undefined,
        rating: rating ? Number(rating) : undefined,
      }),
    onSuccess: () => {
      setEditing(null);
      qc.invalidateQueries({ queryKey: ['interviews'] });
      toast.success('Interview updated');
    },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  return (
    <AppShell>
      <PageHeader title="Interviews" description="Manage scheduled rounds, mark outcomes, and capture structured feedback." />
      {isLoading ? (
        <Skeleton className="h-64" />
      ) : isError ? (
        <ErrorState onRetry={() => refetch()} />
      ) : interviews.length === 0 ? (
        <EmptyState icon={Calendar} title="No interviews scheduled" description="Schedule interviews from any job's applicants pipeline." />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {interviews.map((item) => (
            <Card key={item.id} className="p-5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="text-sm font-semibold text-ink">{item.roundName} — {item.studentName}</h3>
                  <p className="text-xs text-ink-muted">{item.jobTitle} • {item.studentEmail}</p>
                </div>
                <StatusBadge status={item.status} />
              </div>
              <div className="mt-3 flex flex-wrap gap-3 text-xs text-ink-secondary">
                <span className="flex items-center gap-1"><Calendar className="h-3.5 w-3.5" />{formatDateTime(item.scheduledAt)}</span>
                <span className="flex items-center gap-1"><Clock className="h-3.5 w-3.5" />{item.durationMinutes} min</span>
                <Badge tone="neutral">{formatEnumLabel(item.interviewType)}</Badge>
              </div>
              {item.meetingLink && (
                <a href={item.meetingLink} target="_blank" rel="noreferrer" className="mt-3 inline-flex items-center gap-1 text-xs font-medium text-accent hover:underline">
                  Meeting link <ExternalLink className="h-3 w-3" />
                </a>
              )}
              {item.feedback && <p className="mt-3 rounded-lg bg-surface-subtle p-2.5 text-xs text-ink-secondary">{item.feedback}</p>}
              <div className="mt-4 flex justify-end border-t border-line pt-3">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    setEditing(item);
                    setStatus(item.status);
                    setFeedback(item.feedback || '');
                    setRating(String(item.rating || 4));
                  }}
                >
                  Update Outcome
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal open={!!editing} onClose={() => setEditing(null)} title="Update Interview Outcome">
        <div className="space-y-3">
          <Select label="Status" value={status} onChange={(e) => setStatus(e.target.value as InterviewStatus)}>
            <option value="SCHEDULED">Scheduled</option>
            <option value="COMPLETED">Completed</option>
            <option value="RESCHEDULED">Rescheduled</option>
            <option value="CANCELLED">Cancelled</option>
            <option value="NO_SHOW">No Show</option>
          </Select>
          <Input label="Rating (1–5)" type="number" min={1} max={5} value={rating} onChange={(e) => setRating(e.target.value)} />
          <Textarea label="Interviewer Feedback" rows={4} value={feedback} onChange={(e) => setFeedback(e.target.value)} />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setEditing(null)}>Cancel</Button>
            <Button loading={update.isPending} onClick={() => update.mutate()}>Save Feedback</Button>
          </div>
        </div>
      </Modal>
    </AppShell>
  );
}
