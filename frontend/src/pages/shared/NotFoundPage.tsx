import { Link } from 'react-router-dom';
import { ArrowLeft, Compass } from 'lucide-react';
import { Button } from '../../components/ui/Button';

export function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-surface-subtle p-6 text-center">
      <div className="flex h-12 w-12 items-center justify-center rounded-2xl border border-line bg-surface text-accent">
        <Compass className="h-6 w-6" />
      </div>
      <p className="mt-5 font-mono text-xs font-medium uppercase tracking-wider text-ink-muted">Error 404</p>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight text-ink">Page not found</h1>
      <p className="mt-2 max-w-sm text-sm text-ink-secondary">
        The page you are looking for doesn&apos;t exist or may have been moved.
      </p>
      <div className="mt-6 flex gap-3">
        <Link to="/">
          <Button variant="outline">
            <ArrowLeft className="h-4 w-4" />
            Back Home
          </Button>
        </Link>
        <Link to="/jobs">
          <Button>Browse Open Roles</Button>
        </Link>
      </div>
    </div>
  );
}
