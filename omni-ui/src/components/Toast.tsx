import { useEffect, useState } from 'react';
import { AlertTriangle, XCircle, Info, X, LogIn } from 'lucide-react';

export interface ToastData {
  id: string;
  severity: 'error' | 'warning' | 'info';
  title: string;
  message: string;
  action?: {
    label: string;
    onClick: () => void;
  };
  autoDismissMs?: number;
}

interface ToastProps {
  toast: ToastData;
  onDismiss: (id: string) => void;
}

const SEVERITY_CONFIG = {
  error: {
    icon: XCircle,
    bgClass: 'toast-error',
    iconColor: '#f87171',
  },
  warning: {
    icon: AlertTriangle,
    bgClass: 'toast-warning',
    iconColor: '#fbbf24',
  },
  info: {
    icon: Info,
    bgClass: 'toast-info',
    iconColor: '#60a5fa',
  },
};

function ToastItem({ toast, onDismiss }: ToastProps) {
  const [exiting, setExiting] = useState(false);
  const config = SEVERITY_CONFIG[toast.severity];
  const Icon = config.icon;

  useEffect(() => {
    const ms = toast.autoDismissMs ?? 6000;
    const exitTimer = setTimeout(() => setExiting(true), ms - 400);
    const removeTimer = setTimeout(() => onDismiss(toast.id), ms);
    return () => {
      clearTimeout(exitTimer);
      clearTimeout(removeTimer);
    };
  }, [toast.id, toast.autoDismissMs, onDismiss]);

  return (
    <div className={`toast-item ${config.bgClass} ${exiting ? 'toast-exit' : 'toast-enter'}`}>
      <div className="toast-icon">
        <Icon size={18} color={config.iconColor} />
      </div>
      <div className="toast-body">
        <p className="toast-title">{toast.title}</p>
        <p className="toast-message">{toast.message}</p>
        {toast.action && (
          <button className="toast-action" onClick={toast.action.onClick}>
            <LogIn size={12} />
            {toast.action.label}
          </button>
        )}
      </div>
      <button className="toast-close" onClick={() => onDismiss(toast.id)}>
        <X size={14} />
      </button>
    </div>
  );
}

interface ToastContainerProps {
  toasts: ToastData[];
  onDismiss: (id: string) => void;
}

export function ToastContainer({ toasts, onDismiss }: ToastContainerProps) {
  if (toasts.length === 0) return null;

  return (
    <div className="toast-container">
      {toasts.map((t) => (
        <ToastItem key={t.id} toast={t} onDismiss={onDismiss} />
      ))}
    </div>
  );
}
