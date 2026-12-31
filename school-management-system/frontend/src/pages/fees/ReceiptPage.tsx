import { Button, Card, Table } from 'react-bootstrap';
import { useNavigate, useParams } from 'react-router-dom';
import { useAsync } from '../../hooks/useAsync';
import { feeService } from '../../services/feeService';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatDateTime, formatMoney, humanize } from '../../utils/format';

/** Printable receipt - the print stylesheet in index.css hides the menus. */
export function ReceiptPage() {
  const paymentId = Number(useParams().paymentId);
  const navigate = useNavigate();
  const { data: r, loading, error, reload } = useAsync(() => feeService.receipt(paymentId), [paymentId]);

  if (loading) return <Loader />;
  if (error || !r) return <ErrorAlert message={error} onRetry={reload} />;

  return (
    <>
      <div className="d-flex justify-content-between mb-3 no-print">
        <Button variant="outline-secondary" onClick={() => navigate(-1)}>Back</Button>
        <Button onClick={() => window.print()}>Print receipt</Button>
      </div>
      <Card className="border-0 shadow-sm mx-auto" style={{ maxWidth: 640 }}>
        <Card.Body className="p-4">
          <div className="text-center mb-4">
            <h2 className="h4 mb-0">{r.schoolName}</h2>
            <div className="text-muted">Fee payment receipt</div>
          </div>
          <div className="d-flex justify-content-between mb-3 small">
            <span>Receipt no: <strong>{r.receiptNumber}</strong></span>
            <span>{formatDateTime(r.paymentDate)}</span>
          </div>
          <Table size="sm" bordered>
            <tbody>
              <tr><th>Student</th><td>{r.studentName} ({r.admissionNumber})</td></tr>
              <tr><th>Class</th><td>{r.className} - {r.sectionName}</td></tr>
              <tr><th>Fee</th><td>{r.feeDescription}</td></tr>
              <tr><th>Fee amount</th><td>{formatMoney(r.amountDue)}</td></tr>
              <tr className="table-success"><th>Paid now</th><td className="fw-bold">{formatMoney(r.amountPaidNow)}</td></tr>
              <tr><th>Total paid</th><td>{formatMoney(r.totalPaid)}</td></tr>
              <tr><th>Balance</th><td>{formatMoney(r.balance)} <StatusBadge status={r.feeStatus} /></td></tr>
              <tr><th>Method</th><td>{humanize(r.method)} · ref <code>{r.transactionRef}</code></td></tr>
              <tr><th>Recorded by</th><td>{r.recordedBy}</td></tr>
            </tbody>
          </Table>
          <p className="small text-muted text-center mb-0">This is a computer-generated receipt.</p>
        </Card.Body>
      </Card>
    </>
  );
}
