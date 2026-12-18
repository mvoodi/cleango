import { useMemo } from 'react';
import { useQuery } from '@tanstack/react-query';
import { orNull } from '@/api/http';
import { cleanerOrdersApi } from '@/api/orders';
import { cleanerApi } from '@/api/people';
import { Card, EmptyState, Loader, PageHeader } from '@/ui/Layout';
import { Rating } from '@/ui/Stars';
import { formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { OrdersTable } from '../shared/OrderBits';

export function WorkHistoryPage() {
  const period = useMemo(() => {
    const to = new Date();
    const from = new Date(to.getTime() - 30 * 86400 * 1000);
    return { from: from.toISOString(), to: to.toISOString() };
  }, []);
  const stats = useQuery({ queryKey: ['orders', 'stats', period.from], queryFn: () => cleanerOrdersApi.stats(period.from, period.to) });
  const history = useQuery({ queryKey: ['orders', 'history'], queryFn: () => cleanerOrdersApi.history() });
  const profile = useQuery({ queryKey: ['cleaner', 'profile'], queryFn: () => orNull(cleanerApi.profile()) });

  return (
    <>
      <PageHeader title={ru.cleaner.historyTitle} />
      <div className="stats">
        <div className="stat"><span className="stat__label">{ru.cleaner.earnings}</span><strong className="stat__value mono">{formatMoney(stats.data?.earnings ?? 0)}</strong><span className="muted">{ru.cleaner.period}</span></div>
        <div className="stat"><span className="stat__label">{ru.cleaner.completed}</span><strong className="stat__value mono">{stats.data?.completedOrders ?? 0}</strong><span className="muted">{ru.cleaner.period}</span></div>
        <div className="stat"><span className="stat__label">{ru.cleaner.rating}</span><strong className="stat__value"><Rating value={profile.data?.rating} count={profile.data?.ratingCount} /></strong></div>
      </div>
      <Card>
        {history.isLoading && <Loader />}
        {history.data?.items.length === 0 && <EmptyState text={ru.cleaner.activeEmpty} />}
        {history.data && history.data.items.length > 0 && <OrdersTable orders={history.data.items} showCleaner={false} />}
      </Card>
    </>
  );
}
