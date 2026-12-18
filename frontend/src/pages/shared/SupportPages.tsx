import { useState, type FormEvent } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { supportApi } from '@/api/support';
import { ordersApi } from '@/api/orders';
import { canOrder } from '@/auth/access';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { SelectField, TextAreaField, TextField } from '@/ui/Field';
import { Card, EmptyState, ErrorNote, Loader, Note, PageHeader } from '@/ui/Layout';
import { TicketStatusPill } from '@/ui/Status';
import { formatAgo } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText } from './hooks';
import { Chat } from './Chat';

export function SupportPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const { profile } = useAuth();
  const hasOrders = canOrder(profile?.roles ?? []);
  const tickets = useQuery({ queryKey: ['tickets', 'mine'], queryFn: () => supportApi.list() });
  const orders = useQuery({ queryKey: ['orders', 'client', 'ALL', 0], queryFn: () => ordersApi.list(), enabled: hasOrders });
  const [form, setForm] = useState({ subject: '', text: '', orderId: params.get('order') ?? '' });
  const create = useMutation({
    mutationFn: () => supportApi.create({ subject: form.subject.trim(), text: form.text.trim(), orderId: form.orderId ? Number(form.orderId) : undefined }),
    onSuccess: (ticket) => navigate(`/app/support/${ticket.summary.id}`),
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }

  return (
    <>
      <PageHeader title={ru.support.title} />
      <div className="grid-2">
        <Card>
          {tickets.isLoading && <Loader />}
          {tickets.data?.items.length === 0 && <EmptyState text={ru.support.empty} />}
          <ul className="list">
            {tickets.data?.items.map((ticket) => (
              <li key={ticket.id}>
                <button className="list__item list__item--button" onClick={() => navigate(`/app/support/${ticket.id}`)}>
                  <div>
                    <strong>{ticket.subject}</strong>
                    <p className="muted">{ticket.orderNumber ? `${ru.order.number} ${ticket.orderNumber} · ` : ''}{formatAgo(ticket.updatedAt)}</p>
                  </div>
                  <TicketStatusPill status={ticket.status} />
                </button>
              </li>
            ))}
          </ul>
        </Card>
        <Card>
          <div className="card__title"><h2>{ru.support.newTicket}</h2></div>
          <form className="form" onSubmit={submit}>
            <TextField label={ru.support.subject} required maxLength={200} value={form.subject} onChange={(event) => setForm({ ...form, subject: event.target.value })} />
            {hasOrders && <SelectField label={ru.support.order} value={form.orderId} onChange={(event) => setForm({ ...form, orderId: event.target.value })}
              options={[{ value: '', label: ru.support.noOrder }, ...(orders.data?.items ?? []).map((order) => ({ value: String(order.id), label: `${order.number} · ${order.serviceName}` }))]} />}
            <TextAreaField label={ru.support.message} required maxLength={4000} value={form.text} onChange={(event) => setForm({ ...form, text: event.target.value })} />
            {create.error ? <Note tone="error">{errorText(create.error)}</Note> : null}
            <Button type="submit" loading={create.isPending}>{ru.common.send}</Button>
          </form>
        </Card>
      </div>
    </>
  );
}

export function TicketPage() {
  const id = Number(useParams().id);
  const { profile } = useAuth();
  const queryClient = useQueryClient();
  const ticket = useQuery({ queryKey: ['tickets', 'one', id], queryFn: () => supportApi.get(id) });
  const send = useMutation({
    mutationFn: (text: string) => supportApi.post(id, text),
    onSuccess: (updated) => queryClient.setQueryData(['tickets', 'one', id], updated),
  });

  if (ticket.isLoading) return <Loader />;
  if (!ticket.data) return <ErrorNote error={ticket.error} />;
  const { summary, messages } = ticket.data;
  return (
    <>
      <PageHeader eyebrow={summary.orderNumber ? `${ru.order.number} ${summary.orderNumber}` : ru.support.title}
        title={summary.subject} actions={<TicketStatusPill status={summary.status} />} />
      <Card>
        <Chat messages={messages} myId={profile?.id} onSend={(text) => send.mutate(text)} sending={send.isPending} />
      </Card>
    </>
  );
}
