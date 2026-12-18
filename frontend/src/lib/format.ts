const TIME_ZONE = 'Asia/Bishkek';

const money = new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 0 });
const dateTime = new Intl.DateTimeFormat('ru-RU', {
  timeZone: TIME_ZONE,
  day: 'numeric',
  month: 'long',
  hour: '2-digit',
  minute: '2-digit',
});
const dateOnly = new Intl.DateTimeFormat('ru-RU', { timeZone: TIME_ZONE, day: 'numeric', month: 'long', year: 'numeric' });
const timeOnly = new Intl.DateTimeFormat('ru-RU', { timeZone: TIME_ZONE, hour: '2-digit', minute: '2-digit' });
const relative = new Intl.RelativeTimeFormat('ru-RU', { numeric: 'auto' });

export function formatMoney(value: number | undefined | null): string {
  return value === undefined || value === null ? '—' : `${money.format(value)} сом`;
}

export function formatDateTime(iso: string | undefined): string {
  return iso ? dateTime.format(new Date(iso)) : '—';
}

export function formatDate(iso: string | undefined): string {
  return iso ? dateOnly.format(new Date(iso)) : '—';
}

export function formatTime(iso: string): string {
  return timeOnly.format(new Date(iso));
}

export function formatDuration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  if (hours === 0) {
    return `${rest} мин`;
  }
  return rest === 0 ? `${hours} ч` : `${hours} ч ${rest} мин`;
}

export function formatRating(value: number | undefined | null): string {
  return value === undefined || value === null ? '—' : value.toFixed(1).replace('.', ',');
}

/** "5 минут назад", "вчера" and so on. */
export function formatAgo(iso: string): string {
  const seconds = Math.round((new Date(iso).getTime() - Date.now()) / 1000);
  const abs = Math.abs(seconds);
  if (abs < 60) return relative.format(seconds, 'second');
  if (abs < 3600) return relative.format(Math.round(seconds / 60), 'minute');
  if (abs < 86400) return relative.format(Math.round(seconds / 3600), 'hour');
  return relative.format(Math.round(seconds / 86400), 'day');
}

/** Years between the birth date and today. */
export function ageOf(birthDate: string): number {
  const born = new Date(birthDate);
  const now = new Date();
  let age = now.getFullYear() - born.getFullYear();
  const beforeBirthday = now.getMonth() < born.getMonth()
    || (now.getMonth() === born.getMonth() && now.getDate() < born.getDate());
  if (beforeBirthday) age -= 1;
  return age;
}

/** Combines a date (YYYY-MM-DD) and time (HH:mm) in Bishkek time (UTC+6) into an ISO instant. */
export function bishkekInstant(date: string, time: string): string {
  return new Date(`${date}T${time}:00+06:00`).toISOString();
}

/** Today's date in Bishkek as YYYY-MM-DD. */
export function bishkekToday(offsetDays = 0): string {
  const shifted = new Date(Date.now() + 6 * 3600 * 1000 + offsetDays * 86400 * 1000);
  return shifted.toISOString().slice(0, 10);
}
