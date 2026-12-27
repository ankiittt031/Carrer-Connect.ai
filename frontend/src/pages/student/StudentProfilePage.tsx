import React, { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Download,
  FileText,
  Plus,
  Star,
  Trash2,
  Upload,
  ExternalLink,
} from 'lucide-react';
import { AppShell } from '../../components/layout/AppShell';
import { Button } from '../../components/ui/Button';
import { Input, Select, Textarea } from '../../components/ui/Field';
import { Badge, Card } from '../../components/ui/Primitives';
import { ConfirmModal, ErrorState, Modal, PageHeader, Skeleton } from '../../components/ui/Feedback';
import { useToast } from '../../hooks/useToast';
import { api, getErrorMessage } from '../../lib/api';
import { downloadResumeFile } from '../../lib/download';
import { formatDate, formatFileSize } from '../../lib/utils';
import type { ApiResponse, Proficiency, Skill, StudentProfile } from '../../types/api';

export function StudentProfilePage() {
  const qc = useQueryClient();
  const toast = useToast();

  const { data: profile, isLoading, isError, refetch } = useQuery({
    queryKey: ['student', 'profile'],
    queryFn: async () => (await api.get<ApiResponse<StudentProfile>>('/students/me/profile')).data.data,
  });

  const { data: skillCatalog = [] } = useQuery({
    queryKey: ['skills'],
    queryFn: async () => (await api.get<ApiResponse<Skill[]>>('/skills')).data.data,
  });

  const [form, setForm] = useState<Record<string, string>>({});
  const [skillModal, setSkillModal] = useState(false);
  const [selectedSkillId, setSelectedSkillId] = useState('');
  const [selectedProf, setSelectedProf] = useState<Proficiency>('INTERMEDIATE');
  const [projModal, setProjModal] = useState(false);
  const [projForm, setProjForm] = useState({ title: '', summary: '', techStack: '', repoUrl: '', liveUrl: '' });
  const [expModal, setExpModal] = useState(false);
  const [expForm, setExpForm] = useState({ companyName: '', title: '', location: '', startDate: '', endDate: '', current: false, description: '' });
  const [eduModal, setEduModal] = useState(false);
  const [eduForm, setEduForm] = useState({ institution: '', degree: '', fieldOfStudy: '', startDate: '', endDate: '', grade: '' });
  const [deleteResumeId, setDeleteResumeId] = useState<string | null>(null);

  useEffect(() => {
    if (profile) {
      setForm({
        rollNumber: profile.rollNumber || '',
        university: profile.university || '',
        degree: profile.degree || '',
        branch: profile.branch || '',
        graduationYear: profile.graduationYear ? String(profile.graduationYear) : '',
        cgpa: profile.cgpa != null ? String(profile.cgpa) : '',
        activeBacklogs: String(profile.activeBacklogs ?? 0),
        yearsOfExperience: String(profile.yearsOfExperience ?? 0),
        headline: profile.headline || '',
        bio: profile.bio || '',
        phone: profile.phone || '',
        location: profile.location || '',
        githubUrl: profile.githubUrl || '',
        linkedinUrl: profile.linkedinUrl || '',
        portfolioUrl: profile.portfolioUrl || '',
        placementStatus: profile.placementStatus,
      });
    }
  }, [profile]);

  const invalidate = () => {
    qc.invalidateQueries({ queryKey: ['student', 'profile'] });
    qc.invalidateQueries({ queryKey: ['analytics', 'student'] });
  };

  const saveProfile = useMutation({
    mutationFn: async () =>
      api.put('/students/me/profile', {
        ...form,
        graduationYear: form.graduationYear ? Number(form.graduationYear) : null,
        cgpa: form.cgpa ? Number(form.cgpa) : null,
        activeBacklogs: Number(form.activeBacklogs || 0),
        yearsOfExperience: Number(form.yearsOfExperience || 0),
      }),
    onSuccess: () => { invalidate(); toast.success('Profile saved'); },
    onError: (err) => toast.error('Save failed', getErrorMessage(err)),
  });

  const uploadResume = useMutation({
    mutationFn: async (file: File) => {
      const fd = new FormData();
      fd.append('file', file);
      return api.post('/resumes', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
    },
    onSuccess: () => { invalidate(); toast.success('Resume uploaded securely'); },
    onError: (err) => toast.error('Upload failed', getErrorMessage(err)),
  });

  const downloadResume = async (id: string, filename: string) => {
    try {
      await downloadResumeFile(id, filename);
    } catch (err) {
      toast.error('Download failed', getErrorMessage(err));
    }
  };

  const setPrimaryResume = useMutation({
    mutationFn: async (id: string) => api.put(`/resumes/${id}/primary`),
    onSuccess: () => { invalidate(); toast.success('Primary resume updated'); },
  });

  const deleteResume = useMutation({
    mutationFn: async (id: string) => api.delete(`/resumes/${id}`),
    onSuccess: () => { setDeleteResumeId(null); invalidate(); toast.success('Resume deleted'); },
  });

  const addSkill = useMutation({
    mutationFn: async () => api.post('/students/me/skills', { skillId: Number(selectedSkillId), proficiency: selectedProf, yearsUsed: 1 }),
    onSuccess: () => { invalidate(); setSkillModal(false); setSelectedSkillId(''); toast.success('Skill added'); },
    onError: (err) => toast.error('Failed', getErrorMessage(err)),
  });

  const removeSkill = useMutation({
    mutationFn: async (id: string) => api.delete(`/students/me/skills/${id}`),
    onSuccess: invalidate,
  });

  const addProject = useMutation({
    mutationFn: async () => api.post('/students/me/projects', projForm),
    onSuccess: () => { invalidate(); setProjModal(false); setProjForm({ title: '', summary: '', techStack: '', repoUrl: '', liveUrl: '' }); toast.success('Project added'); },
    onError: (err) => toast.error('Failed', getErrorMessage(err)),
  });

  const deleteProject = useMutation({
    mutationFn: async (id: string) => api.delete(`/students/me/projects/${id}`),
    onSuccess: invalidate,
  });

  const addExp = useMutation({
    mutationFn: async () => api.post('/students/me/experiences', { ...expForm, endDate: expForm.current || !expForm.endDate ? null : expForm.endDate }),
    onSuccess: () => { invalidate(); setExpModal(false); setExpForm({ companyName: '', title: '', location: '', startDate: '', endDate: '', current: false, description: '' }); toast.success('Experience added'); },
    onError: (err) => toast.error('Failed', getErrorMessage(err)),
  });

  const deleteExp = useMutation({
    mutationFn: async (id: string) => api.delete(`/students/me/experiences/${id}`),
    onSuccess: invalidate,
  });

  const addEdu = useMutation({
    mutationFn: async () => api.post('/students/me/educations', { ...eduForm, startDate: eduForm.startDate || null, endDate: eduForm.endDate || null }),
    onSuccess: () => { invalidate(); setEduModal(false); setEduForm({ institution: '', degree: '', fieldOfStudy: '', startDate: '', endDate: '', grade: '' }); toast.success('Education added'); },
    onError: (err) => toast.error('Failed', getErrorMessage(err)),
  });

  const deleteEdu = useMutation({
    mutationFn: async (id: string) => api.delete(`/students/me/educations/${id}`),
    onSuccess: invalidate,
  });

  if (isLoading) return <AppShell><Skeleton className="h-96" /></AppShell>;
  if (isError || !profile) return <AppShell><ErrorState onRetry={() => refetch()} /></AppShell>;

  return (
    <AppShell>
      <PageHeader
        title="My Professional Profile"
        description={`Profile strength: ${profile.profileCompletion}% • Used by the automated Eligibility Engine and recruiters.`}
      />

      <div className="space-y-6">
        {/* Core Profile Form */}
        <Card className="p-6">
          <h2 className="text-sm font-semibold text-ink">Academic & Contact Information</h2>
          <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Input label="University" value={form.university || ''} onChange={(e) => setForm({ ...form, university: e.target.value })} />
            <Input label="Roll Number" value={form.rollNumber || ''} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} />
            <Input label="Degree" value={form.degree || ''} onChange={(e) => setForm({ ...form, degree: e.target.value })} placeholder="B.Tech" />
            <Input label="Branch / Major" value={form.branch || ''} onChange={(e) => setForm({ ...form, branch: e.target.value })} />
            <Input label="Graduation Year" type="number" value={form.graduationYear || ''} onChange={(e) => setForm({ ...form, graduationYear: e.target.value })} />
            <Input label="CGPA (0–10)" type="number" step="0.01" min={0} max={10} value={form.cgpa || ''} onChange={(e) => setForm({ ...form, cgpa: e.target.value })} />
            <Input label="Active Backlogs" type="number" min={0} value={form.activeBacklogs || '0'} onChange={(e) => setForm({ ...form, activeBacklogs: e.target.value })} />
            <Input label="Experience (Years)" type="number" step="0.5" min={0} value={form.yearsOfExperience || '0'} onChange={(e) => setForm({ ...form, yearsOfExperience: e.target.value })} />
            <Select label="Placement Status" value={form.placementStatus || 'SEEKING'} onChange={(e) => setForm({ ...form, placementStatus: e.target.value })}>
              <option value="SEEKING">Seeking</option>
              <option value="INTERVIEWING">Interviewing</option>
              <option value="PLACED">Placed</option>
              <option value="NOT_SEEKING">Not Seeking</option>
            </Select>
            <Input label="Headline" value={form.headline || ''} onChange={(e) => setForm({ ...form, headline: e.target.value })} />
            <Input label="Location" value={form.location || ''} onChange={(e) => setForm({ ...form, location: e.target.value })} />
            <Input label="Phone" value={form.phone || ''} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <Input label="GitHub URL" value={form.githubUrl || ''} onChange={(e) => setForm({ ...form, githubUrl: e.target.value })} />
            <Input label="LinkedIn URL" value={form.linkedinUrl || ''} onChange={(e) => setForm({ ...form, linkedinUrl: e.target.value })} />
            <Input label="Portfolio URL" value={form.portfolioUrl || ''} onChange={(e) => setForm({ ...form, portfolioUrl: e.target.value })} />
          </div>
          <div className="mt-4">
            <Textarea label="Professional Bio" rows={3} value={form.bio || ''} onChange={(e) => setForm({ ...form, bio: e.target.value })} />
          </div>
          <div className="mt-4 flex justify-end">
            <Button loading={saveProfile.isPending} onClick={() => saveProfile.mutate()}>Save Profile</Button>
          </div>
        </Card>

        {/* Resumes */}
        <Card className="p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="text-sm font-semibold text-ink">Resumes (PDF / DOCX, max 5 MB)</h2>
              <p className="text-xs text-ink-muted">Magic-byte verified and encrypted with authorized-only access.</p>
            </div>
            <label className="cursor-pointer">
              <input
                type="file"
                accept=".pdf,.docx"
                className="hidden"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) uploadResume.mutate(file);
                  e.target.value = '';
                }}
              />
              <span className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-line bg-surface px-3 text-xs font-medium text-ink transition hover:bg-surface-hover">
                <Upload className="h-3.5 w-3.5" />
                {uploadResume.isPending ? 'Uploading...' : 'Upload Resume'}
              </span>
            </label>
          </div>
          <div className="mt-4 space-y-2">
            {profile.resumes.length === 0 ? (
              <p className="text-xs text-ink-muted">No resumes uploaded yet.</p>
            ) : (
              profile.resumes.map((r) => (
                <div key={r.id} className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-line bg-surface-subtle p-3">
                  <div className="flex items-center gap-3">
                    <FileText className="h-4 w-4 text-accent" />
                    <div>
                      <p className="text-xs font-medium text-ink">{r.originalFilename}</p>
                      <p className="text-[11px] text-ink-muted">{formatFileSize(r.fileSizeBytes)} • {formatDate(r.uploadedAt)}</p>
                    </div>
                    {r.primary && <Badge tone="success">Primary</Badge>}
                  </div>
                  <div className="flex items-center gap-1.5">
                    {!r.primary && (
                      <Button variant="ghost" size="sm" onClick={() => setPrimaryResume.mutate(r.id)}>
                        <Star className="h-3.5 w-3.5" /> Set primary
                      </Button>
                    )}
                    <Button variant="outline" size="sm" onClick={() => downloadResume(r.id, r.originalFilename)}>
                      <Download className="h-3.5 w-3.5" />
                    </Button>
                    <Button variant="ghost" size="sm" onClick={() => setDeleteResumeId(r.id)} aria-label="Delete resume">
                      <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                    </Button>
                  </div>
                </div>
              ))
            )}
          </div>
        </Card>

        {/* Technical Skills */}
        <Card className="p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-ink">Technical Skills</h2>
            <Button variant="outline" size="sm" onClick={() => setSkillModal(true)}>
              <Plus className="h-3.5 w-3.5" /> Add Skill
            </Button>
          </div>
          <div className="mt-4 flex flex-wrap gap-2">
            {profile.skills.length === 0 ? (
              <p className="text-xs text-ink-muted">Add technical skills to match job prerequisites.</p>
            ) : (
              profile.skills.map((s) => (
                <Badge key={s.id} tone="accent" className="gap-2 py-1 pl-2.5 pr-1.5 text-xs">
                  {s.skillName} <span className="opacity-70">({s.proficiency})</span>
                  <button onClick={() => removeSkill.mutate(s.id)} className="hover:text-rose-500" aria-label={`Remove ${s.skillName}`}>
                    ×
                  </button>
                </Badge>
              ))
            )}
          </div>
        </Card>

        {/* Projects */}
        <Card className="p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-ink">Project Portfolio</h2>
            <Button variant="outline" size="sm" onClick={() => setProjModal(true)}>
              <Plus className="h-3.5 w-3.5" /> Add Project
            </Button>
          </div>
          <div className="mt-4 grid gap-3 md:grid-cols-2">
            {profile.projects.map((p) => (
              <div key={p.id} className="rounded-lg border border-line bg-surface-subtle p-4">
                <div className="flex items-start justify-between gap-2">
                  <h3 className="text-sm font-semibold text-ink">{p.title}</h3>
                  <button onClick={() => deleteProject.mutate(p.id)} className="text-ink-muted hover:text-rose-500"><Trash2 className="h-3.5 w-3.5" /></button>
                </div>
                <p className="mt-1.5 text-xs text-ink-secondary">{p.summary}</p>
                {p.techStack && <p className="mt-2 font-mono text-[11px] text-accent-ink">{p.techStack}</p>}
                <div className="mt-2.5 flex gap-3 text-xs">
                  {p.repoUrl && <a href={p.repoUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 text-accent hover:underline">Source <ExternalLink className="h-3 w-3" /></a>}
                  {p.liveUrl && <a href={p.liveUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 text-accent hover:underline">Live Demo <ExternalLink className="h-3 w-3" /></a>}
                </div>
              </div>
            ))}
          </div>
        </Card>

        {/* Experience & Education */}
        <div className="grid gap-6 lg:grid-cols-2">
          <Card className="p-6">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-ink">Work Experience</h2>
              <Button variant="outline" size="sm" onClick={() => setExpModal(true)}><Plus className="h-3.5 w-3.5" /> Add</Button>
            </div>
            <div className="mt-4 space-y-3">
              {profile.experiences.map((e) => (
                <div key={e.id} className="rounded-lg border border-line bg-surface-subtle p-3.5">
                  <div className="flex justify-between">
                    <div>
                      <p className="text-xs font-semibold text-ink">{e.title}</p>
                      <p className="text-xs text-ink-secondary">{e.companyName}</p>
                    </div>
                    <button onClick={() => deleteExp.mutate(e.id)} className="text-ink-muted hover:text-rose-500"><Trash2 className="h-3.5 w-3.5" /></button>
                  </div>
                  <p className="mt-1 text-[11px] text-ink-muted">{e.startDate} – {e.current ? 'Present' : e.endDate || '—'}</p>
                  {e.description && <p className="mt-2 text-xs text-ink-secondary">{e.description}</p>}
                </div>
              ))}
            </div>
          </Card>

          <Card className="p-6">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-ink">Education</h2>
              <Button variant="outline" size="sm" onClick={() => setEduModal(true)}><Plus className="h-3.5 w-3.5" /> Add</Button>
            </div>
            <div className="mt-4 space-y-3">
              {profile.educations.map((ed) => (
                <div key={ed.id} className="rounded-lg border border-line bg-surface-subtle p-3.5">
                  <div className="flex justify-between">
                    <div>
                      <p className="text-xs font-semibold text-ink">{ed.degree} {ed.fieldOfStudy ? `in ${ed.fieldOfStudy}` : ''}</p>
                      <p className="text-xs text-ink-secondary">{ed.institution}</p>
                    </div>
                    <button onClick={() => deleteEdu.mutate(ed.id)} className="text-ink-muted hover:text-rose-500"><Trash2 className="h-3.5 w-3.5" /></button>
                  </div>
                  <p className="mt-1 text-[11px] text-ink-muted">{ed.grade || '—'}</p>
                </div>
              ))}
            </div>
          </Card>
        </div>
      </div>

      {/* Modals */}
      <Modal open={skillModal} onClose={() => setSkillModal(false)} title="Add Technical Skill">
        <div className="space-y-4">
          <Select label="Skill" value={selectedSkillId} onChange={(e) => setSelectedSkillId(e.target.value)}>
            <option value="">Select a skill...</option>
            {skillCatalog.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.category})</option>)}
          </Select>
          <Select label="Proficiency" value={selectedProf} onChange={(e) => setSelectedProf(e.target.value as Proficiency)}>
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
            <option value="EXPERT">Expert</option>
          </Select>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setSkillModal(false)}>Cancel</Button>
            <Button disabled={!selectedSkillId} loading={addSkill.isPending} onClick={() => addSkill.mutate()}>Save Skill</Button>
          </div>
        </div>
      </Modal>

      <Modal open={projModal} onClose={() => setProjModal(false)} title="Add Project">
        <div className="space-y-3">
          <Input label="Title" required value={projForm.title} onChange={(e) => setProjForm({ ...projForm, title: e.target.value })} />
          <Textarea label="Summary" rows={3} required value={projForm.summary} onChange={(e) => setProjForm({ ...projForm, summary: e.target.value })} />
          <Input label="Tech Stack" placeholder="Java, Spring Boot, React, PostgreSQL" value={projForm.techStack} onChange={(e) => setProjForm({ ...projForm, techStack: e.target.value })} />
          <Input label="Repository URL" value={projForm.repoUrl} onChange={(e) => setProjForm({ ...projForm, repoUrl: e.target.value })} />
          <Input label="Live URL" value={projForm.liveUrl} onChange={(e) => setProjForm({ ...projForm, liveUrl: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setProjModal(false)}>Cancel</Button>
            <Button disabled={!projForm.title || !projForm.summary} loading={addProject.isPending} onClick={() => addProject.mutate()}>Add Project</Button>
          </div>
        </div>
      </Modal>

      <Modal open={expModal} onClose={() => setExpModal(false)} title="Add Experience">
        <div className="space-y-3">
          <Input label="Company" required value={expForm.companyName} onChange={(e) => setExpForm({ ...expForm, companyName: e.target.value })} />
          <Input label="Role / Title" required value={expForm.title} onChange={(e) => setExpForm({ ...expForm, title: e.target.value })} />
          <div className="grid grid-cols-2 gap-3">
            <Input label="Start Date" type="date" required value={expForm.startDate} onChange={(e) => setExpForm({ ...expForm, startDate: e.target.value })} />
            <Input label="End Date" type="date" disabled={expForm.current} value={expForm.endDate} onChange={(e) => setExpForm({ ...expForm, endDate: e.target.value })} />
          </div>
          <label className="flex items-center gap-2 text-xs text-ink-secondary">
            <input type="checkbox" checked={expForm.current} onChange={(e) => setExpForm({ ...expForm, current: e.target.checked })} />
            I currently work here
          </label>
          <Textarea label="Description" rows={3} value={expForm.description} onChange={(e) => setExpForm({ ...expForm, description: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setExpModal(false)}>Cancel</Button>
            <Button disabled={!expForm.companyName || !expForm.title || !expForm.startDate} loading={addExp.isPending} onClick={() => addExp.mutate()}>Add Experience</Button>
          </div>
        </div>
      </Modal>

      <Modal open={eduModal} onClose={() => setEduModal(false)} title="Add Education">
        <div className="space-y-3">
          <Input label="Institution" required value={eduForm.institution} onChange={(e) => setEduForm({ ...eduForm, institution: e.target.value })} />
          <Input label="Degree" required value={eduForm.degree} onChange={(e) => setEduForm({ ...eduForm, degree: e.target.value })} />
          <Input label="Field of Study" value={eduForm.fieldOfStudy} onChange={(e) => setEduForm({ ...eduForm, fieldOfStudy: e.target.value })} />
          <Input label="Grade / CGPA" value={eduForm.grade} onChange={(e) => setEduForm({ ...eduForm, grade: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setEduModal(false)}>Cancel</Button>
            <Button disabled={!eduForm.institution || !eduForm.degree} loading={addEdu.isPending} onClick={() => addEdu.mutate()}>Add Education</Button>
          </div>
        </div>
      </Modal>
      <ConfirmModal
        open={!!deleteResumeId}
        onClose={() => setDeleteResumeId(null)}
        onConfirm={() => deleteResumeId && deleteResume.mutate(deleteResumeId)}
        title="Delete Resume"
        description="This resume file will be permanently deleted from storage. Are you sure?"
        confirmLabel="Delete Resume"
        loading={deleteResume.isPending}
      />
    </AppShell>
  );
}
