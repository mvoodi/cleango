import { http } from './http';
import type {
  AdminUser,
  AuditEntry,
  CleanerApplication,
  Company,
  DashboardStats,
  Page,
  Role,
  UserStatus,
  VerificationStatus,
} from './types';

export const adminApi = {
  stats: () => http.get<DashboardStats>('/api/admin/stats'),
  audit: (page = 0) => http.get<Page<AuditEntry>>('/api/admin/audit', { page }),
  users: (query: string, role?: Role, status?: UserStatus, page = 0) =>
    http.get<Page<AdminUser>>('/api/admin/users', { query, role, status, page }),
  block: (id: number, reason: string, until?: string) =>
    http.post<AdminUser>(`/api/admin/users/${id}/block`, { reason, until }),
  unblock: (id: number) => http.post<AdminUser>(`/api/admin/users/${id}/unblock`),
  createOperator: (form: { fullName: string; phone: string; email: string; password: string }) =>
    http.post<AdminUser>('/api/admin/users/operators', form),

  cleanerApplications: (status: VerificationStatus) =>
    http.get<Page<CleanerApplication>>('/api/admin/applications/cleaners', { status }),
  cleanerApplication: (userId: number) => http.get<CleanerApplication>(`/api/admin/applications/cleaners/${userId}`),
  approveCleaner: (userId: number) =>
    http.post<CleanerApplication>(`/api/admin/applications/cleaners/${userId}/approve`),
  rejectCleaner: (userId: number, reason: string) =>
    http.post<CleanerApplication>(`/api/admin/applications/cleaners/${userId}/reject`, { reason }),
  companyApplications: (status: VerificationStatus) =>
    http.get<Page<Company>>('/api/admin/applications/companies', { status }),
  companyApplication: (id: number) => http.get<Company>(`/api/admin/applications/companies/${id}`),
  approveCompany: (id: number) => http.post<Company>(`/api/admin/applications/companies/${id}/approve`),
  rejectCompany: (id: number, reason: string) =>
    http.post<Company>(`/api/admin/applications/companies/${id}/reject`, { reason }),
  blockCompany: (id: number, reason: string) => http.post<Company>(`/api/admin/companies/${id}/block`, { reason }),
  unblockCompany: (id: number) => http.post<Company>(`/api/admin/companies/${id}/unblock`),
};
