import { http } from './http';
import type {
  CleanerProfile,
  Company,
  Invitation,
  LegalForm,
  PublicCleaner,
  PublicCompany,
  StaffMember,
} from './types';

export interface CleanerApplicationForm {
  birthDate: string;
  photoFileId: string;
  district: string;
  serviceTypeIds: number[];
  experienceYears: number;
  schedule: string;
  about: string;
  personalIdNumber: string;
  idCardFrontFileId: string;
  idCardBackFileId: string;
  selfieFileId: string;
}

export interface CompanyApplicationForm {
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
}

/** The company data that may be changed after approval. */
export interface CompanyContactsForm {
  contactPerson: string;
  contactPhone: string;
  serviceArea: string;
}

export const cleanerApi = {
  profile: () => http.get<CleanerProfile>('/api/cleaner/profile'),
  apply: (form: CleanerApplicationForm) => http.post<CleanerProfile>('/api/cleaner/application', form),
  setOnline: (online: boolean) => http.patch<CleanerProfile>('/api/cleaner/online', { online }),
  publicList: (district?: string) => http.get<PublicCleaner[]>('/api/cleaners/public', { district }),
  publicProfile: (id: number) => http.get<PublicCleaner>(`/api/cleaners/public/${id}`),
};

export const companyApi = {
  own: () => http.get<Company>('/api/company'),
  apply: (form: CompanyApplicationForm) => http.post<Company>('/api/company/application', form),
  updateContacts: (form: CompanyContactsForm) => http.put<Company>('/api/company/contacts', form),
  staff: () => http.get<StaffMember[]>('/api/company/staff'),
  removeStaff: (cleanerId: number) => http.delete<void>(`/api/company/staff/${cleanerId}`),
  invitations: () => http.get<Invitation[]>('/api/company/invitations'),
  invite: (login: string) => http.post<Invitation>('/api/company/invitations', { login }),
  publicList: () => http.get<PublicCompany[]>('/api/companies/public'),
  publicProfile: (id: number) => http.get<PublicCompany>(`/api/companies/public/${id}`),
};
