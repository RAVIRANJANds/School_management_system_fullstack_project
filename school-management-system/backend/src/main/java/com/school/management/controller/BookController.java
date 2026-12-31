package com.school.management.controller;

import com.school.management.dto.request.BookCategoryRequest;
import com.school.management.dto.request.BookRequest;
import com.school.management.dto.response.ApiResponse;
import com.school.management.dto.response.BookCategoryResponse;
import com.school.management.dto.response.BookResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Any logged-in user can browse books; only librarians (and admins) change them. */
@Tag(name = "Library - books")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @PostMapping("/books")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookResponse>> create(@Valid @RequestBody BookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Book added", bookService.create(request)));
    }

    @Operation(summary = "Search books by title, author, ISBN or category (paginated)")
    @GetMapping("/books")
    public ResponseEntity<ApiResponse<PageResponse<BookResponse>>> search(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @ParameterObject @PageableDefault(size = 20, sort = "title") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(bookService.search(title, author, isbn, categoryId, availableOnly, pageable)));
    }

    @Operation(summary = "Get a book by id (cached in Redis)")
    @GetMapping("/books/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(bookService.getById(id)));
    }

    @PutMapping("/books/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookResponse>> update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Book updated", bookService.update(id, request)));
    }

    @DeleteMapping("/books/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        bookService.delete(id);
        return ResponseEntity.ok(ApiResponse.message("Book deleted"));
    }

    @GetMapping("/book-categories")
    public ResponseEntity<ApiResponse<List<BookCategoryResponse>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(bookService.getCategories()));
    }

    @PostMapping("/book-categories")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookCategoryResponse>> createCategory(@Valid @RequestBody BookCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Category created", bookService.createCategory(request)));
    }

    @PutMapping("/book-categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookCategoryResponse>> updateCategory(@PathVariable Long id,
                                                                            @Valid @RequestBody BookCategoryRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Category updated", bookService.updateCategory(id, request)));
    }

    @DeleteMapping("/book-categories/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        bookService.deleteCategory(id);
        return ResponseEntity.ok(ApiResponse.message("Category deleted"));
    }
}
