interface ThoughtProcessProps {
  message: string;
}

export const ThoughtProcess = ({ message }: ThoughtProcessProps) => (
  <div className="flex justify-start msg-enter">
    <div className="flex items-center gap-3 max-w-[80%]">
      {/* Avatar */}
      <div className="w-8 h-8 rounded-full flex-shrink-0 flex items-center justify-center
                      bg-gradient-to-br from-indigo-500/30 to-violet-500/30
                      border border-indigo-500/30 ring-2 ring-indigo-500/10">
        <svg className="w-4 h-4 text-indigo-400" viewBox="0 0 24 24" fill="none"
             stroke="currentColor" strokeWidth={1.8}>
          <path strokeLinecap="round" strokeLinejoin="round"
                d="M9.813 15.904L9 18.75l-.813-2.846a4.5 4.5 0 00-3.09-3.09L2.25
                   12l2.846-.813a4.5 4.5 0 003.09-3.09L9 5.25l.813 2.846a4.5 4.5
                   0 003.09 3.09L15.75 12l-2.846.813a4.5 4.5 0 00-3.09 3.09z" />
        </svg>
      </div>

      {/* Bubble */}
      <div className="glass rounded-2xl rounded-tl-sm px-5 py-3.5 flex items-center gap-4
                      shadow-lg shadow-black/30">
        {/* Typing dots */}
        <div className="flex items-center gap-1.5">
          <div className="typing-dot w-1.5 h-1.5 rounded-full bg-indigo-400" />
          <div className="typing-dot w-1.5 h-1.5 rounded-full bg-violet-400" />
          <div className="typing-dot w-1.5 h-1.5 rounded-full bg-blue-400" />
        </div>
        <span className="text-xs font-medium text-slate-400 italic">{message}</span>
      </div>
    </div>
  </div>
);

export default ThoughtProcess;
