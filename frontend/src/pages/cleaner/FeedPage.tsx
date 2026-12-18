import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { orNull } from '@/api/http';
import { cleanerOrdersApi, type FeedFilter } from '@/api/orders';
import { cleanerApi } from '@/api/people';
import { Button } from '@/ui/Button';
import { SelectField, TextField } from '@/ui/Field';
import { EmptyState, ErrorNote, Loader, Note, PageHeader } from '@/ui/Layout';
import { useToast } from '@/ui/Toast';
import { ru } from '@/i18n/ru';
import { errorText, useServices } from '../shared/hooks';
import { FeedCard } from '../shared/OrderBits';
import { OnlineSwitch } from './OnlineSwitch';

/** Offers addressed to the cleaner on top, then the open feed. New orders arrive live. */
export function FeedPage() {
  const navigate = useNavigate();
  const toast = useToast();
  const queryClient = useQueryClient();
  const services = useServices();
  const [filter, setFilter] = useState<FeedFilter>({});
  const profile = useQuery({ queryKey: ['cleaner', 'profile'], queryFn: () => orNull(cleanerApi.profile()) });
  const independent = profile.data?.mayTakeFeedOrders ?? false;
  const offers = useQuery({ queryKey: ['orders', 'feed', 'offers'], queryFn: cleanerOrdersApi.offers, enabled: independent });
  const feed = useQuery({ queryKey: ['orders', 'feed', filter], queryFn: () => cleanerOrdersApi.feed(filter), enabled: independent });

  const accept = useMutation({
    mutationFn: cleanerOrdersApi.accept,
    onSuccess: (order) => {
      queryClient.invalidateQueries({ queryKey: ['orders'] });
      navigate(`/app/orders/${order.id}`);
    },
    onError: (error) => {
      toast(errorText(error) ?? '', 'error');
      queryClient.invalidateQueries({ queryKey: ['orders', 'feed'] });
    },
  });
  const decline = useMutation({
    mutationFn: cleanerOrdersApi.declineOffer,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['orders', 'feed'] }),
  });

  if (profile.isLoading) return <Loader />;
  if (!independent) {
    return (
      <>
        <PageHeader title={ru.cleaner.feedTitle} />
        <Note>{profile.data?.companyId ? ru.cleaner.companyText : ru.cleaner.pendingText}</Note>
      </>
    );
  }
  const online = profile.data?.online ?? false;

  return (
    <>
      <PageHeader title={ru.cleaner.feedTitle} actions={<OnlineSwitch />} />
      {!online && <Note tone="warning">{ru.cleaner.approvedText}</Note>}

      {offers.data && offers.data.length > 0 && (
        <>
          <div className="section-title"><h2>{ru.cleaner.offersTitle}</h2></div>
          <div className="feed">
            {offers.data.map((item) => (
              <FeedCard key={item.id} item={item} highlight actions={(
                <>
                  <Button variant="accent" size="small" disabled={!online} loading={accept.isPending && accept.variables === item.id}
                    onClick={() => accept.mutate(item.id)}>{ru.cleaner.accept}</Button>
                  <Button variant="secondary" size="small" onClick={() => decline.mutate(item.id)}>{ru.cleaner.decline}</Button>
                </>
              )} />
            ))}
          </div>
        </>
      )}

      <div className="toolbar">
        <SelectField label={ru.order.district} value={filter.district ?? ''} onChange={(event) => setFilter({ ...filter, district: event.target.value || undefined })}
          options={[{ value: '', label: ru.common.all }, ...ru.districts.map((district) => ({ value: district, label: district }))]} />
        <SelectField label={ru.nav.services} value={String(filter.serviceTypeId ?? '')}
          onChange={(event) => setFilter({ ...filter, serviceTypeId: event.target.value ? Number(event.target.value) : undefined })}
          options={[{ value: '', label: ru.common.all }, ...(services.data ?? []).map((service) => ({ value: String(service.id), label: service.name }))]} />
        <TextField label={`${ru.cleaner.minPrice}, ${ru.common.som}`} type="number" min={0} value={filter.minPrice ?? ''}
          onChange={(event) => setFilter({ ...filter, minPrice: event.target.value ? Number(event.target.value) : undefined })} />
      </div>

      {feed.isLoading && <Loader />}
      {feed.error && <ErrorNote error={feed.error} onRetry={() => feed.refetch()} />}
      {feed.data?.length === 0 && <EmptyState text={ru.cleaner.feedEmpty} />}
      <div className="feed">
        {feed.data?.map((item) => (
          <FeedCard key={item.id} item={item} actions={(
            <Button variant="accent" size="small" disabled={!online} loading={accept.isPending && accept.variables === item.id}
              onClick={() => accept.mutate(item.id)}>{ru.cleaner.accept}</Button>
          )} />
        ))}
      </div>
    </>
  );
}
