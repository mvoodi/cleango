import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { UserPlus } from 'lucide-react';
import { adminApi } from '@/api/admin';
import type { AdminUser, Role, UserStatus } from '@/api/types';
import { Button } from '@/ui/Button';
import { SelectField, TextAreaField, TextField } from '@/ui/Field';
import { Card, EmptyState, Loader, Modal, Note, PageHeader } from '@/ui/Layout';
import { Tag } from '@/ui/Status';
import { useToast } from '@/ui/Toast';
import { formatDate, formatDateTime } from '@/lib/format';
import { fill, ru } from '@/i18n/ru';
import { errorText, fieldErrors } from '../shared/hooks';

const ROLES: Role[] = ['CLIENT', 'CLEANER', 'COMPANY_ADMIN', 'SUPPORT', 'ADMIN'];

export function UsersPage() {
  const [query, setQuery] = useState('');
  const [role, setRole] = useState<Role | ''>('');
  const [status, setStatus] = useState<UserStatus | ''>('');
  const [blocking, setBlocking] = useState<AdminUser | null>(null);
  const [operatorOpen, setOperatorOpen] = useState(false);
  const queryClient = useQueryClient();
  const users = useQuery({
    queryKey: ['admin', 'users', query, role, status],
    queryFn: () => adminApi.users(query, role || undefined, status || undefined),
    placeholderData: (previous) => previous,
  });
  const unblock = useMutation({
    mutationFn: adminApi.unblock,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin', 'users'] }),
  });

  return (
    <>
      <PageHeader
        title={ru.admin.usersTitle}
        actions={
          <Button variant="secondary" icon={<UserPlus size={18} />} onClick={() => setOperatorOpen(true)}>
            {ru.admin.createOperator}
          </Button>
        }
      />
      <div className="toolbar">
        <TextField label="Поиск" placeholder={ru.admin.searchPlaceholder} value={query} onChange={(event) => setQuery(event.target.value)} />
        <SelectField
          label="Роль"
          value={role}
          onChange={(event) => setRole(event.target.value as Role | '')}
          options={[{ value: '', label: ru.common.all }, ...ROLES.map((value) => ({ value, label: ru.roles[value] }))]}
        />
        <SelectField
          label={ru.order.status}
          value={status}
          onChange={(event) => setStatus(event.target.value as UserStatus | '')}
          options={[
            { value: '', label: ru.common.all },
            { value: 'ACTIVE', label: ru.admin.active },
            { value: 'BLOCKED', label: ru.admin.blocked },
          ]}
        />
      </div>
      <Card>
        {users.isLoading && <Loader />}
        {users.data?.items.length === 0 && <EmptyState text="Никого не нашли." />}
        {users.data && users.data.items.length > 0 && (
          <table className="table">
            <thead><tr><th>Пользователь</th><th>Роли</th><th>{ru.order.status}</th><th>С нами с</th><th /></tr></thead>
            <tbody>
              {users.data.items.map((user) => (
                <tr key={user.id}>
                  <td>
                    <div className="cell-main">{user.fullName}</div>
                    <div className="cell-sub">{user.phone} · {user.email}</div>
                  </td>
                  <td><div className="row">{user.roles.map((item) => <Tag key={item}>{ru.roles[item]}</Tag>)}</div></td>
                  <td>
                    {user.status === 'BLOCKED' ? (
                      <div>
                        <Tag tone="cancel">{ru.admin.blocked}</Tag>
                        <div className="cell-sub">
                          {user.blockedUntil ? fill(ru.admin.blockedUntil, { date: formatDateTime(user.blockedUntil) }) : ru.admin.forever}
                        </div>
                      </div>
                    ) : <Tag tone="done">{ru.admin.active}</Tag>}
                  </td>
                  <td className="muted">{formatDate(user.createdAt)}</td>
                  <td className="table__actions">
                    {!user.roles.includes('ADMIN') && (user.status === 'BLOCKED'
                      ? <Button size="small" variant="secondary" onClick={() => unblock.mutate(user.id)}>{ru.admin.unblock}</Button>
                      : <Button size="small" variant="ghost" onClick={() => setBlocking(user)}>{ru.admin.block}</Button>)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>
      {blocking && <BlockDialog user={blocking} onClose={() => setBlocking(null)} />}
      {operatorOpen && <OperatorDialog onClose={() => setOperatorOpen(false)} />}
    </>
  );
}

function BlockDialog({ user, onClose }: { user: AdminUser; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [reason, setReason] = useState('');
  const [until, setUntil] = useState('');
  const block = useMutation({
    mutationFn: () => adminApi.block(user.id, reason.trim(), until ? new Date(until).toISOString() : undefined),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      onClose();
    },
  });
  return (
    <Modal
      title={`${ru.admin.block}: ${user.fullName}`}
      open
      onClose={onClose}
      footer={<Button variant="danger" loading={block.isPending} disabled={!reason.trim()} onClick={() => block.mutate()}>{ru.admin.block}</Button>}
    >
      <TextAreaField label={ru.admin.blockReason} value={reason} onChange={(event) => setReason(event.target.value)} />
      <TextField label={ru.admin.blockUntil} type="datetime-local" value={until} onChange={(event) => setUntil(event.target.value)} />
      <p className="field__hint">Активные заказы пользователя попадут в поддержку отдельными обращениями.</p>
      {block.error ? <Note tone="error">{errorText(block.error)}</Note> : null}
    </Modal>
  );
}

function OperatorDialog({ onClose }: { onClose: () => void }) {
  const toast = useToast();
  const queryClient = useQueryClient();
  const [form, setForm] = useState({ fullName: '', phone: '', email: '', password: '' });
  const create = useMutation({
    mutationFn: () => adminApi.createOperator(form),
    onSuccess: () => {
      toast(ru.admin.operatorCreated);
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] });
      onClose();
    },
  });
  const errors = fieldErrors(create.error);
  const set = (key: keyof typeof form) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: event.target.value });

  function submit(event: FormEvent) {
    event.preventDefault();
    create.mutate();
  }

  return (
    <Modal title={ru.admin.createOperator} open onClose={onClose}>
      <form className="form" onSubmit={submit}>
        <TextField label={ru.auth.fullName} required value={form.fullName} onChange={set('fullName')} error={errors.fullName} />
        <TextField label={ru.auth.phone} required type="tel" placeholder={ru.auth.phonePlaceholder} value={form.phone}
          onChange={set('phone')} error={errors.phone} />
        <TextField label={ru.auth.email} required type="email" value={form.email} onChange={set('email')} error={errors.email} />
        <TextField label={ru.auth.password} required type="password" minLength={8} value={form.password}
          onChange={set('password')} error={errors.password} />
        {create.error && !Object.keys(errors).length ? <Note tone="error">{errorText(create.error)}</Note> : null}
        <Button type="submit" loading={create.isPending}>{ru.admin.createOperator}</Button>
      </form>
    </Modal>
  );
}
