import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Bell, LogOut, WifiOff } from 'lucide-react';
import { useAuth } from '@/auth/AuthProvider';
import { notificationsApi } from '@/api/account';
import { useRealtime } from '@/realtime/RealtimeProvider';
import { Logo } from '@/ui/Logo';
import { Loader } from '@/ui/Layout';
import { ru } from '@/i18n/ru';
import { ACCOUNT_ITEMS, JOIN_ITEMS, NAVIGATION, type NavItem } from './navigation';

function MenuLink({ item, badge }: { item: NavItem; badge?: number }) {
  const Icon = item.icon;
  return (
    <NavLink to={item.to} end={item.end} className={({ isActive }) => `menu__link ${isActive ? 'is-active' : ''}`}>
      <Icon size={18} aria-hidden />
      <span>{item.label}</span>
      {badge ? <span className="menu__badge">{badge}</span> : null}
    </NavLink>
  );
}

/** The signed-in area: menu by roles on the left, the page on the right. */
export function AppShell() {
  const { profile, logout } = useAuth();
  const { connected } = useRealtime();
  const navigate = useNavigate();
  const unread = useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: notificationsApi.unreadCount,
    enabled: !!profile,
  });

  if (!profile) {
    return <Loader />;
  }
  const roles = profile.roles;
  const unreadCount = unread.data?.count ?? 0;

  return (
    <div className="shell">
      <aside className="shell__side">
        <div className="shell__brand"><Logo to="/" /></div>
        <nav className="menu" aria-label="Разделы">
          {NAVIGATION.filter((section) => section.roles.some((role) => roles.includes(role))).map((section) => (
            <div key={section.title} className="menu__section">
              <p className="menu__title">{section.title}</p>
              {section.items.map((item) => <MenuLink key={item.to} item={item} />)}
            </div>
          ))}
          <div className="menu__section">
            {JOIN_ITEMS.filter((item) => !item.hideFor.some((role) => roles.includes(role))).map((item) => (
              <MenuLink key={item.to} item={{ to: item.to, label: item.label, icon: item.icon }} />
            ))}
            {ACCOUNT_ITEMS.map((item) => (
              <MenuLink key={item.to} item={item} badge={item.to === '/app/notifications' ? unreadCount : undefined} />
            ))}
          </div>
        </nav>
        <div className="shell__user">
          <div>
            <p className="shell__name">{profile.fullName}</p>
            <p className="shell__role">{ru.roles[roles.find((role) => role !== 'CLIENT') ?? 'CLIENT']}</p>
          </div>
          <button className="icon-button" onClick={() => { logout(); navigate('/'); }} aria-label={ru.nav.logout} title={ru.nav.logout}>
            <LogOut size={18} />
          </button>
        </div>
      </aside>
      <div className="shell__main">
        <div className="shell__top">
          <Logo to="/app" />
          <NavLink to="/app/notifications" className="icon-button" aria-label={ru.nav.notifications}>
            <Bell size={20} />
            {unreadCount > 0 && <span className="dot" />}
          </NavLink>
        </div>
        {!connected && (
          <div className="banner" role="status"><WifiOff size={16} aria-hidden /> {ru.realtime.reconnecting}</div>
        )}
        <main className="shell__content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
