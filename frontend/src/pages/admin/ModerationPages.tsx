import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, XCircle } from 'lucide-react';
import { adminApi } from '@/api/admin';
import type { VerificationStatus } from '@/api/types';
import { Button } from '@/ui/Button';
import { TextAreaField } from '@/ui/Field';
import { FileImage, FileLink } from '@/ui/Files';
import { Card, EmptyState, ErrorNote, KeyValue, Loader, Modal, Note, PageHeader, Segmented } from '@/ui/Layout';
import { Tag, VerificationPill } from '@/ui/Status';
import { ageOf, formatDate, formatDateTime } from '@/lib/format';
import { fill, ru } from '@/i18n/ru';
import { errorText, serviceName, useServices } from '../shared/hooks';

type Kind = 'CLEANERS' | 'COMPANIES';

interface Row {
  key: number;
  title: string;
  sub: string;
  at: string;
  status: VerificationStatus;
  to: string;
}

export function ModerationPage() {
  const navigate = useNavigate();
  const [kind, setKind] = useState<Kind>('CLEANERS');
  const [status, setStatus] = useState<VerificationStatus>('PENDING');
  const cleaners = useQuery({
    queryKey: ['admin', 'cleaners', status],
    queryFn: () => adminApi.cleanerApplications(status),
    enabled: kind === 'CLEANERS',
  });
  const companies = useQuery({
    queryKey: ['admin', 'companies', status],
    queryFn: () => adminApi.companyApplications(status),
    enabled: kind === 'COMPANIES',
  });
  const loading = kind === 'CLEANERS' ? cleaners.isLoading : companies.isLoading;
  const rows: Row[] = kind === 'CLEANERS'
    ? (cleaners.data?.items ?? []).map((item) => ({
      key: item.userId,
      title: item.fullName,
      sub: `${item.phone} · ${item.district}`,
      at: item.submittedAt,
      status: item.verificationStatus,
      to: `/app/admin/moderation/cleaners/${item.userId}`,
    }))
    : (companies.data?.items ?? []).map((item) => ({
      key: item.id,
      title: item.name,
      sub: `${ru.company.legalForms[item.legalForm]} · ИНН ${item.inn}`,
      at: item.submittedAt,
      status: item.verificationStatus,
      to: `/app/admin/moderation/companies/${item.id}`,
    }));

  return (
    <>
      <PageHeader title={ru.admin.moderationTitle} />
      <div className="toolbar">
        <Segmented<Kind>
          label="Тип"
          value={kind}
          onChange={setKind}
          options={[
            { value: 'CLEANERS', label: ru.admin.cleanerApps },
            { value: 'COMPANIES', label: ru.admin.companyApps },
          ]}
        />
        <Segmented<VerificationStatus>
          label={ru.order.status}
          value={status}
          onChange={setStatus}
          options={[
            { value: 'PENDING', label: ru.verification.PENDING },
            { value: 'APPROVED', label: ru.verification.APPROVED },
            { value: 'REJECTED', label: ru.verification.REJECTED },
          ]}
        />
      </div>
      <Card>
        {loading && <Loader />}
        {!loading && rows.length === 0 && <EmptyState text="Заявок нет." />}
        {rows.length > 0 && (
          <table className="table">
            <thead><tr><th>Заявитель</th><th>Подана</th><th>{ru.order.status}</th></tr></thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row.key} className="is-link" onClick={() => navigate(row.to)}>
                  <td><div className="cell-main">{row.title}</div><div className="cell-sub">{row.sub}</div></td>
                  <td className="muted">{formatDateTime(row.at)}</td>
                  <td><VerificationPill status={row.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>
    </>
  );
}

/** Approve and reject buttons, shown only while the application waits for a decision. */
function Decision({ pending, onApprove, onReject, busy, error }: {
  pending: boolean;
  onApprove: () => void;
  onReject: (reason: string) => void;
  busy: boolean;
  error: unknown;
}) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState('');
  if (!pending) return null;
  return (
    <div className="stack">
      {error ? <Note tone="error">{errorText(error)}</Note> : null}
      <Button variant="accent" icon={<CheckCircle2 size={18} />} loading={busy} onClick={onApprove}>{ru.admin.approve}</Button>
      <Button variant="danger" icon={<XCircle size={18} />} onClick={() => setOpen(true)}>{ru.admin.reject}</Button>
      <Modal
        title={ru.admin.reject}
        open={open}
        onClose={() => setOpen(false)}
        footer={
          <Button variant="danger" disabled={!reason.trim()} onClick={() => { onReject(reason.trim()); setOpen(false); }}>
            {ru.admin.reject}
          </Button>
        }
      >
        <TextAreaField label={ru.admin.rejectReason} value={reason} onChange={(event) => setReason(event.target.value)} />
      </Modal>
    </div>
  );
}

export function CleanerReviewPage() {
  const userId = Number(useParams().id);
  const queryClient = useQueryClient();
  const services = useServices();
  const app = useQuery({ queryKey: ['admin', 'cleaner', userId], queryFn: () => adminApi.cleanerApplication(userId) });
  const onDone = () => queryClient.invalidateQueries({ queryKey: ['admin'] });
  const approve = useMutation({ mutationFn: () => adminApi.approveCleaner(userId), onSuccess: onDone });
  const reject = useMutation({ mutationFn: (reason: string) => adminApi.rejectCleaner(userId, reason), onSuccess: onDone });

  if (app.isLoading) return <Loader />;
  if (!app.data) return <ErrorNote error={app.error} />;
  const data = app.data;

  return (
    <>
      <PageHeader eyebrow={ru.admin.cleanerApps} title={data.fullName} actions={<VerificationPill status={data.verificationStatus} />} />
      <div className="grid-2 grid-2--wide">
        <div className="stack">
          <Card>
            <div className="review-head">
              <FileImage fileId={data.photoFileId} alt={data.fullName} className="review-head__photo" />
              <KeyValue items={[
                [ru.auth.phone, data.phone],
                [ru.auth.email, data.email],
                [ru.cleaner.birthDate, `${formatDate(data.birthDate)} (${fill(ru.admin.age, { years: ageOf(data.birthDate) })})`],
                [ru.cleaner.district, data.district],
                [ru.cleaner.experience, data.experienceYears],
                [ru.cleaner.schedule, data.schedule],
                [ru.cleaner.services, (
                  <div className="row">
                    {data.serviceTypeIds.map((id) => <Tag key={id}>{serviceName(services.data, id)}</Tag>)}
                  </div>
                )],
                ...(data.about ? [[ru.cleaner.about, data.about] as [string, string]] : []),
              ]} />
            </div>
          </Card>
          <Card>
            <div className="card__title"><h2>{ru.cleaner.stepPassport}</h2></div>
            <div className="row" style={{ marginBottom: 16 }}>
              <span className="mono">{data.personalIdNumber}</span>
              <Tag tone={data.personalIdMatchesBirthDate ? 'done' : 'cancel'}>
                {data.personalIdMatchesBirthDate ? ru.admin.pinCheck : ru.admin.pinBad}
              </Tag>
            </div>
            <div className="doc-grid">
              <figure><FileImage fileId={data.idCardFrontFileId} alt={ru.cleaner.idFront} zoomable /><figcaption>{ru.cleaner.idFront}</figcaption></figure>
              <figure><FileImage fileId={data.idCardBackFileId} alt={ru.cleaner.idBack} zoomable /><figcaption>{ru.cleaner.idBack}</figcaption></figure>
              <figure><FileImage fileId={data.selfieFileId} alt={ru.cleaner.selfie} zoomable /><figcaption>{ru.cleaner.selfie}</figcaption></figure>
            </div>
          </Card>
        </div>
        <div className="stack sticky">
          {data.rejectReason && <Note tone="error">{data.rejectReason}</Note>}
          <Decision
            pending={data.verificationStatus === 'PENDING'}
            busy={approve.isPending || reject.isPending}
            error={approve.error ?? reject.error}
            onApprove={() => approve.mutate()}
            onReject={(reason) => reject.mutate(reason)}
          />
        </div>
      </div>
    </>
  );
}

export function CompanyReviewPage() {
  const id = Number(useParams().id);
  const queryClient = useQueryClient();
  const company = useQuery({ queryKey: ['admin', 'company', id], queryFn: () => adminApi.companyApplication(id) });
  const onDone = () => queryClient.invalidateQueries({ queryKey: ['admin'] });
  const approve = useMutation({ mutationFn: () => adminApi.approveCompany(id), onSuccess: onDone });
  const reject = useMutation({ mutationFn: (reason: string) => adminApi.rejectCompany(id, reason), onSuccess: onDone });
  const block = useMutation({ mutationFn: (reason: string) => adminApi.blockCompany(id, reason), onSuccess: onDone });
  const unblock = useMutation({ mutationFn: () => adminApi.unblockCompany(id), onSuccess: onDone });
  const [blockOpen, setBlockOpen] = useState(false);
  const [reason, setReason] = useState('');

  if (company.isLoading) return <Loader />;
  if (!company.data) return <ErrorNote error={company.error} />;
  const data = company.data;

  return (
    <>
      <PageHeader eyebrow={ru.admin.companyApps} title={data.name} actions={<VerificationPill status={data.verificationStatus} />} />
      <div className="grid-2 grid-2--wide">
        <div className="stack">
          <Card>
            <div className="card__title"><h2>{ru.company.sectionLegal}</h2></div>
            <KeyValue items={[
              [ru.company.legalForm, ru.company.legalForms[data.legalForm]],
              [ru.company.inn, <span className="mono">{data.inn}</span>],
              [ru.company.okpo, <span className="mono">{data.okpo}</span>],
              [ru.company.registrationNumber, data.registrationNumber],
              [ru.company.legalAddress, data.legalAddress],
              [ru.company.director, data.directorName],
              ['Владелец аккаунта', `${data.ownerName}, ${data.ownerPhone}`],
              [ru.company.contactPerson, `${data.contactPerson}, ${data.contactPhone}`],
              [ru.company.serviceArea, data.serviceArea],
            ]} />
          </Card>
          <Card>
            <div className="card__title"><h2>{ru.company.sectionLicense}</h2></div>
            <KeyValue items={[
              [ru.company.licenseNumber, data.licenseNumber],
              [ru.company.licenseValidUntil, data.licenseValidUntil ? formatDate(data.licenseValidUntil) : 'бессрочно'],
              [ru.admin.documents, (
                <div className="stack" style={{ gap: 4 }}>
                  <FileLink fileId={data.registrationCertificateFileId} label={ru.company.certificate} />
                  <FileLink fileId={data.licenseFileId} label={ru.company.license} />
                </div>
              )],
            ]} />
          </Card>
          <Card>
            <div className="card__title"><h2>{ru.company.sectionBank}</h2></div>
            <KeyValue items={[
              [ru.company.bankName, data.bankName],
              [ru.company.bankAccount, <span className="mono">{data.bankAccount}</span>],
              [ru.company.bankBik, <span className="mono">{data.bankBik}</span>],
            ]} />
          </Card>
        </div>
        <div className="stack sticky">
          {data.rejectReason && <Note tone="error">{data.rejectReason}</Note>}
          {data.blocked && <Note tone="error">{ru.company.blockedText} {data.blockReason}</Note>}
          <Decision
            pending={data.verificationStatus === 'PENDING'}
            busy={approve.isPending || reject.isPending}
            error={approve.error ?? reject.error}
            onApprove={() => approve.mutate()}
            onReject={(text) => reject.mutate(text)}
          />
          {data.verificationStatus === 'APPROVED' && (data.blocked
            ? <Button variant="secondary" loading={unblock.isPending} onClick={() => unblock.mutate()}>{ru.admin.unblockCompany}</Button>
            : <Button variant="danger" onClick={() => setBlockOpen(true)}>{ru.admin.blockCompany}</Button>)}
        </div>
      </div>
      <Modal
        title={ru.admin.blockCompany}
        open={blockOpen}
        onClose={() => setBlockOpen(false)}
        footer={
          <Button variant="danger" disabled={!reason.trim()} loading={block.isPending}
            onClick={() => block.mutate(reason.trim(), { onSuccess: () => setBlockOpen(false) })}>
            {ru.admin.block}
          </Button>
        }
      >
        <TextAreaField label={ru.admin.blockReason} value={reason} onChange={(event) => setReason(event.target.value)} />
      </Modal>
    </>
  );
}
