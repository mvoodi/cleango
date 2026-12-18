import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '@/api/catalog';
import type { ServiceType } from '@/api/types';
import { canOrder } from '@/auth/access';
import { useAuth } from '@/auth/AuthProvider';
import { Button } from '@/ui/Button';
import { Checkbox, SelectField, TextField } from '@/ui/Field';
import { formatMoney, formatDuration } from '@/lib/format';
import { ru } from '@/i18n/ru';

/** The price is always calculated by the server, the same way as for a real order. */
export function QuoteCalculator({ services, initialServiceId }: { services: ServiceType[]; initialServiceId?: number }) {
  const navigate = useNavigate();
  const { signedIn, profile } = useAuth();
  const mayOrder = !profile || canOrder(profile.roles);
  const [serviceId, setServiceId] = useState(initialServiceId ?? services[0].id);
  const [area, setArea] = useState(50);
  const [optionIds, setOptionIds] = useState<number[]>([]);
  const service = services.find((item) => item.id === serviceId) ?? services[0];
  const validArea = area >= 1 && area <= 1000;

  const quote = useQuery({
    queryKey: ['quote', serviceId, area, optionIds],
    queryFn: () => catalogApi.quote(serviceId, area, optionIds),
    enabled: validArea,
    placeholderData: (previous) => previous,
  });

  function toggle(id: number, on: boolean) {
    setOptionIds((current) => (on ? [...current, id] : current.filter((item) => item !== id)));
  }

  function order() {
    const params = new URLSearchParams({ service: String(serviceId), area: String(area), options: optionIds.join(',') });
    navigate(signedIn ? `/app/orders/new?${params}` : '/register');
  }

  return (
    <div className="calc">
      <SelectField
        label="Уборка"
        value={String(serviceId)}
        onChange={(event) => { setServiceId(Number(event.target.value)); setOptionIds([]); }}
        options={services.map((item) => ({ value: String(item.id), label: item.name }))}
      />
      <TextField
        label={`${ru.order.area}, ${ru.common.sqm}`}
        type="number"
        min={1}
        max={1000}
        value={area}
        onChange={(event) => setArea(Number(event.target.value))}
        hint={`Входит ${service.includedArea} ${ru.common.sqm}, дальше ${formatMoney(service.pricePerSquareMeter)} за м²`}
      />
      {service.options.length > 0 && (
        <div className="calc__options">
          {service.options.map((option) => (
            <Checkbox
              key={option.id}
              label={option.name}
              description={`+${formatMoney(option.price)}`}
              checked={optionIds.includes(option.id)}
              onChange={(on) => toggle(option.id, on)}
            />
          ))}
        </div>
      )}
      <div className="calc__total">
        <div>
          <span className="muted">{ru.order.summary}</span>
          <strong className="mono">{quote.data ? formatMoney(quote.data.total) : '—'}</strong>
          {quote.data && <span className="muted">{formatDuration(quote.data.durationMinutes)}</span>}
        </div>
        {mayOrder && <Button variant="accent" onClick={order} disabled={!validArea}>{ru.nav.newOrder}</Button>}
      </div>
    </div>
  );
}
