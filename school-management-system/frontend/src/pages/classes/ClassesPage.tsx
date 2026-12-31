import { useState } from 'react';
import { Badge, Button, Card, Col, Form, Modal, Row, Table } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { classService } from '../../services/classService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { FormField } from '../../components/common/FormField';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { optionalText, requiredText } from '../../utils/validation';
import type { Subject } from '../../types/models';

const classSchema = z.object({
  name: requiredText('Name', 50),
  gradeLevel: z.string().regex(/^([0-9]|1[0-2])$/, 'Grade level must be 0-12'),
  academicYear: z.string().regex(/^\d{4}-\d{4}$/, 'Format: 2026-2027'),
  description: optionalText(255),
});
type ClassForm = z.infer<typeof classSchema>;

const subjectSchema = z.object({
  code: requiredText('Code', 20),
  name: requiredText('Name', 100),
  description: optionalText(255),
});
type SubjectForm = z.infer<typeof subjectSchema>;

export function ClassesPage() {
  const { hasAnyRole } = useAuth();
  const isAdmin = hasAnyRole('ADMIN');
  const classes = useAsync(() => classService.list(), []);
  const subjects = useAsync(() => classService.subjects(), []);
  const [showClass, setShowClass] = useState(false);
  const [subjectEdit, setSubjectEdit] = useState<Subject | 'new' | null>(null);
  const [deleteSubject, setDeleteSubject] = useState<Subject | null>(null);

  const year = new Date().getFullYear();
  const classForm = useForm<ClassForm>({
    resolver: zodResolver(classSchema),
    defaultValues: { name: '', gradeLevel: '', academicYear: `${year}-${year + 1}`, description: '' },
  });
  const subjectForm = useForm<SubjectForm>({ resolver: zodResolver(subjectSchema), defaultValues: { code: '', name: '', description: '' } });

  const createClass = async (v: ClassForm) => {
    try {
      await classService.create({ ...v, gradeLevel: Number(v.gradeLevel), description: v.description || undefined });
      toast.success('Class created');
      setShowClass(false);
      classForm.reset();
      classes.reload();
    } catch (e) {
      if (!applyServerErrors(e, classForm.setError)) toast.error(getErrorMessage(e));
    }
  };

  const openSubject = (s: Subject | 'new') => {
    subjectForm.reset(s === 'new' ? { code: '', name: '', description: '' } : { code: s.code, name: s.name, description: s.description ?? '' });
    setSubjectEdit(s);
  };

  const saveSubject = async (v: SubjectForm) => {
    try {
      const payload = { ...v, description: v.description || undefined };
      if (subjectEdit && subjectEdit !== 'new') await classService.updateSubject(subjectEdit.id, payload);
      else await classService.createSubject(payload);
      toast.success('Subject saved');
      setSubjectEdit(null);
      subjects.reload();
    } catch (e) {
      if (!applyServerErrors(e, subjectForm.setError)) toast.error(getErrorMessage(e));
    }
  };

  const removeSubject = async () => {
    if (!deleteSubject) return;
    try {
      await classService.removeSubject(deleteSubject.id);
      toast.success('Subject deleted');
      subjects.reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    } finally {
      setDeleteSubject(null);
    }
  };

  return (
    <>
      <PageHeader title="Classes & subjects" subtitle="Lists are cached in Redis for 1 hour and refreshed on every change"
        actions={isAdmin && <Button onClick={() => setShowClass(true)}>+ New class</Button>} />
      <Row className="g-4">
        <Col lg={8}>
          <ErrorAlert message={classes.error} onRetry={classes.reload} />
          {classes.loading ? <Loader /> : (
            <Row className="g-3">
              {classes.data?.map((c) => (
                <Col md={6} key={c.id}>
                  <Card className="border-0 shadow-sm h-100">
                    <Card.Body>
                      <div className="d-flex justify-content-between">
                        <Card.Title as={Link} to={`/classes/${c.id}`} className="h5 text-decoration-none">{c.name}</Card.Title>
                        <Badge bg="light" text="dark">{c.academicYear}</Badge>
                      </div>
                      <div className="small text-muted mb-2">Grade {c.gradeLevel} · {c.sections.length} sections · {c.subjects.length} subjects</div>
                      <div className="d-flex flex-wrap gap-1">
                        {c.sections.map((s) => <Badge key={s.id} bg="primary">{s.name} ({s.capacity})</Badge>)}
                      </div>
                    </Card.Body>
                  </Card>
                </Col>
              ))}
              {!classes.data?.length && <p className="text-muted">No classes yet.</p>}
            </Row>
          )}
        </Col>
        <Col lg={4}>
          <Card className="border-0 shadow-sm">
            <Card.Header className="bg-white fw-semibold d-flex justify-content-between align-items-center">
              Subjects {isAdmin && <Button size="sm" variant="outline-primary" onClick={() => openSubject('new')}>+ Add</Button>}
            </Card.Header>
            <Table size="sm" hover className="mb-0">
              <tbody>
                {subjects.data?.map((s) => (
                  <tr key={s.id}>
                    <td><code>{s.code}</code></td>
                    <td>{s.name}</td>
                    <td className="text-end text-nowrap">
                      {isAdmin && (
                        <>
                          <Button size="sm" variant="link" onClick={() => openSubject(s)}>edit</Button>
                          <Button size="sm" variant="link" className="text-danger" onClick={() => setDeleteSubject(s)}>×</Button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </Card>
        </Col>
      </Row>

      <Modal show={showClass} onHide={() => setShowClass(false)}>
        <Form noValidate onSubmit={classForm.handleSubmit(createClass)}>
          <Modal.Header closeButton><Modal.Title className="h5">New class</Modal.Title></Modal.Header>
          <Modal.Body>
            <FormField label="Name *" placeholder="Grade 5" registration={classForm.register('name')} error={classForm.formState.errors.name} />
            <FormField label="Grade level *" type="number" registration={classForm.register('gradeLevel')} error={classForm.formState.errors.gradeLevel} />
            <FormField label="Academic year *" registration={classForm.register('academicYear')} error={classForm.formState.errors.academicYear} />
            <FormField label="Description" registration={classForm.register('description')} error={classForm.formState.errors.description} />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={classForm.formState.isSubmitting}>Create</Button></Modal.Footer>
        </Form>
      </Modal>

      <Modal show={!!subjectEdit} onHide={() => setSubjectEdit(null)}>
        <Form noValidate onSubmit={subjectForm.handleSubmit(saveSubject)}>
          <Modal.Header closeButton><Modal.Title className="h5">{subjectEdit === 'new' ? 'New subject' : 'Edit subject'}</Modal.Title></Modal.Header>
          <Modal.Body>
            <FormField label="Code *" placeholder="MATH" registration={subjectForm.register('code')} error={subjectForm.formState.errors.code} />
            <FormField label="Name *" registration={subjectForm.register('name')} error={subjectForm.formState.errors.name} />
            <FormField label="Description" registration={subjectForm.register('description')} error={subjectForm.formState.errors.description} />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={subjectForm.formState.isSubmitting}>Save</Button></Modal.Footer>
        </Form>
      </Modal>

      <ConfirmDialog show={!!deleteSubject} message={`Delete subject ${deleteSubject?.name}?`} onCancel={() => setDeleteSubject(null)} onConfirm={removeSubject} />
    </>
  );
}
