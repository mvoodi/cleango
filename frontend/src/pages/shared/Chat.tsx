import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Lock, Send } from 'lucide-react';
import type { TicketMessage } from '@/api/types';
import { Button } from '@/ui/Button';
import { Checkbox } from '@/ui/Field';
import { formatDateTime } from '@/lib/format';
import { ru } from '@/i18n/ru';

/** A ticket conversation. Support messages sit on the left, the viewer's on the right. */
export function Chat({ messages, myId, onSend, sending, allowInternal, disabled }: {
  messages: TicketMessage[]; myId?: number; onSend: (text: string, internal: boolean) => void;
  sending?: boolean; allowInternal?: boolean; disabled?: boolean;
}) {
  const [text, setText] = useState('');
  const [internal, setInternal] = useState(false);
  const end = useRef<HTMLDivElement>(null);
  useEffect(() => {
    end.current?.scrollIntoView({ block: 'nearest' });
  }, [messages.length]);

  function submit(event: FormEvent) {
    event.preventDefault();
    if (!text.trim()) return;
    onSend(text.trim(), internal);
    setText('');
  }

  return (
    <div className="chat">
      <div className="chat__messages">
        {messages.map((message) => {
          const mine = message.authorId === myId;
          const author = mine ? ru.support.you : message.authorId === undefined || message.authorId === null
            ? ru.support.system
            : message.fromSupport && !allowInternal ? ru.support.supportName : message.authorName;
          return (
            <div key={message.id} className={`bubble ${mine ? 'bubble--mine' : ''} ${message.internal ? 'bubble--internal' : ''}`}>
              <div className="bubble__meta">
                {message.internal && <Lock size={12} aria-hidden />}
                <span>{author}</span>
                <span>{formatDateTime(message.createdAt)}</span>
              </div>
              <p>{message.text}</p>
            </div>
          );
        })}
        <div ref={end} />
      </div>
      {!disabled && (
        <form className="chat__form" onSubmit={submit}>
          <textarea className="input input--area" rows={2} placeholder={ru.support.placeholder} value={text}
            onChange={(event) => setText(event.target.value)}
            onKeyDown={(event) => { if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) submit(event); }} />
          <div className="row row--between">
            {allowInternal ? (
              <Checkbox label={ru.support.internal} description={ru.support.internalHint} checked={internal} onChange={setInternal} />
            ) : <span />}
            <Button type="submit" icon={<Send size={16} />} loading={sending} disabled={!text.trim()}>{ru.common.send}</Button>
          </div>
        </form>
      )}
    </div>
  );
}
