import { Button, Card, Col, Form, Row } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAuth } from '../../hooks/useAuth';
import { authService } from '../../services/authService';
import { PageHeader } from '../../components/common/PageHeader';
import { FormField } from '../../components/common/FormField';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { roleLabel } from '../../utils/roles';

const schema = z
  .object({
    currentPassword: z.string().min(1, 'Required'),
    newPassword: z.string().min(8, 'At least 8 characters'),
    confirmPassword: z.string(),
  })
  .refine((v) => v.newPassword === v.confirmPassword, { path: ['confirmPassword'], message: 'Passwords do not match' });
type PasswordForm = z.infer<typeof schema>;

export function ProfilePage() {
  const { user } = useAuth();
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<PasswordForm>({
    resolver: zodResolver(schema),
  });

  const onSubmit = async (v: PasswordForm) => {
    try {
      await authService.changePassword(v.currentPassword, v.newPassword);
      toast.success('Password changed');
      reset();
    } catch (e) {
      if (!applyServerErrors(e, setError)) toast.error(getErrorMessage(e));
    }
  };

  return (
    <>
      <PageHeader title="My profile" />
      <Row className="g-4">
        <Col md={5}>
          <Card className="border-0 shadow-sm">
            <Card.Body>
              <dl className="mb-0">
                <dt>Name</dt><dd>{user?.displayName}</dd>
                <dt>Username</dt><dd>{user?.username}</dd>
                <dt>Email</dt><dd>{user?.email}</dd>
                <dt>Roles</dt><dd>{user?.roles.map((r) => roleLabel[r]).join(', ')}</dd>
              </dl>
            </Card.Body>
          </Card>
        </Col>
        <Col md={7}>
          <Card className="border-0 shadow-sm">
            <Card.Header className="bg-white fw-semibold">Change password</Card.Header>
            <Card.Body>
              <Form noValidate onSubmit={handleSubmit(onSubmit)}>
                <FormField label="Current password" type="password" registration={register('currentPassword')} error={errors.currentPassword} />
                <FormField label="New password" type="password" registration={register('newPassword')} error={errors.newPassword} />
                <FormField label="Confirm new password" type="password" registration={register('confirmPassword')} error={errors.confirmPassword} />
                <Button type="submit" disabled={isSubmitting}>Update password</Button>
              </Form>
            </Card.Body>
          </Card>
        </Col>
      </Row>
    </>
  );
}
