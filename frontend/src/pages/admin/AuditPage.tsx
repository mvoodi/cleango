import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { adminApi } from '@/api/admin';
import { Card, EmptyState, Loader, PageHeader } from '@/ui/Layout';
import { formatDateTime } from '@/lib/format';
import { ru } from '@/i18n/ru';

const ACTIONS: Record<string, string> = {
  CLEANER_APPROVED: 'Анкета клинера одобрена',
  CLEANER_REJECTED: 'Анкета клинера отклонена',
  COMPANY_APPROVED: 'Компания одобрена',
  COMPANY_REJECTED: 'Компания отклонена',
  COMPANY_BLOCKED: 'Компания заблокирована',
  COMPANY_UNBLOCKED: 'Компания разблокирована',
  USER_BLOCKED: 'Пользователь заблокирован',
  USER_UNBLOCKED: 'Пользователь разблокирован',
  OPERATOR_CREATED: 'Создан оператор',
  ORDER_CANCELLED_BY_SUPPORT: 'Заказ отменён поддержкой',
  TICKET_ESCALATED: 'Обращение передано администратору',
};

export function AuditPage() {
  const [page, setPage] = useState(0);
  const audit = useQuery({
    queryKey: ['admin', 'audit', page],
    queryFn: () => adminApi.audit(page),
    placeholderData: (previous) => previous,
  });
  return (
    <>
      <PageHeader title={ru.admin.auditTitle} />
      <Card>
        {audit.isLoading && <Loader />}
        {audit.data?.items.length === 0 && <EmptyState text="Записей пока нет." />}
        {audit.data && audit.data.items.length > 0 && (
          <table className="table">
            <thead><tr><th>Когда</th><th>Действие</th><th>Объект</th><th>Подробности</th></tr></thead>
            <tbody>
              {audit.data.items.map((entry) => (
                <tr key={entry.id}>
                  <td className="mono">{formatDateTime(entry.createdAt)}</td>
                  <td>{ACTIONS[entry.action] ?? entry.action}</td>
                  <td className="mono">{entry.targetType}{entry.targetId ? ` #${entry.targetId}` : ''}</td>
                  <td className="muted">{entry.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {audit.data && audit.data.totalPages > 1 && (
          <div className="pager">
            <button className="link-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← {ru.common.back}</button>
            <span className="muted">{page + 1} / {audit.data.totalPages}</span>
            <button className="link-button" disabled={page + 1 >= audit.data.totalPages} onClick={() => setPage(page + 1)}>
              {ru.common.next} →
            </button>
          </div>
        )}
      </Card>
    </>
  );
}
