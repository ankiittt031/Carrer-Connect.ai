import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { CheckCircle2, XCircle, Loader2 } from 'lucide-react';
import { BrandMark } from '../../components/layout/BrandMark';
import { Button } from '../../components/ui/Button';
import { Card } from '../../components/ui/Primitives';
import { api, getErrorMessage } from '../../lib/api';

export function VerifyEmailPage() {
  const [params] = useSearchParams();
  const token = params.get('token') || '';
  const [state, setState] = useState<'loading' | 'success' | 'error'>('loading');
  const [message, setMessage] = useState('');

  useEffect(() => {
    if (!token) {
      setState('error');
      setMessage('Missing verification token.');
      return;
    }
    api
      .post('/auth/verify-email', { token })
      .then(() => setState('success'))
      .catch((err) => {
        setState('error');
        setMessage(getErrorMessage(err));
      });
  }, [token]);

  return (
    <div className="flex min-h-screen flex-col bg-surface-subtle">
      <header className="flex h-16 items-center px-6">
        <Link to="/"><BrandMark /></Link>
      </header>
      <div className="flex flex-1 items-center justify-center p-4">
        <Card className="w-full max-w-md p-8 text-center">
          {state === 'loading' && (
            <>
              <Loader2 className="mx-auto h-8 w-8 animate-spin text-accent" />
              <p className="mt-4 text-sm text-ink-secondary">Verifying your email address...</p>
            </>
          )}
          {state === 'success' && (
            <>
              <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-500" />
              <h1 className="mt-4 text-lg font-semibold text-ink">Email verified</h1>
              <p className="mt-1.5 text-xs text-ink-muted">Your account is now fully verified.</p>
              <Link to="/login" className="mt-6 block">
                <Button className="w-full">Continue to CareerConnect</Button>
              </Link>
            </>
          )}
          {state === 'error' && (
            <>
              <XCircle className="mx-auto h-10 w-10 text-rose-500" />
              <h1 className="mt-4 text-lg font-semibold text-ink">Verification failed</h1>
              <p className="mt-1.5 text-xs text-ink-muted">{message}</p>
              <Link to="/login" className="mt-6 block">
                <Button variant="outline" className="w-full">Back to sign in</Button>
              </Link>
            </>
          )}
        </Card>
      </div>
    </div>
  );
}
