import { useState } from 'react';
import { Badge, Button, Card, Col, Form, Modal, ProgressBar, Row, Tab, Table, Tabs } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { transportService } from '../../services/transportService';
import { PageHeader } from '../../components/common/PageHeader';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { FormField } from '../../components/common/FormField';
import { StatusBadge } from '../../components/common/StatusBadge';
import { StudentPicker } from '../../components/common/StudentPicker';
import type { Bus, BusRoute, Driver, Student } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { formatDate, formatMoney } from '../../utils/format';
import { isoDate, moneyOrZero, optionalText, phone, positiveInt, requiredText } from '../../utils/validation';

/** ADMIN can look; only TRANSPORT_MANAGER can change (same rule as the backend). */
export function TransportPage() {
  const { hasAnyRole } = useAuth();
  const canEdit = hasAnyRole('TRANSPORT_MANAGER');
  return (
    <>
      <PageHeader title="Transport" subtitle={canEdit ? 'Buses, routes, drivers and seat allocation' : 'Read-only view (changes are made by the transport manager)'} />
      <Tabs defaultActiveKey="buses" className="mb-3" mountOnEnter>
        <Tab eventKey="buses" title="Buses"><Buses canEdit={canEdit} /></Tab>
        <Tab eventKey="routes" title="Routes"><RoutesTab canEdit={canEdit} /></Tab>
        <Tab eventKey="drivers" title="Drivers"><Drivers canEdit={canEdit} /></Tab>
      </Tabs>
    </>
  );
}

// ------------------------------------------------------------------ buses
const busSchema = z.object({
  registrationNumber: requiredText('Registration number', 20),
  model: optionalText(50),
  capacity: positiveInt('Capacity').refine((v) => Number(v) <= 100, 'At most 100 seats'),
  driverId: z.string(),
  routeId: z.string(),
  status: z.string(),
});
type BusForm = z.infer<typeof busSchema>;

function Buses({ canEdit }: { canEdit: boolean }) {
  const buses = useAsync(() => transportService.buses({ size: 100, sort: 'registrationNumber,asc' }), []);
  const drivers = useAsync(() => transportService.drivers(), []);
  const routes = useAsync(() => transportService.routes(), []);
  const [editing, setEditing] = useState<Bus | 'new' | null>(null);
  const [selected, setSelected] = useState<Bus | null>(null);
  const form = useForm<BusForm>({ resolver: zodResolver(busSchema) });

  const open = (b: Bus | 'new') => {
    form.reset(b === 'new'
      ? { registrationNumber: '', model: '', capacity: '40', driverId: '', routeId: '', status: 'ACTIVE' }
      : { registrationNumber: b.registrationNumber, model: b.model ?? '', capacity: String(b.capacity), driverId: b.driverId ? String(b.driverId) : '', routeId: b.routeId ? String(b.routeId) : '', status: b.status });
    setEditing(b);
  };

  const save = async (v: BusForm) => {
    const payload = {
      registrationNumber: v.registrationNumber, model: v.model || undefined, capacity: Number(v.capacity),
      driverId: v.driverId ? Number(v.driverId) : undefined, routeId: v.routeId ? Number(v.routeId) : undefined,
      status: v.status as Bus['status'],
    };
    try {
      if (editing && editing !== 'new') await transportService.updateBus(editing.id, payload);
      else await transportService.createBus(payload);
      toast.success('Bus saved');
      setEditing(null);
      buses.reload();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  const remove = async (b: Bus) => {
    try {
      await transportService.removeBus(b.id);
      toast.success('Bus deleted');
      buses.reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Row className="g-4">
      <Col lg={selected ? 7 : 12}>
        {canEdit && <div className="text-end mb-2"><Button onClick={() => open('new')}>+ Add bus</Button></div>}
        <ErrorAlert message={buses.error} onRetry={buses.reload} />
        <Card className="border-0 shadow-sm">
          {buses.loading ? <Loader /> : !buses.data?.content.length ? <EmptyState message="No buses yet." /> : (
            <Table hover responsive className="mb-0">
              <thead><tr><th>Bus</th><th>Route</th><th>Driver</th><th style={{ minWidth: 140 }}>Seats</th><th>Status</th><th /></tr></thead>
              <tbody>
                {buses.data.content.map((b) => (
                  <tr key={b.id} className={selected?.id === b.id ? 'table-primary' : ''}>
                    <td className="fw-semibold">{b.registrationNumber}<div className="small text-muted">{b.model}</div></td>
                    <td>{b.routeName ?? '-'}</td>
                    <td className="small">{b.driverName ?? '-'}<div className="text-muted">{b.driverPhone}</div></td>
                    <td>
                      <ProgressBar now={(b.occupiedSeats / b.capacity) * 100} variant={b.availableSeats ? 'success' : 'danger'} style={{ height: 6 }} />
                      <small>{b.occupiedSeats}/{b.capacity} ({b.availableSeats} free)</small>
                    </td>
                    <td><StatusBadge status={b.status} /></td>
                    <td className="text-end text-nowrap">
                      <Button size="sm" variant="outline-secondary" className="me-1" onClick={() => setSelected(b)}>Students</Button>
                      {canEdit && <>
                        <Button size="sm" variant="outline-primary" className="me-1" onClick={() => open(b)}>Edit</Button>
                        <Button size="sm" variant="outline-danger" onClick={() => remove(b)}>×</Button>
                      </>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          )}
        </Card>
      </Col>
      {selected && (
        <Col lg={5}>
          <BusStudents bus={selected} canEdit={canEdit} onChanged={buses.reload} onClose={() => setSelected(null)} />
        </Col>
      )}

      <Modal show={!!editing} onHide={() => setEditing(null)}>
        <Form noValidate onSubmit={form.handleSubmit(save)}>
          <Modal.Header closeButton><Modal.Title className="h5">{editing === 'new' ? 'Add bus' : 'Edit bus'}</Modal.Title></Modal.Header>
          <Modal.Body>
            <FormField label="Registration number *" registration={form.register('registrationNumber')} error={form.formState.errors.registrationNumber} />
            <Row>
              <Col><FormField label="Model" registration={form.register('model')} error={form.formState.errors.model} /></Col>
              <Col><FormField label="Capacity *" type="number" registration={form.register('capacity')} error={form.formState.errors.capacity} /></Col>
            </Row>
            <FormField label="Driver" as="select" options={drivers.data?.map((d) => ({ value: d.id, label: d.fullName }))} registration={form.register('driverId')} />
            <FormField label="Route" as="select" options={routes.data?.map((r) => ({ value: r.id, label: `${r.routeCode} - ${r.name}` }))} registration={form.register('routeId')} />
            <FormField label="Status" as="select" options={['ACTIVE', 'MAINTENANCE', 'INACTIVE'].map((s) => ({ value: s, label: s }))} registration={form.register('status')} />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={form.formState.isSubmitting}>Save</Button></Modal.Footer>
        </Form>
      </Modal>
    </Row>
  );
}

function BusStudents({ bus, canEdit, onChanged, onClose }: { bus: Bus; canEdit: boolean; onChanged: () => void; onClose: () => void }) {
  const { data, loading, reload } = useAsync(() => transportService.busStudents(bus.id), [bus.id]);
  const [student, setStudent] = useState<Student | null>(null);
  const [stop, setStop] = useState('');

  const allocate = async () => {
    if (!student) return;
    try {
      await transportService.allocate({ studentId: student.id, busId: bus.id, pickupStop: stop || undefined });
      toast.success(`${student.fullName} allocated to ${bus.registrationNumber}`);
      setStudent(null);
      setStop('');
      reload();
      onChanged();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const end = async (id: number) => {
    try {
      await transportService.endAllocation(id);
      toast.success('Allocation ended');
      reload();
      onChanged();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Card className="border-0 shadow-sm">
      <Card.Header className="bg-white d-flex justify-content-between">
        <span className="fw-semibold">Riders of {bus.registrationNumber}</span>
        <Button size="sm" variant="link" className="p-0" onClick={onClose}>close</Button>
      </Card.Header>
      <Card.Body>
        {canEdit && (
          <div className="mb-3">
            <StudentPicker value={student} onChange={setStudent} />
            <div className="d-flex gap-2">
              <Form.Control size="sm" placeholder="Pickup stop (optional)" value={stop} onChange={(e) => setStop(e.target.value)} />
              <Button size="sm" disabled={!student} onClick={allocate}>Allocate</Button>
            </div>
          </div>
        )}
        {loading ? <Loader /> : !data?.length ? <p className="text-muted small">No students on this bus.</p> : (
          <Table size="sm" className="mb-0">
            <tbody>
              {data.map((a) => (
                <tr key={a.id}>
                  <td>{a.studentName}<div className="small text-muted">{a.className} · {a.pickupStop ?? 'no stop'} · since {formatDate(a.startDate)}</div></td>
                  <td className="text-end">{canEdit && <Button size="sm" variant="outline-danger" onClick={() => end(a.id)}>End</Button>}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card.Body>
    </Card>
  );
}

// ------------------------------------------------------------------ routes
const routeSchema = z.object({
  routeCode: requiredText('Route code', 20),
  name: requiredText('Name', 100),
  startPoint: requiredText('Start point', 100),
  endPoint: requiredText('End point', 100),
  stops: optionalText(1000),
  monthlyFee: moneyOrZero('Monthly fee'),
});
type RouteForm = z.infer<typeof routeSchema>;

function RoutesTab({ canEdit }: { canEdit: boolean }) {
  const { data, loading, error, reload } = useAsync(() => transportService.routes(), []);
  const [editing, setEditing] = useState<BusRoute | 'new' | null>(null);
  const form = useForm<RouteForm>({ resolver: zodResolver(routeSchema) });

  const open = (r: BusRoute | 'new') => {
    form.reset(r === 'new'
      ? { routeCode: '', name: '', startPoint: '', endPoint: '', stops: '', monthlyFee: '' }
      : { routeCode: r.routeCode, name: r.name, startPoint: r.startPoint, endPoint: r.endPoint, stops: r.stops ?? '', monthlyFee: String(r.monthlyFee) });
    setEditing(r);
  };

  const save = async (v: RouteForm) => {
    const payload = { ...v, stops: v.stops || undefined, monthlyFee: Number(v.monthlyFee) };
    try {
      if (editing && editing !== 'new') await transportService.updateRoute(editing.id, payload);
      else await transportService.createRoute(payload);
      toast.success('Route saved');
      setEditing(null);
      reload();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  const remove = async (r: BusRoute) => {
    try {
      await transportService.removeRoute(r.id);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <>
      {canEdit && <div className="text-end mb-2"><Button onClick={() => open('new')}>+ Add route</Button></div>}
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.length ? <EmptyState message="No routes yet." /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Code</th><th>Name</th><th>From → To</th><th>Stops</th><th>Monthly fee</th><th /></tr></thead>
            <tbody>
              {data.map((r) => (
                <tr key={r.id}>
                  <td><Badge bg="secondary">{r.routeCode}</Badge></td><td>{r.name}</td><td>{r.startPoint} → {r.endPoint}</td>
                  <td className="small text-muted">{r.stops ?? '-'}</td><td>{formatMoney(r.monthlyFee)}</td>
                  <td className="text-end text-nowrap">{canEdit && <>
                    <Button size="sm" variant="outline-primary" className="me-1" onClick={() => open(r)}>Edit</Button>
                    <Button size="sm" variant="outline-danger" onClick={() => remove(r)}>×</Button>
                  </>}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Modal show={!!editing} onHide={() => setEditing(null)}>
        <Form noValidate onSubmit={form.handleSubmit(save)}>
          <Modal.Header closeButton><Modal.Title className="h5">{editing === 'new' ? 'Add route' : 'Edit route'}</Modal.Title></Modal.Header>
          <Modal.Body>
            <Row>
              <Col md={4}><FormField label="Code *" registration={form.register('routeCode')} error={form.formState.errors.routeCode} /></Col>
              <Col md={8}><FormField label="Name *" registration={form.register('name')} error={form.formState.errors.name} /></Col>
              <Col md={6}><FormField label="Start point *" registration={form.register('startPoint')} error={form.formState.errors.startPoint} /></Col>
              <Col md={6}><FormField label="End point *" registration={form.register('endPoint')} error={form.formState.errors.endPoint} /></Col>
            </Row>
            <FormField label="Stops (comma separated)" as="textarea" registration={form.register('stops')} error={form.formState.errors.stops} />
            <FormField label="Monthly fee *" registration={form.register('monthlyFee')} error={form.formState.errors.monthlyFee} />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={form.formState.isSubmitting}>Save</Button></Modal.Footer>
        </Form>
      </Modal>
    </>
  );
}

// ------------------------------------------------------------------ drivers
const driverSchema = z.object({
  fullName: requiredText('Full name', 100),
  licenseNumber: requiredText('License number', 30),
  phone,
  licenseExpiry: isoDate('License expiry'),
  address: optionalText(255),
});
type DriverForm = z.infer<typeof driverSchema>;

function Drivers({ canEdit }: { canEdit: boolean }) {
  const { data, loading, error, reload } = useAsync(() => transportService.drivers(), []);
  const [editing, setEditing] = useState<Driver | 'new' | null>(null);
  const form = useForm<DriverForm>({ resolver: zodResolver(driverSchema) });

  const open = (d: Driver | 'new') => {
    form.reset(d === 'new'
      ? { fullName: '', licenseNumber: '', phone: '', licenseExpiry: '', address: '' }
      : { fullName: d.fullName, licenseNumber: d.licenseNumber, phone: d.phone, licenseExpiry: d.licenseExpiry, address: d.address ?? '' });
    setEditing(d);
  };

  const save = async (v: DriverForm) => {
    const payload = { ...v, address: v.address || undefined };
    try {
      if (editing && editing !== 'new') await transportService.updateDriver(editing.id, payload);
      else await transportService.createDriver(payload);
      toast.success('Driver saved');
      setEditing(null);
      reload();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  const remove = async (d: Driver) => {
    try {
      await transportService.removeDriver(d.id);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const soon = new Date();
  soon.setDate(soon.getDate() + 30);

  return (
    <>
      {canEdit && <div className="text-end mb-2"><Button onClick={() => open('new')}>+ Add driver</Button></div>}
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.length ? <EmptyState message="No drivers yet." /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Name</th><th>Phone</th><th>License</th><th>Expires</th><th /></tr></thead>
            <tbody>
              {data.map((d) => (
                <tr key={d.id}>
                  <td>{d.fullName}</td><td>{d.phone}</td><td><code>{d.licenseNumber}</code></td>
                  <td>{formatDate(d.licenseExpiry)} {new Date(d.licenseExpiry) < soon && <Badge bg="warning">renew soon</Badge>}</td>
                  <td className="text-end text-nowrap">{canEdit && <>
                    <Button size="sm" variant="outline-primary" className="me-1" onClick={() => open(d)}>Edit</Button>
                    <Button size="sm" variant="outline-danger" onClick={() => remove(d)}>×</Button>
                  </>}</td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Modal show={!!editing} onHide={() => setEditing(null)}>
        <Form noValidate onSubmit={form.handleSubmit(save)}>
          <Modal.Header closeButton><Modal.Title className="h5">{editing === 'new' ? 'Add driver' : 'Edit driver'}</Modal.Title></Modal.Header>
          <Modal.Body>
            <FormField label="Full name *" registration={form.register('fullName')} error={form.formState.errors.fullName} />
            <Row>
              <Col><FormField label="License number *" registration={form.register('licenseNumber')} error={form.formState.errors.licenseNumber} /></Col>
              <Col><FormField label="License expiry *" type="date" registration={form.register('licenseExpiry')} error={form.formState.errors.licenseExpiry} /></Col>
            </Row>
            <FormField label="Phone *" registration={form.register('phone')} error={form.formState.errors.phone} />
            <FormField label="Address" registration={form.register('address')} error={form.formState.errors.address} />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={form.formState.isSubmitting}>Save</Button></Modal.Footer>
        </Form>
      </Modal>
    </>
  );
}
