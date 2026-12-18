import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { Search } from 'lucide-react';
import { supportOrdersApi } from '@/api/orders';
import { deskApi } from '@/api/support';
import type { Order } from '@/api/types';
import { Button } from '@/ui/Button';
import { TextAreaField, TextField } from '@/ui/Field';
import { Card, KeyValue, Modal, Note, PageHeader } from '@/ui/Layout';
import { OrderStatusPill } from '@/ui/Status';
import { formatDateTime, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';

type Side = 'CLIENT' | 'CLEANER';

/** Support looks up any order by its number, cancels it or opens a dialog with one side. */
export function OrderSearchPage() {
  const navigate = useNavigate();
  const [number, setNumber] = useState('');
  const [order, setOrder] = useState<Order>();
  const [cancelOpen, setCancelOpen] = useState(false);
  const [dialogSide, setDialogSide] = useState<Side>();
  const [text, setText] = useState('');

  const find = useMutation({ mutationFn: () => supportOrdersApi.findByNumber(number.trim().toUpperCase()), onSuccess: setOrder });
  const cancel = useMutation({
    mutationFn: () => supportOrdersApi.cancel(order!.id, text.trim()),
    onSuccess: (updated) => { setOrder(updated); setCancelOpen(false); setText(''); },
  });
  const dialog = useMutation({
    mutationFn: () => deskApi.openDialog({ orderId: order!.id, side: dialogSide!, subject: `Заказ ${order!.number}`, text: text.trim() }),
    onSuccess: (ticket) => navigate(`/app/desk/${ticket.summary.id}`),
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    find.mutate();
  }

  const active = order && !['COMPLETED', 'CANCELLED'].includes(order.status);
  return (
    <>
      <PageHeader title={ru.support.orderSearch} />
      <form className="toolbar" onSubmit={submit}>
        <TextField label={ru.support.orderNumber} value={number} onChange={(event) => setNumber(event.target.value)} required />
        <Button type="submit" icon={<Search size={16} />} loading={find.isPending}>Найти</Button>
      </form>
      {find.error ? <Note tone="error">{errorText(find.error)}</Note> : null}
      {order && (
        <Card>
          <div className="row row--between">
            <h2><Link to={`/app/orders/${order.id}`}>{order.number} · {order.serviceName}</Link></h2>
            <OrderStatusPill status={order.status} />
          </div>
          <KeyValue items={[
            [ru.order.when, formatDateTime(order.scheduledAt)],
            [ru.order.where, `${order.district}, ${order.street ?? ''}`],
            [ru.order.client, order.client ? `${order.client.name}, ${order.client.phone ?? ''}` : '—'],
            [ru.order.cleaner, order.cleaner ? `${order.cleaner.name}, ${order.cleaner.phone ?? ''}` : '—'],
            [ru.order.summary, formatMoney(order.price)],
          ]} />
          <div className="row" style={{ marginTop: 16 }}>
            <Button variant="secondary" size="small" onClick={() => setDialogSide('CLIENT')}>{ru.support.openDialog}: {ru.support.toClient}</Button>
            {order.cleaner && <Button variant="secondary" size="small" onClick={() => setDialogSide('CLEANER')}>{ru.support.openDialog}: {ru.support.toCleaner}</Button>}
            {active && <Button variant="danger" size="small" onClick={() => setCancelOpen(true)}>{ru.support.forceCancel}</Button>}
          </div>
        </Card>
      )}
      <Modal title={ru.support.forceCancel} open={cancelOpen} onClose={() => setCancelOpen(false)}
        footer={<Button variant="danger" loading={cancel.isPending} disabled={!text.trim()} onClick={() => cancel.mutate()}>{ru.order.cancelConfirm}</Button>}>
        <TextAreaField label={ru.order.cancelReason} value={text} onChange={(event) => setText(event.target.value)} />
        {cancel.error ? <Note tone="error">{errorText(cancel.error)}</Note> : null}
      </Modal>
      <Modal title={`${ru.support.openDialog}: ${dialogSide === 'CLEANER' ? ru.support.toCleaner : ru.support.toClient}`}
        open={!!dialogSide} onClose={() => setDialogSide(undefined)}
        footer={<Button loading={dialog.isPending} disabled={!text.trim()} onClick={() => dialog.mutate()}>{ru.common.send}</Button>}>
        <TextAreaField label={ru.support.message} value={text} onChange={(event) => setText(event.target.value)} />
        {dialog.error ? <Note tone="error">{errorText(dialog.error)}</Note> : null}
      </Modal>
    </>
  );
}
