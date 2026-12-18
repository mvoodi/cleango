import { Ban, CheckCheck, CircleDot, Clock3, Hourglass, MessageCircleQuestion, Navigation, Sparkles, XCircle } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import type { OrderStatus, TicketStatus, VerificationStatus } from '@/api/types';
import { ru } from '@/i18n/ru';

type Tone = 'new' | 'progress' | 'done' | 'cancel' | 'neutral';

/** Status colors always come with an icon and a word, never color alone. */
function Pill({ tone, icon: Icon, label }: { tone: Tone; icon: LucideIcon; label: string }) {
  return (
    <span className={`pill pill--${tone}`}>
      <Icon size={14} aria-hidden />
      {label}
    </span>
  );
}

const ORDER: Record<OrderStatus, [Tone, LucideIcon]> = {
  CREATED: ['new', CircleDot],
  ACCEPTED: ['progress', Clock3],
  EN_ROUTE: ['progress', Navigation],
  IN_PROGRESS: ['progress', Sparkles],
  COMPLETED: ['done', CheckCheck],
  CANCELLED: ['cancel', XCircle],
};

export function OrderStatusPill({ status }: { status: OrderStatus }) {
  const [tone, icon] = ORDER[status];
  return <Pill tone={tone} icon={icon} label={ru.orderStatus[status]} />;
}

const TICKET: Record<TicketStatus, [Tone, LucideIcon]> = {
  NEW: ['new', CircleDot],
  IN_PROGRESS: ['progress', Clock3],
  WAITING_USER: ['neutral', MessageCircleQuestion],
  CLOSED: ['done', CheckCheck],
};

export function TicketStatusPill({ status }: { status: TicketStatus }) {
  const [tone, icon] = TICKET[status];
  return <Pill tone={tone} icon={icon} label={ru.ticketStatus[status]} />;
}

const VERIFICATION: Record<VerificationStatus, [Tone, LucideIcon]> = {
  NOT_SUBMITTED: ['neutral', CircleDot],
  PENDING: ['progress', Hourglass],
  APPROVED: ['done', CheckCheck],
  REJECTED: ['cancel', Ban],
};

export function VerificationPill({ status }: { status: VerificationStatus }) {
  const [tone, icon] = VERIFICATION[status];
  return <Pill tone={tone} icon={icon} label={ru.verification[status]} />;
}

export function Tag({ children, tone = 'neutral' }: { children: React.ReactNode; tone?: Tone }) {
  return <span className={`tag tag--${tone}`}>{children}</span>;
}
