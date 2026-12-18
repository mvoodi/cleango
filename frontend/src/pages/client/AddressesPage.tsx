import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { MapPin, Trash2 } from 'lucide-react';
import { profileApi, type AddressForm } from '@/api/account';
import { Button } from '@/ui/Button';
import { SelectField, TextField } from '@/ui/Field';
import { Card, EmptyState, Loader, Note, PageHeader } from '@/ui/Layout';
import { ru } from '@/i18n/ru';
import { errorText } from '../shared/hooks';

const EMPTY: AddressForm = { label: '', district: ru.districts[0], street: '', apartment: '' };

export function AddressesPage() {
  const queryClient = useQueryClient();
  const addresses = useQuery({ queryKey: ['addresses'], queryFn: profileApi.addresses });
  const [form, setForm] = useState<AddressForm>(EMPTY);
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['addresses'] });
  const add = useMutation({ mutationFn: () => profileApi.addAddress(form), onSuccess: () => { setForm(EMPTY); void refresh(); } });
  const remove = useMutation({ mutationFn: profileApi.deleteAddress, onSuccess: refresh });

  function submit(event: FormEvent) {
    event.preventDefault();
    add.mutate();
  }

  return (
    <>
      <PageHeader title={ru.profile.addressesTitle} />
      <div className="grid-2">
        <Card>
          {addresses.isLoading && <Loader />}
          {addresses.data?.length === 0 && <EmptyState text={ru.profile.noAddresses} />}
          <ul className="list">
            {addresses.data?.map((address) => (
              <li key={address.id} className="list__item">
                <MapPin size={18} aria-hidden className="list__icon" />
                <div>
                  <strong>{address.label}</strong>
                  <p className="muted">{address.district}, {address.street}{address.apartment ? `, кв. ${address.apartment}` : ''}</p>
                </div>
                <button className="icon-button" aria-label="Удалить" onClick={() => remove.mutate(address.id)}><Trash2 size={18} /></button>
              </li>
            ))}
          </ul>
        </Card>
        <Card>
          <div className="card__title"><h2>{ru.profile.addAddress}</h2></div>
          <form className="form" onSubmit={submit}>
            <TextField label={ru.profile.label} placeholder={ru.profile.labelPlaceholder} required value={form.label}
              onChange={(event) => setForm({ ...form, label: event.target.value })} />
            <SelectField label={ru.order.district} value={form.district} onChange={(event) => setForm({ ...form, district: event.target.value })}
              options={ru.districts.map((district) => ({ value: district, label: district }))} />
            <TextField label={ru.order.street} required value={form.street} onChange={(event) => setForm({ ...form, street: event.target.value })} />
            <TextField label={ru.order.apartment} value={form.apartment ?? ''} onChange={(event) => setForm({ ...form, apartment: event.target.value })} />
            {add.error ? <Note tone="error">{errorText(add.error)}</Note> : null}
            <Button type="submit" loading={add.isPending}>{ru.common.save}</Button>
          </form>
        </Card>
      </div>
    </>
  );
}
