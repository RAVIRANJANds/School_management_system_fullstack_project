import { Spinner } from 'react-bootstrap';

export function Loader({ fullPage = false, label = 'Loading...' }: { fullPage?: boolean; label?: string }) {
  return (
    <div className={`d-flex align-items-center justify-content-center gap-2 ${fullPage ? 'vh-100' : 'py-5'}`}>
      <Spinner animation="border" size="sm" role="status" />
      <span className="text-muted">{label}</span>
    </div>
  );
}
