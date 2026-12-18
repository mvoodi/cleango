import { Link } from 'react-router-dom';
import { Glint } from './Glint';

export function Logo({ to = '/' }: { to?: string }) {
  return (
    <Link to={to} className="logo" aria-label="cleanGo">
      <span className="logo__mark">
        c<Glint size={10} className="logo__glint" />
      </span>
      <span className="logo__word">cleanGo</span>
    </Link>
  );
}
