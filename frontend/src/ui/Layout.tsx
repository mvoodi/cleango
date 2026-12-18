import { useEffect, useRef, type ReactNode } from 'react';
import { X } from 'lucide-react';
import { Glint } from './Glint';
import { ru } from '@/i18n/ru';

export function PageHeader({ title, lead, actions, eyebrow }: {
  title: ReactNode; lead?: ReactNode; actions?: ReactNode; eyebrow?: ReactNode;
}) {
  return (
    <header className="page-header">
      <div>
        {eyebrow && <p className="eyebrow">{eyebrow}</p>}
        <h1>{title}</h1>
        {lead && <p className="page-header__lead">{lead}</p>}
      </div>
      {actions && <div className="page-header__actions">{actions}</div>}
    </header>
  );
}

export function Card({ children, className, as: Tag = 'section' }: {
  children: ReactNode; className?: string; as?: 'section' | 'article' | 'div';
}) {
  return <Tag className={`card ${className ?? ''}`}>{children}</Tag>;
}

export function EmptyState({ text, action }: { text: string; action?: ReactNode }) {
  return (
    <div className="empty">
      <div className="empty__art" aria-hidden>
        <span className="empty__surface" />
        <Glint size={22} className="empty__glint empty__glint--big" />
        <Glint size={12} className="empty__glint empty__glint--small" />
      </div>
      <p>{text}</p>
      {action}
    </div>
  );
}

export function Loader({ label = ru.common.loading }: { label?: string }) {
  return (
    <div className="loader" role="status">
      <span className="loader__bar" />
      <span className="visually-hidden">{label}</span>
    </div>
  );
}

export function ErrorNote({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const text = error instanceof Error ? error.message : ru.common.error;
  return (
    <div className="note note--error" role="alert">
      <span>{text}</span>
      {onRetry && <button className="link-button" onClick={onRetry}>{ru.common.retry}</button>}
    </div>
  );
}

export function Note({ children, tone = 'info' }: { children: ReactNode; tone?: 'info' | 'warning' | 'error' | 'success' }) {
  return <div className={`note note--${tone}`}>{children}</div>;
}

/** Steps of a wizard with a progress bar that shines at its edge. */
export function ProgressSteps({ steps, current }: { steps: string[]; current: number }) {
  const percent = ((current + 1) / steps.length) * 100;
  return (
    <div className="progress">
      <div className="progress__track">
        <div className="progress__fill" style={{ width: `${percent}%` }}>
          <Glint size={14} className="progress__glint" />
        </div>
      </div>
      <ol className="progress__steps">
        {steps.map((step, index) => (
          <li key={step} className={index === current ? 'is-current' : index < current ? 'is-done' : ''}>
            <span className="progress__number">{index + 1}</span>
            {step}
          </li>
        ))}
      </ol>
    </div>
  );
}

export function Modal({ title, open, onClose, children, footer }: {
  title: string; open: boolean; onClose: () => void; children: ReactNode; footer?: ReactNode;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const element = dialog.current;
    if (!element) return;
    if (open && !element.open) element.showModal();
    if (!open && element.open) element.close();
  }, [open]);
  return (
    <dialog ref={dialog} className="modal" onClose={onClose} onCancel={onClose}>
      <div className="modal__head">
        <h2>{title}</h2>
        <button className="icon-button" onClick={onClose} aria-label={ru.common.close}><X size={18} /></button>
      </div>
      <div className="modal__body">{children}</div>
      {footer && <div className="modal__foot">{footer}</div>}
    </dialog>
  );
}

export function Segmented<T extends string>({ value, options, onChange, label }: {
  value: T; options: { value: T; label: string; count?: number }[]; onChange: (value: T) => void; label: string;
}) {
  return (
    <div className="segmented" role="tablist" aria-label={label}>
      {options.map((option) => (
        <button
          key={option.value}
          role="tab"
          aria-selected={option.value === value}
          className={option.value === value ? 'is-active' : ''}
          onClick={() => onChange(option.value)}
        >
          {option.label}
          {option.count !== undefined && <span className="segmented__count">{option.count}</span>}
        </button>
      ))}
    </div>
  );
}

export function KeyValue({ items }: { items: [ReactNode, ReactNode][] }) {
  return (
    <dl className="kv">
      {items.map(([key, value], index) => (
        <div key={index} className="kv__row">
          <dt>{key}</dt>
          <dd>{value}</dd>
        </div>
      ))}
    </dl>
  );
}
