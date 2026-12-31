import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Pagination } from './Pagination';

const page = (n: number, total: number) => ({
  content: [], page: n, size: 10, totalElements: total * 10, totalPages: total, first: n === 0, last: n === total - 1,
});

describe('Pagination', () => {
  it('renders nothing for a single page', () => {
    const { container } = render(<Pagination page={page(0, 1)} onChange={() => {}} />);
    expect(container).toBeEmptyDOMElement();
  });

  it('shows 1-based numbers and reports 0-based pages', async () => {
    const onChange = vi.fn();
    render(<Pagination page={page(0, 5)} onChange={onChange} />);
    expect(screen.getByText('Page 1 of 5 · 50 records')).toBeInTheDocument();
    await userEvent.click(screen.getByText('3'));
    expect(onChange).toHaveBeenCalledWith(2);
  });
});
