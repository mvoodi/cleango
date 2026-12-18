import { NavLink, Outlet } from 'react-router-dom';
import { useAuth } from '@/auth/AuthProvider';
import { ButtonLink } from '@/ui/Button';
import { Logo } from '@/ui/Logo';
import { ru } from '@/i18n/ru';

export function PublicLayout() {
  const { signedIn } = useAuth();
  return (
    <div className="public">
      <header className="public__header">
        <Logo />
        <nav className="public__nav" aria-label="Основное меню">
          <NavLink to="/services">{ru.nav.services}</NavLink>
          <NavLink to="/cleaners">{ru.nav.cleaners}</NavLink>
          <NavLink to="/companies">{ru.nav.companies}</NavLink>
        </nav>
        <div className="public__actions">
          {signedIn ? (
            <ButtonLink to="/app" size="small">{ru.nav.myOrders}</ButtonLink>
          ) : (
            <>
              <ButtonLink to="/login" variant="ghost" size="small">{ru.nav.login}</ButtonLink>
              <ButtonLink to="/register" size="small">{ru.nav.register}</ButtonLink>
            </>
          )}
        </div>
      </header>
      <main className="public__main">
        <Outlet />
      </main>
      <footer className="public__footer">
        <Logo />
        <p className="muted">{ru.landing.footer}</p>
      </footer>
    </div>
  );
}
