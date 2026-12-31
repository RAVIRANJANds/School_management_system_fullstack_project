package com.school.management.service;

import com.school.management.dto.request.BookCategoryRequest;
import com.school.management.dto.request.BookRequest;
import com.school.management.dto.response.BookCategoryResponse;
import com.school.management.dto.response.BookResponse;
import com.school.management.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BookService {

    BookResponse create(BookRequest request);

    BookResponse getById(Long id);

    PageResponse<BookResponse> search(String title, String author, String isbn, Long categoryId,
                                      boolean availableOnly, Pageable pageable);

    BookResponse update(Long id, BookRequest request);

    void delete(Long id);

    List<BookCategoryResponse> getCategories();

    BookCategoryResponse createCategory(BookCategoryRequest request);

    BookCategoryResponse updateCategory(Long id, BookCategoryRequest request);

    void deleteCategory(Long id);
}
