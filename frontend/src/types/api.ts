export type Role = 'STUDENT' | 'RECRUITER' | 'ADMIN';
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
export type PlacementStatus = 'SEEKING' | 'INTERVIEWING' | 'PLACED' | 'NOT_SEEKING';
export type JobStatus = 'DRAFT' | 'ACTIVE' | 'PAUSED' | 'CLOSED' | 'EXPIRED';
export type JobType = 'FULL_TIME' | 'INTERNSHIP' | 'CONTRACT';
export type WorkMode = 'ONSITE' | 'HYBRID' | 'REMOTE';
export type Proficiency = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type ApplicationStatus =
  | 'APPLIED'
  | 'UNDER_REVIEW'
  | 'SHORTLISTED'
  | 'INTERVIEW_SCHEDULED'
  | 'SELECTED'
  | 'REJECTED'
  | 'WITHDRAWN';
export type InterviewType = 'ONLINE' | 'IN_PERSON' | 'PHONE' | 'TECHNICAL' | 'HR';
export type InterviewStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED' | 'RESCHEDULED' | 'NO_SHOW';
export type ReportTargetType = 'JOB' | 'COMPANY' | 'USER';
export type ReportStatus = 'OPEN' | 'REVIEWING' | 'RESOLVED' | 'DISMISSED';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  requestId?: string;
  fieldErrors?: Record<string, string>;
}

export interface User {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  enabled: boolean;
  emailVerified: boolean;
  suspended: boolean;
  profileId?: string;
  companyId?: string;
  companyName?: string;
  recruiterVerificationStatus?: VerificationStatus;
  lastLoginAt?: string;
  createdAt: string;
}

export interface AuthPayload {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface Skill {
  id: number;
  name: string;
  slug: string;
  category: string;
}

export interface Company {
  id: string;
  name: string;
  slug: string;
  industry?: string;
  website?: string;
  headquarters?: string;
  sizeRange?: string;
  description?: string;
  logoUrl?: string;
  verified: boolean;
  createdAt: string;
}

export interface RequiredSkill {
  skillId: number;
  skillName: string;
  category: string;
  mandatory: boolean;
  minProficiency: Proficiency;
}

export interface EligibilityRuleResult {
  ruleCode: string;
  ruleLabel: string;
  passed: boolean;
  requiredValue: string;
  actualValue: string;
  explanation: string;
}

export interface EligibilityEvaluation {
  eligible: boolean;
  score: number;
  summary: string;
  ruleResults: EligibilityRuleResult[];
}

export interface JobSummary {
  id: string;
  title: string;
  slug: string;
  location: string;
  workMode: WorkMode;
  jobType: JobType;
  salaryMin?: number;
  salaryMax?: number;
  currency: string;
  minCgpa: number;
  minExperienceYears: number;
  openings: number;
  status: JobStatus;
  applicationDeadline?: string;
  viewsCount: number;
  applicantsCount: number;
  companyId: string;
  companyName: string;
  companyIndustry?: string;
  companyVerified: boolean;
  requiredSkills: RequiredSkill[];
  bookmarked: boolean;
  applied: boolean;
  createdAt: string;
}

export interface JobDetail {
  id: string;
  title: string;
  slug: string;
  description: string;
  responsibilities?: string;
  location: string;
  workMode: WorkMode;
  jobType: JobType;
  salaryMin?: number;
  salaryMax?: number;
  currency: string;
  minCgpa: number;
  maxBacklogs: number;
  allowedDegrees?: string;
  graduationYears?: string;
  minExperienceYears: number;
  openings: number;
  status: JobStatus;
  applicationDeadline?: string;
  viewsCount: number;
  applicantsCount: number;
  company: Company;
  recruiterName: string;
  requiredSkills: RequiredSkill[];
  bookmarked: boolean;
  applied: boolean;
  eligibility?: EligibilityEvaluation;
  createdAt: string;
  updatedAt: string;
}

export interface Education {
  id: string;
  institution: string;
  degree: string;
  fieldOfStudy?: string;
  startDate?: string;
  endDate?: string;
  grade?: string;
  description?: string;
}

export interface Experience {
  id: string;
  companyName: string;
  title: string;
  employmentType?: string;
  location?: string;
  startDate: string;
  endDate?: string;
  current: boolean;
  description?: string;
}

export interface Project {
  id: string;
  title: string;
  summary: string;
  techStack?: string;
  repoUrl?: string;
  liveUrl?: string;
  startDate?: string;
  endDate?: string;
}

export interface StudentSkill {
  id: string;
  skillId: number;
  skillName: string;
  skillSlug: string;
  category: string;
  proficiency: Proficiency;
  yearsUsed: number;
}

export interface ResumeSummary {
  id: string;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  primary: boolean;
  uploadedAt: string;
}

export interface StudentProfile {
  id: string;
  userId: string;
  fullName: string;
  email: string;
  rollNumber?: string;
  university?: string;
  degree?: string;
  branch?: string;
  graduationYear?: number;
  cgpa?: number;
  activeBacklogs: number;
  yearsOfExperience: number;
  headline?: string;
  bio?: string;
  phone?: string;
  location?: string;
  githubUrl?: string;
  linkedinUrl?: string;
  portfolioUrl?: string;
  placementStatus: PlacementStatus;
  profileCompletion: number;
  educations: Education[];
  experiences: Experience[];
  projects: Project[];
  skills: StudentSkill[];
  resumes: ResumeSummary[];
  updatedAt: string;
}

export interface RecruiterProfile {
  id: string;
  userId: string;
  fullName: string;
  email: string;
  designation?: string;
  department?: string;
  phone?: string;
  linkedinUrl?: string;
  verificationStatus: VerificationStatus;
  verifiedAt?: string;
  rejectionReason?: string;
  company: Company;
}

export interface CandidateCard {
  studentId: string;
  fullName: string;
  email: string;
  headline?: string;
  university?: string;
  degree?: string;
  branch?: string;
  graduationYear?: number;
  cgpa?: number;
  yearsOfExperience: number;
  location?: string;
  placementStatus: PlacementStatus;
  skills: string[];
}

export interface ApplicationItem {
  id: string;
  jobId: string;
  jobTitle: string;
  companyId: string;
  companyName: string;
  jobLocation: string;
  workMode: string;
  studentId: string;
  studentName: string;
  studentEmail: string;
  studentDegree?: string;
  studentBranch?: string;
  graduationYear?: number;
  studentCgpa?: number;
  studentSkills: string[];
  resumeId?: string;
  resumeFilename?: string;
  coverLetter?: string;
  status: ApplicationStatus;
  allowedNextStatuses: ApplicationStatus[];
  eligibilityPassed: boolean;
  eligibilityScore: number;
  eligibilitySummary: string;
  recruiterNotes?: string;
  appliedAt: string;
  updatedAt: string;
}

export interface StatusHistory {
  id: string;
  fromStatus?: ApplicationStatus;
  toStatus: ApplicationStatus;
  changedByName: string;
  note?: string;
  changedAt: string;
}

export interface Interview {
  id: string;
  applicationId: string;
  jobId: string;
  jobTitle: string;
  companyName: string;
  studentId: string;
  studentName: string;
  studentEmail: string;
  recruiterName: string;
  roundName: string;
  roundNumber: number;
  interviewType: InterviewType;
  scheduledAt: string;
  durationMinutes: number;
  meetingLink?: string;
  location?: string;
  status: InterviewStatus;
  feedback?: string;
  rating?: number;
  createdAt: string;
}

export interface NotificationItem {
  id: string;
  type: string;
  title: string;
  message: string;
  actionUrl?: string;
  read: boolean;
  readAt?: string;
  createdAt: string;
}

export interface ContentReport {
  id: string;
  reporterId: string;
  reporterName: string;
  reporterEmail: string;
  targetType: ReportTargetType;
  targetId: string;
  reason: string;
  description?: string;
  status: ReportStatus;
  resolvedByName?: string;
  resolutionNote?: string;
  createdAt: string;
  resolvedAt?: string;
}

export interface AuditLogItem {
  id: string;
  actorEmail: string;
  actorRole: string;
  action: string;
  entityType: string;
  entityId?: string;
  metadata?: string;
  ipAddress?: string;
  createdAt: string;
}

export interface PublicStats {
  totalStudents: number;
  verifiedCompanies: number;
  activeJobs: number;
  totalSelections: number;
}

export interface StudentAnalytics {
  totalApplications: number;
  shortlisted: number;
  upcomingInterviews: number;
  selected: number;
  savedJobs: number;
  activeOpenJobs: number;
  placementStatus: PlacementStatus;
  applicationsByStatus: Record<string, number>;
}

export interface RecruiterAnalytics {
  verificationStatus: VerificationStatus;
  totalJobs: number;
  activeJobs: number;
  totalApplicants: number;
  shortlisted: number;
  selected: number;
  upcomingInterviews: number;
  pipelineFunnel: Record<string, number>;
}

export interface MonthlyTrendPoint {
  month: string;
  applications: number;
  shortlisted: number;
  selected: number;
}

export interface AdminAnalytics {
  totalStudents: number;
  placedStudents: number;
  placementRatePercent: number;
  activeRecruiters: number;
  pendingRecruiters: number;
  totalCompanies: number;
  verifiedCompanies: number;
  totalJobs: number;
  activeJobs: number;
  totalApplications: number;
  shortlistedApplications: number;
  selectedApplications: number;
  openReports: number;
  applicationsByStatus: Record<string, number>;
  monthlyTrends: MonthlyTrendPoint[];
}

export interface AdminApplicationRow {
  id: string;
  jobTitle: string;
  companyName: string;
  studentName: string;
  studentEmail: string;
  status: ApplicationStatus;
  eligibilityPassed: boolean;
  eligibilityScore: number;
  appliedAt: string;
}
