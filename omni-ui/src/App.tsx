import ChatWindow from './components/ChatWindow'
import LoginPage from './components/LoginPage'
import { useAuth } from './hooks/useAuth'

function App() {
  const { status, loading } = useAuth();

  return (
    <>
      {/* Animated mesh gradient — always in the background */}
      <div className="omni-bg" />

      {loading ? (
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
      ) : (
        <div className="flex items-center justify-center min-h-screen w-full p-4">
          {status.authenticated ? <ChatWindow /> : <LoginPage />}
        </div>
      )}
    </>
  )
}

export default App
