import {
  BarChart3, Bell, BookOpenCheck, Briefcase, Building2, ClipboardList, FileSearch, Inbox, LifeBuoy,
  ListChecks, MapPin, Plus, Radio, ScrollText, ShieldAlert, Sparkles, UserCircle, Users, UserPlus, Wallet,
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import type { Role } from '@/api/types';
import { ru } from '@/i18n/ru';

export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  end?: boolean;
}

export interface NavSection {
  title: string;
  roles: Role[];
  items: NavItem[];
}

/** The side menu: one section per role the user has. */
export const NAVIGATION: NavSection[] = [
  {
    title: ru.nav.sectionClient,
    roles: ['CLIENT'],
    items: [
      { to: '/app/orders/new', label: ru.nav.newOrder, icon: Plus },
      { to: '/app/orders', label: ru.nav.myOrders, icon: ClipboardList, end: true },
      { to: '/app/addresses', label: ru.nav.addresses, icon: MapPin },
      { to: '/app/support', label: ru.nav.support, icon: LifeBuoy },
    ],
  },
  {
    title: ru.nav.sectionCleaner,
    roles: ['CLEANER'],
    items: [
      { to: '/app/work', label: ru.nav.work, icon: Radio, end: true },
      { to: '/app/work/active', label: ru.nav.myWork, icon: Sparkles },
      { to: '/app/work/history', label: ru.nav.history, icon: Wallet },
    ],
  },
  {
    title: ru.nav.sectionCompany,
    roles: ['COMPANY_ADMIN'],
    items: [
      { to: '/app/company', label: ru.nav.company, icon: Briefcase, end: true },
      { to: '/app/company/staff', label: ru.nav.staff, icon: Users },
    ],
  },
  {
    title: ru.nav.sectionSupport,
    roles: ['SUPPORT', 'ADMIN'],
    items: [
      { to: '/app/desk', label: ru.nav.desk, icon: Inbox, end: true },
      { to: '/app/desk/orders', label: ru.nav.orderSearch, icon: FileSearch },
    ],
  },
  {
    title: ru.nav.sectionAdmin,
    roles: ['ADMIN'],
    items: [
      { to: '/app/admin', label: ru.nav.dashboard, icon: BarChart3, end: true },
      { to: '/app/admin/moderation', label: ru.nav.moderation, icon: BookOpenCheck },
      { to: '/app/admin/users', label: ru.nav.users, icon: UserPlus },
      { to: '/app/admin/escalated', label: ru.nav.escalated, icon: ShieldAlert },
      { to: '/app/admin/catalog', label: ru.nav.catalog, icon: ListChecks },
      { to: '/app/admin/audit', label: ru.nav.audit, icon: ScrollText },
    ],
  },
];

export const ACCOUNT_ITEMS: NavItem[] = [
  { to: '/app/notifications', label: ru.nav.notifications, icon: Bell },
  { to: '/app/profile', label: ru.nav.profile, icon: UserCircle },
];

export const JOIN_ITEMS: { to: string; label: string; icon: LucideIcon; hideFor: Role[] }[] = [
  { to: '/app/become-cleaner', label: ru.nav.becomeCleaner, icon: Sparkles, hideFor: ['CLEANER', 'SUPPORT', 'ADMIN'] },
  { to: '/app/company/apply', label: ru.nav.registerCompany, icon: Building2, hideFor: ['COMPANY_ADMIN', 'SUPPORT', 'ADMIN'] },
];

/** Where a user lands after signing in. */
export function homeFor(roles: Role[]): string {
  if (roles.includes('ADMIN')) return '/app/admin';
  if (roles.includes('SUPPORT')) return '/app/desk';
  if (roles.includes('COMPANY_ADMIN')) return '/app/company';
  if (roles.includes('CLEANER')) return '/app/work';
  return '/app/orders';
}

