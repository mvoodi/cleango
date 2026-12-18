import { http } from './http';
import type {
  CleanerStats,
  CreateOrderRequest,
  FeedItem,
  Order,
  OrderStatus,
  OrderSummary,
  Page,
  RatingState,
  Review,
  StaffAvailability,
} from './types';

export interface FeedFilter {
  district?: string;
  serviceTypeId?: number;
  minPrice?: number;
}

export const ordersApi = {
  create: (form: CreateOrderRequest) => http.post<Order>('/api/orders', form),
  list: (status?: OrderStatus, page = 0) => http.get<Page<OrderSummary>>('/api/orders', { status, page, size: 20 }),
  get: (id: number) => http.get<Order>(`/api/orders/${id}`),
  cancel: (id: number, reason: string) => http.post<Order>(`/api/orders/${id}/cancel`, { reason }),
  repeat: (id: number, scheduledAt: string) => http.post<Order>(`/api/orders/${id}/repeat`, { scheduledAt }),
  rating: (id: number) => http.get<RatingState>(`/api/orders/${id}/rating`),
  rate: (id: number, score: number, comment: string) =>
    http.post<RatingState>(`/api/orders/${id}/rating`, { score, comment }),
};

export const cleanerOrdersApi = {
  feed: (filter: FeedFilter) => http.get<FeedItem[]>('/api/cleaner/orders/feed', { ...filter }),
  offers: () => http.get<FeedItem[]>('/api/cleaner/orders/offers'),
  active: () => http.get<OrderSummary[]>('/api/cleaner/orders/active'),
  history: (page = 0) => http.get<Page<OrderSummary>>('/api/cleaner/orders/history', { page, size: 20 }),
  stats: (from: string, to: string) => http.get<CleanerStats>('/api/cleaner/orders/stats', { from, to }),
  accept: (id: number) => http.post<Order>(`/api/cleaner/orders/${id}/accept`),
  declineOffer: (id: number) => http.post<void>(`/api/cleaner/orders/${id}/decline-offer`),
  refuse: (id: number, reason: string) => http.post<Order>(`/api/cleaner/orders/${id}/refuse`, { reason }),
  advance: (id: number, status: OrderStatus) => http.post<Order>(`/api/cleaner/orders/${id}/status`, { status }),
};

export const companyOrdersApi = {
  list: (statuses?: OrderStatus[]) => http.get<OrderSummary[]>('/api/company/orders', { statuses }),
  feed: () => http.get<FeedItem[]>('/api/company/orders/feed'),
  staff: (orderId: number) => http.get<StaffAvailability[]>(`/api/company/orders/${orderId}/staff`),
  assign: (orderId: number, cleanerId: number) =>
    http.post<Order>(`/api/company/orders/${orderId}/assign`, { cleanerId }),
  unassign: (orderId: number) => http.post<Order>(`/api/company/orders/${orderId}/unassign`),
};

export const supportOrdersApi = {
  findByNumber: (number: string) => http.get<Order>(`/api/support/orders/by-number/${encodeURIComponent(number)}`),
  cancel: (id: number, reason: string) => http.post<Order>(`/api/support/orders/${id}/cancel`, { reason }),
};

export const reviewsApi = {
  ofCleaner: (cleanerId: number) => http.get<Page<Review>>(`/api/cleaners/public/${cleanerId}/reviews`),
};
