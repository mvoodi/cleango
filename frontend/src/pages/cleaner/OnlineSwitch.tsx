import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { orNull } from '@/api/http';
import { cleanerApi } from '@/api/people';
import { useToast } from '@/ui/Toast';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';

/** The "на линии" switch: only online cleaners may accept orders from the feed. */
export function OnlineSwitch() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const profile = useQuery({ queryKey: ['cleaner', 'profile'], queryFn: () => orNull(cleanerApi.profile()) });
  const toggle = useMutation({
    mutationFn: (online: boolean) => cleanerApi.setOnline(online),
    onSuccess: (updated) => queryClient.setQueryData(['cleaner', 'profile'], updated),
    onError: (error) => toast(errorText(error) ?? '', 'error'),
  });
  const online = profile.data?.online ?? false;
  return (
    <button
      type="button"
      role="switch"
      aria-checked={online}
      className={`switch ${online ? 'is-on' : ''}`}
      disabled={!profile.data || toggle.isPending}
      onClick={() => toggle.mutate(!online)}
    >
      <span className="switch__track"><span className="switch__thumb" /></span>
      <span>{online ? ru.cleaner.online : ru.cleaner.offline}</span>
    </button>
  );
}
