import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select, Textarea } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { PageHeader } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import type { ApiResponse, JobDetail, Skill } from '../../types/api';

export function RecruiterJobFormPage() {
  const { id } = useParams<{ id: string }>();
  const isEdit = !!id;
  const navigate = useNavigate();
  const qc = useQueryClient();
  const toast = useToast();

  const { data: skills = [] } = useQuery({
    queryKey: ['skills'],
    queryFn: async () => (await api.get<ApiResponse<Skill[]>>('/skills')).data.data,
  });

  const { data: existing } = useQuery({
    queryKey: ['job', id],
    queryFn: async () => (await api.get<ApiResponse<JobDetail>>(`/jobs/${id}`)).data.data,
    enabled: isEdit,
  });

  const [form, setForm] = useState({
    title: '',
    description: '',
    responsibilities: '',
    location: 'Bengaluru, India',
    workMode: 'HYBRID',
    jobType: 'FULL_TIME',
    salaryMin: '',
    salaryMax: '',
    currency: 'INR',
    minCgpa: '7.0',
    maxBacklogs: '0',
    allowedDegrees: 'B.Tech,M.Tech,MCA',
    graduationYears: '2026',
    minExperienceYears: '0',
    openings: '3',
    status: 'ACTIVE',
    applicationDeadline: '',
  });
  const [selectedSkills, setSelectedSkills] = useState<Array<{ skillId: number; mandatory: boolean }>>([]);

  useEffect(() => {
    if (existing) {
      setForm({
        title: existing.title,
        description: existing.description,
        responsibilities: existing.responsibilities || '',
        location: existing.location,
        workMode: existing.workMode,
        jobType: existing.jobType,
        salaryMin: existing.salaryMin ? String(existing.salaryMin) : '',
        salaryMax: existing.salaryMax ? String(existing.salaryMax) : '',
        currency: existing.currency,
        minCgpa: String(existing.minCgpa),
        maxBacklogs: String(existing.maxBacklogs),
        allowedDegrees: existing.allowedDegrees || '',
        graduationYears: existing.graduationYears || '',
        minExperienceYears: String(existing.minExperienceYears),
        openings: String(existing.openings),
        status: existing.status,
        applicationDeadline: existing.applicationDeadline ? existing.applicationDeadline.slice(0, 10) : '',
      });
      setSelectedSkills(existing.requiredSkills.map((s) => ({ skillId: s.skillId, mandatory: s.mandatory })));
    }
  }, [existing]);

  const toggleSkill = (skillId: number) => {
    setSelectedSkills((prev) =>
      prev.some((s) => s.skillId === skillId)
        ? prev.filter((s) => s.skillId !== skillId)
        : [...prev, { skillId, mandatory: true }]
    );
  };

  const save = useMutation({
    mutationFn: async () => {
      const payload = {
        ...form,
        salaryMin: form.salaryMin ? Number(form.salaryMin) : null,
        salaryMax: form.salaryMax ? Number(form.salaryMax) : null,
        minCgpa: Number(form.minCgpa || 0),
        maxBacklogs: Number(form.maxBacklogs || 0),
        minExperienceYears: Number(form.minExperienceYears || 0),
        openings: Number(form.openings || 1),
        applicationDeadline: form.applicationDeadline ? `${form.applicationDeadline}T23:59:59Z` : null,
        requiredSkills: selectedSkills.map((s) => ({ ...s, minProficiency: 'BEGINNER' })),
      };
      if (isEdit) return api.put(`/jobs/${id}`, payload);
      return api.post('/jobs', payload);
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['recruiter', 'jobs'] });
      qc.invalidateQueries({ queryKey: ['jobs'] });
      toast.success(isEdit ? 'Job posting updated' : 'Job posting published');
      navigate('/recruiter/jobs');
    },
    onError: (err) => toast.error('Could not save job', getErrorMessage(err)),
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    save.mutate();
  };

  return (
    <AppShell>
      <Link to="/recruiter/jobs" className="mb-4 inline-flex items-center gap-1.5 text-xs font-medium text-ink-muted hover:text-ink">
        <ArrowLeft className="h-3.5 w-3.5" /> Back to job postings
      </Link>
      <PageHeader
        title={isEdit ? 'Edit Job Posting' : 'Create New Job Posting'}
        description="Define role details and strict eligibility criteria evaluated automatically for every applicant."
      />

      <form onSubmit={handleSubmit} className="space-y-6">
        <Card className="p-6 space-y-4">
          <h2 className="text-sm font-semibold text-ink">Role Information</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Job Title" required value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="Software Engineer — Java Backend" />
            <Input label="Location" required value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
            <Select label="Work Mode" value={form.workMode} onChange={(e) => setForm({ ...form, workMode: e.target.value })}>
              <option value="HYBRID">Hybrid</option>
              <option value="REMOTE">Remote</option>
              <option value="ONSITE">On-site</option>
            </Select>
            <Select label="Job Type" value={form.jobType} onChange={(e) => setForm({ ...form, jobType: e.target.value })}>
              <option value="FULL_TIME">Full Time</option>
              <option value="INTERNSHIP">Internship</option>
              <option value="CONTRACT">Contract</option>
            </Select>
            <Input label="Min Salary (annual)" type="number" value={form.salaryMin} onChange={(e) => setForm({ ...form, salaryMin: e.target.value })} placeholder="1200000" />
            <Input label="Max Salary (annual)" type="number" value={form.salaryMax} onChange={(e) => setForm({ ...form, salaryMax: e.target.value })} placeholder="1800000" />
            <Input label="Openings" type="number" min={1} value={form.openings} onChange={(e) => setForm({ ...form, openings: e.target.value })} />
            <Input label="Application Deadline" type="date" value={form.applicationDeadline} onChange={(e) => setForm({ ...form, applicationDeadline: e.target.value })} />
          </div>
          <Textarea label="Description" rows={4} required value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <Textarea label="Responsibilities" rows={3} value={form.responsibilities} onChange={(e) => setForm({ ...form, responsibilities: e.target.value })} />
        </Card>

        <Card className="p-6 space-y-4">
          <h2 className="text-sm font-semibold text-ink">Eligibility Rules</h2>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Input label="Minimum CGPA" type="number" step="0.01" min={0} max={10} value={form.minCgpa} onChange={(e) => setForm({ ...form, minCgpa: e.target.value })} />
            <Input label="Max Active Backlogs" type="number" min={0} value={form.maxBacklogs} onChange={(e) => setForm({ ...form, maxBacklogs: e.target.value })} />
            <Input label="Min Experience (yrs)" type="number" step="0.5" min={0} value={form.minExperienceYears} onChange={(e) => setForm({ ...form, minExperienceYears: e.target.value })} />
            <Select label="Initial Status" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              <option value="ACTIVE">Active (Published)</option>
              <option value="DRAFT">Draft</option>
              <option value="PAUSED">Paused</option>
            </Select>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Allowed Degrees (comma-separated)" value={form.allowedDegrees} onChange={(e) => setForm({ ...form, allowedDegrees: e.target.value })} placeholder="B.Tech,M.Tech,MCA" />
            <Input label="Graduation Years (comma-separated)" value={form.graduationYears} onChange={(e) => setForm({ ...form, graduationYears: e.target.value })} placeholder="2025,2026" />
          </div>

          <div>
            <p className="mb-2 text-xs font-medium text-ink-secondary">Required Technical Skills (click to toggle)</p>
            <div className="flex flex-wrap gap-1.5">
              {skills.map((skill) => {
                const selected = selectedSkills.some((s) => s.skillId === skill.id);
                return (
                  <button
                    type="button"
                    key={skill.id}
                    onClick={() => toggleSkill(skill.id)}
                    className="focus:outline-none"
                  >
                    <Badge tone={selected ? 'accent' : 'neutral'} className="cursor-pointer py-1 px-2.5 text-xs">
                      {skill.name}
                    </Badge>
                  </button>
                );
              })}
            </div>
          </div>
        </Card>

        <div className="flex justify-end gap-3">
          <Link to="/recruiter/jobs"><Button variant="outline">Cancel</Button></Link>
          <Button type="submit" loading={save.isPending}>{isEdit ? 'Save Changes' : 'Publish Job'}</Button>
        </div>
      </form>
    </AppShell>
  );
}
