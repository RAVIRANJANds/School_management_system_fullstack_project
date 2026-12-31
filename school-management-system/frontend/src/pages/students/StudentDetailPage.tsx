import { Card, Col, Row, Tab, Table, Tabs } from 'react-bootstrap';
import { Link, useParams } from 'react-router-dom';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { studentService } from '../../services/studentService';
import { feeService } from '../../services/feeService';
import { libraryService } from '../../services/libraryService';
import { attendanceService } from '../../services/attendanceService';
import { transportService } from '../../services/transportService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatDate, formatMoney, humanize } from '../../utils/format';

export function StudentDetailPage() {
  const id = Number(useParams().id);
  const { hasAnyRole } = useAuth();
  const { data: s, loading, error, reload } = useAsync(() => studentService.get(id), [id]);

  if (loading) return <Loader />;
  if (error || !s) return <ErrorAlert message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader title={s.fullName} subtitle={`${s.admissionNumber} · ${s.className} - ${s.sectionName} · Roll ${s.rollNumber}`}
        actions={hasAnyRole('ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER') && <Link to="/students" className="btn btn-outline-secondary">Back</Link>} />
      <Row className="g-4">
        <Col lg={4}>
          <Card className="border-0 shadow-sm">
            <Card.Body>
              <dl className="mb-0 small">
                <dt>Status</dt><dd><StatusBadge status={s.status} /></dd>
                <dt>Date of birth</dt><dd>{formatDate(s.dateOfBirth)} · {humanize(s.gender)}</dd>
                <dt>Contact</dt><dd>{s.email ?? '-'}<br />{s.phone ?? '-'}</dd>
                <dt>Guardian</dt><dd>{s.guardianName} ({s.guardianPhone})</dd>
                <dt>Address</dt><dd>{s.address ?? '-'}</dd>
                <dt>Admitted</dt><dd>{formatDate(s.admissionDate)}</dd>
                <dt>Login</dt><dd>{s.username ?? 'no login account'}</dd>
              </dl>
            </Card.Body>
          </Card>
        </Col>
        <Col lg={8}>
          <StudentRecordTabs studentId={s.id} />
        </Col>
      </Row>
    </>
  );
}

/** Attendance / library / fees / transport history; reused by the student portal. */
export function StudentRecordTabs({ studentId }: { studentId: number }) {
  const { hasAnyRole } = useAuth();
  const canSeeFees = hasAnyRole('ADMIN', 'STUDENT');
  const canSeeTransport = hasAnyRole('ADMIN', 'TRANSPORT_MANAGER', 'STUDENT');
  const canSeeLibrary = hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT');
  const canSeeAttendance = hasAnyRole('ADMIN', 'TEACHER', 'STUDENT');

  const attendance = useAsync(() => (canSeeAttendance ? attendanceService.studentHistory(studentId, { size: 30 }) : Promise.resolve(null)), [studentId, canSeeAttendance]);
  const library = useAsync(() => (canSeeLibrary ? libraryService.history(studentId, { size: 20 }) : Promise.resolve(null)), [studentId, canSeeLibrary]);
  const fees = useAsync(() => (canSeeFees ? feeService.studentFees(studentId) : Promise.resolve(null)), [studentId, canSeeFees]);
  const transport = useAsync(() => (canSeeTransport ? transportService.studentAllocations(studentId) : Promise.resolve(null)), [studentId, canSeeTransport]);

  return (
    <Card className="border-0 shadow-sm">
      <Card.Body>
        <Tabs defaultActiveKey={canSeeAttendance ? 'attendance' : canSeeLibrary ? 'library' : 'transport'} className="mb-3">
          {canSeeAttendance && (
          <Tab eventKey="attendance" title="Attendance">
            <ErrorAlert message={attendance.error} />
            <Table size="sm" responsive>
              <thead><tr><th>Date</th><th>Status</th><th>Remarks</th></tr></thead>
              <tbody>
                {attendance.data?.content.map((a) => (
                  <tr key={a.date}><td>{formatDate(a.date)}</td><td><StatusBadge status={a.status} /></td><td>{a.remarks ?? ''}</td></tr>
                ))}
              </tbody>
            </Table>
            {!attendance.data?.content.length && <p className="text-muted small">No attendance recorded.</p>}
          </Tab>
          )}
          {canSeeLibrary && (
            <Tab eventKey="library" title="Library">
              <ErrorAlert message={library.error} />
              <Table size="sm" responsive>
                <thead><tr><th>Book</th><th>Issued</th><th>Due</th><th>Returned</th><th>Fine</th></tr></thead>
                <tbody>
                  {library.data?.content.map((i) => (
                    <tr key={i.id} className={i.overdue ? 'table-danger' : ''}>
                      <td>{i.bookTitle}</td><td>{formatDate(i.issueDate)}</td><td>{formatDate(i.dueDate)}</td>
                      <td>{i.returnDate ? formatDate(i.returnDate) : <StatusBadge status={i.overdue ? 'OVERDUE' : 'ISSUED'} />}</td>
                      <td>{formatMoney(i.fineAmount)}</td>
                    </tr>
                  ))}
                </tbody>
              </Table>
            </Tab>
          )}
          {canSeeFees && (
            <Tab eventKey="fees" title="Fees">
              <ErrorAlert message={fees.error} />
              <Table size="sm" responsive>
                <thead><tr><th>Fee</th><th>Due date</th><th>Amount</th><th>Paid</th><th>Balance</th><th>Status</th></tr></thead>
                <tbody>
                  {fees.data?.map((f) => (
                    <tr key={f.id}>
                      <td>{f.description}</td><td>{formatDate(f.dueDate)}</td><td>{formatMoney(f.amountDue)}</td>
                      <td>{formatMoney(f.amountPaid)}</td><td>{formatMoney(f.balance)}</td><td><StatusBadge status={f.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </Table>
              <FeePaymentsList studentId={studentId} />
            </Tab>
          )}
          {canSeeTransport && (
            <Tab eventKey="transport" title="Transport">
              <ErrorAlert message={transport.error} />
              <Table size="sm" responsive>
                <thead><tr><th>Bus</th><th>Route</th><th>Pickup</th><th>From</th><th>To</th><th>Monthly fee</th></tr></thead>
                <tbody>
                  {transport.data?.map((a) => (
                    <tr key={a.id} className={a.active ? 'table-success' : ''}>
                      <td>{a.busRegistrationNumber}</td><td>{a.routeName ?? '-'}</td><td>{a.pickupStop ?? '-'}</td>
                      <td>{formatDate(a.startDate)}</td><td>{a.active ? 'current' : formatDate(a.endDate)}</td><td>{formatMoney(a.monthlyFee)}</td>
                    </tr>
                  ))}
                </tbody>
              </Table>
              {!transport.data?.length && <p className="text-muted small">No bus allocation.</p>}
            </Tab>
          )}
        </Tabs>
      </Card.Body>
    </Card>
  );
}

function FeePaymentsList({ studentId }: { studentId: number }) {
  const { data } = useAsync(() => feeService.paymentHistory(studentId, { size: 20 }), [studentId]);
  if (!data?.content.length) return null;
  return (
    <>
      <h6 className="mt-3">Payments</h6>
      <Table size="sm" responsive>
        <thead><tr><th>Receipt</th><th>Date</th><th>Fee</th><th>Amount</th><th>Method</th></tr></thead>
        <tbody>
          {data.content.map((p) => (
            <tr key={p.id}>
              <td><Link to={`/fees/receipt/${p.id}`}>{p.receiptNumber}</Link></td>
              <td>{formatDate(p.paymentDate)}</td><td>{p.feeDescription}</td><td>{formatMoney(p.amount)}</td><td>{humanize(p.method)}</td>
            </tr>
          ))}
        </tbody>
      </Table>
    </>
  );
}
