import { Badge } from 'react-bootstrap';
import { humanize } from '../../utils/format';

const COLORS: Record<string, string> = {
  ACTIVE: 'success', PAID: 'success', PRESENT: 'success', RETURNED: 'secondary',
  PENDING: 'warning', PARTIALLY_PAID: 'info', LATE: 'warning', LEAVE: 'info', ON_LEAVE: 'warning',
  ISSUED: 'primary', MAINTENANCE: 'warning',
  OVERDUE: 'danger', ABSENT: 'danger', INACTIVE: 'secondary', RESIGNED: 'secondary',
  GRADUATED: 'dark', TRANSFERRED: 'secondary',
};

export function StatusBadge({ status }: { status: string | null | undefined }) {
  if (!status) return <Badge bg="light" text="dark">Not marked</Badge>;
  return <Badge bg={COLORS[status] ?? 'secondary'}>{humanize(status)}</Badge>;
}
