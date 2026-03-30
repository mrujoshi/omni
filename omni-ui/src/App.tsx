import { useState } from 'react';
import ChatWindow from './components/ChatWindow'
import LoginPage from './components/LoginPage'
import { Sidebar } from './components/Sidebar'
import { useAuth } from './hooks/useAuth'
import { useConversations } from './hooks/useConversations'

function App() {
  const { status, loading: authLoading } = useAuth();
  const { 
    conversations, 
    activeConversationId, 
    createConversation, 
    deleteConversation, 
    selectConversation 
  } = useConversations();
  
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(false);

  if (authLoading) {
    return (
      <>
        <div className="omni-bg" />
        <div className="flex items-center justify-center min-h-screen w-full">
          <div className="flex flex-col items-center gap-4">
            <div className="relative w-14 h-14">
              <div className="absolute inset-0 rounded-full border-2 border-indigo-500/20" />
              <div className="absolute inset-0 rounded-full border-t-2 border-indigo-400 animate-spin" />
            </div>
            <span className="text-sm text-slate-500 tracking-widest uppercase font-medium">
              Loading…
            </span>
          </div>
        </div>
      </>
    );
  }

  return (
    <>
      {/* Animated mesh gradient — always in the background */}
      <div className="omni-bg" />

      <div className="flex items-center justify-center min-h-screen w-full p-4">
        {!status.authenticated ? (
          <LoginPage />
        ) : (
          <div className="flex w-full max-w-6xl gap-4 h-[90vh]">
            <Sidebar 
              conversations={conversations}
              activeId={activeConversationId}
              onSelect={selectConversation}
              onCreate={() => createConversation()}
              onDelete={deleteConversation}
              isCollapsed={isSidebarCollapsed}
              onToggleCollapse={() => setIsSidebarCollapsed(!isSidebarCollapsed)}
            />
            <ChatWindow 
              activeConversationId={activeConversationId}
              isSidebarCollapsed={isSidebarCollapsed}
              onToggleSidebar={() => setIsSidebarCollapsed(false)}
            />
          </div>
        )}
      </div>
    </>
  );
}

export default App
