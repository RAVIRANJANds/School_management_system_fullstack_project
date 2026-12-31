import { useEffect } from 'react';
import { Button, Col, Form, Modal, Row } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { FormField } from '../../components/common/FormField';
import { useAsync } from '../../hooks/useAsync';
import { classService } from '../../services/classService';
import { studentService, type StudentPayload } from '../../services/studentService';
import type { Student } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { emptyToUndefined } from '../../utils/format';
import { isoDate, optionalEmail, optionalPhone, optionalText, phone, positiveInt, requiredText } from '../../utils/validation';

const schema = z.object({
  admissionNumber: optionalText(30),
  rollNumber: positiveInt('Roll number'),
  firstName: requiredText('First name', 60),
  lastName: requiredText('Last name', 60),
  dateOfBirth: isoDate('Date of birth'),
  gender: z.enum(['MALE', 'FEMALE', 'OTHER'], { message: 'Select a gender' }),
  email: optionalEmail,
  phone: optionalPhone,
  address: optionalText(255),
  guardianName: requiredText('Guardian name', 100),
  guardianPhone: phone,
  sectionId: z.string().min(1, 'Select a section'),
  status: z.string(),
  username: optionalText(50),
  password: z.string().refine((v) => v === '' || v.length >= 8, 'At least 8 characters'),
});
type StudentForm = z.infer<typeof schema>;

const EMPTY: StudentForm = {
  admissionNumber: '', rollNumber: '', firstName: '', lastName: '', dateOfBirth: '', gender: 'MALE', email: '',
  phone: '', address: '', guardianName: '', guardianPhone: '', sectionId: '', status: 'ACTIVE', username: '', password: '',
};

interface Props {
  show: boolean;
  student: Student | null; // null = create
  onClose: () => void;
  onSaved: (s: Student) => void;
}

export function StudentFormModal({ show, student, onClose, onSaved }: Props) {
  const editing = !!student;
  const { data: classes } = useAsync(() => classService.list(), []);
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<StudentForm>({
    resolver: zodResolver(schema),
    defaultValues: EMPTY,
  });

  useEffect(() => {
    if (!show) return;
    reset(student ? {
      ...EMPTY,
      admissionNumber: student.admissionNumber,
      rollNumber: String(student.rollNumber),
      firstName: student.firstName,
      lastName: student.lastName,
      dateOfBirth: student.dateOfBirth,
      gender: student.gender,
      email: student.email ?? '',
      phone: student.phone ?? '',
      address: student.address ?? '',
      guardianName: student.guardianName,
      guardianPhone: student.guardianPhone,
      sectionId: String(student.sectionId),
      status: student.status,
    } : EMPTY);
  }, [show, student, reset]);

  const sectionOptions = (classes ?? []).flatMap((c) =>
    c.sections.map((s) => ({ value: s.id, label: `${c.name} - ${s.name} (${c.academicYear})` })));

  const onSubmit = async (v: StudentForm) => {
    const payload = emptyToUndefined({
      ...v,
      rollNumber: Number(v.rollNumber),
      sectionId: Number(v.sectionId),
      status: editing ? (v.status as Student['status']) : undefined,
      admissionNumber: editing ? undefined : v.admissionNumber,
      username: editing ? undefined : v.username,
      password: editing ? undefined : v.password,
    }) as StudentPayload;
    try {
      const saved = editing ? await studentService.update(student.id, payload) : await studentService.create(payload);
      toast.success(editing ? 'Student updated' : `Student ${saved.admissionNumber} registered`);
      onSaved(saved);
    } catch (e) {
      if (!applyServerErrors(e, setError)) toast.error(getErrorMessage(e));
    }
  };

  return (
    <Modal show={show} onHide={onClose} size="lg" backdrop="static">
      <Form noValidate onSubmit={handleSubmit(onSubmit)}>
        <Modal.Header closeButton>
          <Modal.Title className="h5">{editing ? `Edit ${student.fullName}` : 'Register new student'}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          <Row>
            <Col md={4}><FormField label="Admission number (blank = auto)" registration={register('admissionNumber')} error={errors.admissionNumber} disabled={editing} /></Col>
            <Col md={4}><FormField label="Section *" as="select" options={sectionOptions} registration={register('sectionId')} error={errors.sectionId} /></Col>
            <Col md={4}><FormField label="Roll number *" type="number" registration={register('rollNumber')} error={errors.rollNumber} /></Col>
            <Col md={4}><FormField label="First name *" registration={register('firstName')} error={errors.firstName} /></Col>
            <Col md={4}><FormField label="Last name *" registration={register('lastName')} error={errors.lastName} /></Col>
            <Col md={4}><FormField label="Date of birth *" type="date" registration={register('dateOfBirth')} error={errors.dateOfBirth} /></Col>
            <Col md={4}>
              <FormField label="Gender *" as="select" registration={register('gender')} error={errors.gender}
                options={[{ value: 'MALE', label: 'Male' }, { value: 'FEMALE', label: 'Female' }, { value: 'OTHER', label: 'Other' }]} />
            </Col>
            <Col md={4}><FormField label="Email" type="email" registration={register('email')} error={errors.email} /></Col>
            <Col md={4}><FormField label="Phone" registration={register('phone')} error={errors.phone} /></Col>
            <Col md={6}><FormField label="Guardian name *" registration={register('guardianName')} error={errors.guardianName} /></Col>
            <Col md={6}><FormField label="Guardian phone *" registration={register('guardianPhone')} error={errors.guardianPhone} /></Col>
            <Col md={12}><FormField label="Address" as="textarea" registration={register('address')} error={errors.address} /></Col>
            {editing ? (
              <Col md={4}>
                <FormField label="Status" as="select" registration={register('status')} error={errors.status}
                  options={['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED'].map((s) => ({ value: s, label: s }))} />
              </Col>
            ) : (
              <>
                <Col md={12}><hr /><p className="small text-muted">Optional: create a STUDENT login (both fields required together)</p></Col>
                <Col md={6}><FormField label="Login username" registration={register('username')} error={errors.username} /></Col>
                <Col md={6}><FormField label="Login password" type="password" registration={register('password')} error={errors.password} /></Col>
              </>
            )}
          </Row>
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" disabled={isSubmitting}>{isSubmitting ? 'Saving...' : 'Save'}</Button>
        </Modal.Footer>
      </Form>
    </Modal>
  );
}
