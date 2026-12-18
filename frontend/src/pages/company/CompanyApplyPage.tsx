import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { orNull } from '@/api/http';
import { companyApi, type CompanyApplicationForm } from '@/api/people';
import type { Company, LegalForm } from '@/api/types';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { SelectField, TextField } from '@/ui/Field';
import { FileUpload } from '@/ui/Files';
import { Card, Loader, Note, PageHeader } from '@/ui/Layout';
import { VerificationPill } from '@/ui/Status';
import { ru } from '@/i18n/ru';
import { errorText, fieldErrors } from '../shared/hooks';

const EMPTY: CompanyApplicationForm = {
  legalForm: 'LLC', name: '', inn: '', okpo: '', registrationNumber: '', legalAddress: '', directorName: '',
  contactPerson: '', contactPhone: '', serviceArea: '', licenseNumber: '', licenseValidUntil: '', bankName: '',
  bankAccount: '', bankBik: '', registrationCertificateFileId: '', licenseFileId: '',
};

function fromCompany(company: Company): CompanyApplicationForm {
  const { legalForm, name, inn, okpo, registrationNumber, legalAddress, directorName, contactPerson, contactPhone,
    serviceArea, licenseNumber, licenseValidUntil, bankName, bankAccount, bankBik, registrationCertificateFileId, licenseFileId } = company;
  return { legalForm, name, inn, okpo, registrationNumber, legalAddress, directorName, contactPerson, contactPhone,
    serviceArea, licenseNumber, licenseValidUntil: licenseValidUntil ?? '', bankName, bankAccount, bankBik,
    registrationCertificateFileId, licenseFileId };
}

export function CompanyApplyPage() {
  const company = useQuery({ queryKey: ['company', 'own'], queryFn: () => orNull(companyApi.own()) });
  if (company.isLoading) return <Loader />;
  return <CompanyForm key={company.data?.id ?? 'new'} existing={company.data ?? undefined} />;
}

function CompanyForm({ existing }: { existing?: Company }) {
  const queryClient = useQueryClient();
  const { reloadProfile } = useAuth();
  const [form, setForm] = useState<CompanyApplicationForm>(existing ? fromCompany(existing) : EMPTY);
  const editable = !existing || existing.verificationStatus === 'REJECTED';
  const submit = useMutation({
    mutationFn: () => companyApi.apply({ ...form, licenseValidUntil: form.licenseValidUntil || undefined }),
    onSuccess: (saved) => {
      queryClient.setQueryData(['company', 'own'], saved);
      reloadProfile();
    },
  });
  const errors = fieldErrors(submit.error);
  const text = (key: keyof CompanyApplicationForm, label: string, extra: Partial<React.InputHTMLAttributes<HTMLInputElement>> = {}) => (
    <TextField label={label} value={String(form[key] ?? '')} disabled={!editable} error={errors[key]} required={key !== 'licenseValidUntil'}
      onChange={(event) => setForm({ ...form, [key]: event.target.value })} {...extra} />
  );

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    submit.mutate();
  }

  const statusText = existing && ({
    PENDING: ru.company.pendingText, REJECTED: ru.company.rejectedText, APPROVED: '', NOT_SUBMITTED: '',
  }[existing.verificationStatus]);

  return (
    <>
      <PageHeader title={ru.company.applyTitle} lead={ru.company.applyLead}
        actions={existing && <VerificationPill status={existing.verificationStatus} />} />
      {statusText && <Note tone={existing?.verificationStatus === 'REJECTED' ? 'error' : 'info'}>{statusText} {existing?.rejectReason}</Note>}
      {existing?.blocked && <Note tone="error">{ru.company.blockedText} {existing.blockReason}</Note>}
      <form className="stack-lg" onSubmit={onSubmit} style={{ marginTop: 24 }}>
        <Card>
          <div className="card__title"><h2>{ru.company.sectionLegal}</h2></div>
          <div className="form-grid">
            <SelectField label={ru.company.legalForm} value={form.legalForm} disabled={!editable}
              onChange={(event) => setForm({ ...form, legalForm: event.target.value as LegalForm })}
              options={(['LLC', 'SOLE_PROPRIETOR'] as LegalForm[]).map((value) => ({ value, label: ru.company.legalForms[value] }))} />
            {text('name', ru.company.name)}
            {text('inn', ru.company.inn, { inputMode: 'numeric', maxLength: 14, pattern: '\\d{14}' })}
            {text('okpo', ru.company.okpo, { inputMode: 'numeric', maxLength: 8, pattern: '\\d{8}' })}
            {text('registrationNumber', ru.company.registrationNumber)}
            {text('legalAddress', ru.company.legalAddress)}
          </div>
        </Card>
        <Card>
          <div className="card__title"><h2>{ru.company.sectionContacts}</h2></div>
          <div className="form-grid">
            {text('directorName', ru.company.director)}
            {text('contactPerson', ru.company.contactPerson)}
            {text('contactPhone', ru.company.contactPhone, { type: 'tel' })}
            {text('serviceArea', ru.company.serviceArea)}
          </div>
        </Card>
        <Card>
          <div className="card__title"><h2>{ru.company.sectionLicense}</h2></div>
          <div className="form-grid">
            {text('licenseNumber', ru.company.licenseNumber)}
            {text('licenseValidUntil', ru.company.licenseValidUntil, { type: 'date' })}
          </div>
          {editable && (
            <div className="upload-grid" style={{ marginTop: 16 }}>
              <FileUpload label={ru.company.certificate} category="COMPANY_DOCUMENT" accept="image/jpeg,image/png,image/webp,application/pdf"
                value={form.registrationCertificateFileId} onChange={(id) => setForm({ ...form, registrationCertificateFileId: id })} />
              <FileUpload label={ru.company.license} category="COMPANY_DOCUMENT" accept="image/jpeg,image/png,image/webp,application/pdf"
                value={form.licenseFileId} onChange={(id) => setForm({ ...form, licenseFileId: id })} />
            </div>
          )}
        </Card>
        <Card>
          <div className="card__title"><h2>{ru.company.sectionBank}</h2></div>
          <div className="form-grid">
            {text('bankName', ru.company.bankName)}
            {text('bankAccount', ru.company.bankAccount, { inputMode: 'numeric', maxLength: 16, pattern: '\\d{16}' })}
            {text('bankBik', ru.company.bankBik, { inputMode: 'numeric', maxLength: 6, pattern: '\\d{6}' })}
          </div>
        </Card>
        {submit.error && !Object.keys(errors).length ? <Note tone="error">{errorText(submit.error)}</Note> : null}
        {editable && (
          <div className="form-actions form-actions--end">
            <Button type="submit" variant="accent" loading={submit.isPending}
              disabled={!form.registrationCertificateFileId || !form.licenseFileId}>{ru.company.submit}</Button>
          </div>
        )}
      </form>
    </>
  );
}
