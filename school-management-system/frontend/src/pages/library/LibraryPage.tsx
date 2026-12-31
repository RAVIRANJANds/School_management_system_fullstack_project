import { useState } from 'react';
import { Badge, Button, Card, Col, Form, Modal, Row, Tab, Table, Tabs } from 'react-bootstrap';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'react-toastify';
import { useAsync } from '../../hooks/useAsync';
import { useAuth } from '../../hooks/useAuth';
import { useDebounce } from '../../hooks/useDebounce';
import { libraryService } from '../../services/libraryService';
import { PageHeader } from '../../components/common/PageHeader';
import { Pagination } from '../../components/common/Pagination';
import { Loader } from '../../components/common/Loader';
import { ErrorAlert } from '../../components/common/ErrorAlert';
import { EmptyState } from '../../components/common/EmptyState';
import { FormField } from '../../components/common/FormField';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { StudentPicker } from '../../components/common/StudentPicker';
import { StatusBadge } from '../../components/common/StatusBadge';
import type { Book, Student } from '../../types/models';
import { applyServerErrors, getErrorMessage } from '../../utils/errors';
import { formatDate, formatMoney } from '../../utils/format';
import { optionalText, positiveInt, requiredText } from '../../utils/validation';

export function LibraryPage() {
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole('ADMIN', 'LIBRARIAN');
  return (
    <>
      <PageHeader title="Library" subtitle={canManage ? 'Catalogue, issues, returns and overdue fines' : 'Browse the catalogue'} />
      {canManage ? (
        <Tabs defaultActiveKey="catalogue" className="mb-3" mountOnEnter>
          <Tab eventKey="catalogue" title="Catalogue"><Catalogue canManage /></Tab>
          <Tab eventKey="circulation" title="Issue / return"><Circulation /></Tab>
          <Tab eventKey="categories" title="Categories"><Categories /></Tab>
        </Tabs>
      ) : <Catalogue canManage={false} />}
    </>
  );
}

// ------------------------------------------------------------------ catalogue
const bookSchema = z.object({
  isbn: z.string().trim().regex(/^[0-9Xx-]{10,17}$/, 'ISBN must be 10-17 digits/dashes'),
  title: requiredText('Title', 255),
  author: requiredText('Author', 150),
  publisher: optionalText(150),
  publishedYear: z.string().regex(/^(\d{4})?$/, 'Four-digit year'),
  categoryId: z.string(),
  totalCopies: positiveInt('Total copies'),
  shelfLocation: optionalText(50),
});
type BookForm = z.infer<typeof bookSchema>;
const EMPTY_BOOK: BookForm = { isbn: '', title: '', author: '', publisher: '', publishedYear: '', categoryId: '', totalCopies: '1', shelfLocation: '' };

function Catalogue({ canManage }: { canManage: boolean }) {
  const [title, setTitle] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [availableOnly, setAvailableOnly] = useState(false);
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Book | 'new' | null>(null);
  const [deleting, setDeleting] = useState<Book | null>(null);
  const debounced = useDebounce(title);
  const categories = useAsync(() => libraryService.categories(), []);
  const { data, loading, error, reload } = useAsync(
    () => libraryService.searchBooks({ title: debounced, categoryId: categoryId ? Number(categoryId) : undefined, availableOnly, page, size: 10, sort: 'title,asc' }),
    [debounced, categoryId, availableOnly, page],
  );
  const { register, handleSubmit, reset, setError, formState: { errors, isSubmitting } } = useForm<BookForm>({
    resolver: zodResolver(bookSchema), defaultValues: EMPTY_BOOK,
  });

  const open = (b: Book | 'new') => {
    reset(b === 'new' ? EMPTY_BOOK : {
      isbn: b.isbn, title: b.title, author: b.author, publisher: b.publisher ?? '', publishedYear: b.publishedYear ? String(b.publishedYear) : '',
      categoryId: b.categoryId ? String(b.categoryId) : '', totalCopies: String(b.totalCopies), shelfLocation: b.shelfLocation ?? '',
    });
    setEditing(b);
  };

  const save = async (v: BookForm) => {
    const payload = {
      isbn: v.isbn, title: v.title, author: v.author, publisher: v.publisher || undefined,
      publishedYear: v.publishedYear ? Number(v.publishedYear) : undefined,
      categoryId: v.categoryId ? Number(v.categoryId) : undefined,
      totalCopies: Number(v.totalCopies), shelfLocation: v.shelfLocation || undefined,
    };
    try {
      if (editing && editing !== 'new') await libraryService.updateBook(editing.id, payload);
      else await libraryService.createBook(payload);
      toast.success('Book saved');
      setEditing(null);
      reload();
    } catch (e) {
      if (!applyServerErrors(e, setError)) toast.error(getErrorMessage(e));
    }
  };

  const remove = async () => {
    if (!deleting) return;
    try {
      await libraryService.removeBook(deleting.id);
      toast.success('Book deleted');
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    } finally {
      setDeleting(null);
    }
  };

  return (
    <>
      <Card className="border-0 shadow-sm mb-3">
        <Card.Body>
          <Row className="g-2 align-items-center">
            <Col md={5}><Form.Control placeholder="Search by title" value={title} onChange={(e) => { setTitle(e.target.value); setPage(0); }} /></Col>
            <Col md={3}>
              <Form.Select value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPage(0); }}>
                <option value="">All categories</option>
                {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </Form.Select>
            </Col>
            <Col md={2}><Form.Check id="avail" label="Available only" checked={availableOnly} onChange={(e) => { setAvailableOnly(e.target.checked); setPage(0); }} /></Col>
            <Col md={2} className="text-end">{canManage && <Button onClick={() => open('new')}>+ Add book</Button>}</Col>
          </Row>
        </Card.Body>
      </Card>
      <ErrorAlert message={error} onRetry={reload} />
      <Card className="border-0 shadow-sm">
        {loading ? <Loader /> : !data?.content.length ? <EmptyState /> : (
          <Table hover responsive className="mb-0">
            <thead><tr><th>Title</th><th>Author</th><th>Category</th><th>ISBN</th><th>Available</th><th>Shelf</th>{canManage && <th />}</tr></thead>
            <tbody>
              {data.content.map((b) => (
                <tr key={b.id}>
                  <td className="fw-semibold">{b.title}</td><td>{b.author}</td><td>{b.categoryName ?? '-'}</td><td><code>{b.isbn}</code></td>
                  <td><Badge bg={b.availableCopies ? 'success' : 'danger'}>{b.availableCopies} / {b.totalCopies}</Badge></td>
                  <td>{b.shelfLocation ?? '-'}</td>
                  {canManage && (
                    <td className="text-end text-nowrap">
                      <Button size="sm" variant="outline-primary" className="me-1" onClick={() => open(b)}>Edit</Button>
                      <Button size="sm" variant="outline-danger" onClick={() => setDeleting(b)}>Delete</Button>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </Table>
        )}
      </Card>
      <Pagination page={data} onChange={setPage} />

      <Modal show={!!editing} onHide={() => setEditing(null)} size="lg">
        <Form noValidate onSubmit={handleSubmit(save)}>
          <Modal.Header closeButton><Modal.Title className="h5">{editing === 'new' ? 'Add book' : 'Edit book'}</Modal.Title></Modal.Header>
          <Modal.Body>
            <Row>
              <Col md={8}><FormField label="Title *" registration={register('title')} error={errors.title} /></Col>
              <Col md={4}><FormField label="ISBN *" registration={register('isbn')} error={errors.isbn} /></Col>
              <Col md={6}><FormField label="Author *" registration={register('author')} error={errors.author} /></Col>
              <Col md={6}><FormField label="Publisher" registration={register('publisher')} error={errors.publisher} /></Col>
              <Col md={3}><FormField label="Year" registration={register('publishedYear')} error={errors.publishedYear} /></Col>
              <Col md={3}><FormField label="Total copies *" type="number" registration={register('totalCopies')} error={errors.totalCopies} /></Col>
              <Col md={3}><FormField label="Category" as="select" options={categories.data?.map((c) => ({ value: c.id, label: c.name }))} registration={register('categoryId')} error={errors.categoryId} /></Col>
              <Col md={3}><FormField label="Shelf" registration={register('shelfLocation')} error={errors.shelfLocation} /></Col>
            </Row>
            {editing !== 'new' && <small className="text-muted">Total copies cannot go below the number currently issued.</small>}
          </Modal.Body>
          <Modal.Footer><Button type="submit" disabled={isSubmitting}>Save</Button></Modal.Footer>
        </Form>
      </Modal>
      <ConfirmDialog show={!!deleting} message={`Delete "${deleting?.title}"?`} onCancel={() => setDeleting(null)} onConfirm={remove} />
    </>
  );
}

// ------------------------------------------------------------------ issue / return
function Circulation() {
  const [student, setStudent] = useState<Student | null>(null);
  const [bookQuery, setBookQuery] = useState('');
  const [overdueOnly, setOverdueOnly] = useState(false);
  const [page, setPage] = useState(0);
  const debounced = useDebounce(bookQuery, 300);
  const books = useAsync(
    () => (debounced.length >= 2 ? libraryService.searchBooks({ title: debounced, availableOnly: true, size: 6 }) : Promise.resolve(null)),
    [debounced],
  );
  const issues = useAsync(() => libraryService.activeIssues(overdueOnly, { page, size: 10 }), [overdueOnly, page]);

  const issue = async (book: Book) => {
    if (!student) return;
    try {
      const result = await libraryService.issue(book.id, student.id);
      toast.success(`Issued "${result.bookTitle}" to ${result.studentName}, due ${formatDate(result.dueDate)}`);
      setBookQuery('');
      issues.reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  const returnBook = async (issueId: number) => {
    try {
      const result = await libraryService.returnBook(issueId);
      toast[result.fineAmount > 0 ? 'warning' : 'success'](
        result.fineAmount > 0 ? `Returned late - fine ${formatMoney(result.fineAmount)}` : 'Returned on time');
      issues.reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Row className="g-4">
      <Col lg={4}>
        <Card className="border-0 shadow-sm">
          <Card.Header className="bg-white fw-semibold">Issue a book</Card.Header>
          <Card.Body>
            <Form.Label className="small text-muted">1. Student</Form.Label>
            <StudentPicker value={student} onChange={setStudent} />
            <Form.Label className="small text-muted">2. Book (available copies only)</Form.Label>
            <Form.Control placeholder="Search title" value={bookQuery} disabled={!student} onChange={(e) => setBookQuery(e.target.value)} />
            {books.data?.content.map((b) => (
              <div key={b.id} className="d-flex justify-content-between align-items-center border-bottom py-2 small">
                <span>{b.title} <span className="text-muted">({b.availableCopies} left)</span></span>
                <Button size="sm" onClick={() => issue(b)}>Issue</Button>
              </div>
            ))}
            <p className="small text-muted mt-3 mb-0">Rules: max 3 active books per student, 14-day loan, fine per late day.</p>
          </Card.Body>
        </Card>
      </Col>
      <Col lg={8}>
        <Card className="border-0 shadow-sm">
          <Card.Header className="bg-white d-flex justify-content-between align-items-center">
            <span className="fw-semibold">Books currently out</span>
            <Form.Check id="overdue" label="Overdue only" checked={overdueOnly} onChange={(e) => { setOverdueOnly(e.target.checked); setPage(0); }} />
          </Card.Header>
          {issues.loading ? <Loader /> : !issues.data?.content.length ? <EmptyState message="No active issues." /> : (
            <Table hover responsive size="sm" className="mb-0">
              <thead><tr><th>Book</th><th>Student</th><th>Due</th><th>Status</th><th /></tr></thead>
              <tbody>
                {issues.data.content.map((i) => (
                  <tr key={i.id}>
                    <td>{i.bookTitle}</td>
                    <td>{i.studentName} <small className="text-muted">{i.admissionNumber}</small></td>
                    <td>{formatDate(i.dueDate)}</td>
                    <td>{i.overdue ? <><StatusBadge status="OVERDUE" /> <small>{i.daysOverdue}d · {formatMoney(i.fineAmount)}</small></> : <StatusBadge status="ISSUED" />}</td>
                    <td className="text-end"><Button size="sm" variant="outline-success" onClick={() => returnBook(i.id)}>Return</Button></td>
                  </tr>
                ))}
              </tbody>
            </Table>
          )}
        </Card>
        <Pagination page={issues.data} onChange={setPage} />
      </Col>
    </Row>
  );
}

// ------------------------------------------------------------------ categories
function Categories() {
  const { data, error, reload } = useAsync(() => libraryService.categories(), []);
  const [name, setName] = useState('');

  const add = async () => {
    try {
      await libraryService.createCategory(name.trim());
      setName('');
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };
  const remove = async (id: number) => {
    try {
      await libraryService.removeCategory(id);
      reload();
    } catch (e) {
      toast.error(getErrorMessage(e));
    }
  };

  return (
    <Card className="border-0 shadow-sm" style={{ maxWidth: 520 }}>
      <Card.Body>
        <ErrorAlert message={error} />
        <div className="d-flex gap-2 mb-3">
          <Form.Control placeholder="New category" value={name} onChange={(e) => setName(e.target.value)} />
          <Button disabled={!name.trim()} onClick={add}>Add</Button>
        </div>
        <Table size="sm" className="mb-0">
          <tbody>
            {data?.map((c) => (
              <tr key={c.id}><td>{c.name}</td><td className="text-end"><Button size="sm" variant="link" className="text-danger" onClick={() => remove(c.id)}>delete</Button></td></tr>
            ))}
          </tbody>
        </Table>
      </Card.Body>
    </Card>
  );
}
