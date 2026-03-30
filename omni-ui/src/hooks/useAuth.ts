import { useState, useEffect } from 'react';

export interface AuthStatus {
  authenticated: boolean;
  email?: string;
}

export const useAuth = () => {
  const [status, setStatus] = useState<AuthStatus>({ authenticated: false });
  const [loading, setLoading] = useState(true);

  const checkAuth = async () => {
    try {
      const resp = await fetch('/api/v1/auth/status');
      if (resp.ok) {
        const data = await resp.json();
        setStatus(data);
      }
    } catch (err) {
      console.error('Failed to check auth status', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    checkAuth();
  }, []);

  const login = (providerId: string) => {
    // Redirect to the backend OAuth2 initiation endpoint
    window.location.href = `/oauth2/authorization/${providerId}`;
  };

  return { status, loading, login, checkAuth };
};
