import { Client } from '@stomp/stompjs';
import { useState, useEffect, useCallback } from 'react';

export interface Message {
  role: 'user' | 'assistant';
  content: string;
}

export type AgentStatus = 'IDLE' | 'THINKING' | 'EXECUTING' | 'READY';

export const useAgentSocket = (sessionId: string) => {
  const [messages, setMessages] = useState<Message[]>([]);
  const [status, setStatus] = useState<AgentStatus>('IDLE');
  const [progressMsg, setProgressMsg] = useState('');
  const [stompClient, setStompClient] = useState<Client | null>(null);

  useEffect(() => {
    const client = new Client({
      brokerURL: 'ws://localhost:8080/ws-agent',
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        console.log('Connected to OmniAgent WebSocket');
        setStatus('IDLE');
        
        client.subscribe(`/topic/progress/${sessionId}`, (message) => {
          const update = JSON.parse(message.body);
          setStatus(update.status);
          setProgressMsg(update.message || update.progressMsg || '');
          
          if (update.status === 'READY' && update.finalResponse) {
            setMessages(prev => [...prev, { role: 'assistant', content: update.finalResponse }]);
            setStatus('IDLE');
          }
        });
      },
      onDisconnect: () => {
        console.log('Disconnected from OmniAgent WebSocket');
        setStatus('IDLE');
      }
    });

    client.activate();
    setStompClient(client);

    return () => {
      client.deactivate();
    };
  }, [sessionId]);

  const sendMessage = useCallback((content: string) => {
    if (stompClient?.connected) {
      // Optimistic UI
      setMessages(prev => [...prev, { role: 'user', content }]);
      
      stompClient.publish({
        destination: `/app/chat/${sessionId}`,
        body: JSON.stringify({ content })
      });
      
      setStatus('THINKING');
    } else {
      console.error('WebSocket not connected');
    }
  }, [stompClient, sessionId]);

  return { messages, status, progressMsg, sendMessage };
};
