import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarClock, Check, LifeBuoy, MapPin, Phone, Repeat2 } from 'lucide-react';
import { cleanerOrdersApi, ordersApi } from '@/api/orders';
import type { Order, OrderStatus } from '@/api/types';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { TextAreaField, TextField } from '@/ui/Field';
import { Card, ErrorNote, KeyValue, Loader, Modal, Note, PageHeader } from '@/ui/Layout';
import { OrderStatusPill } from '@/ui/Status';
import { Rating, StarInput } from '@/ui/Stars';
import { useToast } from '@/ui/Toast';
import { bishkekInstant, bishkekToday, formatDate, formatDateTime, formatDuration, formatTime } from '@/lib/format';
import { fill, ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';
import { PriceBreakdown } from '../shared/OrderBits';

const FLOW: OrderStatus[] = ['CREATED', 'ACCEPTED', 'EN_ROUTE', 'IN_PROGRESS', 'COMPLETED'];
const NEXT: Partial<Record<OrderStatus, OrderStatus>> = { ACCEPTED: 'EN_ROUTE', EN_ROUTE: 'IN_PROGRESS', IN_PROGRESS: 'COMPLETED' };

/** One order for everyone who may see it; the actions depend on who is looking. */
export function OrderPage() {
  const id = Number(useParams().id);
  const { profile } = useAuth();
  const order = useQuery({ queryKey: ['order', id], queryFn: () => ordersApi.get(id) });

  if (order.isLoading) return <Loader />;
  if (order.error || !order.data) return <ErrorNote error={order.error} onRetry={() => order.refetch()} />;
  const data = order.data;
  const isClient = data.client?.id === profile?.id;
  const isCleaner = data.cleaner?.id === profile?.id;

  return (
    <>
      <PageHeader
        eyebrow={`${ru.order.number} ${data.number}`}
        title={data.serviceName}
        actions={<OrderStatusPill status={data.status} />}
      />
      <div className="grid-2">
        <div className="stack">
          <Timeline order={data} />
          <Card>
            <KeyValue items={[
              [<span className="row"><CalendarClock size={16} /> {ru.order.when}</span>, `${formatDateTime(data.scheduledAt)}, ${formatDuration(data.durationMinutes)}`],
              [<span className="row"><MapPin size={16} /> {ru.order.where}</span>, data.addressHidden
                ? <span className="muted">{data.district}. {ru.order.addressHidden}</span>
                : `${data.district}, ${data.street}${data.apartment ? `, кв. ${data.apartment}` : ''}`],
              [ru.order.area, `${data.areaSquareMeters} ${ru.common.sqm}`],
              ...(data.options.length ? [[ru.order.options, data.options.map((option) => option.name).join(', ')] as [string, string]] : []),
              ...(data.comment ? [[ru.order.comment, data.comment] as [string, string]] : []),
              [ru.order.performer, data.companyName ? `${ru.order.company} «${data.companyName}»` : ru.performer[data.targetType]],
            ]} />
          </Card>
          {data.status === 'CANCELLED' && (
            <Note tone="error">
              {fill(ru.order.cancelled, { by: data.cancelledBy ? ru.cancelledBy[data.cancelledBy] : '' })}
              {data.cancelReason ? `: ${data.cancelReason}` : ''}
            </Note>
          )}
          {data.status === 'CREATED' && isClient && <Note>{ru.order.waitingCleaner}</Note>}
          {data.status === 'COMPLETED' && (isClient || isCleaner) && <RatingCard orderId={data.id} asClient={isClient} />}
        </div>

        <div className="stack sticky">
          <Card>
            <PriceBreakdown base={data.basePrice} extraArea={data.extraAreaPrice} options={data.optionsPrice} total={data.price} />
          </Card>
          {isClient && data.cleaner && <PartyCard title={ru.order.cleaner} party={data.cleaner} />}
          {!isClient && data.client && <PartyCard title={ru.order.client} party={data.client} />}
          {isClient && <ClientActions order={data} />}
          {isCleaner && <CleanerActions order={data} />}
        </div>
      </div>
    </>
  );
}

function Timeline({ order }: { order: Order }) {
  const reachedAt = new Map(order.history.map((change) => [change.toStatus, change.changedAt]));
  const currentIndex = FLOW.indexOf(order.status);
  return (
    <Card>
      <ol className="timeline">
        {FLOW.map((status, index) => {
          const done = order.status !== 'CANCELLED' && index <= currentIndex;
          const at = reachedAt.get(status);
          return (
            <li key={status} className={`${done ? 'is-done' : ''} ${index === currentIndex ? 'is-current' : ''}`}>
              <span className="timeline__dot">{done && <Check size={12} />}</span>
              <span className="timeline__label">{ru.orderStatus[status]}</span>
              <span className="timeline__time mono">{done && at ? formatTime(at) : ''}</span>
            </li>
          );
        })}
      </ol>
      <details className="history">
        <summary>{ru.order.history}</summary>
        <ul>
          {order.history.map((change, index) => (
            <li key={index}>
              <span className="mono">{formatDateTime(change.changedAt)}</span> · {ru.orderStatus[change.toStatus]}
              {change.changedBy ? ` · ${change.changedBy}` : ''}{change.note ? ` · ${change.note}` : ''}
            </li>
          ))}
        </ul>
      </details>
    </Card>
  );
}

function PartyCard({ title, party }: { title: string; party: NonNullable<Order['client']> }) {
  return (
    <Card>
      <p className="eyebrow">{title}</p>
      <div className="row row--between">
        <strong>{party.name}</strong>
        <Rating value={party.rating} count={party.ratingCount} />
      </div>
      {party.phone && <a className="row" href={`tel:${party.phone}`}><Phone size={16} /> {party.phone}</a>}
    </Card>
  );
}

function ClientActions({ order }: { order: Order }) {
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const [cancelOpen, setCancelOpen] = useState(false);
  const [repeatOpen, setRepeatOpen] = useState(false);
  const [reason, setReason] = useState('');
  const [date, setDate] = useState(bishkekToday(1));
  const [time, setTime] = useState('10:00');

  const cancel = useMutation({
    mutationFn: () => ordersApi.cancel(order.id, reason),
    onSuccess: (updated) => {
      queryClient.setQueryData(['order', order.id], updated);
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      setCancelOpen(false);
    },
  });
  const repeat = useMutation({
    mutationFn: () => ordersApi.repeat(order.id, bishkekInstant(date, time)),
    onSuccess: (created) => {
      toast(ru.order.created);
      setRepeatOpen(false);
      navigate(`/app/orders/${created.id}`);
    },
  });

  return (
    <div className="stack">
      {order.cancellableByClient && (
        <Button variant="danger" onClick={() => setCancelOpen(true)}>{ru.order.cancel}</Button>
      )}
      {(order.status === 'COMPLETED' || order.status === 'CANCELLED') && (
        <Button variant="secondary" icon={<Repeat2 size={18} />} onClick={() => setRepeatOpen(true)}>{ru.order.repeat}</Button>
      )}
      <Link className="btn btn--ghost btn--medium" to={`/app/support?order=${order.id}`}><LifeBuoy size={18} /> {ru.order.support}</Link>

      <Modal title={ru.order.cancel} open={cancelOpen} onClose={() => setCancelOpen(false)}
        footer={<Button variant="danger" loading={cancel.isPending} disabled={!reason.trim()} onClick={() => cancel.mutate()}>{ru.order.cancelConfirm}</Button>}>
        <TextAreaField label={ru.order.cancelReason} value={reason} onChange={(event) => setReason(event.target.value)} />
        {cancel.error ? <Note tone="error">{errorText(cancel.error)}</Note> : null}
      </Modal>
      <Modal title={ru.order.repeat} open={repeatOpen} onClose={() => setRepeatOpen(false)}
        footer={<Button variant="accent" loading={repeat.isPending} onClick={() => repeat.mutate()}>{ru.order.submit}</Button>}>
        <p className="muted">{ru.order.repeatWhen}</p>
        <div className="form-grid">
          <TextField label={ru.order.date} type="date" min={bishkekToday()} value={date} onChange={(event) => setDate(event.target.value)} />
          <TextField label={ru.order.time} type="time" step={1800} value={time} onChange={(event) => setTime(event.target.value)} />
        </div>
        {repeat.error ? <Note tone="error">{errorText(repeat.error)}</Note> : null}
      </Modal>
    </div>
  );
}

function CleanerActions({ order }: { order: Order }) {
  const queryClient = useQueryClient();
  const [refuseOpen, setRefuseOpen] = useState(false);
  const [reason, setReason] = useState('');
  const next = NEXT[order.status];
  const onDone = (updated: Order) => {
    queryClient.setQueryData(['order', order.id], updated);
    queryClient.invalidateQueries({ queryKey: ['orders'] });
  };
  const advance = useMutation({ mutationFn: (status: OrderStatus) => cleanerOrdersApi.advance(order.id, status), onSuccess: onDone });
  const refuse = useMutation({
    mutationFn: () => cleanerOrdersApi.refuse(order.id, reason),
    onSuccess: (updated) => { onDone(updated); setRefuseOpen(false); },
  });

  return (
    <div className="stack">
      {next && (
        <Button variant="accent" loading={advance.isPending} onClick={() => advance.mutate(next)}>
          {ru.cleaner.next[order.status]}
        </Button>
      )}
      {advance.error ? <Note tone="error">{errorText(advance.error)}</Note> : null}
      {order.status === 'ACCEPTED' && (
        <Button variant="danger" onClick={() => setRefuseOpen(true)}>{ru.cleaner.refuse}</Button>
      )}
      <Modal title={ru.cleaner.refuse} open={refuseOpen} onClose={() => setRefuseOpen(false)}
        footer={<Button variant="danger" loading={refuse.isPending} disabled={!reason.trim()} onClick={() => refuse.mutate()}>{ru.cleaner.refuse}</Button>}>
        <Note tone="warning">{ru.cleaner.refuseHint}</Note>
        <TextAreaField label={ru.order.cancelReason} value={reason} onChange={(event) => setReason(event.target.value)} />
      </Modal>
    </div>
  );
}

function RatingCard({ orderId, asClient }: { orderId: number; asClient: boolean }) {
  const queryClient = useQueryClient();
  const state = useQuery({ queryKey: ['order', orderId, 'rating'], queryFn: () => ordersApi.rating(orderId) });
  const [score, setScore] = useState(5);
  const [comment, setComment] = useState('');
  const rate = useMutation({
    mutationFn: () => ordersApi.rate(orderId, score, comment.trim()),
    onSuccess: (updated) => queryClient.setQueryData(['order', orderId, 'rating'], updated),
  });
  if (!state.data) return null;
  const data = state.data;

  return (
    <Card>
      <div className="card__title"><h2>{asClient ? ru.order.rateTitle : ru.order.rateCleaner}</h2></div>
      {data.myScore ? (
        <div className="stack">
          <p className="row">{ru.order.rated}: <Rating value={data.myScore} /></p>
          {data.myComment && <p className="muted">«{data.myComment}»</p>}
        </div>
      ) : data.canRate ? (
        <div className="form">
          <StarInput value={score} onChange={setScore} />
          <TextAreaField label={ru.order.rateComment} value={comment} maxLength={1000} onChange={(event) => setComment(event.target.value)} />
          {data.deadline && <p className="field__hint">{fill(ru.order.rateUntil, { date: formatDate(data.deadline) })}</p>}
          {rate.error ? <Note tone="error">{errorText(rate.error)}</Note> : null}
          <div><Button variant="accent" loading={rate.isPending} onClick={() => rate.mutate()}>{ru.order.rateSubmit}</Button></div>
        </div>
      ) : null}
      {data.receivedScore && <p className="row" style={{ marginTop: 12 }}>{ru.order.receivedScore}: <Rating value={data.receivedScore} /></p>}
    </Card>
  );
}
