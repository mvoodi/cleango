import { http } from './http';
import type { Page, Ticket, TicketStatus, TicketSummary } from './types';

export const supportApi = {
  create: (form: { subject: string; orderId?: number; text: string }) => http.post<Ticket>('/api/support/tickets', form),
  list: (page = 0) => http.get<Page<TicketSummary>>('/api/support/tickets', { page, size: 30 }),
  get: (id: number) => http.get<Ticket>(`/api/support/tickets/${id}`),
  post: (id: number, text: string) => http.post<Ticket>(`/api/support/tickets/${id}/messages`, { text }),
};

export const deskApi = {
  queue: (status: TicketStatus[], escalated: boolean, page = 0) =>
    http.get<Page<TicketSummary>>('/api/support/desk/tickets', { status, escalated, page, size: 30 }),
  get: (id: number) => http.get<Ticket>(`/api/support/desk/tickets/${id}`),
  take: (id: number) => http.post<Ticket>(`/api/support/desk/tickets/${id}/take`),
  post: (id: number, text: string, internal: boolean) =>
    http.post<Ticket>(`/api/support/desk/tickets/${id}/messages`, { text, internal }),
  addParticipant: (id: number, side: 'CLIENT' | 'CLEANER') =>
    http.post<Ticket>(`/api/support/desk/tickets/${id}/participants`, { side }),
  changeStatus: (id: number, status: TicketStatus) =>
    http.post<Ticket>(`/api/support/desk/tickets/${id}/status`, { status }),
  escalate: (id: number, note: string) => http.post<Ticket>(`/api/support/desk/tickets/${id}/escalate`, { note }),
  openDialog: (form: { orderId: number; side: 'CLIENT' | 'CLEANER'; subject: string; text: string }) =>
    http.post<Ticket>('/api/support/desk/dialogs', form),
};
