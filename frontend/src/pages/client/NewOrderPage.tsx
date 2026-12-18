import { useMemo, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery } from '@tanstack/react-query';
import { profileApi } from '@/api/account';
import { catalogApi } from '@/api/catalog';
import { ordersApi } from '@/api/orders';
import { cleanerApi, companyApi } from '@/api/people';
import type { PerformerChoice } from '@/api/types';
import { Button } from '@/ui/Button';
import { Checkbox, SelectField, TextAreaField, TextField } from '@/ui/Field';
import { Card, ErrorNote, Loader, Note, PageHeader, ProgressSteps } from '@/ui/Layout';
import { Rating } from '@/ui/Stars';
import { useToast } from '@/ui/Toast';
import { bishkekInstant, bishkekToday, formatDuration, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText, fieldErrors, useServices } from '../shared/hooks';
import { PriceBreakdown } from '../shared/OrderBits';

const TIMES = Array.from({ length: 25 }, (_, index) => {
  const minutes = 8 * 60 + index * 30;
  return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${minutes % 60 === 0 ? '00' : '30'}`;
});

/** Four steps: service, details, address and time, performer. The price follows every change. */
export function NewOrderPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const toast = useToast();
  const services = useServices();
  const addresses = useQuery({ queryKey: ['addresses'], queryFn: profileApi.addresses });
  const presetCleaner = params.get('cleaner');
  const presetCompany = params.get('company');

  const [step, setStep] = useState(0);
  const [serviceId, setServiceId] = useState<number | undefined>(params.get('service') ? Number(params.get('service')) : undefined);
  const [area, setArea] = useState(Number(params.get('area') ?? 50));
  const [optionIds, setOptionIds] = useState<number[]>(
    (params.get('options') ?? '').split(',').filter(Boolean).map(Number),
  );
  const [address, setAddress] = useState({ district: ru.districts[3], street: '', apartment: '' });
  const [date, setDate] = useState(bishkekToday(1));
  const [time, setTime] = useState('10:00');
  const [comment, setComment] = useState('');
  const [choice, setChoice] = useState<PerformerChoice>(presetCleaner ? 'CLEANER' : presetCompany ? 'COMPANY' : 'ANY');
  const [cleanerId, setCleanerId] = useState<number | undefined>(presetCleaner ? Number(presetCleaner) : undefined);
  const [companyId, setCompanyId] = useState<number | undefined>(presetCompany ? Number(presetCompany) : undefined);

  const chosenService = services.data?.find((service) => service.id === (serviceId ?? services.data?.[0]?.id));
  const effectiveServiceId = chosenService?.id;
  const quote = useQuery({
    queryKey: ['quote', effectiveServiceId, area, optionIds],
    queryFn: () => catalogApi.quote(effectiveServiceId!, area, optionIds),
    enabled: !!effectiveServiceId && area >= 1 && area <= 1000,
    placeholderData: (previous) => previous,
  });
  const cleaners = useQuery({ queryKey: ['cleaners', 'public'], queryFn: () => cleanerApi.publicList(), enabled: choice === 'CLEANER' });
  const companies = useQuery({ queryKey: ['companies', 'public'], queryFn: companyApi.publicList, enabled: choice === 'COMPANY' });

  const create = useMutation({
    mutationFn: () => ordersApi.create({
      serviceTypeId: effectiveServiceId!,
      optionIds,
      areaSquareMeters: area,
      district: address.district,
      street: address.street.trim(),
      apartment: address.apartment.trim() || undefined,
      scheduledAt: bishkekInstant(date, time),
      comment: comment.trim() || undefined,
      performerChoice: choice,
      cleanerId: choice === 'CLEANER' ? cleanerId : undefined,
      companyId: choice === 'COMPANY' ? companyId : undefined,
    }),
    onSuccess: (order) => {
      toast(ru.order.created);
      navigate(`/app/orders/${order.id}`);
    },
  });
  const errors = fieldErrors(create.error);

  const canContinue = useMemo(() => [
    !!effectiveServiceId,
    area >= 1 && area <= 1000,
    address.street.trim().length > 0 && !!date && !!time,
    choice === 'ANY' || (choice === 'CLEANER' && !!cleanerId) || (choice === 'COMPANY' && !!companyId),
  ], [effectiveServiceId, area, address.street, date, time, choice, cleanerId, companyId]);

  if (services.isLoading) return <Loader />;
  if (services.error || !services.data) return <ErrorNote error={services.error} />;

  return (
    <>
      <PageHeader title={ru.order.newTitle} />
      <div className="grid-2">
        <div className="stack-lg">
          <ProgressSteps steps={ru.order.steps} current={step} />

          {step === 0 && (
            <div className="choice-grid">
              {services.data.map((service) => (
                <button key={service.id} type="button"
                  className={`choice ${service.id === effectiveServiceId ? 'is-selected' : ''}`}
                  onClick={() => { setServiceId(service.id); setOptionIds([]); }}>
                  <strong>{service.name}</strong>
                  <span className="muted">{service.description}</span>
                  <span className="mono">от {formatMoney(service.basePrice)} · {formatDuration(service.durationMinutes)}</span>
                </button>
              ))}
            </div>
          )}

          {step === 1 && chosenService && (
            <Card>
              <div className="form">
                <TextField label={`${ru.order.area}, ${ru.common.sqm}`} type="number" min={1} max={1000} value={area}
                  onChange={(event) => setArea(Number(event.target.value))}
                  hint={`Входит ${chosenService.includedArea} ${ru.common.sqm}, дальше ${formatMoney(chosenService.pricePerSquareMeter)} за м²`} />
                {chosenService.options.length > 0 && (
                  <div className="stack">
                    <span className="field__label">{ru.order.options}</span>
                    <div className="calc__options">
                      {chosenService.options.map((option) => (
                        <Checkbox key={option.id} label={option.name}
                          description={`+${formatMoney(option.price)}, +${formatDuration(option.extraMinutes)}`}
                          checked={optionIds.includes(option.id)}
                          onChange={(on) => setOptionIds((current) => (on ? [...current, option.id] : current.filter((id) => id !== option.id)))} />
                      ))}
                    </div>
                  </div>
                )}
              </div>
            </Card>
          )}

          {step === 2 && (
            <Card>
              <div className="form">
                {addresses.data && addresses.data.length > 0 && (
                  <div className="row">
                    {addresses.data.map((saved) => (
                      <button key={saved.id} type="button" className="chip"
                        onClick={() => setAddress({ district: saved.district, street: saved.street, apartment: saved.apartment ?? '' })}>
                        {saved.label}
                      </button>
                    ))}
                  </div>
                )}
                <div className="form-grid">
                  <SelectField label={ru.order.district} value={address.district}
                    onChange={(event) => setAddress({ ...address, district: event.target.value })}
                    options={ru.districts.map((district) => ({ value: district, label: district }))} />
                  <TextField label={ru.order.street} required value={address.street} error={errors.street}
                    onChange={(event) => setAddress({ ...address, street: event.target.value })} />
                  <TextField label={ru.order.apartment} value={address.apartment}
                    onChange={(event) => setAddress({ ...address, apartment: event.target.value })} />
                </div>
                <div className="form-grid">
                  <TextField label={ru.order.date} type="date" min={bishkekToday()} max={bishkekToday(30)} value={date}
                    onChange={(event) => setDate(event.target.value)} error={errors.scheduledAt} />
                  <SelectField label={ru.order.time} value={time} onChange={(event) => setTime(event.target.value)}
                    options={TIMES.map((slot) => ({ value: slot, label: slot }))} />
                </div>
                <TextAreaField label={ru.order.comment} placeholder={ru.order.commentPlaceholder} maxLength={1000}
                  value={comment} onChange={(event) => setComment(event.target.value)} />
              </div>
            </Card>
          )}

          {step === 3 && (
            <div className="stack">
              {(['ANY', 'CLEANER', 'COMPANY'] as PerformerChoice[]).map((option) => (
                <label key={option} className={`radio-card ${choice === option ? 'is-selected' : ''}`}>
                  <input type="radio" name="performer" checked={choice === option} onChange={() => setChoice(option)} />
                  <span>{ru.performer[option]}</span>
                </label>
              ))}
              {choice === 'CLEANER' && (
                <div className="pick-list">
                  {cleaners.data?.map((cleaner) => (
                    <button key={cleaner.id} type="button" className={`pick ${cleanerId === cleaner.id ? 'is-selected' : ''}`}
                      onClick={() => setCleanerId(cleaner.id)}>
                      <strong>{cleaner.fullName}</strong>
                      <span className="muted">{cleaner.district}</span>
                      <Rating value={cleaner.rating} count={cleaner.ratingCount} />
                    </button>
                  ))}
                </div>
              )}
              {choice === 'COMPANY' && (
                <div className="pick-list">
                  {companies.data?.map((company) => (
                    <button key={company.id} type="button" className={`pick ${companyId === company.id ? 'is-selected' : ''}`}
                      onClick={() => setCompanyId(company.id)}>
                      <strong>{company.name}</strong>
                      <span className="muted">{company.serviceArea}</span>
                      <Rating value={company.rating} />
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}

          {create.error && !Object.keys(errors).length ? <Note tone="error">{errorText(create.error)}</Note> : null}

          <div className="form-actions">
            {step > 0 && <Button variant="secondary" onClick={() => setStep(step - 1)}>{ru.common.back}</Button>}
            {step < 3 && <Button onClick={() => setStep(step + 1)} disabled={!canContinue[step]}>{ru.common.next}</Button>}
            {step === 3 && (
              <Button variant="accent" loading={create.isPending} disabled={!canContinue.every(Boolean)} onClick={() => create.mutate()}>
                {ru.order.submit}
              </Button>
            )}
          </div>
        </div>

        <Card className="sticky">
          <div className="card__title"><h2>{chosenService?.name}</h2></div>
          {quote.data ? (
            <PriceBreakdown base={quote.data.basePrice} extraArea={quote.data.extraAreaPrice}
              options={quote.data.optionsPrice} total={quote.data.total} duration={quote.data.durationMinutes} />
          ) : <Loader />}
        </Card>
      </div>
    </>
  );
}
