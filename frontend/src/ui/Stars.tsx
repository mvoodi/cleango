import { Star } from 'lucide-react';
import { formatRating } from '@/lib/format';

/** A 1–5 rating input. */
export function StarInput({ value, onChange }: { value: number; onChange: (value: number) => void }) {
  return (
    <div className="stars stars--input" role="radiogroup" aria-label="Оценка">
      {[1, 2, 3, 4, 5].map((score) => (
        <button
          key={score}
          type="button"
          role="radio"
          aria-checked={value === score}
          aria-label={`${score}`}
          className={score <= value ? 'is-on' : ''}
          onClick={() => onChange(score)}
        >
          <Star size={28} />
        </button>
      ))}
    </div>
  );
}

/** A compact rating: star, value and the number of ratings. */
export function Rating({ value, count }: { value?: number | null; count?: number }) {
  return (
    <span className="rating">
      <Star size={14} aria-hidden className={value ? 'rating__star' : 'rating__star rating__star--empty'} />
      <span>{formatRating(value)}</span>
      {count !== undefined && <span className="muted">({count})</span>}
    </span>
  );
}
