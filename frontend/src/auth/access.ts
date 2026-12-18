import type { Role } from '@/api/types';

/** A company account works only as a company, even though it was registered as a client. */
export const isCompany = (roles: Role[]) => roles.includes('COMPANY_ADMIN');

/** Clients and cleaners may order cleaning; companies and staff may not. */
export const canOrder = (roles: Role[]) => roles.includes('CLIENT') && !isCompany(roles);

/** Only a person who is just a client may apply to become a cleaner. */
export const canBecomeCleaner = (roles: Role[]) => canOrder(roles) && !roles.includes('CLEANER');

export const canRegisterCompany = (roles: Role[]) => canOrder(roles);
