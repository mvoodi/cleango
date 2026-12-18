import type { ReactNode } from 'react';
import { Glint } from '@/ui/Glint';

/** A narrow form on the left and a quiet brand panel on the right. */
export function AuthFrame({ title, lead, children }: { title: string; lead?: ReactNode; children: ReactNode }) {
  return (
    <div className="auth">
      <div className="auth__form">
        <h1>{title}</h1>
        {lead && <p className="muted">{lead}</p>}
        {children}
      </div>
      <aside className="auth__aside" aria-hidden>
        <Glint size={40} className="auth__glint" />
        <p className="auth__quote">Принят. В пути. Убирает. Готово.</p>
        <p className="auth__sub">Каждый шаг уборки виден в реальном времени.</p>
      </aside>
    </div>
  );
}
