import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { UserMinus } from 'lucide-react';
import { companyApi } from '@/api/people';
import { Button } from '@/ui/Button';
import { TextField } from '@/ui/Field';
import { Card, EmptyState, Loader, Note, PageHeader } from '@/ui/Layout';
import { Rating } from '@/ui/Stars';
import { Tag } from '@/ui/Status';
import { useToast } from '@/ui/Toast';
import { formatDate } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';

const INVITATION_TONE = { PENDING: 'progress', ACCEPTED: 'done', DECLINED: 'cancel' } as const;
const INVITATION_LABEL = { PENDING: 'ожидает', ACCEPTED: 'принято', DECLINED: 'отклонено' } as const;

export function CompanyStaffPage() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const staff = useQuery({ queryKey: ['company', 'staff'], queryFn: companyApi.staff });
  const invitations = useQuery({ queryKey: ['company', 'invitations'], queryFn: companyApi.invitations });
  const [login, setLogin] = useState('');
  const invite = useMutation({
    mutationFn: () => companyApi.invite(login.trim()),
    onSuccess: () => {
      setLogin('');
      toast(ru.common.send);
      queryClient.invalidateQueries({ queryKey: ['company', 'invitations'] });
    },
  });
  const remove = useMutation({
    mutationFn: companyApi.removeStaff,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['company', 'staff'] }),
  });

  function submit(event: FormEvent) {
    event.preventDefault();
    invite.mutate();
  }

  return (
    <>
      <PageHeader title={ru.company.staffTitle} />
      <div className="grid-2">
        <Card>
          {staff.isLoading && <Loader />}
          {staff.data?.length === 0 && <EmptyState text={ru.company.noStaff} />}
          <ul className="list">
            {staff.data?.map((member) => (
              <li key={member.userId} className="list__item">
                <div>
                  <strong>{member.fullName}</strong>
                  <p className="row muted">{member.phone} · <Rating value={member.rating} count={member.ratingCount} /> · {member.completedOrders} заказов</p>
                </div>
                <div className="row">
                  <Tag tone={member.online ? 'done' : 'neutral'}>{member.online ? ru.cleaner.online : ru.cleaner.offline}</Tag>
                  <button className="icon-button" aria-label={ru.company.remove} title={ru.company.remove}
                    onClick={() => remove.mutate(member.userId)}><UserMinus size={18} /></button>
                </div>
              </li>
            ))}
          </ul>
        </Card>
        <div className="stack">
          <Card>
            <div className="card__title"><h2>{ru.company.invite}</h2></div>
            <form className="form" onSubmit={submit}>
              <TextField label={ru.company.inviteHint} required value={login} onChange={(event) => setLogin(event.target.value)} />
              {invite.error ? <Note tone="error">{errorText(invite.error)}</Note> : null}
              <Button type="submit" loading={invite.isPending}>{ru.company.invite}</Button>
            </form>
          </Card>
          <Card>
            <div className="card__title"><h3>{ru.company.invitations}</h3></div>
            <ul className="list">
              {invitations.data?.map((invitation) => (
                <li key={invitation.id} className="list__item">
                  <div>
                    <strong>{invitation.userName}</strong>
                    <p className="muted">{formatDate(invitation.createdAt)}</p>
                  </div>
                  <Tag tone={INVITATION_TONE[invitation.status]}>{INVITATION_LABEL[invitation.status]}</Tag>
                </li>
              ))}
            </ul>
          </Card>
        </div>
      </div>
    </>
  );
}
