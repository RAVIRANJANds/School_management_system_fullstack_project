import { Card, Col, ProgressBar, Row, Table } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { dashboardService } from '../../services/dashboardService';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { formatDateTime, formatMoney } from '../../utils/format';

const QUICK_LINKS = [
  { to: '/students', label: 'Students', roles: ['TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER'] },
  { to: '/attendance', label: 'Mark attendance', roles: ['TEACHER'] },
  { to: '/classes', label: 'Classes & timetables', roles: ['TEACHER'] },
  { to: '/library', label: 'Issue / return books', roles: ['LIBRARIAN'] },
  { to: '/transport', label: 'Buses & routes', roles: ['TRANSPORT_MANAGER'] },
] as const;

/** Statistics are ADMIN-only on the backend; other staff get a quick-links home page. */
export function DashboardPage() {
  const { hasAnyRole, user } = useAuth();
  if (hasAnyRole('ADMIN')) return <AdminDashboard />;
  return (
    <>
      <PageHeader title={`Welcome, ${user?.displayName}`} subtitle="Where would you like to start?" />
      <Row className="g-3 mb-4">
        {QUICK_LINKS.filter((l) => hasAnyRole(...l.roles)).map((l) => (
          <Col sm={6} lg={3} key={l.to}>
            <Card as={Link} to={l.to} className="border-0 shadow-sm text-decoration-none h-100">
              <Card.Body className="fw-semibold">{l.label} →</Card.Body>
            </Card>
          </Col>
        ))}
      </Row>
      <RecentNotifications />
    </>
  );
}

function RecentNotifications() {
  const { data: notes } = useAsync(() => dashboardService.notifications({ size: 5 }), []);
  return (
    <Card className="border-0 shadow-sm h-100">
      <Card.Header className="bg-white fw-semibold d-flex justify-content-between">
        Recent notifications <Link to="/notifications" className="small">View all</Link>
      </Card.Header>
      <Table hover responsive className="mb-0">
        <tbody>
          {notes?.content.length ? notes.content.map((n) => (
            <tr key={n.id}>
              <td><div className="fw-semibold small">{n.title}</div><div className="small text-muted">{n.message}</div></td>
              <td className="small text-muted text-nowrap">{formatDateTime(n.createdAt)}</td>
            </tr>
          )) : <tr><td className="text-muted">No notifications yet.</td></tr>}
        </tbody>
      </Table>
    </Card>
  );
}

function AdminDashboard() {
  const { data: stats, loading, error, reload } = useAsync(() => dashboardService.stats(), []);

  if (loading) return <Loader />;
  if (error || !stats) return <ErrorAlert message={error} onRetry={reload} />;

  const attendancePct = stats.todayMarked ? Math.round((stats.todayPresent / stats.todayMarked) * 100) : 0;
  const issuedPct = stats.totalBookCopies ? Math.round((stats.booksIssued / stats.totalBookCopies) * 100) : 0;

  return (
    <>
      <PageHeader
        title="Dashboard"
        subtitle={`Statistics generated ${formatDateTime(stats.generatedAt)} (cached in Redis for 5 minutes)`}
      />
      <Row className="g-3 mb-4">
        <Col sm={6} lg={3}><StatCard label="Active students" value={stats.activeStudents} hint={`${stats.totalStudents} total`} /></Col>
        <Col sm={6} lg={3}><StatCard label="Teachers" value={stats.totalTeachers} variant="info" /></Col>
        <Col sm={6} lg={3}><StatCard label="Classes" value={stats.totalClasses} variant="secondary" /></Col>
        <Col sm={6} lg={3}><StatCard label="Present today" value={stats.todayPresent} hint={`${stats.todayAbsent} absent · ${stats.todayMarked} marked`} variant="success" /></Col>
        <Col sm={6} lg={3}><StatCard label="Books issued" value={stats.booksIssued} hint={`${stats.overdueBooks} overdue`} variant="warning" /></Col>
        <Col sm={6} lg={3}><StatCard label="Buses active" value={`${stats.activeBuses}/${stats.totalBuses}`} hint={`${stats.studentsUsingTransport} students riding`} variant="dark" /></Col>
        <Col sm={6} lg={3}><StatCard label="Collected this month" value={formatMoney(stats.collectedThisMonth)} variant="success" /></Col>
        <Col sm={6} lg={3}><StatCard label="Outstanding fees" value={formatMoney(stats.outstandingFees)} hint={`${stats.overdueFees} overdue fees`} variant="danger" /></Col>
      </Row>

      <Row className="g-4">
        <Col lg={6}>
          <Card className="border-0 shadow-sm h-100">
            <Card.Header className="bg-white fw-semibold">Today at a glance</Card.Header>
            <Card.Body>
              <div className="mb-1 d-flex justify-content-between"><span>Student attendance</span><span>{attendancePct}%</span></div>
              <ProgressBar now={attendancePct} variant="success" className="mb-4" />
              <div className="mb-1 d-flex justify-content-between"><span>Library copies on loan</span><span>{issuedPct}%</span></div>
              <ProgressBar now={issuedPct} variant="warning" className="mb-2" />
              <small className="text-muted">{stats.booksIssued} of {stats.totalBookCopies} copies across {stats.totalBookTitles} titles</small>
            </Card.Body>
          </Card>
        </Col>
        <Col lg={6}>
          <RecentNotifications />
        </Col>
      </Row>
    </>
  );
}
