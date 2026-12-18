import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AlertTriangle, UserPlus } from 'lucide-react';
import { deskApi } from '@/api/support';
import type { Ticket, TicketStatus } from '@/api/types';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { TextAreaField } from '@/ui/Field';
import { Card, EmptyState, ErrorNote, KeyValue, Loader, Modal, Note, PageHeader, Segmented } from '@/ui/Layout';
import { TicketStatusPill } from '@/ui/Status';
import { formatAgo } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { Chat } from '../shared/Chat';
import { errorText } from '../shared/hooks';

type Queue = 'OPEN' | 'MINE' | 'CLOSED';
const OPEN: TicketStatus[] = ['NEW', 'IN_PROGRESS', 'WAITING_USER'];

export function DeskPage({ escalatedOnly = false }: { escalatedOnly?: boolean }) {
  const navigate = useNavigate();
  const { profile } = useAuth();
  const [queue, setQueue] = useState<Queue>('OPEN');
  const statuses = queue === 'CLOSED' ? (['CLOSED'] as TicketStatus[]) : OPEN;
  const tickets = useQuery({
    queryKey: ['tickets', 'desk', queue, escalatedOnly],
    queryFn: () => deskApi.queue(statuses, escalatedOnly),
  });
  const items = (tickets.data?.items ?? []).filter((ticket) => queue !== 'MINE' || ticket.assigneeId === profile?.id);

  return (
    <>
      <PageHeader title={escalatedOnly ? ru.support.escalated : ru.support.deskTitle} />
      <div className="toolbar">
        <Segmented<Queue> label={ru.order.status} value={queue} onChange={setQueue} options={[
          { value: 'OPEN', label: 'Открытые' },
          { value: 'MINE', label: 'Мои' },
          { value: 'CLOSED', label: 'Закрытые' },
        ]} />
      </div>
      <Card>
        {tickets.isLoading && <Loader />}
        {tickets.error && <ErrorNote error={tickets.error} onRetry={() => tickets.refetch()} />}
        {tickets.data && items.length === 0 && <EmptyState text="Очередь пуста." />}
        {items.length > 0 && (
          <table className="table">
            <thead>
              <tr><th>Тема</th><th>Автор</th><th>{ru.support.assignee}</th><th>{ru.order.status}</th><th>Обновлено</th></tr>
            </thead>
            <tbody>
              {items.map((ticket) => (
                <tr key={ticket.id} className="is-link" onClick={() => navigate(`/app/desk/${ticket.id}`)}>
                  <td>
                    <div className="cell-main">{ticket.escalated && <AlertTriangle size={14} className="text-danger" aria-label={ru.support.escalated} />} {ticket.subject}</div>
                    {ticket.orderNumber && <div className="cell-sub mono">{ticket.orderNumber}</div>}
                  </td>
                  <td>{ticket.authorName ?? ru.support.system}</td>
                  <td>{ticket.assigneeName ?? <span className="muted">{ru.support.noAssignee}</span>}</td>
                  <td><TicketStatusPill status={ticket.status} /></td>
                  <td className="muted">{formatAgo(ticket.updatedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>
    </>
  );
}

export function DeskTicketPage() {
  const id = Number(useParams().id);
  const { profile } = useAuth();
  const queryClient = useQueryClient();
  const ticket = useQuery({ queryKey: ['tickets', 'desk-one', id], queryFn: () => deskApi.get(id) });
  const [escalateOpen, setEscalateOpen] = useState(false);
  const [note, setNote] = useState('');

  const onSaved = (updated: Ticket) => {
    queryClient.setQueryData(['tickets', 'desk-one', id], updated);
    queryClient.invalidateQueries({ queryKey: ['tickets', 'desk'] });
  };
  const take = useMutation({ mutationFn: () => deskApi.take(id), onSuccess: onSaved });
  const send = useMutation({ mutationFn: ({ text, internal }: { text: string; internal: boolean }) => deskApi.post(id, text, internal), onSuccess: onSaved });
  const join = useMutation({ mutationFn: (side: 'CLIENT' | 'CLEANER') => deskApi.addParticipant(id, side), onSuccess: onSaved });
  const status = useMutation({ mutationFn: (next: TicketStatus) => deskApi.changeStatus(id, next), onSuccess: onSaved });
  const escalate = useMutation({
    mutationFn: () => deskApi.escalate(id, note.trim()),
    onSuccess: (updated) => { onSaved(updated); setEscalateOpen(false); },
  });

  if (ticket.isLoading) return <Loader />;
  if (!ticket.data) return <ErrorNote error={ticket.error} />;
  const { summary, messages, participants, escalationNote } = ticket.data;
  const closed = summary.status === 'CLOSED';
  const error = take.error ?? send.error ?? join.error ?? status.error;

  return (
    <>
      <PageHeader eyebrow={summary.orderNumber ? `${ru.order.number} ${summary.orderNumber}` : `#${summary.id}`}
        title={summary.subject} actions={<TicketStatusPill status={summary.status} />} />
      <div className="grid-2 grid-2--wide">
        <Card>
          <Chat messages={messages} myId={profile?.id} allowInternal disabled={closed}
            onSend={(text, internal) => send.mutate({ text, internal })} sending={send.isPending} />
        </Card>
        <div className="stack sticky">
          <Card>
            <KeyValue items={[
              ['Автор', summary.authorName ?? ru.support.system],
              [ru.support.assignee, summary.assigneeName ?? ru.support.noAssignee],
              [ru.support.participants, participants.map((person) => person.name).join(', ') || '—'],
            ]} />
          </Card>
          {summary.escalated && <Note tone="warning">{ru.support.escalated}{escalationNote ? `: ${escalationNote}` : ''}</Note>}
          {error ? <Note tone="error">{errorText(error)}</Note> : null}
          {summary.assigneeId !== profile?.id && !closed && (
            <Button variant="accent" loading={take.isPending} onClick={() => take.mutate()}>{ru.support.take}</Button>
          )}
          {summary.orderId && !closed && (
            <div className="row">
              <Button variant="secondary" size="small" icon={<UserPlus size={16} />} onClick={() => join.mutate('CLIENT')}>{ru.support.addClient}</Button>
              <Button variant="secondary" size="small" icon={<UserPlus size={16} />} onClick={() => join.mutate('CLEANER')}>{ru.support.addCleaner}</Button>
            </div>
          )}
          {!closed && !summary.escalated && (
            <Button variant="ghost" icon={<AlertTriangle size={16} />} onClick={() => setEscalateOpen(true)}>{ru.support.escalate}</Button>
          )}
          {closed
            ? <Button variant="secondary" onClick={() => status.mutate('IN_PROGRESS')}>{ru.support.reopen}</Button>
            : <Button variant="secondary" onClick={() => status.mutate('CLOSED')}>{ru.support.close}</Button>}
        </div>
      </div>
      <Modal title={ru.support.escalate} open={escalateOpen} onClose={() => setEscalateOpen(false)}
        footer={<Button variant="danger" loading={escalate.isPending} disabled={!note.trim()} onClick={() => escalate.mutate()}>{ru.support.escalate}</Button>}>
        <TextAreaField label={ru.support.escalateNote} value={note} onChange={(event) => setNote(event.target.value)} />
      </Modal>
    </>
  );
}
