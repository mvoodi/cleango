import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Loader2 } from 'lucide-react';

type Variant = 'primary' | 'accent' | 'secondary' | 'ghost' | 'danger';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: 'medium' | 'small';
  loading?: boolean;
  icon?: ReactNode;
}

/**
 * The "accent" variant (apricot) is for the one main action of a screen: order, accept,
 * send for review. Everything else is primary (pine), secondary or ghost.
 */
export function Button({ variant = 'primary', size = 'medium', loading, icon, children, disabled, className, ...rest }: ButtonProps) {
  return (
    <button
      className={`btn btn--${variant} btn--${size} ${className ?? ''}`}
      disabled={disabled || loading}
      {...rest}
    >
      {loading ? <Loader2 size={16} className="spin" aria-hidden /> : icon}
      {children && <span>{children}</span>}
    </button>
  );
}

export function ButtonLink({ to, variant = 'primary', size = 'medium', icon, children }: {
  to: string; variant?: Variant; size?: 'medium' | 'small'; icon?: ReactNode; children: ReactNode;
}) {
  return (
    <Link to={to} className={`btn btn--${variant} btn--${size}`}>
      {icon}
      <span>{children}</span>
    </Link>
  );
}
