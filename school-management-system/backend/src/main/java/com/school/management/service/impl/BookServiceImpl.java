package com.school.management.service.impl;

import com.school.management.dto.request.BookCategoryRequest;
import com.school.management.dto.request.BookRequest;
import com.school.management.dto.response.BookCategoryResponse;
import com.school.management.dto.response.BookResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.entity.Book;
import com.school.management.entity.BookCategory;
import com.school.management.enums.IssueStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.LibraryMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.BookCategoryRepository;
import com.school.management.repository.BookIssueRepository;
import com.school.management.repository.BookRepository;
import com.school.management.service.BookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final BookCategoryRepository categoryRepository;
    private final BookIssueRepository issueRepository;

    @Override
    @Transactional
    public BookResponse create(BookRequest request) {
        String isbn = request.isbn().trim();
        if (bookRepository.existsByIsbn(isbn)) {
            throw new DuplicateResourceException("A book with ISBN " + isbn + " already exists");
        }
        Book book = new Book();
        apply(book, request);
        book.setAvailableCopies(request.totalCopies()); // a new book: every copy is on the shelf
        return LibraryMapper.toResponse(bookRepository.save(book));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.BOOKS, key = "#id")
    public BookResponse getById(Long id) {
        log.debug("Cache miss - loading book {} from MySQL", id);
        return LibraryMapper.toResponse(find(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookResponse> search(String title, String author, String isbn, Long categoryId,
                                             boolean availableOnly, Pageable pageable) {
        return PageResponse.from(bookRepository
                .search(blankToNull(title), blankToNull(author), blankToNull(isbn), categoryId, availableOnly, pageable)
                .map(LibraryMapper::toResponse));
    }

    @Override
    @Transactional
    @CachePut(cacheNames = CacheNames.BOOKS, key = "#id")
    public BookResponse update(Long id, BookRequest request) {
        Book book = find(id);
        String isbn = request.isbn().trim();
        if (bookRepository.existsByIsbnAndIdNot(isbn, id)) {
            throw new DuplicateResourceException("A book with ISBN " + isbn + " already exists");
        }
        // Changing total copies shifts the available copies by the same amount
        int issuedCopies = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < issuedCopies) {
            throw new BusinessRuleException("Total copies cannot be less than the " + issuedCopies + " copies currently issued");
        }
        apply(book, request);
        book.setAvailableCopies(request.totalCopies() - issuedCopies);
        bookRepository.flush(); // @Version check happens here -> 409 if someone else changed it
        return LibraryMapper.toResponse(book);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.BOOKS, key = "#id")
    public void delete(Long id) {
        Book book = find(id);
        if (issueRepository.existsByBookIdAndStatus(id, IssueStatus.ISSUED)) {
            throw new BusinessRuleException("This book has copies that are currently issued");
        }
        bookRepository.delete(book);
        bookRepository.flush(); // issue history still references the book -> 409
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookCategoryResponse> getCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(LibraryMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public BookCategoryResponse createCategory(BookCategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateResourceException("Category '" + request.name() + "' already exists");
        }
        BookCategory c = new BookCategory();
        c.setName(request.name().trim());
        c.setDescription(request.description());
        return LibraryMapper.toResponse(categoryRepository.save(c));
    }

    /** Book responses contain the category name, so all cached books are evicted. */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.BOOKS, allEntries = true)
    public BookCategoryResponse updateCategory(Long id, BookCategoryRequest request) {
        BookCategory c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book category", id));
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new DuplicateResourceException("Category '" + request.name() + "' already exists");
        }
        c.setName(request.name().trim());
        c.setDescription(request.description());
        return LibraryMapper.toResponse(c);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.BOOKS, allEntries = true)
    public void deleteCategory(Long id) {
        BookCategory c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book category", id));
        categoryRepository.delete(c); // books keep existing: category_id ON DELETE SET NULL
    }

    // ---------------------------------------------------------------- helpers

    private void apply(Book book, BookRequest request) {
        book.setIsbn(request.isbn().trim());
        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setPublisher(request.publisher());
        book.setPublishedYear(request.publishedYear());
        book.setTotalCopies(request.totalCopies());
        book.setShelfLocation(request.shelfLocation());
        book.setCategory(request.categoryId() == null ? null : categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Book category", request.categoryId())));
    }

    private Book find(Long id) {
        return bookRepository.findWithCategoryById(id).orElseThrow(() -> new ResourceNotFoundException("Book", id));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
