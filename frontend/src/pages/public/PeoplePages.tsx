import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Building2, MapPin } from 'lucide-react';
import { cleanerApi, companyApi } from '@/api/people';
import { reviewsApi } from '@/api/orders';
import { canOrder } from '@/auth/access';
import { useAuth } from '@/auth/AuthProvider';
import { EmptyState, ErrorNote, Loader, PageHeader } from '@/ui/Layout';
import { FileImage } from '@/ui/Files';
import { Rating } from '@/ui/Stars';
import { Tag } from '@/ui/Status';
import { formatDate, formatRating } from '@/lib/format';
import { fill, ru } from '@/i18n/ru';
import { serviceName, useServices } from '../shared/hooks';

/** Guests see the order links too: they lead to the sign-in page. */
function useMayOrder(): boolean {
  const { profile } = useAuth();
  return !profile || canOrder(profile.roles);
}

export function CleanersPage() {
  const cleaners = useQuery({ queryKey: ['cleaners', 'public'], queryFn: () => cleanerApi.publicList() });
  return (
    <div className="container">
      <PageHeader eyebrow={ru.landing.eyebrow} title={ru.nav.cleaners} lead="Каждый клинер прошёл проверку паспорта. Выберите человека и закажите уборку лично ему." />
      {cleaners.isLoading && <Loader />}
      {cleaners.error && <ErrorNote error={cleaners.error} />}
      {cleaners.data?.length === 0 && <EmptyState text="Пока нет одобренных клинеров." />}
      <div className="grid-cards">
        {cleaners.data?.map((cleaner) => (
          <Link key={cleaner.id} to={`/cleaners/${cleaner.id}`} className="card person-card">
            <FileImage fileId={cleaner.photoFileId} alt={cleaner.fullName} isPublic className="person-card__photo" />
            <div>
              <h3>{cleaner.fullName}</h3>
              <p className="muted row"><MapPin size={14} aria-hidden /> {cleaner.district}</p>
              <div className="row">
                <Rating value={cleaner.rating} count={cleaner.ratingCount} />
                {cleaner.online && <Tag tone="done">{ru.cleaner.online}</Tag>}
              </div>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
}

export function CleanerPublicPage() {
  const mayOrder = useMayOrder();
  const id = Number(useParams().id);
  const cleaner = useQuery({ queryKey: ['cleaners', 'public', id], queryFn: () => cleanerApi.publicProfile(id) });
  const reviews = useQuery({ queryKey: ['cleaners', 'reviews', id], queryFn: () => reviewsApi.ofCleaner(id) });
  const services = useServices();

  if (cleaner.isLoading) return <div className="container"><Loader /></div>;
  if (!cleaner.data) return <div className="container"><ErrorNote error={cleaner.error} /></div>;
  const person = cleaner.data;

  return (
    <div className="container">
      <div className="profile-hero">
        <FileImage fileId={person.photoFileId} alt={person.fullName} isPublic className="profile-hero__photo" />
        <div className="stack">
          <h1>{person.fullName}</h1>
          <div className="row">
            <Rating value={person.rating} count={person.ratingCount} />
            <span className="muted">· {fill(ru.cleaner.experienceYears, { years: person.experienceYears })}</span>
            <span className="muted">· {person.completedOrders} заказов</span>
          </div>
          {person.about && <p>{person.about}</p>}
          <div className="row">
            {person.serviceTypeIds.map((serviceId) => <Tag key={serviceId}>{serviceName(services.data, serviceId)}</Tag>)}
          </div>
          {mayOrder && <div>
            <Link className="btn btn--accent btn--medium" to={`/app/orders/new?cleaner=${person.id}`}>
              Заказать уборку у {person.fullName.split(' ')[0]}
            </Link>
          </div>}
        </div>
      </div>

      <h2 className="section-title">{ru.cleaner.reviews}</h2>
      {reviews.data?.items.length === 0 && <p className="muted">{ru.cleaner.noReviews}</p>}
      <div className="stack">
        {reviews.data?.items.map((review) => (
          <article key={review.id} className="card review">
            <div className="row row--between">
              <strong>{review.authorName}</strong>
              <Rating value={review.score} />
            </div>
            {review.comment && <p>{review.comment}</p>}
            <p className="muted">{review.serviceName} · {formatDate(review.createdAt)}</p>
          </article>
        ))}
      </div>
    </div>
  );
}

export function CompaniesPage() {
  const mayOrder = useMayOrder();
  const companies = useQuery({ queryKey: ['companies', 'public'], queryFn: companyApi.publicList });
  return (
    <div className="container">
      <PageHeader eyebrow={ru.landing.eyebrow} title={ru.nav.companies} lead="Проверенные клининговые компании: юридические данные и лицензия подтверждены администратором." />
      {companies.isLoading && <Loader />}
      {companies.data?.length === 0 && <EmptyState text="Пока нет одобренных компаний." />}
      <div className="grid-cards">
        {companies.data?.map((company) => (
          <article key={company.id} className="card person-card">
            <span className="person-card__icon"><Building2 size={22} aria-hidden /></span>
            <div className="stack" style={{ gap: 6 }}>
              <h3>{company.name}</h3>
              <p className="muted">{company.serviceArea}</p>
              <p className="row">
                <Rating value={company.rating} />
                <span className="muted">· {company.cleanersCount} {ru.company.cleaners} · рейтинг {formatRating(company.rating)}</span>
              </p>
              {mayOrder && <Link to={`/app/orders/new?company=${company.id}`}>Заказать у компании</Link>}
            </div>
          </article>
        ))}
      </div>
    </div>
  );
}
