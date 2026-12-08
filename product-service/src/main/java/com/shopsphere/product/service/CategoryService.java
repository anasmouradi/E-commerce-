package com.shopsphere.product.service;

import com.shopsphere.product.category.Category;
import com.shopsphere.product.category.CategoryRepository;
import com.shopsphere.product.dto.CategoryRequest;
import com.shopsphere.product.dto.CategoryResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        String slug = request.slug().trim();

        if (categoryRepository.existsByNameIgnoreCase(name)
                || categoryRepository.existsBySlug(slug)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A category with this name or slug already exists"
            );
        }

        Category category = new Category(name, slug, request.description());
        return toResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive() {
        return categoryRepository.findAll().stream()
                .filter(Category::isActive)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getActiveById(Long id) {
        Category category = categoryRepository.findById(id)
                .filter(Category::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"
                ));

        return toResponse(category);
    }

    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"
                ));

        String name = request.name().trim();
        String slug = request.slug().trim();

        if ((!category.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByNameIgnoreCase(name))
                || (!category.getSlug().equals(slug)
                && categoryRepository.existsBySlug(slug))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A category with this name or slug already exists"
            );
        }

        category.setName(name);
        category.setSlug(slug);
        category.setDescription(request.description());

        return toResponse(categoryRepository.save(category));
    }

    public void deactivate(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"
                ));

        category.setActive(false);
        categoryRepository.save(category);
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.isActive()
        );
    }
}