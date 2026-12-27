import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { BrandMark } from './BrandMark';
import { ThemeToggle } from './ThemeToggle';
import { Button } from '../ui/Button';
import { getHomePathForRole, useAuth } from '../../hooks/useAuth';

export function PublicNavbar() {
  const { user, isAuthenticated } = useAuth();

  return (
    <header className="sticky top-0 z-40 border-b border-line bg-surface/85 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <Link to="/">
          <BrandMark />
        </Link>

        <nav className="hidden items-center gap-6 md:flex">
          <Link to="/jobs" className="text-sm font-medium text-ink-secondary transition hover:text-ink">
            Open Roles
          </Link>
          <a href="/#features" className="text-sm font-medium text-ink-secondary transition hover:text-ink">
            Platform
          </a>
          <a href="/#eligibility" className="text-sm font-medium text-ink-secondary transition hover:text-ink">
            Eligibility Engine
          </a>
          <a href="/#roles" className="text-sm font-medium text-ink-secondary transition hover:text-ink">
            Workflows
          </a>
        </nav>

        <div className="flex items-center gap-2">
          <ThemeToggle />
          {isAuthenticated ? (
            <Link to={getHomePathForRole(user?.role)}>
              <Button size="sm">
                Dashboard
                <ArrowRight className="h-3.5 w-3.5" />
              </Button>
            </Link>
          ) : (
            <>
              <Link to="/login">
                <Button variant="ghost" size="sm">
                  Sign in
                </Button>
              </Link>
              <Link to="/register">
                <Button size="sm">Get started</Button>
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
