import { http } from './http';
import type { Address, Invitation, Notification, Page, Profile, UploadedFile, FileCategory } from './types';

export type AddressForm = Omit<Address, 'id'>;

export const profileApi = {
  get: () => http.get<Profile>('/api/me'),
  rename: (fullName: string) => http.patch<Profile>('/api/me', { fullName }),
  addresses: () => http.get<Address[]>('/api/me/addresses'),
  addAddress: (form: AddressForm) => http.post<Address>('/api/me/addresses', form),
  updateAddress: (id: number, form: AddressForm) => http.put<Address>(`/api/me/addresses/${id}`, form),
  deleteAddress: (id: number) => http.delete<void>(`/api/me/addresses/${id}`),
  invitations: () => http.get<Invitation[]>('/api/invitations'),
  acceptInvitation: (id: number) => http.post<Invitation>(`/api/invitations/${id}/accept`),
  declineInvitation: (id: number) => http.post<Invitation>(`/api/invitations/${id}/decline`),
};

export const notificationsApi = {
  list: (page = 0) => http.get<Page<Notification>>('/api/notifications', { page, size: 30 }),
  unreadCount: () => http.get<{ count: number }>('/api/notifications/unread-count'),
  markRead: (id: number) => http.post<void>(`/api/notifications/${id}/read`),
  markAllRead: () => http.post<void>('/api/notifications/read-all'),
};

export const filesApi = {
  upload: (file: File, category: FileCategory) => {
    const form = new FormData();
    form.append('file', file);
    return http.post<UploadedFile>('/api/files', form, { category });
  },
  publicUrl: (id: string) => `/api/files/public/${id}`,
};
