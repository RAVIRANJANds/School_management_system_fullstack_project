import { useState } from 'react';
import { Badge, Button, Card, Form, Modal, Table } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { userService } from '../../services/userService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { FormField } from '../../components/common/FormField';
import type { Role } from '../../types/api';
import type { UserAccount } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { formatDate } from '../../utils/format';
import { ALL_ROLES, roleLabel } from '../../utils/roles';

const schema = z.object({
  username: z.string().trim().min(3, 'At least 3 characters').max(50).regex(/^[a-zA-Z0-9._-]+$/, 'Letters, digits, . _ - only'),
  email: z.email('Valid email required'),
  password: z.string().min(8, 'At least 8 characters').max(100),
});
type UserForm = z.infer<typeof schema>;

/** Staff accounts (librarian, transport manager, extra admins). Student/teacher logins are created from their own forms. */
export function UsersPage() {
  const { user: me } = useAuth();
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useAsync(() => userService.list({ page, size: 15, sort: 'username,asc' }), [page]);
  const [showCreate, setShowCreate] = useState(false);
  const [roles, setRoles] = useState<Role[]>(['LIBRARIAN']);
  const [editingRoles, setEditingRoles] = useState<UserAccount | null>(null);
  const form = useForm<UserForm>({ resolver: zodResolver(schema), defaultValues: { username: '', email: '', password: '' } });

  const create = async (v: UserForm) => {
    if (!roles.length) {
      toast.error('Pick at least one role');
      return;
    }
    try {
      await userService.create({ ...v, roles });
      toast.success('User created');
      setShowCreate(false);
      form.reset();
      reload();
    } catch (e) {
      if (!applyServerErrors(e, form.setError)) toast.error(getErrorMessage(e));
    }
  };

  const saveRoles = async () => {
    if (!editingRoles) return;
    try {
      await userService.updateRoles(editingRoles.id, roles);
      toast.success('Roles updated');
      setEditingRoles(null);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const toggle = async (u: UserAccount) => {
    try {
      await userService.setEnabled(u.id, !u.enabled);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const RoleChecks = () => (
    <div className="mb-2">
      {ALL_ROLES.map((r) => (
        <Form.Check inline key={r} id={`role-${r}`} label={roleLabel[r]} checked={roles.includes(r)}
          onChange={(e) => setRoles(e.target.checked ? [...roles, r] : roles.filter((x) => x !== r))} />
      ))}
    </div>
  );

  return (
    <>
      <PageHeader title="User accounts" subtitle="Disabling a user also revokes their refresh tokens"
        actions={<Button onClick={() => { setRoles(['LIBRARIAN']); setShowCreate(true); }}>+ New user</Button>} />
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Username</th><th>Email</th><th>Roles</th><th>Created</th><th>Status</th><th /></tr></thead>
            <tbody>
              {data?.content.map((u) => (
                <tr key={u.id}>
                  <td className="fw-semibold">{u.username}</td><td className="small">{u.email}</td>
                  <td>{u.roles.map((r) => <Badge key={r} bg="secondary" className="me-1">{roleLabel[r]}</Badge>)}</td>
                  <td className="small">{formatDate(u.createdAt)}</td>
                  <td>{u.enabled ? <Badge bg="success">enabled</Badge> : <Badge bg="danger">disabled</Badge>}</td>
                  <td className="text-end text-nowrap">
                    <Button size="sm" variant="outline-primary" className="me-1" onClick={() => { setRoles(u.roles); setEditingRoles(u); }}>Roles</Button>
                    <Button size="sm" variant={u.enabled ? 'outline-danger' : 'outline-success'} disabled={u.id === me?.id} onClick={() => toggle(u)}>
                      {u.enabled ? 'Disable' : 'Enable'}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />

      <Modal show={showCreate} onHide={() => setShowCreate(false)}>
        <Form noValidate onSubmit={form.handleSubmit(create)}>
          <Modal.Header closeButton><Modal.Title className="h5">New user</Modal.Title></Modal.Header>
          <Modal.Body>
            <FormField label="Username *" registration={form.register('username')} error={form.formState.errors.username} />
            <FormField label="Email *" type="email" registration={form.register('email')} error={form.formState.errors.email} />
            <FormField label="Initial password *" type="password" registration={form.register('password')} error={form.formState.errors.password} />
            <Form.Label>Roles *</Form.Label>
            <RoleChecks />
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={form.formState.isSubmitting}>Create</Button></Modal.Footer>
        </Form>
      </Modal>
      <Modal show={!!editingRoles} onHide={() => setEditingRoles(null)}>
        <Modal.Header closeButton><Modal.Title className="h5">Roles of {editingRoles?.username}</Modal.Title></Modal.Header>
        <Modal.Body><RoleChecks /></Modal.Body>
        <Modal.Footer><Button disabled={!roles.length} onClick={saveRoles}>Save</Button></Modal.Footer>
      </Modal>
    </>
  );
}
