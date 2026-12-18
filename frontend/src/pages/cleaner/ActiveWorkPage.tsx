import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { cleanerOrdersApi } from '@/api/orders';
import type { OrderStatus, OrderSummary } from '@/api/types';
import { Button } from '@/ui/Button';
import { EmptyState, Loader, PageHeader } from '@/ui/Layout';
import { OrderStatusPill } from '@/ui/Status';
import { useToast } from '@/ui/Toast';
import { formatDateTime, formatDuration, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';

const NEXT: Partial<Record<OrderStatus, OrderStatus>> = { ACCEPTED: 'EN_ROUTE', EN_ROUTE: 'IN_PROGRESS', IN_PROGRESS: 'COMPLETED' };

export function ActiveWorkPage() {
  const active = useQuery({ queryKey: ['orders', 'active'], queryFn: cleanerOrdersApi.active });
  return (
    <>
      <PageHeader title={ru.cleaner.activeTitle} />
      {active.isLoading && <Loader />}
      {active.data?.length === 0 && <EmptyState text={ru.cleaner.activeEmpty} />}
      <div className="stack">
        {active.data?.map((order) => <ActiveOrder key={order.id} order={order} />)}
      </div>
    </>
  );
}

function ActiveOrder({ order }: { order: OrderSummary }) {
  const queryClient = useQueryClient();
  const toast = useToast();
  const next = NEXT[order.status];
  const advance = useMutation({
    mutationFn: (status: OrderStatus) => cleanerOrdersApi.advance(order.id, status),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['orders'] }),
    onError: (error) => toast(errorText(error) ?? '', 'error'),
  });
  return (
    <article className="card work-card">
      <div className="work-card__main">
        <div className="row"><OrderStatusPill status={order.status} /><span className="muted mono">{order.number}</span></div>
        <Link to={`/app/orders/${order.id}`}><h3>{order.serviceName}</h3></Link>
        <p className="muted">{formatDateTime(order.scheduledAt)} · {formatDuration(order.durationMinutes)} · {order.district} · {order.areaSquareMeters} {ru.common.sqm}</p>
      </div>
      <div className="work-card__side">
        <strong className="mono">{formatMoney(order.price)}</strong>
        {next && <Button variant="accent" loading={advance.isPending} onClick={() => advance.mutate(next)}>{ru.cleaner.next[order.status]}</Button>}
      </div>
    </article>
  );
}
