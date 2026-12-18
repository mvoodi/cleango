import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ShieldCheck } from 'lucide-react';
import { orNull } from '@/api/http';
import { cleanerApi, type CleanerApplicationForm } from '@/api/people';
import type { CleanerProfile } from '@/api/types';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { Checkbox, SelectField, TextAreaField, TextField } from '@/ui/Field';
import { FileUpload } from '@/ui/Files';
import { Card, Loader, Note, PageHeader, ProgressSteps } from '@/ui/Layout';
import { VerificationPill } from '@/ui/Status';
import { ru } from '@/i18n/ru';
import { errorText, fieldErrors, useServices } from '../shared/hooks';

const EMPTY: CleanerApplicationForm = {
  birthDate: '', photoFileId: '', district: ru.districts[0], serviceTypeIds: [], experienceYears: 0,
  schedule: '', about: '', personalIdNumber: '', idCardFrontFileId: '', idCardBackFileId: '', selfieFileId: '',
};

/** The PIN of a Kyrgyz ID card holds the birth date as DDMMYYYY in digits 2–9. */
function pinMatches(pin: string, birthDate: string): boolean {
  if (!/^[12]\d{13}$/.test(pin) || !birthDate) return false;
  const [year, month, day] = birthDate.split('-');
  return pin.slice(1, 9) === `${day}${month}${year}`;
}

export function BecomeCleanerPage() {
  const profile = useQuery({ queryKey: ['cleaner', 'profile'], queryFn: () => orNull(cleanerApi.profile()) });
  const [editing, setEditing] = useState(false);

  if (profile.isLoading) return <Loader />;
  const existing = profile.data;
  if (existing && !editing && existing.verificationStatus !== 'NOT_SUBMITTED') {
    return <ApplicationStatus profile={existing} onEdit={() => setEditing(true)} />;
  }
  return <Wizard />;
}

function ApplicationStatus({ profile, onEdit }: { profile: CleanerProfile; onEdit: () => void }) {
  const navigate = useNavigate();
  const text = profile.companyId ? ru.cleaner.companyText : {
    PENDING: ru.cleaner.pendingText, REJECTED: ru.cleaner.rejectedText, APPROVED: ru.cleaner.approvedText, NOT_SUBMITTED: '',
  }[profile.verificationStatus];
  return (
    <>
      <PageHeader title={ru.cleaner.statusTitle} actions={<VerificationPill status={profile.verificationStatus} />} />
      <Card>
        <div className="stack">
          <p>{text}</p>
          {profile.rejectReason && <Note tone="error">{profile.rejectReason}</Note>}
          <div className="row">
            {profile.verificationStatus === 'REJECTED' && <Button variant="accent" onClick={onEdit}>{ru.cleaner.submit}</Button>}
            {profile.verificationStatus === 'APPROVED' && <Button onClick={() => navigate('/app/work')}>{ru.nav.work}</Button>}
          </div>
        </div>
      </Card>
    </>
  );
}

function Wizard() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { reloadProfile } = useAuth();
  const services = useServices();
  const [step, setStep] = useState(0);
  const [form, setForm] = useState<CleanerApplicationForm>(EMPTY);
  const submit = useMutation({
    mutationFn: () => cleanerApi.apply({ ...form, about: form.about.trim() }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['cleaner'] });
      reloadProfile();
      navigate('/app/become-cleaner', { replace: true });
    },
  });
  const errors = fieldErrors(submit.error);
  const set = <K extends keyof CleanerApplicationForm>(key: K, value: CleanerApplicationForm[K]) => setForm({ ...form, [key]: value });

  const aboutDone = !!form.birthDate && !!form.photoFileId && form.serviceTypeIds.length > 0 && form.schedule.trim().length > 0;
  const pinOk = useMemo(() => pinMatches(form.personalIdNumber, form.birthDate), [form.personalIdNumber, form.birthDate]);
  const passportDone = pinOk && !!form.idCardFrontFileId && !!form.idCardBackFileId && !!form.selfieFileId;

  return (
    <>
      <PageHeader title={ru.cleaner.wizardTitle} lead={ru.cleaner.wizardLead} />
      <div className="wizard">
        <ProgressSteps steps={[ru.cleaner.stepAbout, ru.cleaner.stepPassport]} current={step} />
        {step === 0 && (
          <Card>
            <div className="form">
              <div className="form-grid">
                <TextField label={ru.cleaner.birthDate} type="date" required value={form.birthDate}
                  onChange={(event) => set('birthDate', event.target.value)} error={errors.birthDate} />
                <SelectField label={ru.cleaner.district} value={form.district} onChange={(event) => set('district', event.target.value)}
                  options={ru.districts.map((district) => ({ value: district, label: district }))} />
                <TextField label={ru.cleaner.experience} type="number" min={0} max={50} value={form.experienceYears}
                  onChange={(event) => set('experienceYears', Number(event.target.value))} />
              </div>
              <FileUpload label={ru.cleaner.photo} hint={ru.cleaner.photoHint} category="AVATAR" value={form.photoFileId}
                onChange={(id) => set('photoFileId', id)} />
              <div className="stack">
                <span className="field__label">{ru.cleaner.services}</span>
                <div className="calc__options">
                  {services.data?.map((service) => (
                    <Checkbox key={service.id} label={service.name} checked={form.serviceTypeIds.includes(service.id)}
                      onChange={(on) => set('serviceTypeIds', on
                        ? [...form.serviceTypeIds, service.id]
                        : form.serviceTypeIds.filter((id) => id !== service.id))} />
                  ))}
                </div>
              </div>
              <TextField label={ru.cleaner.schedule} placeholder={ru.cleaner.schedulePlaceholder} required value={form.schedule}
                onChange={(event) => set('schedule', event.target.value)} />
              <TextAreaField label={ru.cleaner.about} maxLength={1000} value={form.about} onChange={(event) => set('about', event.target.value)} />
              <div className="form-actions form-actions--end">
                <Button onClick={() => setStep(1)} disabled={!aboutDone}>{ru.common.next}</Button>
              </div>
            </div>
          </Card>
        )}
        {step === 1 && (
          <Card>
            <div className="form">
              <Note><span className="row"><ShieldCheck size={18} aria-hidden /> {ru.cleaner.privacy}</span></Note>
              <TextField label={ru.cleaner.pin} hint={ru.cleaner.pinHint} inputMode="numeric" maxLength={14} required
                value={form.personalIdNumber}
                onChange={(event) => set('personalIdNumber', event.target.value.replace(/\D/g, ''))}
                error={form.personalIdNumber.length === 14 && !pinOk ? ru.cleaner.pinMismatch : errors.personalIdNumber} />
              <div className="upload-grid">
                <FileUpload label={ru.cleaner.idFront} category="IDENTITY_DOCUMENT" value={form.idCardFrontFileId} onChange={(id) => set('idCardFrontFileId', id)} />
                <FileUpload label={ru.cleaner.idBack} category="IDENTITY_DOCUMENT" value={form.idCardBackFileId} onChange={(id) => set('idCardBackFileId', id)} />
                <FileUpload label={ru.cleaner.selfie} category="IDENTITY_DOCUMENT" value={form.selfieFileId} onChange={(id) => set('selfieFileId', id)} />
              </div>
              {submit.error ? <Note tone="error">{errorText(submit.error)}</Note> : null}
              <div className="form-actions form-actions--end">
                <Button variant="secondary" onClick={() => setStep(0)}>{ru.common.back}</Button>
                <Button variant="accent" loading={submit.isPending} disabled={!passportDone} onClick={() => submit.mutate()}>{ru.cleaner.submit}</Button>
              </div>
            </div>
          </Card>
        )}
      </div>
    </>
  );
}
