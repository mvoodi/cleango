import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { companyOrdersApi } from '@/api/orders';
import type { OrderStatus, OrderSummary } from '@/api/types';
import { Button } from '@/ui/Button';
import { Card, EmptyState, Loader, Modal, Note, PageHeader, Segmented } from '@/ui/Layout';
import { OrderStatusPill, Tag } from '@/ui/Status';
import { Rating } from '@/ui/Stars';
import { formatDateTime, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';
import { FeedCard } from '../shared/OrderBits';

type View = 'NEW' | 'WORK' | 'DONE' | 'FEED';
const STATUSES: Record<Exclude<View, 'FEED'>, OrderStatus[]> = {
  NEW: ['CREATED'],
  WORK: ['ACCEPTED', 'EN_ROUTE', 'IN_PROGRESS'],
  DONE: ['COMPLETED', 'CANCELLED'],
};

/** The company's orders: new ones to assign, in work, finished; plus the open feed. */
export function CompanyOrdersPage() {
  const [view, setView] = useState<View>('NEW');
  const [assigning, setAssigning] = useState<OrderSummary | null>(null);
  const orders = useQuery({
    queryKey: ['orders', 'company', view],
    queryFn: () => companyOrdersApi.list(STATUSES[view as Exclude<View, 'FEED'>]),
    enabled: view !== 'FEED',
  });
  const feed = useQuery({ queryKey: ['orders', 'feed', 'company'], queryFn: companyOrdersApi.feed, enabled: view === 'FEED' });

  return (
    <>
      <PageHeader title={ru.company.ordersTitle} />
      <div className="toolbar">
        <Segmented<View> label={ru.order.status} value={view} onChange={setView} options={[
          { value: 'NEW', label: ru.orderStatus.CREATED },
          { value: 'WORK', label: 'В работе' },
          { value: 'DONE', label: 'Завершённые' },
          { value: 'FEED', label: ru.company.openFeed },
        ]} />
      </div>
      {view !== 'FEED' && (
        <Card>
          {orders.isLoading && <Loader />}
          {orders.data?.length === 0 && <EmptyState text={ru.order.empty} />}
          <ul className="list">
            {orders.data?.map((order) => (
              <li key={order.id} className="list__item">
                <div>
                  <div className="row"><strong>{order.serviceName}</strong><span className="muted mono">{order.number}</span></div>
                  <p className="muted">{formatDateTime(order.scheduledAt)} · {order.district} · {order.areaSquareMeters} {ru.common.sqm} · {formatMoney(order.price)}</p>
                  {order.cleanerName && <p>{ru.order.cleaner}: {order.cleanerName}</p>}
                </div>
                <div className="row">
                  <OrderStatusPill status={order.status} />
                  {(order.status === 'CREATED' || order.status === 'ACCEPTED') && (
                    <Button size="small" variant={order.status === 'CREATED' ? 'accent' : 'secondary'} onClick={() => setAssigning(order)}>
                      {order.status === 'CREATED' ? ru.company.assign : ru.company.reassign}
                    </Button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </Card>
      )}
      {view === 'FEED' && (
        <div className="feed">
          {feed.data?.length === 0 && <EmptyState text={ru.cleaner.feedEmpty} />}
          {feed.data?.map((item) => (
            <FeedCard key={item.id} item={item} actions={(
              <Button size="small" variant="accent" onClick={() => setAssigning({ ...item, status: 'CREATED' } as unknown as OrderSummary)}>
                {ru.company.assign}
              </Button>
            )} />
          ))}
        </div>
      )}
      {assigning && <AssignDialog order={assigning} onClose={() => setAssigning(null)} />}
    </>
  );
}

function AssignDialog({ order, onClose }: { order: OrderSummary; onClose: () => void }) {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const staff = useQuery({ queryKey: ['company', 'staff-for', order.id], queryFn: () => companyOrdersApi.staff(order.id) });
  const done = () => {
    queryClient.invalidateQueries({ queryKey: ['orders'] });
    onClose();
  };
  const assign = useMutation({ mutationFn: (cleanerId: number) => companyOrdersApi.assign(order.id, cleanerId), onSuccess: done });
  const unassign = useMutation({ mutationFn: () => companyOrdersApi.unassign(order.id), onSuccess: done });

  return (
    <Modal title={`${ru.company.assign}: ${order.number}`} open onClose={onClose}
      footer={order.status === 'ACCEPTED' ? <Button variant="danger" loading={unassign.isPending} onClick={() => unassign.mutate()}>{ru.company.unassign}</Button> : undefined}>
      {staff.isLoading && <Loader />}
      {staff.data?.length === 0 && (
        <EmptyState text={ru.company.noStaff} action={<Button variant="secondary" onClick={() => navigate('/app/company/staff')}>{ru.company.invite}</Button>} />
      )}
      <ul className="list">
        {staff.data?.map((member) => (
          <li key={member.userId} className="list__item">
            <div>
              <strong>{member.fullName}</strong>
              <p className="row muted"><Rating value={member.rating} /> · {member.completedOrders} заказов</p>
            </div>
            <div className="row">
              <Tag tone={member.busy ? 'cancel' : 'done'}>{member.busy ? ru.company.busy : ru.company.free}</Tag>
              <Button size="small" disabled={member.busy} loading={assign.isPending && assign.variables === member.userId}
                onClick={() => assign.mutate(member.userId)}>{ru.company.assign}</Button>
            </div>
          </li>
        ))}
      </ul>
      {(assign.error || unassign.error) ? <Note tone="error">{errorText(assign.error ?? unassign.error)}</Note> : null}
    </Modal>
  );
}
