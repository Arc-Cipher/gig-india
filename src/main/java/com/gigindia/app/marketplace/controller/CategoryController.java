package com.gigindia.app.marketplace.controller;

import com.gigindia.app.common.ApiResponse;
import com.gigindia.app.marketplace.dto.CategoryResponse;
import com.gigindia.app.marketplace.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> topLevel() {
        return ApiResponse.success(categoryService.getTopLevel());
    }

    @GetMapping("/{id}/children")
    public ApiResponse<List<CategoryResponse>> children(@PathVariable Long id) {
        return ApiResponse.success(categoryService.getChildren(id));
    }
}
