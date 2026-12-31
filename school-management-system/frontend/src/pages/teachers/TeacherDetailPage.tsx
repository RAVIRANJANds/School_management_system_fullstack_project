import { Card, Col, Row, Table } from 'react-bootstrap';
import { Link, useParams } from 'react-router-dom';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { teacherService } from '../../services/teacherService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { StatusBadge } from '../../components/common/StatusBadge';
import { formatDate, humanize } from '../../utils/format';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

export function TeacherDetailPage() {
  const id = Number(useParams().id);
  const { user, hasAnyRole } = useAuth();
  const canSeeSchedule = hasAnyRole('ADMIN') || user?.teacherId === id;
  const { data: t, loading, error, reload } = useAsync(() => teacherService.get(id), [id]);
  const assignments = useAsync(() => (canSeeSchedule ? teacherService.assignments(id) : Promise.resolve([])), [id, canSeeSchedule]);
  const schedule = useAsync(() => (canSeeSchedule ? teacherService.schedule(id) : Promise.resolve([])), [id, canSeeSchedule]);

  if (loading) return <Loader />;
  if (error || !t) return <ErrorAlert message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader title={t.fullName} subtitle={`${t.employeeCode} · ${t.specialization ?? 'Teacher'}`}
        actions={<Link to="/teachers" className="btn btn-outline-secondary">Back</Link>} />
      <Row className="g-4">
        <Col lg={4}>
          <Card className="border-0 shadow-sm"><Card.Body>
            <dl className="small mb-0">
              <dt>Status</dt><dd><StatusBadge status={t.status} /></dd>
              <dt>Email</dt><dd>{t.email}</dd>
              <dt>Phone</dt><dd>{t.phone ?? '-'}</dd>
              <dt>Gender</dt><dd>{humanize(t.gender)}</dd>
              <dt>Qualification</dt><dd>{t.qualification ?? '-'}</dd>
              <dt>Joined</dt><dd>{formatDate(t.joiningDate)}</dd>
              <dt>Login</dt><dd>{t.username ?? 'no login account'}</dd>
            </dl>
          </Card.Body></Card>
        </Col>
        <Col lg={8}>
          {canSeeSchedule && (
            <>
              <Card className="border-0 shadow-sm mb-4">
                <Card.Header className="bg-white fw-semibold">Teaching assignments</Card.Header>
                <Table size="sm" className="mb-0">
                  <thead><tr><th>Class</th><th>Subject</th></tr></thead>
                  <tbody>
                    {assignments.data?.map((a) => (
                      <tr key={a.id}><td>{a.className} - {a.sectionName}</td><td>{a.subjectName} <small className="text-muted">({a.subjectCode})</small></td></tr>
                    ))}
                  </tbody>
                </Table>
              </Card>
              <Card className="border-0 shadow-sm">
                <Card.Header className="bg-white fw-semibold">Weekly schedule</Card.Header>
                <Table size="sm" className="mb-0">
                  <tbody>
                    {DAYS.map((d) => {
                      const slots = schedule.data?.filter((s) => s.dayOfWeek === d) ?? [];
                      return (
                        <tr key={d}>
                          <th className="w-25">{humanize(d)}</th>
                          <td>
                            {slots.length ? slots.map((s) => (
                              <div key={s.id} className="small">{s.startTime.slice(0, 5)}-{s.endTime.slice(0, 5)} · {s.subjectName} · {s.className}-{s.sectionName}</div>
                            )) : <span className="text-muted small">free</span>}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </Table>
              </Card>
            </>
          )}
        </Col>
      </Row>
    </>
  );
}
