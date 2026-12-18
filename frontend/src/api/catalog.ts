import { http } from './http';
import type { Quote, ServiceOption, ServiceType } from './types';

export interface ServiceForm {
  name: string;
  description: string;
  workScope: string[];
  basePrice: number;
  includedArea: number;
  pricePerSquareMeter: number;
  durationMinutes: number;
  sortOrder: number;
}

export interface OptionForm {
  name: string;
  price: number;
  extraMinutes: number;
}

export const catalogApi = {
  services: () => http.get<ServiceType[]>('/api/catalog/services'),
  service: (id: number) => http.get<ServiceType>(`/api/catalog/services/${id}`),
  quote: (serviceTypeId: number, areaSquareMeters: number, optionIds: number[]) =>
    http.post<Quote>('/api/catalog/quote', { serviceTypeId, areaSquareMeters, optionIds }),
};

export const catalogAdminApi = {
  services: () => http.get<ServiceType[]>('/api/admin/catalog/services'),
  create: (form: ServiceForm) => http.post<ServiceType>('/api/admin/catalog/services', form),
  update: (id: number, form: ServiceForm) => http.put<ServiceType>(`/api/admin/catalog/services/${id}`, form),
  setActive: (id: number, active: boolean) =>
    http.patch<ServiceType>(`/api/admin/catalog/services/${id}/active`, { active }),
  addOption: (serviceId: number, form: OptionForm) =>
    http.post<ServiceOption>(`/api/admin/catalog/services/${serviceId}/options`, form),
  updateOption: (id: number, form: OptionForm) => http.put<ServiceOption>(`/api/admin/catalog/options/${id}`, form),
  setOptionActive: (id: number, active: boolean) =>
    http.patch<ServiceOption>(`/api/admin/catalog/options/${id}/active`, { active }),
};
