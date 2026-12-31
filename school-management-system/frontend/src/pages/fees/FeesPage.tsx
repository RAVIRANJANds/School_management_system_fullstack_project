import { useState } from 'react';
import { Button, Card, Col, Form, Row, Tab, Table, Tabs } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { feeService } from '../../services/feeService';
import { classService } from '../../services/classService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { FormField } from '../../components/common/FormField';
import { StatusBadge } from '../../components/common/StatusBadge';
import { StudentPicker } from '../../components/common/StudentPicker';
import { PaymentModal } from './PaymentModal';
import type { Fee, FeeStructure, FeeType, PaymentStatus, Student } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { formatDate, formatMoney, humanize } from '../../utils/format';
import { isoDate, money, optionalText, requiredText } from '../../utils/validation';

export function FeesPage() {
  return (
    <>
      <PageHeader title="Fees" subtitle="Fee structures, student fees, payments and receipts" />
      <Tabs defaultActiveKey="fees" className="mb-3" mountOnEnter>
        <Tab eventKey="fees" title="Student fees"><FeeList /></Tab>
        <Tab eventKey="structures" title="Fee structures"><Structures /></Tab>
        <Tab eventKey="single" title="One-off fee"><SingleFee /></Tab>
      </Tabs>
    </>
  );
}

function FeeList() {
  const [status, setStatus] = useState<PaymentStatus | ''>('');
  const [student, setStudent] = useState<Student | null>(null);
  const [page, setPage] = useState(0);
  const [paying, setPaying] = useState<Fee | null>(null);
  const { data, loading, error, reload } = useAsync(
    () => feeService.search({ status: status || undefined, studentId: student?.id, page, size: 15, sort: 'dueDate,asc' }),
    [status, student, page],
  );

  return (
    <>
      <Card className="border-0 shadow-sm mb-3">
        <Card.Body>
          <Row className="g-2">
            <Col md={7}><StudentPicker value={student} onChange={(s) => { setStudent(s); setPage(0); }} /></Col>
            <Col md={5}>
              <Form.Select value={status} onChange={(e) => { setStatus(e.target.value as PaymentStatus | ''); setPage(0); }}>
                <option value="">Any status</option>
                {['PENDING', 'PARTIALLY_PAID', 'OVERDUE', 'PAID'].map((s) => <option key={s} value={s}>{humanize(s)}</option>)}
              </Form.Select>
            </Col>
          </Row>
          {student && <Link to={`/students/${student.id}`} className="small">Open {student.fullName}'s full fee and payment history →</Link>}
        </Card.Body>
      </Card>
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.content.length ? <EmptyState message="No fees match." /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Student</th><th>Fee</th><th>Due</th><th>Amount</th><th>Paid</th><th>Balance</th><th>Status</th><th /></tr></thead>
            <tbody>
              {data.content.map((f) => (
                <tr key={f.id}>
                  <td>{f.studentName}<div className="small text-muted">{f.admissionNumber}</div></td>
                  <td>{f.description}</td><td>{formatDate(f.dueDate)}</td><td>{formatMoney(f.amountDue)}</td>
                  <td>{formatMoney(f.amountPaid)}</td><td className="fw-semibold">{formatMoney(f.balance)}</td>
                  <td><StatusBadge status={f.status} /></td>
                  <td className="text-end">{f.status !== 'PAID' && <Button size="sm" variant="success" onClick={() => setPaying(f)}>Record payment</Button>}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />
      <PaymentModal fee={paying} onClose={() => setPaying(null)} onPaid={() => { setPaying(null); reload(); }} />
    </>
  );
}

const FEE_TYPES: FeeType[] = ['TUITION', 'ADMISSION', 'EXAM', 'LIBRARY', 'TRANSPORT', 'SPORTS', 'OTHER'];
const structureSchema = z.object({
  classId: z.string().min(1, 'Choose a class'),
  feeType: z.string().min(1, 'Choose a type'),
  amount: money('Amount'),
  academicYear: z.string().regex(/^\d{4}-\d{4}$/, 'Format: 2026-2027'),
  description: optionalText(255),
});
type StructureForm = z.infer<typeof structureSchema>;

function Structures() {
  const classes = useAsync(() => classService.list(), []);
  const { data, loading, error, reload } = useAsync(() => feeService.structures(), []);
  const [generateFor, setGenerateFor] = useState<FeeStructure | null>(null);
  const [dueDate, setDueDate] = useState('');
  const year = new Date().getFullYear();
  const form = useForm<StructureForm>({
    resolver: zodResolver(structureSchema),
    defaultValues: { classId: '', feeType: 'TUITION', amount: '', academicYear: `${year}-${year + 1}`, description: '' },
  });

  const create = async (v: StructureForm) => {
    try {
      await feeService.createStructure({ ...v, classId: Number(v.classId), feeType: v.feeType as FeeType, amount: Number(v.amount), description: v.description || undefined });
      toast.success('Fee structure created');
      form.reset({ ...v, amount: '', description: '' });
      reload();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  const generate = async () => {
    if (!generateFor || !dueDate) return;
    try {
      const r = await feeService.generate(generateFor.id, dueDate);
      toast.success(`Created ${r.created} fees (${r.skippedAlreadyExisting} students already had this fee)`);
      setGenerateFor(null);
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const remove = async (s: FeeStructure) => {
    try {
      await feeService.removeStructure(s.id);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Row className="g-4">
      <Col lg={8}>
        <ErrorAlert message={error} onRetry={reload} />
        <Card className="border-0 shadow-sm">
          {loading ? <Loader /> : !data?.length ? <EmptyState message="No fee structures yet." /> : (
            <Table hover responsive className="mb-0">
              <thead><tr><th>Class</th><th>Type</th><th>Year</th><th>Amount</th><th /></tr></thead>
              <tbody>
                {data.map((s) => (
                  <tr key={s.id}>
                    <td>{s.className}</td><td>{humanize(s.feeType)}</td><td>{s.academicYear}</td><td>{formatMoney(s.amount)}</td>
                    <td className="text-end text-nowrap">
                      <Button size="sm" variant="outline-primary" className="me-1" onClick={() => { setGenerateFor(s); setDueDate(''); }}>Generate fees</Button>
                      <Button size="sm" variant="outline-danger" onClick={() => remove(s)}>×</Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          )}
        </Card>
        {generateFor && (
          <Card className="border-0 shadow-sm mt-3">
            <Card.Body>
              <p className="mb-2">Create a <strong>{humanize(generateFor.feeType)}</strong> fee of {formatMoney(generateFor.amount)} for every active student of <strong>{generateFor.className}</strong>. Running it again never creates duplicates.</p>
              <div className="d-flex gap-2">
                <Form.Control type="date" style={{ maxWidth: 200 }} value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
                <Button disabled={!dueDate} onClick={generate}>Generate</Button>
                <Button variant="link" onClick={() => setGenerateFor(null)}>Cancel</Button>
              </div>
            </Card.Body>
          </Card>
        )}
      </Col>
      <Col lg={4}>
        <Card className="border-0 shadow-sm">
          <Card.Header className="bg-white fw-semibold">New fee structure</Card.Header>
          <Card.Body>
            <Form noValidate onSubmit={form.handleSubmit(create)}>
              <FormField label="Class *" as="select" options={classes.data?.map((c) => ({ value: c.id, label: `${c.name} (${c.academicYear})` }))} registration={form.register('classId')} error={form.formState.errors.classId} />
              <FormField label="Type *" as="select" options={FEE_TYPES.map((t) => ({ value: t, label: humanize(t) }))} registration={form.register('feeType')} error={form.formState.errors.feeType} />
              <FormField label="Amount *" registration={form.register('amount')} error={form.formState.errors.amount} />
              <FormField label="Academic year *" registration={form.register('academicYear')} error={form.formState.errors.academicYear} />
              <FormField label="Description" registration={form.register('description')} error={form.formState.errors.description} />
              <Button type="submit" disabled={form.formState.isSubmitting}>Create</Button>
            </Form>
          </Card.Body>
        </Card>
      </Col>
    </Row>
  );
}

const singleSchema = z.object({
  description: requiredText('Description', 255),
  amount: money('Amount'),
  dueDate: isoDate('Due date'),
});
type SingleForm = z.infer<typeof singleSchema>;

function SingleFee() {
  const [student, setStudent] = useState<Student | null>(null);
  const form = useForm<SingleForm>({ resolver: zodResolver(singleSchema), defaultValues: { description: '', amount: '', dueDate: '' } });

  const create = async (v: SingleForm) => {
    if (!student) {
      toast.error('Choose a student first');
      return;
    }
    try {
      await feeService.createFee({ studentId: student.id, description: v.description, amount: Number(v.amount), dueDate: v.dueDate });
      toast.success(`Fee added for ${student.fullName}`);
      form.reset();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  return (
    <Card className="border-0 shadow-sm" style={{ maxWidth: 560 }}>
      <Card.Body>
        <p className="text-muted small">For a charge that applies to one student only (e.g. a lost library book, a field trip).</p>
        <Form.Label>Student *</Form.Label>
        <StudentPicker value={student} onChange={setStudent} />
        <Form noValidate onSubmit={form.handleSubmit(create)}>
          <FormField label="Description *" registration={form.register('description')} error={form.formState.errors.description} />
          <Row>
            <Col><FormField label="Amount *" registration={form.register('amount')} error={form.formState.errors.amount} /></Col>
            <Col><FormField label="Due date *" type="date" registration={form.register('dueDate')} error={form.formState.errors.dueDate} /></Col>
          </Row>
          <Button type="submit" disabled={form.formState.isSubmitting}>Add fee</Button>
        </Form>
      </Card.Body>
    </Card>
  );
}
