package com.finora.category;

import com.finora.category.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ForbiddenAccessException;
import com.finora.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Transactional
    public CategoryResponse createCategory(UUID userId, CategoryRequest request) {
        // Cek apakah kategori dengan nama + tipe yang sama sudah terdaftar (baik custom maupun default)
        boolean exists = categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, request.name(), request.type())
                || categoryRepository.existsByUserIdIsNullAndNameIgnoreCaseAndType(request.name(), request.type());

        if (exists) {
            throw new BusinessRuleException("Kategori dengan nama dan tipe tersebut sudah ada");
        }

        Category category = Category.builder()
                .userId(userId)
                .name(request.name())
                .type(request.type())
                .icon(request.icon())
                .isDefault(false)
                .build();

        Category saved = categoryRepository.save(category);
        return categoryMapper.toResponse(saved);
    }

    public List<CategoryResponse> getAllCategories(UUID userId) {
        return categoryRepository.findAllByUserIdOrIsDefaultTrue(userId).stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    public CategoryResponse getCategoryById(UUID userId, UUID categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));

        // Proteksi: Jika bukan kategori default dan bukan milik user, kembalikan 404 (IDOR prevention)
        if (!category.isDefault() && !userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }

        return categoryMapper.toResponse(category);
    }

    @Transactional
    public CategoryResponse updateCategory(UUID userId, UUID categoryId, CategoryRequest request) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));

        // Proteksi kategori default
        if (category.isDefault()) {
            throw new ForbiddenAccessException("Kategori default tidak dapat diubah");
        }

        // Proteksi kepemilikan
        if (!userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }

        // Tipe kategori tidak boleh diubah
        if (request.type() != category.getType()) {
            throw new BusinessRuleException("Tipe kategori tidak dapat diubah");
        }

        // Cek duplikasi nama jika nama berubah
        if (!category.getName().equalsIgnoreCase(request.name())) {
            boolean exists = categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, request.name(), category.getType())
                    || categoryRepository.existsByUserIdIsNullAndNameIgnoreCaseAndType(request.name(), category.getType());
            if (exists) {
                throw new BusinessRuleException("Kategori dengan nama dan tipe tersebut sudah ada");
            }
        }

        category.setName(request.name());
        category.setIcon(request.icon());

        Category saved = categoryRepository.save(category);
        return categoryMapper.toResponse(saved);
    }

    @Transactional
    public void deleteCategory(UUID userId, UUID categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));

        // Proteksi kategori default
        if (category.isDefault()) {
            throw new ForbiddenAccessException("Kategori default tidak dapat dihapus");
        }

        // Proteksi kepemilikan
        if (!userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }

        // Cek jika kategori masih dipakai di transaksi, budget, atau recurring
        long usageCount = categoryRepository.countTransactionsByCategoryId(categoryId)
                + categoryRepository.countBudgetsByCategoryId(categoryId)
                + categoryRepository.countRecurringTransactionsByCategoryId(categoryId);

        if (usageCount > 0) {
            throw new BusinessRuleException("Kategori tidak bisa dihapus karena masih digunakan");
        }

        categoryRepository.delete(category);
    }
}
