import React from 'react';
import { AlertTriangle, RotateCcw } from 'lucide-react';
import { Button } from './Button';

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<{ children: React.ReactNode }, State> {
  state: State = { hasError: false, message: '' };

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message || 'Unexpected rendering error' };
  }

  componentDidCatch(error: Error) {
    // Error captured by boundary fallback UI
    void error;
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="flex min-h-screen items-center justify-center bg-surface-subtle p-6">
          <div className="max-w-md rounded-2xl border border-line bg-surface p-8 text-center shadow-subtle">
            <AlertTriangle className="mx-auto h-9 w-9 text-rose-500" />
            <h1 className="mt-4 text-lg font-semibold text-ink">Something went wrong</h1>
            <p className="mt-2 text-xs text-ink-muted">{this.state.message}</p>
            <Button
              className="mt-6"
              onClick={() => {
                this.setState({ hasError: false, message: '' });
                window.location.href = '/';
              }}
            >
              <RotateCcw className="h-4 w-4" />
              Reload Application
            </Button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
