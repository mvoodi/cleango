import { useEffect, useState, type FormEvent } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle2, Send } from 'lucide-react';
import { authApi } from '@/api/auth';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { Checkbox, TextField } from '@/ui/Field';
import { Note } from '@/ui/Layout';
import { useToast } from '@/ui/Toast';
import { fill, ru } from '@/i18n/ru';
import { errorText, fieldErrors } from '../shared/hooks';
import { AuthFrame } from './AuthFrame';

interface Pending {
  userId: number;
  phone?: string;
  email?: string;
}

/** Step 1: the form. Step 2: the phone, in Telegram or by SMS code, and the code from the letter. */
export function RegisterPage() {
  const [params] = useSearchParams();
  const resumeId = params.get('verify');
  const [pending, setPending] = useState<Pending | null>(resumeId ? { userId: Number(resumeId) } : null);
  return pending ? <VerifyStep pending={pending} /> : <FormStep onRegistered={setPending} />;
}

function FormStep({ onRegistered }: { onRegistered: (pending: Pending) => void }) {
  const [form, setForm] = useState({ fullName: '', phone: '', email: '', password: '', personalDataConsent: false });
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);
  const errors = fieldErrors(error);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      const result = await authApi.register(form);
      onRegistered({ userId: result.userId, phone: result.phone, email: result.email });
    } catch (problem) {
      setError(problem);
    } finally {
      setBusy(false);
    }
  }

  const set = (key: keyof typeof form) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: event.target.value });

  return (
    <AuthFrame title={ru.auth.registerTitle} lead={ru.auth.registerLead}>
      <form className="form" onSubmit={submit}>
        <TextField label={ru.auth.fullName} required autoComplete="name" value={form.fullName} onChange={set('fullName')} error={errors.fullName} />
        <TextField label={ru.auth.phone} required type="tel" autoComplete="tel" placeholder={ru.auth.phonePlaceholder}
          value={form.phone} onChange={set('phone')} error={errors.phone} />
        <TextField label={ru.auth.email} required type="email" autoComplete="email" value={form.email} onChange={set('email')} error={errors.email} />
        <TextField label={ru.auth.password} required type="password" autoComplete="new-password" minLength={8}
          hint="Не меньше 8 символов" value={form.password} onChange={set('password')} error={errors.password} />
        <Checkbox label={ru.auth.consent} checked={form.personalDataConsent}
          onChange={(checked) => setForm({ ...form, personalDataConsent: checked })} />
        {error && !Object.keys(errors).length ? <Note tone="error">{errorText(error)}</Note> : null}
        <Button type="submit" variant="accent" loading={busy} disabled={!form.personalDataConsent}>{ru.auth.createAccount}</Button>
        <p className="muted">{ru.auth.haveAccount} <Link to="/login">{ru.nav.login}</Link></p>
      </form>
    </AuthFrame>
  );
}

/** How often the page asks whether the phone was confirmed in the bot. */
const POLL_MS = 2500;

function VerifyStep({ pending }: { pending: Pending }) {
  const { acceptTokens } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [codes, setCodes] = useState({ phone: '', email: '' });
  const [done, setDone] = useState({ phone: false, email: false });
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);

  const start = useQuery({
    queryKey: ['phone-verification', pending.userId],
    queryFn: () => authApi.startPhoneVerification(pending.userId),
    staleTime: Infinity,
    gcTime: 0,
    retry: false,
  });
  const byTelegram = start.data?.method === 'TELEGRAM';
  const token = start.data?.telegramToken;
  const link = useQuery({
    queryKey: ['telegram-link', token],
    queryFn: () => authApi.telegramStatus(token!),
    enabled: Boolean(token) && !done.phone,
    refetchInterval: (query) => (query.state.data?.phoneVerified || query.state.data?.expired ? false : POLL_MS),
  });

  const phoneDone = done.phone || Boolean(start.data?.phoneVerified || link.data?.phoneVerified);
  const emailDone = done.email || Boolean(start.data?.emailVerified);

  // Only a request with a correct code signs in. If both contacts are confirmed without one,
  // for example after the page was reloaded, the user enters with the password.
  useEffect(() => {
    if (phoneDone && emailDone && !busy) {
      toast(ru.auth.verifiedSignIn);
      navigate('/login', { replace: true });
    }
  }, [phoneDone, emailDone, busy, navigate, toast]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      const result = await authApi.verify({
        userId: pending.userId,
        phoneCode: !byTelegram && !phoneDone && codes.phone ? codes.phone : undefined,
        emailCode: !emailDone && codes.email ? codes.email : undefined,
      });
      if (result.tokens) {
        acceptTokens(result.tokens);
        navigate('/app', { replace: true });
        return;
      }
      setDone({ phone: result.phoneVerified, email: result.emailVerified });
    } catch (problem) {
      setError(problem);
    } finally {
      setBusy(false);
    }
  }

  async function resend(channel: 'PHONE' | 'EMAIL') {
    try {
      await authApi.resendCode(pending.userId, channel);
      toast(ru.auth.resent);
    } catch (problem) {
      toast(errorText(problem) ?? '', 'error');
    }
  }

  const lead = pending.phone
    ? fill(byTelegram ? ru.auth.verifyTelegramLead : ru.auth.verifyLead, { phone: pending.phone, email: pending.email ?? '' })
    : ru.auth.notVerified;

  return (
    <AuthFrame title={ru.auth.verifyTitle} lead={lead}>
      <form className="form" onSubmit={submit}>
        {byTelegram
          ? <TelegramConfirm url={start.data?.telegramUrl} done={phoneDone} expired={Boolean(link.data?.expired)}
              onNewLink={() => start.refetch()} />
          : <CodeInput label={ru.auth.phoneCode} value={codes.phone} done={phoneDone}
              onChange={(phone) => setCodes({ ...codes, phone })} onResend={() => resend('PHONE')} />}
        {start.error ? <Note tone="error">{errorText(start.error)}{' '}
          <button type="button" className="link-button" onClick={() => start.refetch()}>{ru.auth.telegramNewLink}</button></Note> : null}
        <CodeInput label={ru.auth.emailCode} value={codes.email} done={emailDone}
          onChange={(email) => setCodes({ ...codes, email })} onResend={() => resend('EMAIL')} />
        {error ? <Note tone="error">{errorText(error)}</Note> : null}
        <Button type="submit" variant="accent" loading={busy} disabled={byTelegram && !phoneDone}>{ru.auth.confirm}</Button>
        {byTelegram
          ? !phoneDone && <p className="field__hint">{ru.auth.phoneFirst}</p>
          : start.data && <p className="field__hint">{ru.auth.demoHint}</p>}
      </form>
    </AuthFrame>
  );
}

function TelegramConfirm({ url, done, expired, onNewLink }: {
  url?: string; done: boolean; expired: boolean; onNewLink: () => void;
}) {
  if (done) {
    return <Note tone="success"><span className="row"><CheckCircle2 size={18} /> {ru.auth.phone}: {ru.auth.confirmed}</span></Note>;
  }
  if (expired) {
    return (
      <Note>{ru.auth.telegramExpired}{' '}
        <button type="button" className="link-button" onClick={onNewLink}>{ru.auth.telegramNewLink}</button></Note>
    );
  }
  return (
    <div className="telegram-confirm">
      <p className="field__hint">{ru.auth.telegramHint}</p>
      <a className="btn btn--primary btn--medium" href={url} target="_blank" rel="noreferrer"><Send size={18} /> {ru.auth.telegramOpen}</a>
      <p className="field__hint" role="status">{ru.auth.telegramWaiting}</p>
    </div>
  );
}

function CodeInput({ label, value, done, onChange, onResend }: {
  label: string; value: string; done: boolean; onChange: (value: string) => void; onResend: () => void;
}) {
  if (done) {
    return <Note tone="success"><span className="row"><CheckCircle2 size={18} /> {label}: {ru.auth.confirmed}</span></Note>;
  }
  return (
    <div className="code-field">
      <TextField label={label} inputMode="numeric" autoComplete="one-time-code" maxLength={6} pattern="\d{6}"
        className="input input--code" value={value} onChange={(event) => onChange(event.target.value.replace(/\D/g, ''))} />
      <button type="button" className="link-button" onClick={onResend}>{ru.auth.resend}</button>
    </div>
  );
}
