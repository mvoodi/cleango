import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { profileApi } from '@/api/account';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { Card, KeyValue, PageHeader } from '@/ui/Layout';
import { Rating } from '@/ui/Stars';
import { Tag } from '@/ui/Status';
import { formatDate } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { RenameForm } from './RenameForm';

export function ProfilePage() {
  const { profile, reloadProfile } = useAuth();
  const queryClient = useQueryClient();
  const invitations = useQuery({ queryKey: ['invitations'], queryFn: profileApi.invitations });
  const respond = useMutation({
    mutationFn: ({ id, accept }: { id: number; accept: boolean }) =>
      accept ? profileApi.acceptInvitation(id) : profileApi.declineInvitation(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['invitations'] });
      reloadProfile();
    },
  });

  if (!profile) return null;
  return (
    <>
      <PageHeader title={ru.profile.title} />
      <div className="grid-2">
        <div className="stack">
          <Card>
            <RenameForm />
          </Card>
          <Card>
            <KeyValue items={[
              [ru.auth.phone, profile.phone],
              [ru.auth.email, profile.email],
              ['Роли', <div className="row">{profile.roles.map((role) => <Tag key={role}>{ru.roles[role]}</Tag>)}</div>],
              [ru.profile.rating, profile.clientRatingCount
                ? <Rating value={profile.clientRating} count={profile.clientRatingCount} />
                : <span className="muted">{ru.profile.noRating}</span>],
            ]} />
          </Card>
        </div>
        <Card>
          <div className="card__title"><h2>{ru.profile.invitationsTitle}</h2></div>
          {invitations.data?.length === 0 && <p className="muted">{ru.profile.noInvitations}</p>}
          <ul className="list">
            {invitations.data?.map((invitation) => (
              <li key={invitation.id} className="list__item">
                <div>
                  <strong>{invitation.companyName}</strong>
                  <p className="muted">{formatDate(invitation.createdAt)}</p>
                </div>
                <div className="row">
                  <Button size="small" onClick={() => respond.mutate({ id: invitation.id, accept: true })}>{ru.profile.accept}</Button>
                  <Button size="small" variant="secondary" onClick={() => respond.mutate({ id: invitation.id, accept: false })}>{ru.profile.decline}</Button>
                </div>
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </>
  );
}
