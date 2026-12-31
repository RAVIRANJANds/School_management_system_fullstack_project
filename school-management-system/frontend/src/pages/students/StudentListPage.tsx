import { useState } from 'react';
import { Button, Card, Col, Form, Row, Table } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { useDebounce } from '../../hooks/useDebounce';
import { studentService } from '../../services/studentService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { StatusBadge } from '../../components/common/StatusBadge';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { SectionSelect } from '../../components/common/SectionSelect';
import { StudentFormModal } from './StudentFormModal';
import type { Student, StudentStatus } from '../../types/models';
import { getErrorMessage } from '../../utils/errors';

export function StudentListPage() {
  const { hasAnyRole } = useAuth();
  const isAdmin = hasAnyRole('ADMIN');
  const [name, setName] = useState('');
  const [sectionId, setSectionId] = useState<number | ''>('');
  const [status, setStatus] = useState<StudentStatus | ''>('');
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState('firstName,asc');
  const [editing, setEditing] = useState<Student | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [deleting, setDeleting] = useState<Student | null>(null);
  const [busy, setBusy] = useState(false);
  const debouncedName = useDebounce(name);

  const { data, loading, error, reload } = useAsync(
    () => studentService.search({ name: debouncedName, sectionId: sectionId || undefined, status: status || undefined, page, size: 10, sort }),
    [debouncedName, sectionId, status, page, sort],
  );

  const confirmDelete = async () => {
    if (!deleting) return;
    setBusy(true);
    try {
      await studentService.remove(deleting.id);
      toast.success('Student deleted');
      setDeleting(null);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const sortHeader = (field: string, label: string) => {
    const [f, dir] = sort.split(',');
    const arrow = f === field ? (dir === 'asc' ? ' ▲' : ' ▼') : '';
    return (
      <th role="button" onClick={() => setSort(`${field},${f === field && dir === 'asc' ? 'desc' : 'asc'}`)}>
        {label}{arrow}
      </th>
    );
  };

  return (
    <>
      <PageHeader title="Students" subtitle="Search, filter and manage student records"
        actions={isAdmin && <Button onClick={() => { setEditing(null); setShowForm(true); }}>+ New student</Button>} />

      <Card className="border-0 shadow-sm mb-3">
        <Card.Body>
          <Row className="g-2 align-items-end">
            <Col md={5}>
              <Form.Label className="small text-muted mb-1">Name</Form.Label>
              <Form.Control placeholder="Search by name" value={name} onChange={(e) => { setName(e.target.value); setPage(0); }} />
            </Col>
            <Col md={4}><SectionSelect includeAll value={sectionId} onChange={(id) => { setSectionId(id); setPage(0); }} /></Col>
            <Col md={3}>
              <Form.Label className="small text-muted mb-1">Status</Form.Label>
              <Form.Select value={status} onChange={(e) => { setStatus(e.target.value as StudentStatus | ''); setPage(0); }}>
                <option value="">Any status</option>
                {['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED'].map((s) => <option key={s}>{s}</option>)}
              </Form.Select>
            </Col>
          </Row>
        </Card.Body>
      </Card>

      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.content.length ? <EmptyState /> : (
          <Table hover responsive className="mb-0">
            <thead>
              <tr>
                {sortHeader('admissionNumber', 'Adm. No')}
                {sortHeader('firstName', 'Name')}
                <th>Class</th>
                {sortHeader('rollNumber', 'Roll')}
                <th>Guardian</th>
                <th>Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.content.map((s) => (
                <tr key={s.id}>
                  <td><code>{s.admissionNumber}</code></td>
                  <td><Link to={`/students/${s.id}`}>{s.fullName}</Link></td>
                  <td>{s.className} - {s.sectionName}</td>
                  <td>{s.rollNumber}</td>
                  <td className="small">{s.guardianName}<br /><span className="text-muted">{s.guardianPhone}</span></td>
                  <td><StatusBadge status={s.status} /></td>
                  <td className="text-end text-nowrap">
                    {isAdmin && (
                      <>
                        <Button size="sm" variant="outline-primary" className="me-1" onClick={() => { setEditing(s); setShowForm(true); }}>Edit</Button>
                        <Button size="sm" variant="outline-danger" onClick={() => setDeleting(s)}>Delete</Button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />

      <StudentFormModal show={showForm} student={editing} onClose={() => setShowForm(false)}
        onSaved={() => { setShowForm(false); reload(); }} />
      <ConfirmDialog show={!!deleting} busy={busy} onCancel={() => setDeleting(null)} onConfirm={confirmDelete}
        message={`Delete ${deleting?.fullName}? Students with attendance, fee or library history cannot be deleted - set them INACTIVE instead.`} />
    </>
  );
}
