import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2 } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Textarea } from '../../components/ui/Field';
import { Badge, Card, StatusBadge } from '../../components/ui/Primitives';
import { ErrorState, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import type { ApiResponse, RecruiterProfile } from '../../types/api';

export function RecruiterCompanyPage() {
  const qc = useQueryClient();
  const toast = useToast();

  const { data: profile, isLoading, isError, refetch } = useQuery({
    queryKey: ['recruiter', 'profile'],
    queryFn: async () => (await api.get<ApiResponse<RecruiterProfile>>('/recruiters/me/profile')).data.data,
  });

  const [companyForm, setCompanyForm] = useState({
    name: '', industry: '', website: '', headquarters: '', sizeRange: '', description: '',
  });
  const [recForm, setRecForm] = useState({ designation: '', department: '', phone: '', linkedinUrl: '' });

  useEffect(() => {
    if (profile) {
      setCompanyForm({
        name: profile.company.name || '',
        industry: profile.company.industry || '',
        website: profile.company.website || '',
        headquarters: profile.company.headquarters || '',
        sizeRange: profile.company.sizeRange || '',
        description: profile.company.description || '',
      });
      setRecForm({
        designation: profile.designation || '',
        department: profile.department || '',
        phone: profile.phone || '',
        linkedinUrl: profile.linkedinUrl || '',
      });
    }
  }, [profile]);

  const saveRecruiter = useMutation({
    mutationFn: async () => api.put('/recruiters/me/profile', recForm),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['recruiter', 'profile'] }); toast.success('Recruiter profile updated'); },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  const saveCompany = useMutation({
    mutationFn: async () => api.put(`/companies/${profile!.company.id}`, companyForm),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['recruiter', 'profile'] }); toast.success('Company profile updated'); },
    onError: (err) => toast.error('Update failed', getErrorMessage(err)),
  });

  if (isLoading) return <AppShell><Skeleton className="h-96" /></AppShell>;
  if (isError || !profile) return <AppShell><ErrorState onRetry={() => refetch()} /></AppShell>;

  return (
    <AppShell>
      <PageHeader
        title="Company & Recruiter Profile"
        description="Maintain your organization details displayed to campus candidates."
        actions={<StatusBadge status={profile.verificationStatus} />}
      />
      <div className="space-y-6">
        <Card className="p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-ink">Company Information</h2>
            {profile.company.verified && <Badge tone="success"><CheckCircle2 className="h-3 w-3" /> Verified Partner</Badge>}
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Company Name" value={companyForm.name} onChange={(e) => setCompanyForm({ ...companyForm, name: e.target.value })} />
            <Input label="Industry" value={companyForm.industry} onChange={(e) => setCompanyForm({ ...companyForm, industry: e.target.value })} />
            <Input label="Headquarters" value={companyForm.headquarters} onChange={(e) => setCompanyForm({ ...companyForm, headquarters: e.target.value })} />
            <Input label="Company Size" placeholder="500-1000" value={companyForm.sizeRange} onChange={(e) => setCompanyForm({ ...companyForm, sizeRange: e.target.value })} />
            <Input label="Website" value={companyForm.website} onChange={(e) => setCompanyForm({ ...companyForm, website: e.target.value })} />
          </div>
          <Textarea label="About Company" rows={4} value={companyForm.description} onChange={(e) => setCompanyForm({ ...companyForm, description: e.target.value })} />
          <div className="flex justify-end">
            <Button loading={saveCompany.isPending} onClick={() => saveCompany.mutate()}>Save Company</Button>
          </div>
        </Card>

        <Card className="p-6 space-y-4">
          <h2 className="text-sm font-semibold text-ink">Recruiter Contact Details</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Designation" value={recForm.designation} onChange={(e) => setRecForm({ ...recForm, designation: e.target.value })} />
            <Input label="Department" value={recForm.department} onChange={(e) => setRecForm({ ...recForm, department: e.target.value })} />
            <Input label="Phone" value={recForm.phone} onChange={(e) => setRecForm({ ...recForm, phone: e.target.value })} />
            <Input label="LinkedIn URL" value={recForm.linkedinUrl} onChange={(e) => setRecForm({ ...recForm, linkedinUrl: e.target.value })} />
          </div>
          <div className="flex justify-end">
            <Button variant="outline" loading={saveRecruiter.isPending} onClick={() => saveRecruiter.mutate()}>Save Details</Button>
          </div>
        </Card>
      </div>
    </AppShell>
  );
}
