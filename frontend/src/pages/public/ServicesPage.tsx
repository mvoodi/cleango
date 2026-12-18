import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowRight, Check } from 'lucide-react';
import { catalogApi } from '@/api/catalog';
import { ErrorNote, Loader, PageHeader } from '@/ui/Layout';
import { formatDuration, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { useServices } from '../shared/hooks';
import { QuoteCalculator } from './QuoteCalculator';

export function ServicesPage() {
  const services = useServices();
  return (
    <div className="container">
      <PageHeader eyebrow={ru.landing.eyebrow} title={ru.nav.services} />
      {services.isLoading && <Loader />}
      {services.error && <ErrorNote error={services.error} onRetry={() => services.refetch()} />}
      <div className="grid-cards">
        {services.data?.map((service) => (
          <Link key={service.id} to={`/services/${service.id}`} className="card service-card">
            <h2>{service.name}</h2>
            <p className="muted">{service.description}</p>
            <div className="service-card__foot">
              <span className="mono">от {formatMoney(service.basePrice)}</span>
              <ArrowRight size={18} aria-hidden />
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
}

export function ServicePage() {
  const id = Number(useParams().id);
  const service = useQuery({ queryKey: ['catalog', id], queryFn: () => catalogApi.service(id) });
  const services = useServices();

  if (service.isLoading || services.isLoading) return <div className="container"><Loader /></div>;
  if (service.error || !service.data) return <div className="container"><ErrorNote error={service.error} /></div>;
  const item = service.data;

  return (
    <div className="container">
      <div className="grid-2">
        <div>
          <PageHeader eyebrow={ru.nav.services} title={item.name} lead={item.description} />
          <h2 className="section-title">Что входит</h2>
          <ul className="scope">
            {item.workScope.map((line) => <li key={line}><Check size={18} aria-hidden /> {line}</li>)}
          </ul>
          <p className="muted" style={{ marginTop: 24 }}>
            Базовая цена {formatMoney(item.basePrice)} за {item.includedArea} {ru.common.sqm}, дальше {formatMoney(item.pricePerSquareMeter)} за каждый м². Примерно {formatDuration(item.durationMinutes)}.
          </p>
        </div>
        <div className="card sticky">
          {services.data && <QuoteCalculator services={services.data} initialServiceId={item.id} />}
        </div>
      </div>
    </div>
  );
}
