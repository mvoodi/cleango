import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { Lock } from 'lucide-react';
import { companyApi, type CompanyContactsForm } from '@/api/people';
import type { Company } from '@/api/types';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { TextField } from '@/ui/Field';
import { FileLink } from '@/ui/Files';
import { Card, ErrorNote, KeyValue, Loader, Note, PageHeader } from '@/ui/Layout';
import { VerificationPill } from '@/ui/Status';
import { useToast } from '@/ui/Toast';
import { formatDate } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText, fieldErrors } from '../shared/hooks';
import { RenameForm } from '../shared/RenameForm';

/** The company's profile: contacts can be edited, the data checked by the administrator cannot. */
export function CompanyProfilePage() {
  const { profile } = useAuth();
  const company = useQuery({ queryKey: ['company', 'own'], queryFn: companyApi.own });

  if (company.isLoading || !profile) return <Loader />;
  if (!company.data) return <ErrorNote error={company.error} onRetry={() => company.refetch()} />;
  const data = company.data;

  return (
    <>
      <PageHeader eyebrow={ru.company.profileTitle} title={data.name} actions={<VerificationPill status={data.verificationStatus} />} />
      {data.blocked && <Note tone="error">{ru.company.blockedText} {data.blockReason}</Note>}
      <div className="grid-2">
        <CheckedData company={data} />
        <div className="stack">
          <Card>
            <div className="card__title"><h2>{ru.company.contactsTitle}</h2></div>
            <ContactsForm company={data} />
          </Card>
          <Card>
            <div className="card__title"><h2>{ru.company.accountTitle}</h2></div>
            <div className="stack">
              <KeyValue items={[[ru.auth.phone, profile.phone], [ru.auth.email, profile.email]]} />
              <RenameForm />
            </div>
          </Card>
        </div>
      </div>
    </>
  );
}

function CheckedData({ company }: { company: Company }) {
  const t = ru.company;
  return (
    <Card>
      <div className="card__title"><h2 className="row"><Lock size={18} aria-hidden /> {t.lockedTitle}</h2></div>
      <div className="stack">
        <p className="muted">{t.lockedHint} <Link to="/app/support">{ru.order.support}</Link></p>
        <h3>{t.sectionLegal}</h3>
        <KeyValue items={[
          [t.legalForm, t.legalForms[company.legalForm]],
          [t.name, company.name],
          [t.innShort, <span className="mono">{company.inn}</span>],
          [t.okpoShort, <span className="mono">{company.okpo}</span>],
          [t.registrationNumber, company.registrationNumber],
          [t.legalAddress, company.legalAddress],
          [t.director, company.directorName],
        ]} />
        <h3>{t.sectionLicense}</h3>
        <KeyValue items={[
          [t.licenseNumber, company.licenseNumber],
          [t.licenseValidUntil, company.licenseValidUntil ? formatDate(company.licenseValidUntil) : t.noExpiry],
          [ru.admin.documents, (
            <div className="stack" style={{ gap: 4 }}>
              <FileLink fileId={company.registrationCertificateFileId} label={t.certificate} />
              <FileLink fileId={company.licenseFileId} label={t.license} />
            </div>
          )],
        ]} />
        <h3>{t.sectionBank}</h3>
        <KeyValue items={[
          [t.bankName, company.bankName],
          [t.accountShort, <span className="mono">{company.bankAccount}</span>],
          [t.bikShort, <span className="mono">{company.bankBik}</span>],
        ]} />
      </div>
    </Card>
  );
}

function ContactsForm({ company }: { company: Company }) {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [form, setForm] = useState<CompanyContactsForm>({
    contactPerson: company.contactPerson,
    contactPhone: company.contactPhone,
    serviceArea: company.serviceArea,
  });
  const save = useMutation({
    mutationFn: () => companyApi.updateContacts(form),
    onSuccess: (updated) => {
      queryClient.setQueryData(['company', 'own'], updated);
      setForm({ contactPerson: updated.contactPerson, contactPhone: updated.contactPhone, serviceArea: updated.serviceArea });
      toast(ru.common.saved);
    },
  });
  const errors = fieldErrors(save.error);
  const set = (key: keyof CompanyContactsForm) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: event.target.value });
  const changed = form.contactPerson !== company.contactPerson || form.contactPhone !== company.contactPhone
    || form.serviceArea !== company.serviceArea;

  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate();
  }

  return (
    <form className="form" onSubmit={submit}>
      <TextField label={ru.company.contactPerson} required maxLength={150} value={form.contactPerson} onChange={set('contactPerson')} error={errors.contactPerson} />
      <TextField label={ru.company.contactPhone} required type="tel" maxLength={20} value={form.contactPhone} onChange={set('contactPhone')} error={errors.contactPhone} />
      <TextField label={ru.company.serviceArea} required maxLength={255} value={form.serviceArea} onChange={set('serviceArea')} error={errors.serviceArea} />
      {save.error && !Object.keys(errors).length ? <Note tone="error">{errorText(save.error)}</Note> : null}
      <div><Button type="submit" loading={save.isPending} disabled={!changed}>{ru.common.save}</Button></div>
    </form>
  );
}
