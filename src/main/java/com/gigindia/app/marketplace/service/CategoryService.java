package com.gigindia.app.marketplace.service;

import com.gigindia.app.common.exception.ResourceNotFoundException;
import com.gigindia.app.marketplace.domain.Category;
import com.gigindia.app.marketplace.dto.CategoryResponse;
import com.gigindia.app.marketplace.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<CategoryResponse> getTopLevel() {
        return categoryRepository.findByParentIsNull().stream()
                .map(CategoryResponse::new).collect(Collectors.toList());
    }

    public List<CategoryResponse> getChildren(Long parentId) {
        return categoryRepository.findByParentId(parentId).stream()
                .map(CategoryResponse::new).collect(Collectors.toList());
    }

    public Category getEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }

    // TODO: admin-only create/update/delete — add once an admin screen exists.
    // For the prototype, seed categories directly via a data.sql or a one-off script.
}
