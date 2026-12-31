import { useState } from 'react';
import { Button, Card, Col, Form, Modal, Row, Table } from 'react-bootstrap';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { classService } from '../../services/classService';
import { teacherService } from '../../services/teacherService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { getErrorMessage } from '../../utils/errors';
import { humanize } from '../../utils/format';
import type { Section } from '../../types/models';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

export function ClassDetailPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const isAdmin = hasAnyRole('ADMIN');
  const { data: c, loading, error, reload } = useAsync(() => classService.get(id), [id]);
  const allSubjects = useAsync(() => classService.subjects(), []);
  const teachers = useAsync(() => (isAdmin ? teacherService.search({ size: 100, status: 'ACTIVE' }) : Promise.resolve(null)), [isAdmin]);
  const [selectedSection, setSelectedSection] = useState<Section | null>(null);
  const [showSubjects, setShowSubjects] = useState(false);
  const [subjectIds, setSubjectIds] = useState<number[]>([]);
  const [sectionForm, setSectionForm] = useState({ name: '', capacity: '40', roomNumber: '', classTeacherId: '' });
  const [confirmDelete, setConfirmDelete] = useState(false);

  if (loading) return <Loader />;
  if (error || !c) return <ErrorAlert message={error} onRetry={reload} />;

  const run = async (action: () => Promise<unknown>, success: string) => {
    try {
      await action();
      toast.success(success);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const addSection = () =>
    run(() => classService.addSection(c.id, {
      name: sectionForm.name,
      capacity: Number(sectionForm.capacity),
      roomNumber: sectionForm.roomNumber || undefined,
      classTeacherId: sectionForm.classTeacherId ? Number(sectionForm.classTeacherId) : undefined,
    }).then(() => setSectionForm({ name: '', capacity: '40', roomNumber: '', classTeacherId: '' })), 'Section added');

  const deleteClass = async () => {
    try {
      await classService.remove(c.id);
      toast.success('Class deleted');
      navigate('/classes');
    } catch (e) {
      toast.error(getErrorMessage(e));
      setConfirmDelete(false);
    }
  };

  return (
    <>
      <PageHeader title={c.name} subtitle={`Grade ${c.gradeLevel} · ${c.academicYear}`}
        actions={<>
          <Link to="/classes" className="btn btn-outline-secondary">Back</Link>
          {isAdmin && <Button variant="outline-danger" onClick={() => setConfirmDelete(true)}>Delete class</Button>}
        </>} />
      <Row className="g-4">
        <Col lg={7}>
          <Card className="border-0 shadow-sm mb-4">
            <Card.Header className="bg-white fw-semibold">Sections</Card.Header>
            <Table hover className="mb-0">
              <thead><tr><th>Section</th><th>Capacity</th><th>Room</th><th>Class teacher</th><th /></tr></thead>
              <tbody>
                {c.sections.map((s) => (
                  <tr key={s.id} className={selectedSection?.id === s.id ? 'table-primary' : ''}>
                    <td>{s.name}</td><td>{s.capacity}</td><td>{s.roomNumber ?? '-'}</td><td>{s.classTeacherName ?? '-'}</td>
                    <td className="text-end text-nowrap">
                      <Button size="sm" variant="outline-primary" className="me-1" onClick={() => setSelectedSection(s)}>Timetable</Button>
                      {isAdmin && <Button size="sm" variant="outline-danger" onClick={() => run(() => classService.removeSection(s.id), 'Section deleted')}>×</Button>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
            {isAdmin && (
              <Card.Footer className="bg-white">
                <Row className="g-2">
                  <Col xs={3}><Form.Control size="sm" placeholder="Name (A)" value={sectionForm.name} onChange={(e) => setSectionForm({ ...sectionForm, name: e.target.value })} /></Col>
                  <Col xs={2}><Form.Control size="sm" type="number" placeholder="Cap." value={sectionForm.capacity} onChange={(e) => setSectionForm({ ...sectionForm, capacity: e.target.value })} /></Col>
                  <Col xs={2}><Form.Control size="sm" placeholder="Room" value={sectionForm.roomNumber} onChange={(e) => setSectionForm({ ...sectionForm, roomNumber: e.target.value })} /></Col>
                  <Col xs={3}>
                    <Form.Select size="sm" value={sectionForm.classTeacherId} onChange={(e) => setSectionForm({ ...sectionForm, classTeacherId: e.target.value })}>
                      <option value="">Class teacher</option>
                      {teachers.data?.content.map((t) => <option key={t.id} value={t.id}>{t.fullName}</option>)}
                    </Form.Select>
                  </Col>
                  <Col xs={2}><Button size="sm" className="w-100" disabled={!sectionForm.name} onClick={addSection}>Add</Button></Col>
                </Row>
              </Card.Footer>
            )}
          </Card>
          {selectedSection && <SectionTimetable section={selectedSection} isAdmin={isAdmin} classSubjects={c.subjects} teachers={teachers.data?.content ?? []} />}
        </Col>
        <Col lg={5}>
          <Card className="border-0 shadow-sm">
            <Card.Header className="bg-white fw-semibold d-flex justify-content-between align-items-center">
              Subjects taught
              {isAdmin && <Button size="sm" variant="outline-primary" onClick={() => { setSubjectIds(c.subjects.map((s) => s.id)); setShowSubjects(true); }}>Edit</Button>}
            </Card.Header>
            <Card.Body>
              {c.subjects.length ? c.subjects.map((s) => <div key={s.id}>{s.name} <small className="text-muted">({s.code})</small></div>)
                : <span className="text-muted">No subjects assigned.</span>}
            </Card.Body>
          </Card>
        </Col>
      </Row>

      <Modal show={showSubjects} onHide={() => setShowSubjects(false)}>
        <Modal.Header closeButton><Modal.Title className="h5">Subjects for {c.name}</Modal.Title></Modal.Header>
        <Modal.Body>
          {allSubjects.data?.map((s) => (
            <Form.Check key={s.id} id={`subj-${s.id}`} label={`${s.name} (${s.code})`} checked={subjectIds.includes(s.id)}
              onChange={(e) => setSubjectIds(e.target.checked ? [...subjectIds, s.id] : subjectIds.filter((x) => x !== s.id))} />
          ))}
        </Modal.Body>
        <Modal.Footer>
          <Button onClick={() => run(() => classService.assignSubjects(c.id, subjectIds), 'Subjects updated').then(() => setShowSubjects(false))}>Save</Button>
        </Modal.Footer>
      </Modal>
      <ConfirmDialog show={confirmDelete} message={`Delete ${c.name}? Only classes without sections can be deleted.`} onCancel={() => setConfirmDelete(false)} onConfirm={deleteClass} />
    </>
  );
}

function SectionTimetable({ section, isAdmin, classSubjects, teachers }: {
  section: Section; isAdmin: boolean; classSubjects: { id: number; name: string }[]; teachers: { id: number; fullName: string }[];
}) {
  const assignments = useAsync(() => classService.sectionAssignments(section.id), [section.id]);
  const timetable = useAsync(() => classService.sectionTimetable(section.id), [section.id]);
  const [assign, setAssign] = useState({ teacherId: '', subjectId: '' });
  const [slot, setSlot] = useState({ assignmentId: '', dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '09:45' });

  const run = async (action: () => Promise<unknown>, msg: string) => {
    try {
      await action();
      toast.success(msg);
      assignments.reload();
      timetable.reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Card className="border-0 shadow-sm">
      <Card.Header className="bg-white fw-semibold">Section {section.name}: teachers & timetable</Card.Header>
      <Card.Body>
        <h6>Teaching assignments</h6>
        <Table size="sm">
          <tbody>
            {assignments.data?.map((a) => (
              <tr key={a.id}>
                <td>{a.subjectName}</td><td>{a.teacherName}</td>
                <td className="text-end">{isAdmin && <Button size="sm" variant="link" className="text-danger" onClick={() => run(() => classService.unassignTeacher(a.id), 'Assignment removed')}>remove</Button>}</td>
              </tr>
            ))}
          </tbody>
        </Table>
        {isAdmin && (
          <Row className="g-2 mb-4">
            <Col><Form.Select size="sm" value={assign.subjectId} onChange={(e) => setAssign({ ...assign, subjectId: e.target.value })}>
              <option value="">Subject</option>{classSubjects.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
            </Form.Select></Col>
            <Col><Form.Select size="sm" value={assign.teacherId} onChange={(e) => setAssign({ ...assign, teacherId: e.target.value })}>
              <option value="">Teacher</option>{teachers.map((t) => <option key={t.id} value={t.id}>{t.fullName}</option>)}
            </Form.Select></Col>
            <Col xs="auto"><Button size="sm" disabled={!assign.subjectId || !assign.teacherId}
              onClick={() => run(() => classService.assignTeacher({ sectionId: section.id, subjectId: Number(assign.subjectId), teacherId: Number(assign.teacherId) }), 'Teacher assigned')}>Assign</Button></Col>
          </Row>
        )}

        <h6>Weekly timetable</h6>
        <Table size="sm" bordered>
          <tbody>
            {DAYS.map((d) => (
              <tr key={d}>
                <th className="w-25">{humanize(d)}</th>
                <td>
                  {timetable.data?.filter((t) => t.dayOfWeek === d).map((t) => (
                    <div key={t.id} className="small d-flex justify-content-between">
                      <span>{t.startTime.slice(0, 5)}-{t.endTime.slice(0, 5)} · {t.subjectName} · {t.teacherName}</span>
                      {isAdmin && <Button size="sm" variant="link" className="p-0 text-danger" onClick={() => run(() => classService.removeSlot(t.id), 'Slot removed')}>×</Button>}
                    </div>
                  ))}
                </td>
              </tr>
            ))}
          </tbody>
        </Table>
        {isAdmin && (
          <Row className="g-2">
            <Col md={4}><Form.Select size="sm" value={slot.assignmentId} onChange={(e) => setSlot({ ...slot, assignmentId: e.target.value })}>
              <option value="">Subject / teacher</option>
              {assignments.data?.map((a) => <option key={a.id} value={a.id}>{a.subjectName} - {a.teacherName}</option>)}
            </Form.Select></Col>
            <Col md={3}><Form.Select size="sm" value={slot.dayOfWeek} onChange={(e) => setSlot({ ...slot, dayOfWeek: e.target.value })}>
              {DAYS.map((d) => <option key={d} value={d}>{humanize(d)}</option>)}
            </Form.Select></Col>
            <Col md={2}><Form.Control size="sm" type="time" value={slot.startTime} onChange={(e) => setSlot({ ...slot, startTime: e.target.value })} /></Col>
            <Col md={2}><Form.Control size="sm" type="time" value={slot.endTime} onChange={(e) => setSlot({ ...slot, endTime: e.target.value })} /></Col>
            <Col md={1}><Button size="sm" disabled={!slot.assignmentId}
              onClick={() => run(() => classService.addSlot({ ...slot, assignmentId: Number(slot.assignmentId) }), 'Slot added')}>+</Button></Col>
          </Row>
        )}
      </Card.Body>
    </Card>
  );
}
