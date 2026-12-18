import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { adminApi } from '@/api/admin';
import type { OrderStatus } from '@/api/types';
import { Card, ErrorNote, Loader, PageHeader } from '@/ui/Layout';
import { OrderStatusPill } from '@/ui/Status';
import { formatRating } from '@/lib/format';
import { ru } from '@/i18n/ru';

const ORDER: OrderStatus[] = ['CREATED', 'ACCEPTED', 'EN_ROUTE', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'];

export function DashboardPage() {
  const stats = useQuery({ queryKey: ['admin', 'stats'], queryFn: adminApi.stats });
  if (stats.isLoading) return <Loader />;
  if (!stats.data) return <ErrorNote error={stats.error} />;
  const data = stats.data;
  const max = Math.max(1, ...ORDER.map((status) => data.ordersByStatus[status] ?? 0));

  return (
    <>
      <PageHeader title={ru.admin.dashboardTitle} />
      <div className="stats">
        <div className="stat">
          <span className="stat__label">{ru.admin.totalOrders}</span>
          <strong className="stat__value mono">{data.totalOrders}</strong>
        </div>
        <div className="stat">
          <span className="stat__label">{ru.admin.newUsers}</span>
          <strong className="stat__value mono">{data.newUsers}</strong>
        </div>
        <div className="stat">
          <span className="stat__label">{ru.admin.averageRating}</span>
          <strong className="stat__value mono">{formatRating(data.averageRating)}</strong>
        </div>
        <Link to="/app/admin/moderation" className="stat stat--link">
          <span className="stat__label">{ru.admin.pending}</span>
          <strong className="stat__value mono">{data.pendingCleanerApplications + data.pendingCompanyApplications}</strong>
          <span className="muted">
            {data.pendingCleanerApplications} {ru.admin.cleanerApps.toLowerCase()}, {data.pendingCompanyApplications}{' '}
            {ru.admin.companyApps.toLowerCase()}
          </span>
        </Link>
      </div>
      <Card>
        <div className="card__title"><h2>Заказы по статусам</h2></div>
        <ul className="bars">
          {ORDER.map((status) => {
            const count = data.ordersByStatus[status] ?? 0;
            return (
              <li key={status}>
                <OrderStatusPill status={status} />
                <span className="bars__track">
                  <span className={`bars__fill bars__fill--${status.toLowerCase()}`} style={{ width: `${(count / max) * 100}%` }} />
                </span>
                <span className="mono">{count}</span>
              </li>
            );
          })}
        </ul>
      </Card>
    </>
  );
}
