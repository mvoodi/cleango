import { useEffect, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { profileApi } from '@/api/account';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { TextField } from '@/ui/Field';
import { useToast } from '@/ui/Toast';
import { ru } from '@/i18n/ru';

/** Changes the name of the signed-in person. */
export function RenameForm() {
  const { profile, reloadProfile } = useAuth();
  const toast = useToast();
  const savedName = profile?.fullName ?? '';
  const [name, setName] = useState(savedName);
  useEffect(() => {
    setName(savedName);
  }, [savedName]);
  const rename = useMutation({
    mutationFn: () => profileApi.rename(name.trim()),
    onSuccess: () => {
      reloadProfile();
      toast(ru.common.saved);
    },
  });

  return (
    <form className="form" onSubmit={(event) => { event.preventDefault(); rename.mutate(); }}>
      <TextField label={ru.auth.fullName} value={name} onChange={(event) => setName(event.target.value)} required />
      <div><Button type="submit" loading={rename.isPending} disabled={name.trim() === savedName}>{ru.common.save}</Button></div>
    </form>
  );
}
