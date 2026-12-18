import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Eye, EyeOff, Pencil, Plus } from 'lucide-react';
import { catalogAdminApi, type OptionForm, type ServiceForm } from '@/api/catalog';
import type { ServiceOption, ServiceType } from '@/api/types';
import { Button } from '@/ui/Button';
import { TextAreaField, TextField } from '@/ui/Field';
import { Card, Loader, Modal, Note, PageHeader } from '@/ui/Layout';
import { Tag } from '@/ui/Status';
import { formatDuration, formatMoney } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { errorText, fieldErrors } from '../shared/hooks';

const EMPTY_SERVICE: ServiceForm = {
  name: '',
  description: '',
  workScope: [],
  basePrice: 1500,
  includedArea: 40,
  pricePerSquareMeter: 30,
  durationMinutes: 120,
  sortOrder: 10,
};

export function CatalogAdminPage() {
  const queryClient = useQueryClient();
  const services = useQuery({ queryKey: ['catalog', 'admin'], queryFn: catalogAdminApi.services });
  const [editing, setEditing] = useState<ServiceType | 'new' | null>(null);
  const [optionFor, setOptionFor] = useState<{ service: ServiceType; option?: ServiceOption } | null>(null);
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['catalog'] });
  const toggleService = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => catalogAdminApi.setActive(id, active),
    onSuccess: refresh,
  });
  const toggleOption = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => catalogAdminApi.setOptionActive(id, active),
    onSuccess: refresh,
  });

  return (
    <>
      <PageHeader
        title={ru.admin.catalogTitle}
        actions={<Button variant="accent" icon={<Plus size={18} />} onClick={() => setEditing('new')}>{ru.admin.newService}</Button>}
      />
      {services.isLoading && <Loader />}
      <div className="stack">
        {services.data?.map((service) => (
          <Card key={service.id} className={service.active ? '' : 'is-muted'}>
            <div className="row row--between">
              <div>
                <div className="row">
                  <h2>{service.name}</h2>
                  {!service.active && <Tag tone="cancel">{ru.admin.hidden}</Tag>}
                </div>
                <p className="muted">
                  {formatMoney(service.basePrice)} за {service.includedArea} {ru.common.sqm} · {formatMoney(service.pricePerSquareMeter)}/м²
                  · {formatDuration(service.durationMinutes)}
                </p>
              </div>
              <div className="row">
                <Button size="small" variant="ghost" icon={<Pencil size={16} />} onClick={() => setEditing(service)}>{ru.common.edit}</Button>
                <Button size="small" variant="ghost" icon={service.active ? <EyeOff size={16} /> : <Eye size={16} />}
                  onClick={() => toggleService.mutate({ id: service.id, active: !service.active })}>
                  {service.active ? ru.admin.hide : ru.admin.show}
                </Button>
              </div>
            </div>
            <ul className="list list--compact">
              {service.options.map((option) => (
                <li key={option.id} className={`list__item ${option.active ? '' : 'is-muted'}`}>
                  <span>{option.name}</span>
                  <span className="muted mono">+{formatMoney(option.price)} · +{option.extraMinutes} мин</span>
                  <div className="row">
                    <button className="icon-button" aria-label={ru.common.edit} onClick={() => setOptionFor({ service, option })}>
                      <Pencil size={16} />
                    </button>
                    <button className="icon-button" aria-label={option.active ? ru.admin.hide : ru.admin.show}
                      onClick={() => toggleOption.mutate({ id: option.id, active: !option.active })}>
                      {option.active ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </li>
              ))}
            </ul>
            <button className="link-button" onClick={() => setOptionFor({ service })}>+ {ru.admin.addOption}</button>
          </Card>
        ))}
      </div>
      {editing && <ServiceDialog service={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {optionFor && <OptionDialog service={optionFor.service} option={optionFor.option} onClose={() => setOptionFor(null)} />}
    </>
  );
}

function toForm(service: ServiceType): ServiceForm {
  const { name, description, workScope, basePrice, includedArea, pricePerSquareMeter, durationMinutes, sortOrder } = service;
  return { name, description, workScope, basePrice, includedArea, pricePerSquareMeter, durationMinutes, sortOrder };
}

function ServiceDialog({ service, onClose }: { service?: ServiceType; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<ServiceForm>(service ? toForm(service) : EMPTY_SERVICE);
  const [scope, setScope] = useState(form.workScope.join('\n'));
  const save = useMutation({
    mutationFn: () => {
      const payload = { ...form, workScope: scope.split('\n').map((line) => line.trim()).filter(Boolean) };
      return service ? catalogAdminApi.update(service.id, payload) : catalogAdminApi.create(payload);
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['catalog'] });
      onClose();
    },
  });
  const errors = fieldErrors(save.error);
  const num = (key: keyof ServiceForm, label: string) => (
    <TextField label={label} type="number" min={0} value={Number(form[key])} error={errors[key]}
      onChange={(event) => setForm({ ...form, [key]: Number(event.target.value) })} />
  );
  return (
    <Modal
      title={service ? service.name : ru.admin.newService}
      open
      onClose={onClose}
      footer={<Button loading={save.isPending} onClick={() => save.mutate()}>{ru.common.save}</Button>}
    >
      <div className="form">
        <TextField label={ru.admin.serviceName} value={form.name} error={errors.name}
          onChange={(event) => setForm({ ...form, name: event.target.value })} />
        <TextAreaField label={ru.admin.description} value={form.description}
          onChange={(event) => setForm({ ...form, description: event.target.value })} />
        <TextAreaField label={ru.admin.workScope} rows={5} value={scope} onChange={(event) => setScope(event.target.value)} />
        <div className="form-grid">
          {num('basePrice', ru.admin.basePrice)}
          {num('includedArea', ru.admin.includedArea)}
          {num('pricePerSquareMeter', ru.admin.pricePerSqm)}
          {num('durationMinutes', ru.admin.duration)}
          {num('sortOrder', ru.admin.sortOrder)}
        </div>
        {save.error && !Object.keys(errors).length ? <Note tone="error">{errorText(save.error)}</Note> : null}
      </div>
    </Modal>
  );
}

function OptionDialog({ service, option, onClose }: { service: ServiceType; option?: ServiceOption; onClose: () => void }) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<OptionForm>(option
    ? { name: option.name, price: option.price, extraMinutes: option.extraMinutes }
    : { name: '', price: 300, extraMinutes: 30 });
  const save = useMutation({
    mutationFn: () => (option ? catalogAdminApi.updateOption(option.id, form) : catalogAdminApi.addOption(service.id, form)),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['catalog'] });
      onClose();
    },
  });
  return (
    <Modal
      title={`${service.name}: ${option ? option.name : ru.admin.addOption}`}
      open
      onClose={onClose}
      footer={<Button loading={save.isPending} disabled={!form.name.trim()} onClick={() => save.mutate()}>{ru.common.save}</Button>}
    >
      <div className="form">
        <TextField label={ru.admin.optionName} value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
        <div className="form-grid">
          <TextField label={ru.admin.optionPrice} type="number" min={0} value={form.price}
            onChange={(event) => setForm({ ...form, price: Number(event.target.value) })} />
          <TextField label={ru.admin.optionMinutes} type="number" min={0} value={form.extraMinutes}
            onChange={(event) => setForm({ ...form, extraMinutes: Number(event.target.value) })} />
        </div>
        {save.error ? <Note tone="error">{errorText(save.error)}</Note> : null}
      </div>
    </Modal>
  );
}
