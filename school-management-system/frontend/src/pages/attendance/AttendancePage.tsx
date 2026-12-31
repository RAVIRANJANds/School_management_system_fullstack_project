import { useEffect, useState } from 'react';
import { Badge, Button, ButtonGroup, Card, Col, Form, Row, Tab, Table, Tabs } from 'react-bootstrap';
import { toast } from 'react-toastify';
import { useAuth } from '../../hooks/useAuth';
import { attendanceService } from '../../services/attendanceService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { SectionSelect } from '../../components/common/SectionSelect';
import type { AttendanceStatus, DailyAttendance, MonthlyReport } from '../../types/models';
import { getErrorMessage } from '../../utils/errors';
import { todayIso } from '../../utils/format';

const STATUSES: { value: AttendanceStatus; label: string; variant: string }[] = [
  { value: 'PRESENT', label: 'P', variant: 'success' },
  { value: 'ABSENT', label: 'A', variant: 'danger' },
  { value: 'LATE', label: 'L', variant: 'warning' },
  { value: 'LEAVE', label: 'Lv', variant: 'info' },
];

export function AttendancePage() {
  const { hasAnyRole } = useAuth();
  return (
    <>
      <PageHeader title="Attendance" subtitle="Mark daily attendance and view monthly reports. Saving twice simply updates the day." />
      <Tabs defaultActiveKey="students" className="mb-3">
        <Tab eventKey="students" title="Students"><DailySheet kind="students" /></Tab>
        {hasAnyRole('ADMIN') && <Tab eventKey="teachers" title="Teachers"><DailySheet kind="teachers" /></Tab>}
        <Tab eventKey="report" title="Monthly report"><MonthlyReportView /></Tab>
      </Tabs>
    </>
  );
}

function DailySheet({ kind }: { kind: 'students' | 'teachers' }) {
  const [sectionId, setSectionId] = useState<number | ''>('');
  const [date, setDate] = useState(todayIso());
  const [sheet, setSheet] = useState<DailyAttendance | null>(null);
  const [marks, setMarks] = useState<Record<number, AttendanceStatus>>({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (kind === 'students' && !sectionId) {
      setSheet(null);
      return;
    }
    setLoading(true);
    setError(null);
    const request = kind === 'students' ? attendanceService.dailyStudents(sectionId as number, date) : attendanceService.dailyTeachers(date);
    request
      .then((s) => {
        setSheet(s);
        // pre-fill: existing status, otherwise PRESENT (the common case)
        setMarks(Object.fromEntries(s.records.map((r) => [r.personId, r.status ?? 'PRESENT'])));
      })
      .catch((e) => setError(getErrorMessage(e)))
      .finally(() => setLoading(false));
  }, [kind, sectionId, date]);

  const save = async () => {
    if (!sheet) return;
    setSaving(true);
    try {
      const entries = Object.entries(marks).map(([id, status]) => ({ id: Number(id), status }));
      const updated = kind === 'students'
        ? await attendanceService.markStudents(sectionId as number, date, entries.map((e) => ({ studentId: e.id, status: e.status })))
        : await attendanceService.markTeachers(date, entries.map((e) => ({ teacherId: e.id, status: e.status })));
      setSheet(updated);
      toast.success(`Attendance saved: ${updated.present} present, ${updated.absent} absent`);
    } catch (e) {
      toast.error(getErrorMessage(e));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card className="border-0 shadow-sm">
      <Card.Body>
        <Row className="g-2 align-items-end mb-3">
          {kind === 'students' && <Col md={5}><SectionSelect value={sectionId} onChange={setSectionId} /></Col>}
          <Col md={3}>
            <Form.Label className="small text-muted mb-1">Date</Form.Label>
            <Form.Control type="date" value={date} max={todayIso()} onChange={(e) => setDate(e.target.value)} />
          </Col>
          <Col className="text-end">
            <Button variant="outline-secondary" size="sm" className="me-2" disabled={!sheet}
              onClick={() => sheet && setMarks(Object.fromEntries(sheet.records.map((r) => [r.personId, 'PRESENT'])))}>All present</Button>
            <Button disabled={!sheet?.records.length || saving} onClick={save}>{saving ? 'Saving...' : 'Save attendance'}</Button>
          </Col>
        </Row>
        <ErrorAlert message={error} />
        {loading ? <Loader /> : !sheet ? <p className="text-muted">Choose a section to load the register.</p> : (
          <>
            <div className="mb-2 small">
              <Badge bg="success" className="me-1">{sheet.present} present</Badge>
              <Badge bg="danger" className="me-1">{sheet.absent} absent</Badge>
              <Badge bg="warning" className="me-1">{sheet.late} late</Badge>
              <Badge bg="info" className="me-1">{sheet.leave} leave</Badge>
              <Badge bg="secondary">{sheet.unmarked} not saved yet</Badge>
            </div>
            <Table hover responsive size="sm">
              <thead><tr>{kind === 'students' && <th>Roll</th>}<th>Name</th><th>Status</th><th>Saved by</th></tr></thead>
              <tbody>
                {sheet.records.map((r) => (
                  <tr key={r.personId}>
                    {kind === 'students' && <td>{r.rollNumber}</td>}
                    <td>{r.personName}</td>
                    <td>
                      <ButtonGroup size="sm">
                        {STATUSES.map((s) => (
                          <Button key={s.value} title={s.value} variant={marks[r.personId] === s.value ? s.variant : `outline-${s.variant}`}
                            onClick={() => setMarks({ ...marks, [r.personId]: s.value })}>{s.label}</Button>
                        ))}
                      </ButtonGroup>
                    </td>
                    <td className="small text-muted">{r.markedBy ?? '-'}</td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </>
        )}
      </Card.Body>
    </Card>
  );
}

function MonthlyReportView() {
  const { hasAnyRole } = useAuth();
  const now = new Date();
  const [kind, setKind] = useState<'students' | 'teachers'>('students');
  const [sectionId, setSectionId] = useState<number | ''>('');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [report, setReport] = useState<MonthlyReport | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setError(null);
    try {
      setReport(kind === 'students'
        ? await attendanceService.monthlyStudents(sectionId as number, year, month)
        : await attendanceService.monthlyTeachers(year, month));
    } catch (e) {
      setError(getErrorMessage(e));
    }
  };

  return (
    <Card className="border-0 shadow-sm">
      <Card.Body>
        <Row className="g-2 align-items-end mb-3">
          {hasAnyRole('ADMIN') && (
            <Col md={2}>
              <Form.Label className="small text-muted mb-1">For</Form.Label>
              <Form.Select value={kind} onChange={(e) => setKind(e.target.value as 'students' | 'teachers')}>
                <option value="students">Students</option><option value="teachers">Teachers</option>
              </Form.Select>
            </Col>
          )}
          {kind === 'students' && <Col md={4}><SectionSelect value={sectionId} onChange={setSectionId} /></Col>}
          <Col md={2}>
            <Form.Label className="small text-muted mb-1">Month</Form.Label>
            <Form.Select value={month} onChange={(e) => setMonth(Number(e.target.value))}>
              {Array.from({ length: 12 }, (_, i) => <option key={i + 1} value={i + 1}>{new Date(2000, i).toLocaleString('en', { month: 'long' })}</option>)}
            </Form.Select>
          </Col>
          <Col md={2}>
            <Form.Label className="small text-muted mb-1">Year</Form.Label>
            <Form.Control type="number" value={year} onChange={(e) => setYear(Number(e.target.value))} />
          </Col>
          <Col md={2}><Button disabled={kind === 'students' && !sectionId} onClick={load}>Show report</Button></Col>
        </Row>
        <ErrorAlert message={error} />
        {report && (
          <Table hover responsive size="sm">
            <thead><tr><th>#</th><th>Name</th><th>Present</th><th>Absent</th><th>Late</th><th>Leave</th><th>Days</th><th>%</th></tr></thead>
            <tbody>
              {report.rows.map((r) => (
                <tr key={r.personId} className={r.totalMarkedDays && r.attendancePercentage < 75 ? 'table-warning' : ''}>
                  <td>{r.rollNumber ?? ''}</td><td>{r.name}</td><td>{r.present}</td><td>{r.absent}</td><td>{r.late}</td><td>{r.leave}</td>
                  <td>{r.totalMarkedDays}</td><td className="fw-semibold">{r.attendancePercentage}%</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
        {report && <small className="text-muted">Rows below 75% are highlighted. Late counts as attended.</small>}
      </Card.Body>
    </Card>
  );
}
