import { Navigate, Route, Routes } from 'react-router-dom';
import { isCompany } from './auth/access';
import { useAuth } from './auth/AuthProvider';
import { AppShell } from './layout/AppShell';
import { PublicLayout } from './layout/PublicLayout';
import { RequireAuth, RequireOrdering, RequireRole } from './layout/guards';
import { homeFor } from './layout/navigation';
import { EmptyState, Loader } from './ui/Layout';
import { ru } from './i18n/ru';
import { LandingPage } from './pages/public/LandingPage';
import { ServicesPage, ServicePage } from './pages/public/ServicesPage';
import { CleanersPage, CleanerPublicPage, CompaniesPage } from './pages/public/PeoplePages';
import { LoginPage } from './pages/auth/LoginPage';
import { RegisterPage } from './pages/auth/RegisterPage';
import { ForgotPasswordPage } from './pages/auth/ForgotPasswordPage';
import { NewOrderPage } from './pages/client/NewOrderPage';
import { OrdersPage } from './pages/client/OrdersPage';
import { OrderPage } from './pages/client/OrderPage';
import { AddressesPage } from './pages/client/AddressesPage';
import { ProfilePage } from './pages/shared/ProfilePage';
import { NotificationsPage } from './pages/shared/NotificationsPage';
import { SupportPage, TicketPage } from './pages/shared/SupportPages';
import { BecomeCleanerPage } from './pages/cleaner/BecomeCleanerPage';
import { FeedPage } from './pages/cleaner/FeedPage';
import { ActiveWorkPage } from './pages/cleaner/ActiveWorkPage';
import { WorkHistoryPage } from './pages/cleaner/WorkHistoryPage';
import { CompanyApplyPage } from './pages/company/CompanyApplyPage';
import { CompanyProfilePage } from './pages/company/CompanyProfilePage';
import { CompanyOrdersPage } from './pages/company/CompanyOrdersPage';
import { CompanyStaffPage } from './pages/company/CompanyStaffPage';
import { DeskPage, DeskTicketPage } from './pages/support/DeskPages';
import { OrderSearchPage } from './pages/support/OrderSearchPage';
import { DashboardPage } from './pages/admin/DashboardPage';
import { ModerationPage, CleanerReviewPage, CompanyReviewPage } from './pages/admin/ModerationPages';
import { UsersPage } from './pages/admin/UsersPage';
import { CatalogAdminPage } from './pages/admin/CatalogAdminPage';
import { AuditPage } from './pages/admin/AuditPage';

function HomeRedirect() {
  const { profile } = useAuth();
  if (!profile) return <Loader />;
  return <Navigate to={homeFor(profile.roles)} replace />;
}

/** Companies have their own profile; everyone else shares one page. */
function ProfileRoute() {
  const { profile } = useAuth();
  if (!profile) return <Loader />;
  return isCompany(profile.roles) ? <CompanyProfilePage /> : <ProfilePage />;
}

/** After approval the application form is replaced by the company profile. */
function CompanyApplyRoute() {
  const { profile } = useAuth();
  if (!profile) return <Loader />;
  if (isCompany(profile.roles)) return <Navigate to="/app/profile" replace />;
  return <RequireOrdering><CompanyApplyPage /></RequireOrdering>;
}

export function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<LandingPage />} />
        <Route path="services" element={<ServicesPage />} />
        <Route path="services/:id" element={<ServicePage />} />
        <Route path="cleaners" element={<CleanersPage />} />
        <Route path="cleaners/:id" element={<CleanerPublicPage />} />
        <Route path="companies" element={<CompaniesPage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="forgot-password" element={<ForgotPasswordPage />} />
      </Route>

      <Route path="app" element={<RequireAuth><AppShell /></RequireAuth>}>
        <Route index element={<HomeRedirect />} />
        <Route path="orders" element={<RequireOrdering><OrdersPage /></RequireOrdering>} />
        <Route path="orders/new" element={<RequireOrdering><NewOrderPage /></RequireOrdering>} />
        <Route path="orders/:id" element={<OrderPage />} />
        <Route path="addresses" element={<RequireOrdering><AddressesPage /></RequireOrdering>} />
        <Route path="profile" element={<ProfileRoute />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route path="support" element={<SupportPage />} />
        <Route path="support/:id" element={<TicketPage />} />
        <Route path="become-cleaner" element={<RequireOrdering><BecomeCleanerPage /></RequireOrdering>} />
        <Route path="work" element={<RequireRole roles={['CLEANER']}><FeedPage /></RequireRole>} />
        <Route path="work/active" element={<RequireRole roles={['CLEANER']}><ActiveWorkPage /></RequireRole>} />
        <Route path="work/history" element={<RequireRole roles={['CLEANER']}><WorkHistoryPage /></RequireRole>} />
        <Route path="company/apply" element={<CompanyApplyRoute />} />
        <Route path="company" element={<RequireRole roles={['COMPANY_ADMIN']}><CompanyOrdersPage /></RequireRole>} />
        <Route path="company/staff" element={<RequireRole roles={['COMPANY_ADMIN']}><CompanyStaffPage /></RequireRole>} />
        <Route path="desk" element={<RequireRole roles={['SUPPORT', 'ADMIN']}><DeskPage /></RequireRole>} />
        <Route path="desk/orders" element={<RequireRole roles={['SUPPORT', 'ADMIN']}><OrderSearchPage /></RequireRole>} />
        <Route path="desk/:id" element={<RequireRole roles={['SUPPORT', 'ADMIN']}><DeskTicketPage /></RequireRole>} />
        <Route path="admin" element={<RequireRole roles={['ADMIN']}><DashboardPage /></RequireRole>} />
        <Route path="admin/moderation" element={<RequireRole roles={['ADMIN']}><ModerationPage /></RequireRole>} />
        <Route path="admin/moderation/cleaners/:id" element={<RequireRole roles={['ADMIN']}><CleanerReviewPage /></RequireRole>} />
        <Route path="admin/moderation/companies/:id" element={<RequireRole roles={['ADMIN']}><CompanyReviewPage /></RequireRole>} />
        <Route path="admin/users" element={<RequireRole roles={['ADMIN']}><UsersPage /></RequireRole>} />
        <Route path="admin/escalated" element={<RequireRole roles={['ADMIN']}><DeskPage escalatedOnly /></RequireRole>} />
        <Route path="admin/catalog" element={<RequireRole roles={['ADMIN']}><CatalogAdminPage /></RequireRole>} />
        <Route path="admin/audit" element={<RequireRole roles={['ADMIN']}><AuditPage /></RequireRole>} />
        <Route path="*" element={<EmptyState text={ru.notFound} />} />
      </Route>
      <Route path="*" element={<PublicLayout />}>
        <Route path="*" element={<EmptyState text={ru.notFound} />} />
      </Route>
    </Routes>
  );
}
