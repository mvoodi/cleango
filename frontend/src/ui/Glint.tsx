/**
 * The "блик чистоты" motif: a four-pointed glint, the shine of a just-wiped surface. It appears
 * in the logo, on progress bars and in empty states; never as decoration for its own sake.
 */
export function Glint({ size = 16, className }: { size?: number; className?: string }) {
  return (
    <svg className={className} width={size} height={size} viewBox="0 0 16 16" aria-hidden>
      <path d="M8 0c.6 3.9 1.9 6.6 8 8-6.1 1.4-7.4 4.1-8 8-.6-3.9-1.9-6.6-8-8 6.1-1.4 7.4-4.1 8-8z" fill="currentColor" />
    </svg>
  );
}
