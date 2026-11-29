package com.mathweb.util;

import com.mathweb.entity.Category;
import com.mathweb.exception.BadRequestException;
import com.mathweb.exception.ResourceNotFoundException;
import com.mathweb.repository.CategoryRepository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Resolves one main category and any of its subcategories. */
public final class CategoryAssignments {
    private CategoryAssignments() { }

    public record Selection(Category primary, Set<Category> categories) { }

    public static Selection resolve(CategoryRepository repository, List<Long> ids) {
        if (ids == null || ids.isEmpty()) return new Selection(null, new LinkedHashSet<>());
        Set<Long> distinct = new LinkedHashSet<>(ids);
        if (ids.size() > 50 || distinct.size() != ids.size() || distinct.contains(null)) {
            throw new BadRequestException("Select at most 50 distinct categories");
        }
        Map<Long, Category> result = new LinkedHashMap<>();
        Category root = null;
        Category firstSubcategory = null;
        for (Long id : distinct) {
            Category category = repository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Category", id));
            Category parent = category.getParent();
            Category currentRoot = parent == null ? category : parent;
            if (currentRoot.getParent() != null) throw new BadRequestException("Invalid category hierarchy");
            if (root != null && !root.getId().equals(currentRoot.getId())) {
                throw new BadRequestException("All subcategories must belong to one main category");
            }
            root = currentRoot;
            if (parent != null && firstSubcategory == null) firstSubcategory = category;
            result.put(category.getId(), category);
        }
        result.putIfAbsent(root.getId(), root);
        return new Selection(firstSubcategory == null ? root : firstSubcategory, new LinkedHashSet<>(result.values()));
    }
}
