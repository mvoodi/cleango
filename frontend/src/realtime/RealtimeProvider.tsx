import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useQueryClient } from '@tanstack/react-query';
import { useAuth } from '@/auth/AuthProvider';
import { session } from '@/auth/session';
import type { NotificationPush, OrderUpdatePush } from '@/api/types';
import { useToast } from '@/ui/Toast';

interface RealtimeState {
  /** False while the connection is being restored. */
  connected: boolean;
}

const RealtimeContext = createContext<RealtimeState>({ connected: true });

/**
 * Keeps one STOMP connection over SockJS for the signed-in user. Pushes do not carry whole
 * objects: they tell which data changed, and React Query fetches it again over REST. After a
 * reconnect everything is refetched, so nothing missed while offline stays stale.
 */
export function RealtimeProvider({ children }: { children: ReactNode }) {
  const { signedIn, profile } = useAuth();
  const queryClient = useQueryClient();
  const toast = useToast();
  const [connected, setConnected] = useState(true);
  const wasConnected = useRef(false);
  const userId = profile?.id;
  const listensToFeed = profile?.roles.some((role) => role === 'CLEANER' || role === 'COMPANY_ADMIN') ?? false;

  useEffect(() => {
    if (!signedIn || userId === undefined) {
      return undefined;
    }
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      beforeConnect: (self) => {
        self.connectHeaders = { Authorization: `Bearer ${session.tokens?.accessToken ?? ''}` };
      },
    });

    client.onConnect = () => {
      setConnected(true);
      if (wasConnected.current) {
        queryClient.invalidateQueries();
      }
      wasConnected.current = true;

      client.subscribe('/user/queue/notifications', (message: IMessage) => {
        const push = JSON.parse(message.body) as NotificationPush;
        queryClient.setQueryData(['notifications', 'unread'], { count: push.unreadCount });
        queryClient.invalidateQueries({ queryKey: ['notifications', 'list'] });
        if (push.notification.type === 'APPLICATION') {
          // An approved application adds a role, so the menu must change at once.
          queryClient.invalidateQueries({ queryKey: ['me'] });
        }
        toast(push.notification.title, 'info');
      });
      client.subscribe('/user/queue/orders', (message: IMessage) => {
        const push = JSON.parse(message.body) as OrderUpdatePush;
        queryClient.invalidateQueries({ queryKey: ['order', push.orderId] });
        queryClient.invalidateQueries({ queryKey: ['orders'] });
      });
      client.subscribe('/user/queue/support', () => {
        queryClient.invalidateQueries({ queryKey: ['tickets'] });
      });
      if (listensToFeed) {
        client.subscribe('/topic/feed', () => {
          queryClient.invalidateQueries({ queryKey: ['orders', 'feed'] });
        });
      }
    };
    client.onWebSocketClose = () => {
      if (wasConnected.current) {
        setConnected(false);
      }
    };
    client.activate();

    return () => {
      wasConnected.current = false;
      setConnected(true);
      void client.deactivate();
    };
  }, [signedIn, userId, listensToFeed, queryClient, toast]);

  return <RealtimeContext.Provider value={{ connected }}>{children}</RealtimeContext.Provider>;
}

export function useRealtime(): RealtimeState {
  return useContext(RealtimeContext);
}
