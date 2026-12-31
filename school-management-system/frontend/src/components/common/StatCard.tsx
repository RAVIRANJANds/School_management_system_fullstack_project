import { Card } from 'react-bootstrap';

export function StatCard({ label, value, hint, variant = 'primary' }: {
  label: string; value: string | number; hint?: string; variant?: string;
}) {
  return (
    <Card className={`h-100 border-0 shadow-sm border-start border-4 border-${variant}`}>
      <Card.Body>
        <div className="text-muted small text-uppercase">{label}</div>
        <div className="fs-3 fw-semibold">{value}</div>
        {hint && <div className="small text-muted">{hint}</div>}
      </Card.Body>
    </Card>
  );
}
