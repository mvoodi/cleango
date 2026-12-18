import { useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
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

/** Step 1: the form. Step 2: two codes, from SMS and from the letter. */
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

function VerifyStep({ pending }: { pending: Pending }) {
  const { acceptTokens } = useAuth();
  const navigate = useNavigate();
  const toast = useToast();
  const [codes, setCodes] = useState({ phone: '', email: '' });
  const [done, setDone] = useState({ phone: false, email: false });
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      const result = await authApi.verify({
        userId: pending.userId,
        phoneCode: !done.phone && codes.phone ? codes.phone : undefined,
        emailCode: !done.email && codes.email ? codes.email : undefined,
      });
      setDone({ phone: result.phoneVerified, email: result.emailVerified });
      if (result.tokens) {
        acceptTokens(result.tokens);
        navigate('/app', { replace: true });
      }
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
    ? fill(ru.auth.verifyLead, { phone: pending.phone, email: pending.email ?? '' })
    : ru.auth.notVerified;

  return (
    <AuthFrame title={ru.auth.verifyTitle} lead={lead}>
      <form className="form" onSubmit={submit}>
        <CodeInput label={ru.auth.phoneCode} value={codes.phone} done={done.phone}
          onChange={(phone) => setCodes({ ...codes, phone })} onResend={() => resend('PHONE')} />
        <CodeInput label={ru.auth.emailCode} value={codes.email} done={done.email}
          onChange={(email) => setCodes({ ...codes, email })} onResend={() => resend('EMAIL')} />
        {error ? <Note tone="error">{errorText(error)}</Note> : null}
        <Button type="submit" variant="accent" loading={busy}>{ru.auth.confirm}</Button>
        <p className="field__hint">{ru.auth.demoHint}</p>
      </form>
    </AuthFrame>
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
