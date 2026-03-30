import { useState, useEffect, useCallback } from 'react';

export interface ConversationSummary {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
  messageCount: number;
}

export const useConversations = () => {
  const [conversations, setConversations] = useState<ConversationSummary[]>([]);
  const [activeConversationId, setActiveConversationId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const fetchConversations = useCallback(async () => {
    try {
      const resp = await fetch('/api/v1/conversations');
      if (resp.ok) {
        const data = await resp.json();
        setConversations(data);
        
        // If no active conversation, set the first one as active
        if (!activeConversationId && data.length > 0) {
          setActiveConversationId(data[0].id);
        }
      }
    } catch (err) {
      console.error('Failed to fetch conversations', err);
    } finally {
      setLoading(false);
    }
  }, [activeConversationId]);

  useEffect(() => {
    fetchConversations();
  }, [fetchConversations]);

  const createConversation = async (title?: string) => {
    try {
      const resp = await fetch('/api/v1/conversations', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title: title || 'New Conversation' }),
      });
      if (resp.ok) {
        const newConv = await resp.json();
        setConversations(prev => [newConv, ...prev]);
        setActiveConversationId(newConv.id);
        return newConv.id;
      }
    } catch (err) {
      console.error('Failed to create conversation', err);
    }
    return null;
  };

  const deleteConversation = async (id: string) => {
    try {
      const resp = await fetch(`/api/v1/conversations/${id}`, {
        method: 'DELETE',
      });
      if (resp.ok) {
        setConversations(prev => prev.filter(c => c.id !== id));
        if (activeConversationId === id) {
          setActiveConversationId(null);
        }
      }
    } catch (err) {
      console.error('Failed to delete conversation', err);
    }
  };

  const selectConversation = (id: string) => {
    setActiveConversationId(id);
  };

  return {
    conversations,
    activeConversationId,
    loading,
    createConversation,
    deleteConversation,
    selectConversation,
    refreshConversations: fetchConversations
  };
};
