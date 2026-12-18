import { http } from './http';
import type { PhoneVerification, RegistrationResponse, TelegramLinkStatus, TokenResponse, VerificationResponse } from './types';

export const authApi = {
  register: (form: { fullName: string; phone: string; email: string; password: string; personalDataConsent: boolean }) =>
    http.post<RegistrationResponse>('/api/auth/register', form),
  verify: (form: { userId: number; phoneCode?: string; emailCode?: string }) =>
    http.post<VerificationResponse>('/api/auth/verify', form),
  startPhoneVerification: (userId: number) =>
    http.post<PhoneVerification>('/api/auth/phone-verification', { userId }),
  telegramStatus: (token: string) => http.get<TelegramLinkStatus>(`/api/auth/telegram/${token}`),
  resendCode: (userId: number, channel: 'PHONE' | 'EMAIL') =>
    http.post<void>('/api/auth/resend-code', { userId, channel }),
  login: (login: string, password: string) => http.post<TokenResponse>('/api/auth/login', { login, password }),
  forgotPassword: (email: string) => http.post<void>('/api/auth/password/forgot', { email }),
  resetPassword: (form: { email: string; code: string; newPassword: string }) =>
    http.post<void>('/api/auth/password/reset', form),
};
