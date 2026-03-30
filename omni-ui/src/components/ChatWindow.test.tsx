import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import ChatWindow from './ChatWindow';

// Mock the hook we haven't built yet
vi.mock('../hooks/useAgentSocket', () => ({
  useAgentSocket: vi.fn(() => ({
    messages: [],
    status: 'IDLE',
    progressMsg: '',
    sendMessage: vi.fn()
  }))
}));

vi.mock('react-markdown', () => ({
  default: ({ children }: { children: string }) => <div>{children}</div>
}));

import { useAgentSocket } from '../hooks/useAgentSocket';

describe('ChatWindow', () => {
  it('renders and shows welcome message', () => {
    render(<ChatWindow />);
    expect(screen.getByText(/How can I help you today/i)).toBeInTheDocument();
  });

  it('shows thinking indicator when status is THINKING', () => {
    (useAgentSocket as any).mockReturnValue({
      messages: [],
      status: 'THINKING',
      progressMsg: 'OmniAgent is thinking...'
    });

    render(<ChatWindow />);
    expect(screen.getByText(/OmniAgent is thinking/i)).toBeInTheDocument();
  });

  it('updates message list when messages are received', () => {
    (useAgentSocket as any).mockReturnValue({
      messages: [{ role: 'assistant', content: 'Hello from LLM' }],
      status: 'IDLE',
      progressMsg: ''
    });

    render(<ChatWindow />);
    expect(screen.getByText(/Hello from LLM/i)).toBeInTheDocument();
  });
});
