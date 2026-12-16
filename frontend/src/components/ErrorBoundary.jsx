import React from 'react';

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen bg-cream-50 flex items-center justify-center p-6">
          <div className="max-w-md w-full bg-white rounded-3xl border border-cream-200 shadow-sm p-8 text-center space-y-4">
            <h1 className="text-2xl font-bold text-slate-900">Something Went Wrong</h1>
            <p className="text-slate-600">
              An unexpected display issue occurred. Please reload the page to continue safely.
            </p>
            <button
              type="button"
              onClick={() => window.location.assign('/')}
              className="min-h-[48px] px-6 py-3 rounded-xl bg-sage-600 hover:bg-sage-700 text-white font-semibold"
            >
              Return Home
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
