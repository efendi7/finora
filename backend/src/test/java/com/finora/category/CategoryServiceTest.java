package com.finora.category;

import com.finora.category.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ForbiddenAccessException;
import com.finora.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void should_createCategory_when_requestValid() {
        UUID userId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Gajian Sampingan", CategoryType.INCOME, "wallet");
        Category saved = Category.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .name("Gajian Sampingan")
                .type(CategoryType.INCOME)
                .icon("wallet")
                .isDefault(false)
                .build();
        CategoryResponse response = new CategoryResponse(saved.getId(), userId, "Gajian Sampingan", CategoryType.INCOME, "wallet", false);

        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, "Gajian Sampingan", CategoryType.INCOME)).thenReturn(false);
        when(categoryRepository.existsByUserIdIsNullAndNameIgnoreCaseAndType("Gajian Sampingan", CategoryType.INCOME)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);
        when(categoryMapper.toResponse(saved)).thenReturn(response);

        CategoryResponse result = categoryService.createCategory(userId, request);

        assertThat(result.name()).isEqualTo("Gajian Sampingan");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void should_throwBusinessRuleException_when_duplicateCategoryNameAndType() {
        UUID userId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Gaji", CategoryType.INCOME, "wallet");

        when(categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, "Gaji", CategoryType.INCOME)).thenReturn(false);
        when(categoryRepository.existsByUserIdIsNullAndNameIgnoreCaseAndType("Gaji", CategoryType.INCOME)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(userId, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Kategori dengan nama dan tipe tersebut sudah ada");

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void should_getAllCategories_combineDefaultAndUser() {
        UUID userId = UUID.randomUUID();
        Category defaultCat = Category.builder().id(UUID.randomUUID()).name("Gaji").isDefault(true).build();
        Category customCat = Category.builder().id(UUID.randomUUID()).userId(userId).name("Sampingan").isDefault(false).build();
        CategoryResponse r1 = new CategoryResponse(defaultCat.getId(), null, "Gaji", CategoryType.INCOME, "wallet", true);
        CategoryResponse r2 = new CategoryResponse(customCat.getId(), userId, "Sampingan", CategoryType.INCOME, "wallet", false);

        when(categoryRepository.findAllByUserIdOrIsDefaultTrue(userId)).thenReturn(List.of(defaultCat, customCat));
        when(categoryMapper.toResponse(defaultCat)).thenReturn(r1);
        when(categoryMapper.toResponse(customCat)).thenReturn(r2);

        List<CategoryResponse> results = categoryService.getAllCategories(userId);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).name()).isEqualTo("Gaji");
        assertThat(results.get(1).name()).isEqualTo("Sampingan");
    }

    @Test
    void should_getCategoryById_when_defaultCategory() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category defaultCat = Category.builder().id(catId).name("Gaji").isDefault(true).build();
        CategoryResponse response = new CategoryResponse(catId, null, "Gaji", CategoryType.INCOME, "wallet", true);

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(defaultCat));
        when(categoryMapper.toResponse(defaultCat)).thenReturn(response);

        CategoryResponse result = categoryService.getCategoryById(userId, catId);

        assertThat(result.name()).isEqualTo("Gaji");
        assertThat(result.isDefault()).isTrue();
    }

    @Test
    void should_throwResourceNotFoundException_when_categoryOwnedByOtherUser() {
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category otherCat = Category.builder().id(catId).userId(otherUserId).isDefault(false).build();

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(otherCat));

        assertThatThrownBy(() -> categoryService.getCategoryById(userId, catId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Kategori tidak ditemukan");
    }

    @Test
    void should_throwForbiddenAccessException_when_updatingDefaultCategory() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category defaultCat = Category.builder().id(catId).name("Gaji").isDefault(true).build();
        CategoryRequest request = new CategoryRequest("Gaji Edit", CategoryType.INCOME, "wallet");

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(defaultCat));

        assertThatThrownBy(() -> categoryService.updateCategory(userId, catId, request))
                .isInstanceOf(ForbiddenAccessException.class)
                .hasMessageContaining("Kategori default tidak dapat diubah");
    }

    @Test
    void should_throwBusinessRuleException_when_updatingCategoryType() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category customCat = Category.builder().id(catId).userId(userId).name("Sampingan").type(CategoryType.INCOME).isDefault(false).build();
        CategoryRequest request = new CategoryRequest("Sampingan", CategoryType.EXPENSE, "wallet");

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(customCat));

        assertThatThrownBy(() -> categoryService.updateCategory(userId, catId, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Tipe kategori tidak dapat diubah");
    }

    @Test
    void should_throwBusinessRuleException_when_deletingCategoryUsedInTransactions() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category customCat = Category.builder().id(catId).userId(userId).isDefault(false).build();

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(customCat));
        when(categoryRepository.countTransactionsByCategoryId(catId)).thenReturn(1L);
        when(categoryRepository.countBudgetsByCategoryId(catId)).thenReturn(0L);
        when(categoryRepository.countRecurringTransactionsByCategoryId(catId)).thenReturn(0L);

        assertThatThrownBy(() -> categoryService.deleteCategory(userId, catId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Kategori tidak bisa dihapus karena masih digunakan");

        verify(categoryRepository, never()).delete(any(Category.class));
    }

    @Test
    void should_deleteCategory_when_notUsed() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category customCat = Category.builder().id(catId).userId(userId).isDefault(false).build();

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(customCat));
        when(categoryRepository.countTransactionsByCategoryId(catId)).thenReturn(0L);
        when(categoryRepository.countBudgetsByCategoryId(catId)).thenReturn(0L);
        when(categoryRepository.countRecurringTransactionsByCategoryId(catId)).thenReturn(0L);

        categoryService.deleteCategory(userId, catId);

        verify(categoryRepository).delete(customCat);
    }
}
