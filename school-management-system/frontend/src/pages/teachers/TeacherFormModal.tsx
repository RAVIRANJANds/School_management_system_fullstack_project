import { useEffect } from 'react';
import { Button, Col, Form, Modal, Row } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { FormField } from '../../components/common/FormField';
import { teacherService, type TeacherPayload } from '../../services/teacherService';
import type { Teacher } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { emptyToUndefined } from '../../utils/format';
import { optionalPhone, optionalText, requiredText } from '../../utils/validation';

const schema = z.object({
  employeeCode: optionalText(30),
  firstName: requiredText('First name', 60),
  lastName: requiredText('Last name', 60),
  email: z.email('Valid email is required'),
  phone: optionalPhone,
  gender: z.string(),
  qualification: optionalText(150),
  specialization: optionalText(150),
  joiningDate: z.string(),
  status: z.string(),
  username: optionalText(50),
  password: z.string().refine((v) => v === '' || v.length >= 8, 'At least 8 characters'),
});
type TeacherForm = z.infer<typeof schema>;

const EMPTY: TeacherForm = {
  employeeCode: '', firstName: '', lastName: '', email: '', phone: '', gender: '', qualification: '',
  specialization: '', joiningDate: '', status: 'ACTIVE', username: '', password: '',
};

export function TeacherFormModal({ show, teacher, onClose, onSaved }: {
  show: boolean; teacher: Teacher | null; onClose: () => void; onSaved: () => void;
}) {
  const editing = !!teacher;
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<TeacherForm>({
    resolver: zodResolver(schema), defaultValues: EMPTY,
  });

  useEffect(() => {
    if (!show) return;
    reset(teacher ? {
      ...EMPTY,
      employeeCode: teacher.employeeCode, firstName: teacher.firstName, lastName: teacher.lastName, email: teacher.email,
      phone: teacher.phone ?? '', gender: teacher.gender ?? '', qualification: teacher.qualification ?? '',
      specialization: teacher.specialization ?? '', joiningDate: teacher.joiningDate ?? '', status: teacher.status,
    } : EMPTY);
  }, [show, teacher, reset]);

  const onSubmit = async (v: TeacherForm) => {
    const payload = emptyToUndefined({
      ...v,
      employeeCode: editing ? undefined : v.employeeCode,
      status: editing ? v.status : undefined,
      username: editing ? undefined : v.username,
      password: editing ? undefined : v.password,
    }) as TeacherPayload;
    try {
      if (editing) await teacherService.update(teacher.id, payload);
      else await teacherService.create(payload);
      toast.success(editing ? 'Teacher updated' : 'Teacher added');
      onSaved();
    } catch (e) {
      if (!applyServerErrors(e, setError)) toast.error(getErrorMessage(e));
    }
  };

  return (
    <Modal show={show} onHide={onClose} size="lg" backdrop="static">
      <Form noValidate onSubmit={handleSubmit(onSubmit)}>
        <Modal.Header closeButton><Modal.Title className="h5">{editing ? `Edit ${teacher.fullName}` : 'Add teacher'}</Modal.Title></Modal.Header>
        <Modal.Body>
          <Row>
            <Col md={4}><FormField label="Employee code (blank = auto)" registration={register('employeeCode')} error={errors.employeeCode} disabled={editing} /></Col>
            <Col md={4}><FormField label="First name *" registration={register('firstName')} error={errors.firstName} /></Col>
            <Col md={4}><FormField label="Last name *" registration={register('lastName')} error={errors.lastName} /></Col>
            <Col md={6}><FormField label="Email *" type="email" registration={register('email')} error={errors.email} /></Col>
            <Col md={6}><FormField label="Phone" registration={register('phone')} error={errors.phone} /></Col>
            <Col md={4}>
              <FormField label="Gender" as="select" registration={register('gender')} error={errors.gender}
                options={[{ value: 'MALE', label: 'Male' }, { value: 'FEMALE', label: 'Female' }, { value: 'OTHER', label: 'Other' }]} />
            </Col>
            <Col md={4}><FormField label="Joining date" type="date" registration={register('joiningDate')} error={errors.joiningDate} /></Col>
            {editing && (
              <Col md={4}>
                <FormField label="Status" as="select" registration={register('status')} error={errors.status}
                  options={['ACTIVE', 'ON_LEAVE', 'RESIGNED'].map((s) => ({ value: s, label: s }))} />
              </Col>
            )}
            <Col md={6}><FormField label="Qualification" registration={register('qualification')} error={errors.qualification} /></Col>
            <Col md={6}><FormField label="Specialization" registration={register('specialization')} error={errors.specialization} /></Col>
            {!editing && (
              <>
                <Col md={12}><hr /><p className="small text-muted">Optional: create a TEACHER login</p></Col>
                <Col md={6}><FormField label="Login username" registration={register('username')} error={errors.username} /></Col>
                <Col md={6}><FormField label="Login password" type="password" registration={register('password')} error={errors.password} /></Col>
              </>
            )}
          </Row>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" disabled={isSubmitting}>Save</Button>
        </Modal.Footer>
      </Form>
    </Modal>
  );
}
