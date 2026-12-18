import { Link } from 'react-router-dom';
import { ArrowRight, Building2, Sparkles } from 'lucide-react';
import { canBecomeCleaner, canOrder, canRegisterCompany } from '@/auth/access';
import { useAuth } from '@/auth/AuthProvider';
import { ButtonLink } from '@/ui/Button';
import { Glint } from '@/ui/Glint';
import { formatDuration, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { useServices } from '../shared/hooks';
import { QuoteCalculator } from './QuoteCalculator';

export function LandingPage() {
  const services = useServices();
  const { signedIn, profile } = useAuth();
  const allowed = (rule: typeof canOrder) => !profile || rule(profile.roles);
  const t = ru.landing;

  return (
    <>
      <section className="hero">
        <div className="hero__text">
          <p className="eyebrow">{t.eyebrow}</p>
          <h1 className="hero__title">
            {t.title}
            <Glint size={28} className="hero__glint" />
          </h1>
          <p className="hero__lead">{t.lead}</p>
          <div className="row">
            {allowed(canOrder) && <ButtonLink to={signedIn ? '/app/orders/new' : '/register'} variant="accent" icon={<ArrowRight size={18} />}>
              {t.cta}
            </ButtonLink>}
            <ButtonLink to="/services" variant="secondary">{t.secondary}</ButtonLink>
          </div>
          <dl className="hero__facts">
            {t.facts.map((fact) => (
              <div key={fact.label}>
                <dt>{fact.value}</dt>
                <dd>{fact.label}</dd>
              </div>
            ))}
          </dl>
        </div>
        <div className="hero__calc">
          {services.data && services.data.length > 0 && <QuoteCalculator services={services.data} />}
        </div>
      </section>

      <section className="band">
        <div className="container">
          <h2 className="band__title">{t.stepsTitle}</h2>
          <ol className="steps">
            {t.steps.map((step, index) => (
              <li key={step.title}>
                <span className="steps__number">0{index + 1}</span>
                <h3>{step.title}</h3>
                <p>{step.text}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="container">
        <h2 className="band__title">{t.servicesTitle}</h2>
        <div className="service-list">
          {services.data?.map((service) => (
            <Link key={service.id} to={`/services/${service.id}`} className="service-row">
              <div>
                <h3>{service.name}</h3>
                <p className="muted">{service.description}</p>
              </div>
              <div className="service-row__meta">
                <span className="mono">от {formatMoney(service.basePrice)}</span>
                <span className="muted">{formatDuration(service.durationMinutes)}</span>
              </div>
              <ArrowRight size={18} className="service-row__arrow" aria-hidden />
            </Link>
          ))}
        </div>
      </section>

      {allowed(canRegisterCompany) && <section className="container">
        <h2 className="band__title">{t.joinTitle}</h2>
        <div className="join">
          {allowed(canBecomeCleaner) && <Link to={signedIn ? '/app/become-cleaner' : '/register'} className="join__card">
            <Sparkles size={22} aria-hidden />
            <h3>{t.joinCleaner}</h3>
            <p>{t.joinCleanerText}</p>
          </Link>}
          {allowed(canRegisterCompany) && <Link to={signedIn ? '/app/company/apply' : '/register'} className="join__card join__card--dark">
            <Building2 size={22} aria-hidden />
            <h3>{t.joinCompany}</h3>
            <p>{t.joinCompanyText}</p>
          </Link>}
        </div>
      </section>}
    </>
  );
}
