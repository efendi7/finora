package com.finora.category;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finora.category.dto.*;
import com.finora.common.config.SecurityConfig;
import com.finora.common.config.WebMvcConfig;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ForbiddenAccessException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.common.security.CurrentUserArgumentResolver;
import com.finora.common.security.JwtAuthFilter;
import com.finora.common.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, CurrentUserArgumentResolver.class, WebMvcConfig.class})
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken getMockAuth(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
    }

    @Test
    void should_createCategory_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Gajian Sampingan", CategoryType.INCOME, "wallet");
        CategoryResponse response = new CategoryResponse(UUID.randomUUID(), userId, "Gajian Sampingan", CategoryType.INCOME, "wallet", false);

        when(categoryService.createCategory(eq(userId), any(CategoryRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/categories")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Kategori berhasil dibuat"))
                .andExpect(jsonPath("$.data.name").value("Gajian Sampingan"));
    }

    @Test
    void should_returnBadRequest_when_createCategoryRequestInvalid() throws Exception {
        UUID userId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("", null, "wallet");

        mockMvc.perform(post("/v1/categories")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.name").exists())
                .andExpect(jsonPath("$.data.type").exists());
    }

    @Test
    void should_returnConflict_when_duplicateCategoryNameAndType() throws Exception {
        UUID userId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Gaji", CategoryType.INCOME, "wallet");

        when(categoryService.createCategory(eq(userId), any(CategoryRequest.class)))
                .thenThrow(new BusinessRuleException("Kategori dengan nama dan tipe tersebut sudah ada"));

        mockMvc.perform(post("/v1/categories")
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Kategori dengan nama dan tipe tersebut sudah ada"));
    }

    @Test
    void should_getAllCategories_when_authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        CategoryResponse response = new CategoryResponse(UUID.randomUUID(), null, "Gaji", CategoryType.INCOME, "wallet", true);

        when(categoryService.getAllCategories(userId)).thenReturn(List.of(response));

        mockMvc.perform(get("/v1/categories")
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("Gaji"))
                .andExpect(jsonPath("$.data[0].isDefault").value(true));
    }

    @Test
    void should_getCategoryById_when_authenticatedAndOwned() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        CategoryResponse response = new CategoryResponse(catId, userId, "Custom", CategoryType.EXPENSE, "car", false);

        when(categoryService.getCategoryById(userId, catId)).thenReturn(response);

        mockMvc.perform(get("/v1/categories/{id}", catId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(catId.toString()))
                .andExpect(jsonPath("$.data.name").value("Custom"));
    }

    @Test
    void should_returnNotFound_when_getCategoryNotOwnedOrNotExist() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();

        when(categoryService.getCategoryById(userId, catId))
                .thenThrow(new ResourceNotFoundException("Kategori tidak ditemukan"));

        mockMvc.perform(get("/v1/categories/{id}", catId)
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Kategori tidak ditemukan"));
    }

    @Test
    void should_updateCategory_when_authenticatedAndRequestValid() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Custom Baru", CategoryType.EXPENSE, "car");
        CategoryResponse response = new CategoryResponse(catId, userId, "Custom Baru", CategoryType.EXPENSE, "car", false);

        when(categoryService.updateCategory(eq(userId), eq(catId), any(CategoryRequest.class))).thenReturn(response);

        mockMvc.perform(put("/v1/categories/{id}", catId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Kategori diperbarui"))
                .andExpect(jsonPath("$.data.name").value("Custom Baru"));
    }

    @Test
    void should_returnForbidden_when_updatingDefaultCategory() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        CategoryRequest request = new CategoryRequest("Gaji Baru", CategoryType.INCOME, "wallet");

        when(categoryService.updateCategory(eq(userId), eq(catId), any(CategoryRequest.class)))
                .thenThrow(new ForbiddenAccessException("Kategori default tidak dapat diubah"));

        mockMvc.perform(put("/v1/categories/{id}", catId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Kategori default tidak dapat diubah"));
    }

    @Test
    void should_deleteCategory_when_authenticatedAndUnused() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();

        doNothing().when(categoryService).deleteCategory(userId, catId);

        mockMvc.perform(delete("/v1/categories/{id}", catId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Kategori berhasil dihapus"));

        verify(categoryService).deleteCategory(userId, catId);
    }

    @Test
    void should_returnForbidden_when_deletingDefaultCategory() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();

        doThrow(new ForbiddenAccessException("Kategori default tidak dapat dihapus"))
                .when(categoryService).deleteCategory(userId, catId);

        mockMvc.perform(delete("/v1/categories/{id}", catId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Kategori default tidak dapat dihapus"));
    }

    @Test
    void should_returnConflict_when_deletingUsedCategory() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();

        doThrow(new BusinessRuleException("Kategori tidak bisa dihapus karena masih digunakan"))
                .when(categoryService).deleteCategory(userId, catId);

        mockMvc.perform(delete("/v1/categories/{id}", catId)
                        .with(csrf())
                        .with(authentication(getMockAuth(userId))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Kategori tidak bisa dihapus karena masih digunakan"));
    }
}
