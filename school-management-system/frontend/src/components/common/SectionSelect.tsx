import { Form } from 'react-bootstrap';
import { useAsync } from '../../hooks/useAsync';
import { classService } from '../../services/classService';

/** Grouped <select> of every class -> section, e.g. "Grade 5 - A". */
export function SectionSelect({ value, onChange, label = 'Section', includeAll = false }: {
  value: number | ''; onChange: (id: number | '') => void; label?: string; includeAll?: boolean;
}) {
  const { data: classes } = useAsync(() => classService.list(), []);
  return (
    <Form.Group>
      <Form.Label className="small text-muted mb-1">{label}</Form.Label>
      <Form.Select value={value} onChange={(e) => onChange(e.target.value ? Number(e.target.value) : '')}>
        <option value="">{includeAll ? 'All sections' : '-- select section --'}</option>
        {classes?.map((c) => (
          <optgroup key={c.id} label={`${c.name} (${c.academicYear})`}>
            {c.sections.map((s) => (
              <option key={s.id} value={s.id}>
                {c.name} - {s.name}
              </option>
            ))}
          </optgroup>
        ))}
      </Form.Select>
    </Form.Group>
  );
}
