import { useState } from 'react';
import { Button, Card, Col, Form, Row, Table } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { useDebounce } from '../../hooks/useDebounce';
import { teacherService } from '../../services/teacherService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { StatusBadge } from '../../components/common/StatusBadge';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { TeacherFormModal } from './TeacherFormModal';
import type { EmploymentStatus, Teacher } from '../../types/models';
import { getErrorMessage } from '../../utils/errors';

export function TeacherListPage() {
  const { hasAnyRole } = useAuth();
  const isAdmin = hasAnyRole('ADMIN');
  const [name, setName] = useState('');
  const [status, setStatus] = useState<EmploymentStatus | ''>('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Teacher | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [deleting, setDeleting] = useState<Teacher | null>(null);
  const debounced = useDebounce(name);

  const { data, loading, error, reload } = useAsync(
    () => teacherService.search({ name: debounced, status: status || undefined, page, size: 10, sort: 'firstName,asc' }),
    [debounced, status, page],
  );

  const remove = async () => {
    if (!deleting) return;
    try {
      await teacherService.remove(deleting.id);
      toast.success('Teacher deleted');
      setDeleting(null);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="Teachers" actions={isAdmin && <Button onClick={() => { setEditing(null); setShowForm(true); }}>+ Add teacher</Button>} />
      <Card className="border-0 shadow-sm mb-3">
        <Card.Body>
          <Row className="g-2">
            <Col md={8}><Form.Control placeholder="Search by name" value={name} onChange={(e) => { setName(e.target.value); setPage(0); }} /></Col>
            <Col md={4}>
              <Form.Select value={status} onChange={(e) => { setStatus(e.target.value as EmploymentStatus | ''); setPage(0); }}>
                <option value="">Any status</option>
                {['ACTIVE', 'ON_LEAVE', 'RESIGNED'].map((s) => <option key={s}>{s}</option>)}
              </Form.Select>
            </Col>
          </Row>
        </Card.Body>
      </Card>
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.content.length ? <EmptyState /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Code</th><th>Name</th><th>Email</th><th>Specialization</th><th>Status</th><th /></tr></thead>
            <tbody>
              {data.content.map((t) => (
                <tr key={t.id}>
                  <td><code>{t.employeeCode}</code></td>
                  <td><Link to={`/teachers/${t.id}`}>{t.fullName}</Link></td>
                  <td className="small">{t.email}</td>
                  <td className="small">{t.specialization ?? '-'}</td>
                  <td><StatusBadge status={t.status} /></td>
                  <td className="text-end text-nowrap">
                    {isAdmin && (
                      <>
                        <Button size="sm" variant="outline-primary" className="me-1" onClick={() => { setEditing(t); setShowForm(true); }}>Edit</Button>
                        <Button size="sm" variant="outline-danger" onClick={() => setDeleting(t)}>Delete</Button>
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
      <TeacherFormModal show={showForm} teacher={editing} onClose={() => setShowForm(false)} onSaved={() => { setShowForm(false); reload(); }} />
      <ConfirmDialog show={!!deleting} message={`Delete ${deleting?.fullName}?`} onCancel={() => setDeleting(null)} onConfirm={remove} />
    </>
  );
}
