import { useState } from 'react';
import { Badge, Button, Card, ListGroup } from 'react-bootstrap';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { dashboardService } from '../../services/dashboardService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { formatDateTime } from '../../utils/format';
import { getErrorMessage } from '../../utils/errors';

/** Notifications are written by the Kafka NotificationEventConsumer. */
export function NotificationsPage() {
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useAsync(() => dashboardService.notifications({ page, size: 15 }), [page]);

  const markRead = async (id: number) => {
    try {
      await dashboardService.markRead(id);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="Notifications" subtitle="Generated asynchronously from Kafka events" />
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.content.length ? <EmptyState message="No notifications." /> : (
          <ListGroup variant="flush">
            {data.content.map((n) => (
              <ListGroup.Item key={n.id} className="d-flex justify-content-between align-items-start gap-3">
                <div>
                  <div className="fw-semibold">
                    {!n.read && <Badge bg="primary" className="me-2">new</Badge>}
                    {n.title} <Badge bg="light" text="dark">{n.recipientType.toLowerCase()}</Badge>
                  </div>
                  <div className="text-muted small">{n.message}</div>
                  <div className="small text-muted">{formatDateTime(n.createdAt)}</div>
                </div>
                {!n.read && <Button size="sm" variant="outline-secondary" onClick={() => markRead(n.id)}>Mark read</Button>}
              </ListGroup.Item>
            ))}
          </ListGroup>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />
    </>
  );
}
