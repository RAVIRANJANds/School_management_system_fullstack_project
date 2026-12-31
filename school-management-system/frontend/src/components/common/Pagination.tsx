import { Pagination as BsPagination } from 'react-bootstrap';
import type { PageResponse } from '../../types/api';

/** Spring pages are 0-based; we show 1-based numbers to humans. */
export function Pagination<T>({ page, onChange }: { page: PageResponse<T> | null; onChange: (page: number) => void }) {
  if (!page || page.totalPages <= 1) return null;
  const current = page.page;
  const start = Math.max(0, current - 2);
  const end = Math.min(page.totalPages - 1, current + 2);
  const numbers = Array.from({ length: end - start + 1 }, (_, i) => start + i);

  return (
    <div className="d-flex justify-content-between align-items-center mt-3">
      <small className="text-muted">
        Page {current + 1} of {page.totalPages} · {page.totalElements} records
      </small>
      <BsPagination className="mb-0" size="sm">
        <BsPagination.Prev disabled={page.first} onClick={() => onChange(current - 1)} />
        {numbers.map((n) => (
          <BsPagination.Item key={n} active={n === current} onClick={() => onChange(n)}>
            {n + 1}
          </BsPagination.Item>
        ))}
        <BsPagination.Next disabled={page.last} onClick={() => onChange(current + 1)} />
      </BsPagination>
    </div>
  );
}
