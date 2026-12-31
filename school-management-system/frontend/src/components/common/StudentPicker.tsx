import { useEffect, useState } from 'react';
import { Form, ListGroup } from 'react-bootstrap';
import { studentService } from '../../services/studentService';
import { useDebounce } from '../../hooks/useDebounce';
import type { Student } from '../../types/models';

/** Search-as-you-type student selector (used by library, transport and fees). */
export function StudentPicker({ value, onChange }: { value: Student | null; onChange: (s: Student | null) => void }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<Student[]>([]);
  const debounced = useDebounce(query, 300);

  useEffect(() => {
    if (debounced.trim().length < 2) {
      setResults([]);
      return;
    }
    studentService
      .search({ name: debounced, size: 8, status: 'ACTIVE' })
      .then((p) => setResults(p.content))
      .catch(() => setResults([]));
  }, [debounced]);

  if (value) {
    return (
      <div className="d-flex justify-content-between align-items-center border rounded p-2 mb-3">
        <span>
          <strong>{value.fullName}</strong> <small className="text-muted">({value.admissionNumber} · {value.className}-{value.sectionName})</small>
        </span>
        <button type="button" className="btn btn-sm btn-link" onClick={() => onChange(null)}>
          change
        </button>
      </div>
    );
  }
  return (
    <div className="mb-3 position-relative">
      <Form.Control placeholder="Type a student name (min 2 letters)" value={query} onChange={(e) => setQuery(e.target.value)} />
      {results.length > 0 && (
        <ListGroup className="position-absolute w-100 shadow" style={{ zIndex: 10 }}>
          {results.map((s) => (
            <ListGroup.Item action key={s.id} onClick={() => { onChange(s); setQuery(''); setResults([]); }}>
              {s.fullName} <small className="text-muted">({s.admissionNumber} · {s.className}-{s.sectionName})</small>
            </ListGroup.Item>
          ))}
        </ListGroup>
      )}
    </div>
  );
}
