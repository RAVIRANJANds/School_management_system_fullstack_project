import { Form } from 'react-bootstrap';
import type { FieldError, UseFormRegisterReturn } from 'react-hook-form';

interface Props {
  label: string;
  registration: UseFormRegisterReturn;
  error?: FieldError;
  type?: string;
  placeholder?: string;
  as?: 'input' | 'textarea' | 'select';
  options?: { value: string | number; label: string }[];
  disabled?: boolean;
  step?: string;
}

/** Label + input + red error text, wired to react-hook-form. */
export function FormField({ label, registration, error, type = 'text', placeholder, as = 'input', options, disabled, step }: Props) {
  const id = `field-${registration.name}`;
  return (
    <Form.Group className="mb-3" controlId={id}>
      <Form.Label>{label}</Form.Label>
      {as === 'select' ? (
        <Form.Select {...registration} isInvalid={!!error} disabled={disabled}>
          <option value="">-- select --</option>
          {options?.map((o) => (
            <option key={o.value} value={o.value}>
              {o.label}
            </option>
          ))}
        </Form.Select>
      ) : (
        <Form.Control
          {...registration}
          as={as === 'textarea' ? 'textarea' : undefined}
          rows={as === 'textarea' ? 2 : undefined}
          type={type}
          step={step}
          placeholder={placeholder}
          isInvalid={!!error}
          disabled={disabled}
        />
      )}
      <Form.Control.Feedback type="invalid">{error?.message}</Form.Control.Feedback>
    </Form.Group>
  );
}
