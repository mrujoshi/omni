import { useEffect, useRef, useState, useCallback } from 'react';
import { useAgentSocket } from '../hooks/useAgentSocket';
import { ThoughtProcess } from './ThoughtProcess';
import { ToastContainer, ToastData } from './Toast';
import ReactMarkdown from 'react-markdown';
import { Send, Bot, User, MailOpen, Sparkles, LogOut, PanelLeftOpen, MessageCircle } from 'lucide-react';

/** Maps backend error codes to user-friendly toast data */
function errorCodeToToast(code: string, message: string): Omit<ToastData, 'id'> {
  switch (code) {
    case 'RATE_LIMITED':
      return {
        severity: 'warning',
        title: 'Slow down!',
        message: message || "You're sending messages too fast. Wait a few seconds.",
        autoDismissMs: 5000,
      };
    case 'REAUTH_REQUIRED':
      return {
        severity: 'error',
        title: 'Session Expired',
        message: message || 'Your session expired. Please log in again.',
        action: {
          label: 'Log in',
          onClick: () => (window.location.href = '/oauth2/authorization/google'),
        },
        autoDismissMs: 15000,
      };
    case 'PROVIDER_THROTTLED':
      return {
        severity: 'info',
        title: 'High Demand',
        message: message || "We're experiencing high demand. Please try again in 30 seconds.",
        autoDismissMs: 8000,
      };
    default:
      return {
        severity: 'error',
        title: 'Something went wrong',
        message: message || 'An unexpected error occurred. Please try again.',
        autoDismissMs: 6000,
      };
  }
}

interface ChatWindowProps {
  activeConversationId: string | null;
  onToggleSidebar: () => void;
  isSidebarCollapsed: boolean;
}

export default function ChatWindow({ activeConversationId, onToggleSidebar, isSidebarCollapsed }: ChatWindowProps) {
  const { messages, status, progressMsg, sendMessage, errorInfo, clearError } =
    useAgentSocket(activeConversationId);
  const [input, setInput] = useState('');
  const [toasts, setToasts] = useState<ToastData[]>([]);
  const scrollRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  // Auto-scroll to bottom
  useEffect(() => {
    if (scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages, progressMsg]);

  // ── Show toast when errorInfo changes ─────────────────────────────
  useEffect(() => {
    if (errorInfo) {
      const toastData: ToastData = {
        id: `${errorInfo.code}-${Date.now()}`,
        ...errorCodeToToast(errorInfo.code, errorInfo.message),
      };
      setToasts((prev) => [...prev, toastData]);
      clearError();
    }
  }, [errorInfo, clearError]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const handleSend = (e?: React.FormEvent) => {
    e?.preventDefault();
    if (!input.trim() || status === 'THINKING' || status === 'EXECUTING' || !activeConversationId) return;
    sendMessage(input.trim());
    setInput('');
    inputRef.current?.focus();
  };

  const isIdle = status === 'IDLE' || status === 'READY';

  return (
    /* Outer centering shell */
    <div className="w-full flex-1 h-[90vh] min-h-[500px] max-h-[820px] flex flex-col transition-all duration-300">

      {/* ── Toast notifications ─────────────────────────────────────── */}
      <ToastContainer toasts={toasts} onDismiss={dismissToast} />

      {/* ── Glass card container ─────────────────────────────────────────── */}
      <div className="relative glass rounded-3xl overflow-hidden shadow-2xl shadow-black/60 flex flex-col flex-1">

        {/* Shimmer line */}
        <div className="shimmer-line" />

        {/* Top gradient accent bar */}
        <div className="h-1 w-full bg-gradient-to-r from-indigo-500 via-violet-500 to-blue-500 flex-shrink-0" />

        {/* ── Header ──────────────────────────────────────────────────────── */}
        <header className="flex-shrink-0 px-5 py-3.5 flex items-center justify-between
                           border-b border-white/[0.05] bg-white/[0.02]">
          {/* Left: brand */}
          <div className="flex items-center gap-3">
            {/* Sidebar toggle button (visible if sidebar is collapsed) */}
            {isSidebarCollapsed && (
              <button
                onClick={onToggleSidebar}
                className="p-1.5 mr-1 rounded-lg text-slate-500 hover:text-slate-300
                           hover:bg-white/[0.06] transition-colors"
              >
                <PanelLeftOpen size={18} />
              </button>
            )}

            <div className="w-9 h-9 rounded-xl flex items-center justify-center
                            bg-gradient-to-br from-indigo-500 to-violet-600
                            shadow-md shadow-indigo-500/30 ring-1 ring-white/10">
              <Bot size={18} className="text-white" />
            </div>
            <div>
              <h1 className="font-bold text-sm tracking-tight gradient-text">OmniAgent</h1>
              <p className="text-[10px] text-slate-500 font-medium">AI Email Assistant</p>
            </div>
          </div>

          {/* Right: status */}
          <div className="flex items-center gap-2.5">
            {isIdle ? (
              <div className="flex items-center gap-1.5">
                <div className="w-2 h-2 rounded-full bg-emerald-400 pulse-dot" />
                <span className="text-[11px] font-semibold text-emerald-400 tracking-wide uppercase">Online</span>
              </div>
            ) : (
              <div className="flex items-center gap-1.5">
                <div className="w-2 h-2 rounded-full bg-amber-400 animate-pulse" />
                <span className="text-[11px] font-semibold text-amber-400 tracking-wide uppercase">Thinking</span>
              </div>
            )}
            <div className="w-px h-4 bg-white/10" />
            <button
              title="Sign out"
              onClick={() => window.location.href = '/logout'}
              className="p-1.5 rounded-lg text-slate-600 hover:text-slate-300
                         hover:bg-white/[0.06] transition-colors"
            >
              <LogOut size={15} />
            </button>
          </div>
        </header>

        {/* ── Message Feed ────────────────────────────────────────────────── */}
        <main
          ref={scrollRef}
          className="flex-1 overflow-y-auto px-5 py-5 space-y-5 scroll-smooth custom-scrollbar"
        >
          {!activeConversationId ? (
            /* Not Selected State */
            <div className="h-full flex flex-col items-center justify-center text-center space-y-4">
              <MessageCircle size={40} className="text-slate-700 opacity-20" />
              <p className="text-slate-500 text-sm italic">Select or create a chat to begin</p>
            </div>
          ) : messages.length === 0 ? (
            /* Selected but Empty State */
            <div className="h-full flex flex-col items-center justify-center text-center space-y-6 py-10 select-none">
              <div className="relative">
                <div className="absolute inset-0 rounded-3xl bg-indigo-500/20 blur-2xl scale-110" />
                <div className="relative w-20 h-20 rounded-3xl flex items-center justify-center
                                bg-gradient-to-br from-indigo-500 to-violet-600
                                shadow-2xl shadow-indigo-500/30 ring-1 ring-white/20">
                  <Sparkles size={32} className="text-white" />
                </div>
              </div>

              <div className="space-y-2">
                <h2 className="text-xl font-bold gradient-text">How can I help?</h2>
                <p className="text-sm text-slate-500 max-w-xs leading-relaxed">
                  Ask me to summarise your inbox, find emails, read messages, or delete entire categories.
                </p>
              </div>

              <div className="flex flex-wrap gap-2 justify-center max-w-sm">
                {[
                  { label: '📬 Show last 5 emails', prompt: 'Show me the last 5 emails from my inbox' },
                  { label: '🗑️ Clean promotions', prompt: 'Delete all promotional emails' },
                  { label: '📖 Read latest email', prompt: 'Read the body of my latest email' },
                ].map(({ label, prompt }) => (
                  <button
                    key={label}
                    onClick={() => { setInput(prompt); inputRef.current?.focus(); }}
                    className="px-3 py-1.5 text-xs font-medium rounded-full
                               border border-white/[0.08] text-slate-400
                               hover:border-indigo-500/40 hover:text-slate-200
                               hover:bg-indigo-500/10 transition-all duration-200"
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            /* Active Message List */
            <>
              {messages.map((m, i) => {
                const isUser = m.role === 'user';
                return (
                  <div
                    key={i}
                    className={`flex gap-2.5 msg-enter ${isUser ? 'justify-end' : 'justify-start'}`}
                  >
                    {!isUser && (
                      <div className="w-8 h-8 rounded-full flex-shrink-0 flex items-center justify-center
                                      bg-gradient-to-br from-indigo-500/30 to-violet-500/30
                                      border border-indigo-500/30 ring-2 ring-indigo-500/10 self-end">
                        <Bot size={15} className="text-indigo-300" />
                      </div>
                    )}

                    <div className={`max-w-[78%] ${isUser ? 'items-end' : 'items-start'} flex flex-col gap-1`}>
                      <div className={`px-4 py-3 text-sm leading-relaxed shadow-lg ${
                        isUser
                          ? 'bg-gradient-to-br from-indigo-600 to-violet-600 text-white rounded-2xl rounded-br-sm shadow-indigo-500/20'
                          : 'glass rounded-2xl rounded-bl-sm text-slate-200 shadow-black/30'
                      }`}>
                        {isUser ? (
                          <p>{m.content}</p>
                        ) : (
                          <div className="ai-prose">
                            <ReactMarkdown>{m.content}</ReactMarkdown>
                          </div>
                        )}
                      </div>
                    </div>

                    {isUser && (
                      <div className="w-8 h-8 rounded-full flex-shrink-0 flex items-center justify-center
                                      bg-gradient-to-br from-indigo-600 to-violet-600
                                      shadow-md shadow-indigo-500/30 self-end">
                        <User size={15} className="text-white" />
                      </div>
                    )}
                  </div>
                );
              })}

              {(status === 'THINKING' || status === 'EXECUTING') && (
                <ThoughtProcess message={progressMsg || 'OmniAgent is thinking…'} />
              )}
            </>
          )}
        </main>

        {/* ── Input Bar ───────────────────────────────────────────────────── */}
        <footer className="flex-shrink-0 px-5 pb-5 pt-3 border-t border-white/[0.05] bg-white/[0.02]">
          <form 
            onSubmit={handleSend}
            className="flex items-center gap-3
                          bg-white/[0.04] rounded-2xl border border-white/[0.08]
                          px-3 py-2
                          focus-within:border-indigo-500/50
                          focus-within:shadow-[0_0_0_3px_rgba(99,102,241,.12)]
                          transition-all duration-200"
          >

            <MailOpen size={17} className="text-slate-600 flex-shrink-0 ml-1" />

            <input
              ref={inputRef}
              className="flex-1 bg-transparent border-none outline-none
                         text-sm text-slate-100 placeholder:text-slate-600
                         py-1 font-normal"
              placeholder="Ask OmniAgent anything about your inbox…"
              value={input}
              onChange={e => setInput(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && handleSend(e)}
              disabled={!isIdle || !activeConversationId}
            />

            <button
              type="submit"
              disabled={!input.trim() || !isIdle || !activeConversationId}
              className="flex-shrink-0 w-8 h-8 rounded-xl flex items-center justify-center
                         bg-gradient-to-br from-indigo-500 to-violet-600
                         text-white shadow-md shadow-indigo-500/30
                         hover:shadow-indigo-500/50 hover:scale-105
                         disabled:opacity-30 disabled:scale-100 disabled:shadow-none
                         transition-all duration-200"
            >
              <Send size={14} />
            </button>
          </form>

          <p className="text-center text-[10px] text-slate-700 mt-2.5">
            OmniAgent may make mistakes. Always verify important emails.
          </p>
        </footer>
      </div>
    </div>
  );
}
