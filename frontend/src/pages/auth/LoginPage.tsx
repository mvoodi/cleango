import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { ApiError } from '@/api/http';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { TextField } from '@/ui/Field';
import { Note } from '@/ui/Layout';
import { ru } from '@/i18n/ru';
import { AuthFrame } from './AuthFrame';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ login: '', password: '' });
  const [error, setError] = useState<ApiError | Error>();
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      await login(form.login.trim(), form.password);
      navigate((location.state as { from?: string } | null)?.from ?? '/app', { replace: true });
    } catch (problem) {
      setError(problem as Error);
    } finally {
      setBusy(false);
    }
  }

  const notVerified = error instanceof ApiError && error.body.userId !== undefined;
  return (
    <AuthFrame title={ru.auth.loginTitle} lead={ru.auth.loginLead}>
      <form className="form" onSubmit={submit}>
        <TextField label={ru.auth.login} autoComplete="username" required value={form.login}
          onChange={(event) => setForm({ ...form, login: event.target.value })} />
        <TextField label={ru.auth.password} type="password" autoComplete="current-password" required value={form.password}
          onChange={(event) => setForm({ ...form, password: event.target.value })} />
        {error && (
          <Note tone="error">
            <span>
              {error.message}
              {notVerified && (
                <> <Link to={`/register?verify=${String((error as ApiError).body.userId)}`}>{ru.auth.confirm}</Link></>
              )}
            </span>
          </Note>
        )}
        <Button type="submit" loading={busy}>{ru.auth.submit}</Button>
        <div className="row row--between">
          <Link to="/forgot-password">{ru.auth.forgot}</Link>
          <span className="muted">{ru.auth.noAccount} <Link to="/register">{ru.nav.register}</Link></span>
        </div>
      </form>
    </AuthFrame>
  );
}
