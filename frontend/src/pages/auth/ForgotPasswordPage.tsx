import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { authApi } from '@/api/auth';
import { Button } from '@/ui/Button';
import { TextField } from '@/ui/Field';
import { Note } from '@/ui/Layout';
import { useToast } from '@/ui/Toast';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';
import { AuthFrame } from './AuthFrame';

export function ForgotPasswordPage() {
  const navigate = useNavigate();
  const toast = useToast();
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);
  const [form, setForm] = useState({ code: '', newPassword: '' });
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError(undefined);
    try {
      await action();
    } catch (problem) {
      setError(problem);
    } finally {
      setBusy(false);
    }
  }

  function requestCode(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await authApi.forgotPassword(email.trim());
      setSent(true);
    });
  }

  function reset(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await authApi.resetPassword({ email: email.trim(), ...form });
      toast(ru.auth.resetDone);
      navigate('/login');
    });
  }

  return (
    <AuthFrame title={ru.auth.forgotTitle} lead={ru.auth.forgotLead}>
      {!sent ? (
        <form className="form" onSubmit={requestCode}>
          <TextField label={ru.auth.email} type="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
          {error ? <Note tone="error">{errorText(error)}</Note> : null}
          <Button type="submit" loading={busy}>{ru.auth.sendCode}</Button>
        </form>
      ) : (
        <form className="form" onSubmit={reset}>
          <TextField label={ru.auth.code} inputMode="numeric" maxLength={6} required value={form.code}
            onChange={(event) => setForm({ ...form, code: event.target.value.replace(/\D/g, '') })} />
          <TextField label={ru.auth.newPassword} type="password" minLength={8} required value={form.newPassword}
            onChange={(event) => setForm({ ...form, newPassword: event.target.value })} />
          {error ? <Note tone="error">{errorText(error)}</Note> : null}
          <Button type="submit" loading={busy}>{ru.common.save}</Button>
        </form>
      )}
      <p className="muted"><Link to="/login">{ru.common.back}</Link></p>
    </AuthFrame>
  );
}
