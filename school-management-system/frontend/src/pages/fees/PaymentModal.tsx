import { useEffect } from 'react';
import { Alert, Button, Form, Modal } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useNavigate } from 'react-router-dom';
import { FormField } from '../../components/common/FormField';
import { feeService } from '../../services/feeService';
import type { Fee, PaymentMethod } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { formatMoney } from '../../utils/format';
import { money, optionalText } from '../../utils/validation';

const METHODS: PaymentMethod[] = ['CASH', 'CARD', 'UPI', 'BANK_TRANSFER', 'SIMULATED_ONLINE'];

/**
 * Records a payment. NOTE: this is a SIMULATED gateway - no card data is ever
 * collected. A student paying online can only use SIMULATED_ONLINE.
 */
export function PaymentModal({ fee, studentMode = false, onClose, onPaid }: {
  fee: Fee | null; studentMode?: boolean; onClose: () => void; onPaid: () => void;
}) {
  const navigate = useNavigate();
  const schema = z.object({
    amount: money('Amount').refine((v) => !fee || Number(v) <= fee.balance, `Cannot exceed the balance ${formatMoney(fee?.balance)}`),
    method: z.string().min(1, 'Choose a method'),
    remarks: optionalText(255),
  });
  type PayForm = z.infer<typeof schema>;
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<PayForm>({ resolver: zodResolver(schema) });

  useEffect(() => {
    if (fee) reset({ amount: String(fee.balance), method: studentMode ? 'SIMULATED_ONLINE' : 'CASH', remarks: '' });
  }, [fee, studentMode, reset]);

  const submit = async (v: PayForm) => {
    if (!fee) return;
    try {
      const payment = await feeService.pay({ feeId: fee.id, amount: Number(v.amount), method: v.method as PaymentMethod, remarks: v.remarks || undefined });
      toast.success(`Payment recorded - receipt ${payment.receiptNumber}`);
      onPaid();
      navigate(`/fees/receipt/${payment.id}`);
    } catch (e) {
      if (!applyServerErrors(e, setError)) toast.error(getErrorMessage(e));
    }
  };

  return (
    <Modal show={!!fee} onHide={onClose}>
      <Form noValidate onSubmit={handleSubmit(submit)}>
        <Modal.Header closeButton><Modal.Title className="h5">Pay: {fee?.description}</Modal.Title></Modal.Header>
        <Modal.Body>
          <p className="mb-3">{fee?.studentName} · balance <strong>{formatMoney(fee?.balance)}</strong></p>
          <FormField label="Amount *" registration={register('amount')} error={errors.amount} />
          <FormField label="Method *" as="select" disabled={studentMode} registration={register('method')} error={errors.method}
            options={METHODS.map((m) => ({ value: m, label: m.replace('_', ' ') }))} />
          <FormField label="Remarks" registration={register('remarks')} error={errors.remarks} />
          {studentMode && <Alert variant="info" className="small mb-0">Demo gateway: no real money moves and no card details are requested.</Alert>}
        </Modal.Body>
        <Modal.Footer>
          <Button variant="secondary" onClick={onClose}>Cancel</Button>
          <Button type="submit" variant="success" disabled={isSubmitting}>{isSubmitting ? 'Processing...' : 'Confirm payment'}</Button>
        </Modal.Footer>
      </Form>
    </Modal>
  );
}
