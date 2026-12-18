import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Bell, Briefcase, ClipboardList, FileCheck2, LifeBuoy, ShieldAlert, Users } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { notificationsApi } from '@/api/account';
import type { Notification, NotificationType } from '@/api/types';
import { Button } from '@/ui/Button';
import { Card, EmptyState, Loader, PageHeader } from '@/ui/Layout';
import { formatAgo } from '@/lib/format';
import { ru } from '@/i18n/ru';

const ICONS: Record<NotificationType, LucideIcon> = {
  ORDER: ClipboardList, OFFER: Briefcase, APPLICATION: FileCheck2, INVITATION: Users, SUPPORT: LifeBuoy, ACCOUNT: ShieldAlert,
};

/** Links in notifications are written for the site's own routes; this maps them into the app. */
function appLink(link?: string): string | undefined {
  if (!link) return undefined;
  if (link.startsWith('/orders/')) return `/app${link}`;
  if (link.startsWith('/support/')) return `/app${link}`;
  if (link.startsWith('/profile/cleaner')) return '/app/become-cleaner';
  if (link.startsWith('/profile/company')) return '/app/company/apply';
  if (link.startsWith('/profile')) return '/app/profile';
  return `/app${link}`;
}

export function NotificationsPage() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const list = useQuery({ queryKey: ['notifications', 'list'], queryFn: () => notificationsApi.list() });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['notifications'] });
  const markAll = useMutation({ mutationFn: notificationsApi.markAllRead, onSuccess: refresh });
  const markOne = useMutation({ mutationFn: notificationsApi.markRead, onSuccess: refresh });

  function open(notification: Notification) {
    if (!notification.read) markOne.mutate(notification.id);
    const target = appLink(notification.link);
    if (target) navigate(target);
  }

  return (
    <>
      <PageHeader title={ru.notifications.title}
        actions={<Button variant="secondary" size="small" onClick={() => markAll.mutate()}>{ru.notifications.markAll}</Button>} />
      <Card>
        {list.isLoading && <Loader />}
        {list.data?.items.length === 0 && <EmptyState text={ru.notifications.empty} />}
        <ul className="list">
          {list.data?.items.map((notification) => {
            const Icon = ICONS[notification.type] ?? Bell;
            return (
              <li key={notification.id}>
                <button className={`list__item list__item--button ${notification.read ? '' : 'is-unread'}`} onClick={() => open(notification)}>
                  <Icon size={18} aria-hidden className="list__icon" />
                  <div>
                    <strong>{notification.title}</strong>
                    <p className="muted">{notification.body}</p>
                  </div>
                  <span className="muted list__time">{formatAgo(notification.createdAt)}</span>
                </button>
              </li>
            );
          })}
        </ul>
      </Card>
    </>
  );
}
