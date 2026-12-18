/** Types of the cleanGo REST API. Money comes as numbers in som, time as ISO strings. */

export type Role = 'CLIENT' | 'CLEANER' | 'COMPANY_ADMIN' | 'SUPPORT' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'BLOCKED';
export type VerificationStatus = 'NOT_SUBMITTED' | 'PENDING' | 'APPROVED' | 'REJECTED';
export type OrderStatus =
  | 'CREATED'
  | 'ACCEPTED'
  | 'EN_ROUTE'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED';
export type PerformerChoice = 'ANY' | 'CLEANER' | 'COMPANY';
export type CancelledBy = 'CLIENT' | 'SYSTEM' | 'SUPPORT';
export type TicketStatus = 'NEW' | 'IN_PROGRESS' | 'WAITING_USER' | 'CLOSED';
export type NotificationType = 'ORDER' | 'OFFER' | 'APPLICATION' | 'INVITATION' | 'SUPPORT' | 'ACCOUNT';
export type LegalForm = 'LLC' | 'SOLE_PROPRIETOR';
export type FileCategory = 'AVATAR' | 'IDENTITY_DOCUMENT' | 'COMPANY_DOCUMENT';

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
}

export interface RegistrationResponse {
  userId: number;
  phone: string;
  email: string;
  codeValidMinutes: number;
}

export interface VerificationResponse {
  phoneVerified: boolean;
  emailVerified: boolean;
  tokens?: TokenResponse;
}

export interface PhoneVerification {
  method: 'TELEGRAM' | 'SMS';
  phoneVerified: boolean;
  emailVerified: boolean;
  telegramUrl?: string;
  telegramToken?: string;
}

export interface TelegramLinkStatus {
  phoneVerified: boolean;
  expired: boolean;
}

export interface Profile {
  id: number;
  fullName: string;
  phone: string;
  email: string;
  roles: Role[];
  clientRating?: number;
  clientRatingCount: number;
}

export interface Address {
  id: number;
  label: string;
  district: string;
  street: string;
  apartment?: string;
}

export interface ServiceOption {
  id: number;
  name: string;
  price: number;
  extraMinutes: number;
  active: boolean;
}

export interface ServiceType {
  id: number;
  name: string;
  description: string;
  workScope: string[];
  basePrice: number;
  includedArea: number;
  pricePerSquareMeter: number;
  durationMinutes: number;
  sortOrder: number;
  active: boolean;
  options: ServiceOption[];
}

export interface Quote {
  serviceTypeId: number;
  serviceName: string;
  areaSquareMeters: number;
  options: { id: number; name: string; price: number }[];
  basePrice: number;
  extraAreaPrice: number;
  optionsPrice: number;
  total: number;
  durationMinutes: number;
}

export interface CleanerProfile {
  userId: number;
  companyId?: number;
  birthDate?: string;
  photoFileId?: string;
  district?: string;
  serviceTypeIds: number[];
  experienceYears: number;
  schedule?: string;
  about?: string;
  verificationStatus: VerificationStatus;
  rejectReason?: string;
  submittedAt: string;
  online: boolean;
  rating?: number;
  ratingCount: number;
  completedOrders: number;
  declinedOrders: number;
  mayTakeFeedOrders: boolean;
}

export interface CleanerApplication {
  userId: number;
  fullName: string;
  phone: string;
  email: string;
  birthDate: string;
  photoFileId: string;
  district: string;
  serviceTypeIds: number[];
  experienceYears: number;
  schedule: string;
  about?: string;
  personalIdNumber: string;
  personalIdMatchesBirthDate: boolean;
  idCardFrontFileId: string;
  idCardBackFileId: string;
  selfieFileId: string;
  verificationStatus: VerificationStatus;
  rejectReason?: string;
  submittedAt: string;
  reviewedAt?: string;
}

export interface PublicCleaner {
  id: number;
  fullName: string;
  photoFileId?: string;
  district?: string;
  experienceYears: number;
  about?: string;
  serviceTypeIds: number[];
  rating?: number;
  ratingCount: number;
  completedOrders: number;
  online: boolean;
}

export interface StaffMember {
  userId: number;
  fullName: string;
  phone: string;
  online: boolean;
  rating?: number;
  ratingCount: number;
  completedOrders: number;
}

export interface Company {
  id: number;
  ownerId: number;
  ownerName: string;
  ownerPhone: string;
  legalForm: LegalForm;
  name: string;
  inn: string;
  okpo: string;
  registrationNumber: string;
  legalAddress: string;
  directorName: string;
  contactPerson: string;
  contactPhone: string;
  serviceArea: string;
  licenseNumber: string;
  licenseValidUntil?: string;
  bankName: string;
  bankAccount: string;
  bankBik: string;
  registrationCertificateFileId: string;
  licenseFileId: string;
  verificationStatus: VerificationStatus;
  rejectReason?: string;
  submittedAt: string;
  reviewedAt?: string;
  blocked: boolean;
  blockReason?: string;
}

export interface PublicCompany {
  id: number;
  name: string;
  serviceArea: string;
  cleanersCount: number;
  rating?: number;
  completedOrders: number;
}

export interface Invitation {
  id: number;
  companyId: number;
  companyName: string;
  userId: number;
  userName: string;
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED';
  createdAt: string;
}

export interface OrderParty {
  id: number;
  name: string;
  phone?: string;
  rating?: number;
  ratingCount: number;
}

export interface StatusChange {
  fromStatus?: OrderStatus;
  toStatus: OrderStatus;
  changedBy?: string;
  note?: string;
  changedAt: string;
}

export interface Order {
  id: number;
  number: string;
  status: OrderStatus;
  serviceTypeId: number;
  serviceName: string;
  areaSquareMeters: number;
  options: { id: number; name: string; price: number }[];
  basePrice: number;
  extraAreaPrice: number;
  optionsPrice: number;
  price: number;
  scheduledAt: string;
  durationMinutes: number;
  district: string;
  street?: string;
  apartment?: string;
  addressHidden: boolean;
  comment?: string;
  targetType: PerformerChoice;
  client?: OrderParty;
  cleaner?: OrderParty;
  companyId?: number;
  companyName?: string;
  cancelReason?: string;
  cancelledBy?: CancelledBy;
  cancellableByClient: boolean;
  acceptedAt?: string;
  completedAt?: string;
  createdAt: string;
  history: StatusChange[];
}

export interface OrderSummary {
  id: number;
  number: string;
  status: OrderStatus;
  serviceName: string;
  areaSquareMeters: number;
  scheduledAt: string;
  durationMinutes: number;
  district: string;
  price: number;
  targetType: PerformerChoice;
  cleanerId?: number;
  cleanerName?: string;
  companyId?: number;
}

export interface FeedItem {
  id: number;
  number: string;
  serviceTypeId: number;
  serviceName: string;
  areaSquareMeters: number;
  options: string[];
  scheduledAt: string;
  durationMinutes: number;
  district: string;
  price: number;
  comment?: string;
  clientRating?: number;
  targetType: PerformerChoice;
}

export interface CreateOrderRequest {
  serviceTypeId: number;
  optionIds: number[];
  areaSquareMeters: number;
  district: string;
  street: string;
  apartment?: string;
  scheduledAt: string;
  comment?: string;
  performerChoice: PerformerChoice;
  cleanerId?: number;
  companyId?: number;
}

export interface StaffAvailability {
  userId: number;
  fullName: string;
  online: boolean;
  rating?: number;
  completedOrders: number;
  busy: boolean;
}

export interface CleanerStats {
  from: string;
  to: string;
  completedOrders: number;
  earnings: number;
}

export interface RatingState {
  canRate: boolean;
  deadline?: string;
  myScore?: number;
  myComment?: string;
  receivedScore?: number;
}

export interface Review {
  id: number;
  score: number;
  comment?: string;
  authorName: string;
  serviceName: string;
  createdAt: string;
}

export interface Notification {
  id: number;
  type: NotificationType;
  title: string;
  body: string;
  link?: string;
  read: boolean;
  createdAt: string;
}

export interface TicketSummary {
  id: number;
  subject: string;
  status: TicketStatus;
  orderId?: number;
  orderNumber?: string;
  authorId: number;
  authorName?: string;
  assigneeId?: number;
  assigneeName?: string;
  escalated: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TicketMessage {
  id: number;
  authorId?: number;
  authorName?: string;
  fromSupport: boolean;
  text: string;
  internal: boolean;
  createdAt: string;
}

export interface Ticket {
  summary: TicketSummary;
  participants: { id: number; name: string }[];
  escalationNote?: string;
  messages: TicketMessage[];
}

export interface AdminUser {
  id: number;
  fullName: string;
  phone: string;
  email: string;
  roles: Role[];
  status: UserStatus;
  blockedUntil?: string;
  blockReason?: string;
  createdAt: string;
}

export interface DashboardStats {
  from: string;
  to: string;
  ordersByStatus: Record<OrderStatus, number>;
  totalOrders: number;
  newUsers: number;
  averageRating?: number;
  pendingCleanerApplications: number;
  pendingCompanyApplications: number;
}

export interface AuditEntry {
  id: number;
  actorId: number;
  action: string;
  targetType: string;
  targetId?: number;
  details?: string;
  createdAt: string;
}

export interface UploadedFile {
  id: string;
  name: string;
  contentType: string;
  size: number;
}

/** Real-time messages. */
export interface NotificationPush {
  notification: Notification;
  unreadCount: number;
}

export interface OrderUpdatePush {
  orderId: number;
  number: string;
  status: OrderStatus;
  kind: string;
}

export interface FeedUpdatePush {
  type: 'ADDED' | 'REMOVED';
  orderId: number;
  item?: FeedItem;
}
