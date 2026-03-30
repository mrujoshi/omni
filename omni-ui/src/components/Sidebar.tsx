import { MessageSquare, Plus, Trash2, ChevronLeft, ChevronRight, MessageCircle } from 'lucide-react';
import { ConversationSummary } from '../hooks/useConversations';
import { useState } from 'react';

interface SidebarProps {
  conversations: ConversationSummary[];
  activeId: string | null;
  onSelect: (id: string) => void;
  onCreate: () => void;
  onDelete: (id: string) => void;
  isCollapsed: boolean;
  onToggleCollapse: () => void;
}

export function Sidebar({
  conversations,
  activeId,
  onSelect,
  onCreate,
  onDelete,
  isCollapsed,
  onToggleCollapse
}: SidebarProps) {
  const [hoveredId, setHoveredId] = useState<string | null>(null);

  return (
    <aside className={`sidebar glass h-[90vh] min-h-[500px] max-h-[820px] rounded-3xl overflow-hidden transition-all duration-300 flex flex-col ${isCollapsed ? 'w-20' : 'w-72'}`}>
      
      {/* Sidebar Header */}
      <div className="p-4 border-b border-white/[0.05] flex items-center justify-between">
        {!isCollapsed && <h2 className="text-sm font-bold gradient-text">Conversations</h2>}
        <button 
          onClick={onToggleCollapse}
          className="p-1.5 rounded-lg text-slate-500 hover:text-slate-300 hover:bg-white/[0.06] transition-colors"
        >
          {isCollapsed ? <ChevronRight size={18} /> : <ChevronLeft size={18} />}
        </button>
      </div>

      {/* New Conversation Button */}
      <div className="p-4">
        <button
          onClick={onCreate}
          className={`flex items-center gap-3 w-full py-2.5 rounded-xl font-medium text-xs
                     bg-gradient-to-br from-indigo-500 to-violet-600 text-white shadow-md shadow-indigo-500/20
                     hover:shadow-indigo-500/40 hover:scale-[1.02] active:scale-[0.98] transition-all
                     ${isCollapsed ? 'justify-center px-0' : 'px-4'}`}
        >
          <Plus size={16} />
          {!isCollapsed && <span>New Chat</span>}
        </button>
      </div>

      {/* Conversations List */}
      <div className="flex-1 overflow-y-auto px-4 pb-4 space-y-2 custom-scrollbar">
        {conversations.map((conv) => {
          const isActive = conv.id === activeId;
          return (
            <div
              key={conv.id}
              className={`group relative flex items-center gap-3 rounded-xl cursor-pointer transition-all duration-200
                         ${isActive ? 'bg-indigo-500/20 border-indigo-500/30' : 'hover:bg-white/[0.05] border-transparent'}
                         border p-3 ${isCollapsed ? 'justify-center' : ''}`}
              onClick={() => onSelect(conv.id)}
              onMouseEnter={() => setHoveredId(conv.id)}
              onMouseLeave={() => setHoveredId(null)}
            >
              <div className={`flex-shrink-0 ${isActive ? 'text-indigo-400' : 'text-slate-500'}`}>
                <MessageSquare size={16} />
              </div>

              {!isCollapsed && (
                <div className="flex-1 min-w-0 mr-1">
                  <p className={`text-xs font-medium truncate ${isActive ? 'text-white' : 'text-slate-400'}`}>
                    {conv.title}
                  </p>
                  <p className="text-[10px] text-slate-600 mt-0.5">
                    {conv.messageCount} messages
                  </p>
                </div>
              )}

              {/* Delete Button */}
              {!isCollapsed && hoveredId === conv.id && (
                <button
                  onClick={(e) => {
                    e.stopPropagation();
                    if(confirm('Delete conversation?')) onDelete(conv.id);
                  }}
                  className="p-1 rounded-md text-slate-600 hover:text-red-400 hover:bg-red-500/10 transition-colors"
                >
                  <Trash2 size={12} />
                </button>
              )}
            </div>
          );
        })}

        {conversations.length === 0 && !isCollapsed && (
          <div className="text-center py-10">
            <MessageCircle size={24} className="mx-auto text-slate-700 mb-3 opacity-20" />
            <p className="text-[11px] text-slate-600 italic">No history yet</p>
          </div>
        )}
      </div>

      {/* Sidebar Footer */}
      {!isCollapsed && (
        <div className="p-4 border-t border-white/[0.05] bg-white/[0.02]">
           <div className="flex items-center gap-3 opacity-60">
             <div className="w-2 h-2 rounded-full bg-emerald-400 shadow-sm shadow-emerald-400/50" />
             <span className="text-[10px] font-semibold text-slate-500 tracking-wider uppercase">History: 30 Days</span>
           </div>
        </div>
      )}
    </aside>
  );
}
