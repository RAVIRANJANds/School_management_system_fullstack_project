import { useState } from 'react';
import { Card, Col, Form, Row, Table } from 'react-bootstrap';
import { useAsync } from '../../hooks/useAsync';
import { dashboardService } from '../../services/dashboardService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { formatDateTime } from '../../utils/format';

const EVENT_TYPES = ['STUDENT_REGISTERED', 'BOOK_ISSUED', 'BOOK_RETURNED', 'FEE_PAYMENT_COMPLETED'];

/** Every Kafka event consumed by the audit consumer group ends up here. */
export function AuditLogPage() {
  const [page, setPage] = useState(0);
  const [eventType, setEventType] = useState('');
  const { data, loading, error, reload } = useAsync(
    () => dashboardService.auditLogs({ page, size: 20, eventType }),
    [page, eventType],
  );

  return (
    <>
      <PageHeader title="Audit log" subtitle="Written by the Kafka audit consumer (school-audit-group)" />
      <Row className="mb-3">
        <Col md={4}>
          <Form.Select value={eventType} onChange={(e) => { setEventType(e.target.value); setPage(0); }}>
            <option value="">All event types</option>
            {EVENT_TYPES.map((t) => <option key={t}>{t}</option>)}
          </Form.Select>
        </Col>
      </Row>
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : (
          <Table hover responsive className="mb-0 small">
            <thead><tr><th>When</th><th>Event</th><th>Entity</th><th>Topic</th><th>Details</th></tr></thead>
            <tbody>
              {data?.content.map((a) => (
                <tr key={a.id}>
                  <td className="text-nowrap">{formatDateTime(a.createdAt)}</td>
                  <td><code>{a.eventType}</code></td>
                  <td>{a.entityType} #{a.entityId}</td>
                  <td className="text-muted">{a.sourceTopic}</td>
                  <td><code className="text-break" style={{ fontSize: '0.75rem' }}>{a.details}</code></td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />
    </>
  );
}
