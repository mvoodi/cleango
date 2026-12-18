import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Plus } from 'lucide-react';
import { ordersApi } from '@/api/orders';
import type { OrderStatus } from '@/api/types';
import { ButtonLink } from '@/ui/Button';
import { Card, EmptyState, ErrorNote, Loader, PageHeader, Segmented } from '@/ui/Layout';
import { ru } from '@/i18n/ru';
import { OrdersTable } from '../shared/OrderBits';

type Filter = 'ALL' | OrderStatus;

export function OrdersPage() {
  const [filter, setFilter] = useState<Filter>('ALL');
  const [page, setPage] = useState(0);
  const orders = useQuery({
    queryKey: ['orders', 'client', filter, page],
    queryFn: () => ordersApi.list(filter === 'ALL' ? undefined : filter, page),
  });

  return (
    <>
      <PageHeader
        title={ru.order.listTitle}
        actions={<ButtonLink to="/app/orders/new" variant="accent" icon={<Plus size={18} />}>{ru.nav.newOrder}</ButtonLink>}
      />
      <div className="toolbar">
        <Segmented<Filter>
          label={ru.order.status}
          value={filter}
          onChange={(value) => { setFilter(value); setPage(0); }}
          options={[
            { value: 'ALL', label: ru.common.all },
            { value: 'CREATED', label: ru.orderStatus.CREATED },
            { value: 'ACCEPTED', label: ru.orderStatus.ACCEPTED },
            { value: 'IN_PROGRESS', label: ru.orderStatus.IN_PROGRESS },
            { value: 'COMPLETED', label: ru.orderStatus.COMPLETED },
            { value: 'CANCELLED', label: ru.orderStatus.CANCELLED },
          ]}
        />
      </div>
      <Card>
        {orders.isLoading && <Loader />}
        {orders.error && <ErrorNote error={orders.error} onRetry={() => orders.refetch()} />}
        {orders.data?.items.length === 0 && (
          <EmptyState text={ru.order.empty} action={<ButtonLink to="/app/orders/new" variant="accent">{ru.nav.newOrder}</ButtonLink>} />
        )}
        {orders.data && orders.data.items.length > 0 && <OrdersTable orders={orders.data.items} />}
        {orders.data && orders.data.totalPages > 1 && (
          <div className="pager">
            <button className="link-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← {ru.common.back}</button>
            <span className="muted">{page + 1} / {orders.data.totalPages}</span>
            <button className="link-button" disabled={page + 1 >= orders.data.totalPages} onClick={() => setPage(page + 1)}>{ru.common.next} →</button>
          </div>
        )}
      </Card>
    </>
  );
}
