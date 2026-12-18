import { useNavigate } from 'react-router-dom';
import { CalendarClock, MapPin, Ruler, Star } from 'lucide-react';
import type { FeedItem, OrderSummary } from '@/api/types';
import { formatDateTime, formatDuration, formatMoney, formatRating } from '@/lib/format';
import { ru } from '@/i18n/ru';
import { OrderStatusPill } from '@/ui/Status';
import { KeyValue } from '@/ui/Layout';

/** Where the total comes from: base price, extra area, options. */
export function PriceBreakdown({ base, extraArea, options, total, duration }: {
  base: number; extraArea: number; options: number; total: number; duration?: number;
}) {
  return (
    <div className="price">
      <KeyValue items={[
        [ru.order.base, formatMoney(base)],
        ...(extraArea > 0 ? [[ru.order.extraArea, formatMoney(extraArea)] as [string, string]] : []),
        ...(options > 0 ? [[ru.order.optionsPrice, formatMoney(options)] as [string, string]] : []),
        ...(duration ? [[ru.order.duration, formatDuration(duration)] as [string, string]] : []),
      ]} />
      <div className="price__total">
        <span>{ru.order.summary}</span>
        <strong className="mono">{formatMoney(total)}</strong>
      </div>
    </div>
  );
}

/** A table of orders; a row opens the order. */
export function OrdersTable({ orders, linkPrefix = '/app/orders/', showCleaner = true }: {
  orders: OrderSummary[]; linkPrefix?: string; showCleaner?: boolean;
}) {
  const navigate = useNavigate();
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>{ru.order.number}</th>
            <th>{ru.order.when}</th>
            <th>{ru.order.where}</th>
            {showCleaner && <th>{ru.order.cleaner}</th>}
            <th>{ru.order.status}</th>
            <th style={{ textAlign: 'right' }}>{ru.order.price}</th>
          </tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.id} className="is-link" onClick={() => navigate(`${linkPrefix}${order.id}`)}>
              <td>
                <div className="cell-main">{order.serviceName}</div>
                <div className="cell-sub mono">{order.number} · {order.areaSquareMeters} {ru.common.sqm}</div>
              </td>
              <td className="mono">{formatDateTime(order.scheduledAt)}</td>
              <td>{order.district}</td>
              {showCleaner && <td>{order.cleanerName ?? <span className="muted">—</span>}</td>}
              <td><OrderStatusPill status={order.status} /></td>
              <td className="mono" style={{ textAlign: 'right' }}>{formatMoney(order.price)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** An order card in the feed: what, when, where, how much; the address stays hidden. */
export function FeedCard({ item, actions, highlight }: {
  item: FeedItem; actions?: React.ReactNode; highlight?: boolean;
}) {
  return (
    <article className={`feed-card ${highlight ? 'feed-card--offer' : ''}`}>
      <div className="feed-card__head">
        <div>
          <h3>{item.serviceName}</h3>
          <p className="cell-sub mono">{item.number}</p>
        </div>
        <strong className="feed-card__price mono">{formatMoney(item.price)}</strong>
      </div>
      <ul className="feed-card__facts">
        <li><CalendarClock size={16} aria-hidden /> {formatDateTime(item.scheduledAt)}, {formatDuration(item.durationMinutes)}</li>
        <li><MapPin size={16} aria-hidden /> {item.district}</li>
        <li><Ruler size={16} aria-hidden /> {item.areaSquareMeters} {ru.common.sqm}</li>
        {item.clientRating !== undefined && item.clientRating !== null && (
          <li><Star size={16} aria-hidden /> {ru.order.client}: {formatRating(item.clientRating)}</li>
        )}
      </ul>
      {item.options.length > 0 && (
        <div className="row">{item.options.map((option) => <span key={option} className="tag">{option}</span>)}</div>
      )}
      {item.comment && <p className="feed-card__comment">«{item.comment}»</p>}
      {actions && <div className="feed-card__actions">{actions}</div>}
    </article>
  );
}
