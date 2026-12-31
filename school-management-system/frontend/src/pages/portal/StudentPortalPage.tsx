import { useState } from 'react';
import { Button, Card, Col, Row, Table } from 'react-bootstrap';
import { useAsync } from '../../hooks/useAsync';
import { studentService } from '../../services/studentService';
import { feeService } from '../../services/feeService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { StatCard } from '../../components/common/StatCard';
import { StatusBadge } from '../../components/common/StatusBadge';
import { StudentRecordTabs } from '../students/StudentDetailPage';
import { PaymentModal } from '../fees/PaymentModal';
import type { Fee } from '../../types/models';
import { formatDate, formatMoney } from '../../utils/format';

/** The STUDENT role's home page: own profile, fees (with simulated online payment), attendance, library, bus. */
export function StudentPortalPage() {
  const { data: me, loading, error, reload } = useAsync(() => studentService.me(), []);
  const fees = useAsync(() => (me ? feeService.studentFees(me.id) : Promise.resolve([] as Fee[])), [me?.id]);
  const [paying, setPaying] = useState<Fee | null>(null);

  if (loading) return <Loader />;
  if (error || !me) return <ErrorAlert message={error ?? 'No student record is linked to this login.'} onRetry={reload} />;

  const due = (fees.data ?? []).filter((f) => f.status !== 'PAID');
  const outstanding = due.reduce((sum, f) => sum + f.balance, 0);

  return (
    <>
      <PageHeader title={`Hello, ${me.firstName}`} subtitle={`${me.className} - ${me.sectionName} · Roll ${me.rollNumber} · ${me.admissionNumber}`} />
      <Row className="g-3 mb-4">
        <Col md={4}><StatCard label="Outstanding fees" value={formatMoney(outstanding)} variant={outstanding ? 'danger' : 'success'} hint={`${due.length} unpaid`} /></Col>
        <Col md={4}><StatCard label="Guardian" value={me.guardianName} hint={me.guardianPhone} variant="secondary" /></Col>
        <Col md={4}><StatCard label="Admitted" value={formatDate(me.admissionDate)} variant="info" /></Col>
      </Row>
      {due.length > 0 && (
        <Card className="border-0 shadow-sm mb-4">
          <Card.Header className="bg-white fw-semibold">Fees to pay</Card.Header>
          <Table className="mb-0" responsive>
            <tbody>
              {due.map((f) => (
                <tr key={f.id}>
                  <td>{f.description}</td><td>Due {formatDate(f.dueDate)}</td><td>{formatMoney(f.balance)}</td><td><StatusBadge status={f.status} /></td>
                  <td className="text-end"><Button size="sm" variant="success" onClick={() => setPaying(f)}>Pay online</Button></td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Card>
      )}
      <StudentRecordTabs studentId={me.id} />
      <PaymentModal fee={paying} studentMode onClose={() => setPaying(null)} onPaid={() => { setPaying(null); fees.reload(); }} />
    </>
  );
}
