import { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  Briefcase,
  FileText,
  LayoutDashboard,
  LogOut,
  Menu,
  Shield,
  Target,
  User as UserIcon,
  X
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const PAGE_TITLES = {
  '/dashboard': 'Dashboard',
  '/resumes': 'Resumes',
  '/jobs': 'Job Listings',
  '/recommendations': 'Job Recommendations',
  '/profile': 'Profile',
  '/admin': 'Admin Console'
};

export function AppLayout() {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const currentTitle =
    Object.entries(PAGE_TITLES).find(([path]) => location.pathname.startsWith(path))?.[1] ||
    'CareerFit';

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const closeSidebar = () => setSidebarOpen(false);

  return (
    <div className="app-shell">
      <div
        className={`sidebar-backdrop ${sidebarOpen ? 'open' : ''}`}
        onClick={closeSidebar}
      />

      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <span className="sidebar-brand-mark">CF</span>
          <span>CareerFit</span>
          <button
            type="button"
            className="mobile-menu-btn"
            style={{ marginLeft: 'auto' }}
            onClick={closeSidebar}
            aria-label="Close navigation"
          >
            <X size={16} />
          </button>
        </div>

        <nav className="sidebar-nav" aria-label="Main Navigation">
          <div className="sidebar-section-label">Workspace</div>
          <NavLink to="/dashboard" className="nav-link" onClick={closeSidebar}>
            <LayoutDashboard size={16} />
            <span>Dashboard</span>
          </NavLink>
          <NavLink to="/resumes" className="nav-link" onClick={closeSidebar}>
            <FileText size={16} />
            <span>Resumes</span>
          </NavLink>
          <NavLink to="/recommendations" className="nav-link" onClick={closeSidebar}>
            <Target size={16} />
            <span>Job Matches</span>
          </NavLink>
          <NavLink to="/jobs" className="nav-link" onClick={closeSidebar}>
            <Briefcase size={16} />
            <span>Jobs</span>
          </NavLink>

          <div className="sidebar-section-label">Account</div>
          <NavLink to="/profile" className="nav-link" onClick={closeSidebar}>
            <UserIcon size={16} />
            <span>Profile</span>
          </NavLink>

          {isAdmin && (
            <>
              <div className="sidebar-section-label">Administration</div>
              <NavLink to="/admin" className="nav-link" onClick={closeSidebar}>
                <Shield size={16} />
                <span>Admin Dashboard</span>
              </NavLink>
            </>
          )}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className="btn btn-secondary"
            style={{ width: '100%' }}
            onClick={handleLogout}
          >
            <LogOut size={15} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>

      <div className="main-wrapper">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open navigation"
            >
              <Menu size={18} />
            </button>
            <span className="topbar-title">{currentTitle}</span>
          </div>

          <div className="topbar-right">
            <div className="topbar-user">
              <span>{user?.fullName}</span>
              <span className="badge badge-blue">{user?.role}</span>
            </div>
          </div>
        </header>

        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
