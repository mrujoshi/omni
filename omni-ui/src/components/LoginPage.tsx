import { useEffect, useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { Mail, ShieldCheck, Zap, Lock, Sparkles } from 'lucide-react';

export default function LoginPage() {
  const { login } = useAuth();
  const [providers, setProviders] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetch('/api/v1/auth/providers')
      .then(r => r.ok ? r.json() : [])
      .then(setProviders)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const getProviderMeta = (id: string): { name: string; icon: React.ReactNode; color: string } => {
    switch (id.toLowerCase()) {
      case 'google':
        return {
          name: 'Google / Gmail',
          icon: (
            <svg viewBox="0 0 24 24" className="w-5 h-5 flex-shrink-0" fill="none">
              <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#4285F4"/>
              <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#34A853"/>
              <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z" fill="#FBBC05"/>
              <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#EA4335"/>
            </svg>
          ),
          color: 'hover:border-blue-500/40 hover:shadow-blue-500/10',
        };
      case 'outlook':
        return {
          name: 'Microsoft Outlook',
          icon: <Mail size={20} className="text-blue-400 flex-shrink-0" />,
          color: 'hover:border-blue-400/40 hover:shadow-blue-400/10',
        };
      default:
        return {
          name: id.charAt(0).toUpperCase() + id.slice(1),
          icon: <Mail size={20} className="text-indigo-400 flex-shrink-0" />,
          color: 'hover:border-indigo-500/40 hover:shadow-indigo-500/10',
        };
    }
  };

  return (
    <div className="w-full max-w-md mx-auto">
      {/* Card */}
      <div
        className="relative glass rounded-3xl overflow-hidden shadow-2xl shadow-black/60"
        style={{ animation: 'slide-up .5s cubic-bezier(.22,1,.36,1) both' }}
      >
        {/* Shimmer top line */}
        <div className="shimmer-line" />

        {/* Top gradient accent bar */}
        <div className="h-1 w-full bg-gradient-to-r from-indigo-500 via-violet-500 to-blue-500" />

        <div className="px-8 pt-8 pb-10 space-y-7">

          {/* ── Logo & Headline ── */}
          <div className="text-center space-y-3">
            <div className="inline-flex items-center justify-center w-16 h-16 rounded-2xl mb-2
                            bg-gradient-to-br from-indigo-500 to-violet-600
                            shadow-lg shadow-indigo-500/30 ring-1 ring-white/10">
              <ShieldCheck size={28} className="text-white" />
            </div>

            <h1 className="text-4xl font-extrabold tracking-tight gradient-text">
              OmniAgent
            </h1>
            <p className="text-slate-400 text-sm leading-relaxed">
              Your secure, AI-powered email companion.<br/>
              Intelligent. Private. Always on.
            </p>
          </div>

          {/* ── Feature chips ── */}
          <div className="grid grid-cols-3 gap-2">
            {[
              { icon: <Zap size={12} className="text-yellow-400" />, label: 'AI Summaries' },
              { icon: <Sparkles size={12} className="text-violet-400" />, label: 'Smart Reply' },
              { icon: <Lock size={12} className="text-emerald-400" />, label: 'Encrypted' },
            ].map(({ icon, label }) => (
              <div
                key={label}
                className="flex flex-col items-center gap-1.5 py-2.5 px-2 rounded-xl
                           bg-white/[0.03] border border-white/[0.06] text-center"
              >
                {icon}
                <span className="text-[10px] font-medium text-slate-400 leading-none">{label}</span>
              </div>
            ))}
          </div>

          {/* ── Divider ── */}
          <div className="flex items-center gap-3">
            <div className="flex-1 h-px bg-white/[0.06]" />
            <span className="text-[11px] font-semibold tracking-widest uppercase text-slate-600">
              Sign in with
            </span>
            <div className="flex-1 h-px bg-white/[0.06]" />
          </div>

          {/* ── Provider buttons ── */}
          <div className="space-y-3">
            {loading ? (
              <div className="flex justify-center py-6">
                <div className="relative w-10 h-10">
                  <div className="absolute inset-0 rounded-full border-2 border-indigo-500/20" />
                  <div className="absolute inset-0 rounded-full border-t-2 border-indigo-400 animate-spin" />
                </div>
              </div>
            ) : providers.length === 0 ? (
              <p className="text-center text-slate-500 text-sm py-4">
                No providers configured.
              </p>
            ) : (
              providers.map((p) => {
                const { name, icon, color } = getProviderMeta(p);
                return (
                  <button
                    key={p}
                    onClick={() => login(p)}
                    className={`btn-glow group relative flex items-center gap-3 w-full
                                px-5 py-3.5 rounded-2xl font-medium text-sm text-slate-200
                                bg-white/[0.04] border border-white/[0.08]
                                transition-all duration-200 hover:shadow-lg ${color}`}
                  >
                    {icon}
                    <span className="flex-1 text-left">Continue with {name}</span>
                    <svg
                      className="w-4 h-4 text-slate-600 group-hover:text-slate-400 transition-colors"
                      fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}
                    >
                      <path strokeLinecap="round" strokeLinejoin="round" d="M9 5l7 7-7 7" />
                    </svg>
                  </button>
                );
              })
            )}
          </div>

          {/* ── Footer ── */}
          <p className="text-center text-[10px] text-slate-600 leading-relaxed px-2">
            By signing in, you agree to our&nbsp;
            <span className="text-slate-500 underline decoration-dotted cursor-pointer">Terms</span>
            &nbsp;&amp;&nbsp;
            <span className="text-slate-500 underline decoration-dotted cursor-pointer">Privacy Policy</span>.
            <br />Your data is end-to-end encrypted.
          </p>
        </div>
      </div>

      {/* Below-card branding */}
      <p className="text-center text-[11px] text-slate-700 mt-5 tracking-wide">
        Powered by Vertex AI · Google Workspace
      </p>
    </div>
  );
}
