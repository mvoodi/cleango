import { useQuery } from '@tanstack/react-query';
import { catalogApi } from '@/api/catalog';
import { ApiError } from '@/api/http';

/** The active catalog; used by many screens, so it is cached for long. */
export function useServices() {
  return useQuery({ queryKey: ['catalog'], queryFn: catalogApi.services, staleTime: 5 * 60_000 });
}

export function serviceName(services: { id: number; name: string }[] | undefined, id: number): string {
  return services?.find((service) => service.id === id)?.name ?? '';
}

/** Field errors of a failed form submit, keyed by field name. */
export function fieldErrors(error: unknown): Record<string, string> {
  return error instanceof ApiError ? error.fields : {};
}

export function errorText(error: unknown): string | undefined {
  if (!error) return undefined;
  return error instanceof Error ? error.message : String(error);
}
